"""Resumable whole-library lyric retrieval and local GPU word/syllable alignment.

Only metadata goes to LRCLIB. Audio stays on this computer and the phone.
Already word-timed lyrics are preserved. Every changed document is backed up.
Unmatched titles, wrong versions and low-confidence alignments remain unresolved.
"""
import argparse, collections, concurrent.futures, difflib, hashlib, http.client
import itertools, json, os, queue, re, threading, time, unicodedata, urllib.error, urllib.parse, urllib.request
from pathlib import Path
import align
from inventory import atomic, fingerprint, kind, timed_coverage

UA='Localhost 8787 full library lyrics (https://github.com/subalzt/localhost-8787)'
FEATURE=re.compile(r'\s*[\[(][^\])]*\b(?:feat\.?|ft\.?|featuring|explicit|remaster(?:ed)?)\b[^\])]*[\])]|\s+(?:feat\.?|ft\.?|featuring)\s+.*$',re.I)
ARTIST_SPLIT=re.compile(r'\s+(?:feat\.?|ft\.?|featuring|with|x)\s+|\s*[,;&/]\s*',re.I)
VARIANTS=re.compile(r'\b(remix|nightcore|slowed|sped|acoustic|instrumental|live|karaoke|cover|extended)\b',re.I)
TERMINAL={'existing_word','instrumental','converted','converted_partial','no_match','ambiguous','plain_only','line_only','needs_review'}
ENGINE_VERSION=3

def normalized(text):
    text=unicodedata.normalize('NFKD',str(text or '')).casefold().replace('’',"'")
    return ' '.join(''.join(c if c.isalnum() else ' ' for c in text if not unicodedata.combining(c)).split())

def title_key(text): return normalized(FEATURE.sub('',text or ''))
def primary(artist): return ARTIST_SPLIT.split(artist or '')[0].strip()
def similar(a,b): return difflib.SequenceMatcher(None,a,b).ratio()

def candidate_score(track,entry):
    """Reject different songs/versions before considering timing or popularity."""
    if not (entry.get('syncedLyrics') or entry.get('plainLyrics') or entry.get('instrumental')): return None
    own=title_key(track['title']);other=title_key(entry.get('trackName'))
    if not own or similar(own,other)<.90:return None
    if set(VARIANTS.findall(own))!=set(VARIANTS.findall(other)):return None
    artist=normalized(primary(track.get('artist','')));their=normalized(entry.get('artistName',''))
    contributors=[normalized(name) for name in ARTIST_SPLIT.split(entry.get('artistName',''))]
    artist_ok=bool(artist) and not artist.isdigit() and (normalized(track.get('artist'))==their or artist==their or artist in contributors or similar(artist,their)>=.86)
    seconds=track.get('durationMs',0)/1000;duration=float(entry.get('duration') or 0)
    if not seconds or not duration:return None
    off=abs(seconds-duration)
    if off>min(8,max(3,seconds*.02)):return None
    # Numeric/broken artist tags require exact title, close duration and album agreement.
    if not artist_ok:
        if artist and not artist.isdigit():return None
        if own!=other or off>2 or similar(normalized(track.get('album')),normalized(entry.get('albumName'))) < .72:return None
    return 100*similar(own,other)+10*similar(artist,their)-off+(4 if entry.get('syncedLyrics') else 0)

class Lookup:
    def __init__(self,out):
        self.out=out/'lookup-cache';self.out.mkdir(exist_ok=True)
        self.lock=threading.Lock();self.next_at=0;self.inflight={}
    def request(self,params):
        query=urllib.parse.urlencode(sorted(params.items()));key=hashlib.sha256(query.encode()).hexdigest();path=self.out/(key+'.json')
        with self.lock:
            if path.exists():return json.loads(path.read_text(encoding='utf-8'))
            future=self.inflight.get(key)
            if future is None:future=concurrent.futures.Future();self.inflight[key]=future;owner=True
            else:owner=False
        if not owner:return future.result()
        try:
            for attempt in range(4):
                with self.lock:
                    delay=max(0,self.next_at-time.monotonic());self.next_at=max(self.next_at,time.monotonic())+.7
                time.sleep(delay)
                try:
                    request=urllib.request.Request('https://lrclib.net/api/search?'+query,headers={'User-Agent':UA,'Accept':'application/json'})
                    with urllib.request.urlopen(request,timeout=25) as response:entries=json.load(response)
                    if not isinstance(entries,list):raise ValueError('Unexpected lyric search response')
                    atomic(path,entries);future.set_result(entries);return entries
                except urllib.error.HTTPError as exc:
                    if exc.code not in (429,500,502,503,504) or attempt==3:raise
                    time.sleep(min(60,max(2**(attempt+1),float(exc.headers.get('Retry-After','2')))))
                except (urllib.error.URLError,TimeoutError,http.client.RemoteDisconnected):
                    if attempt==3:raise
                    time.sleep(2**(attempt+1))
        except Exception as exc:future.set_exception(exc);raise
    def find(self,track):
        artist=primary(track.get('artist',''));artist='' if artist.isdigit() else artist
        clean=FEATURE.sub('',track['title']).strip()
        queries=[{'track_name':clean,**({'artist_name':artist} if artist else {})}]
        if artist:queries.append({'q':clean+' '+artist})
        if clean!=track['title']:queries.append({'track_name':track['title'],**({'artist_name':artist} if artist else {})})
        seen={};ranked=[]
        for query in queries:
            for entry in self.request(query):
                if entry.get('id') in seen:continue
                seen[entry.get('id')]=entry;score=candidate_score(track,entry)
                if score is not None:ranked.append((score,entry))
            if ranked:break
        ranked.sort(key=lambda pair:-pair[0])
        if not ranked:return None
        return ranked[0][1]

class Job:
    def __init__(self,phone,out):
        self.phone=align.Phone(phone);self.out=out;self.lookup=Lookup(out)
        self.tracks=json.loads((out/'tracks.json').read_text(encoding='utf-8'))
        self.results={};self.guard=threading.Lock();self.ready=queue.Queue();self.done=threading.Event()
        self.cancel=threading.Event();self.base=None;self.whole=None;self.audio_results={};self.started=time.time()
        (out/'results').mkdir(exist_ok=True);(out/'before').mkdir(exist_ok=True);(out/'ready').mkdir(exist_ok=True)
        for path in (out/'results').glob('*.json'):
            record=json.loads(path.read_text(encoding='utf-8'));self.results[str(record['id'])]=record
    def save(self,track,status,**extra):
        record={'id':track['id'],'fingerprint':fingerprint(track),'title':track['title'],'artist':track['artist'],'status':status,'engineVersion':ENGINE_VERSION,'updatedAt':time.time(),**extra}
        with self.guard:
            self.results[str(track['id'])]=record;atomic(self.out/'results'/(str(track['id'])+'.json'),record)
            counts=collections.Counter(r['status'] for r in self.results.values())
            atomic(self.out/'progress.json',{'total':len(self.tracks),'processed':sum(n for k,n in counts.items() if k in TERMINAL),'coverage':dict(counts),'lookupFinished':self.done.is_set(),'running':True,'startedAt':self.started,'updatedAt':time.time()})
        print(json.dumps({'id':track['id'],'status':status,**extra},ensure_ascii=False),flush=True)
    def local(self,action):
        for attempt in itertools.count():
            try:return action()
            except urllib.error.HTTPError as exc:
                if exc.code in (401,403):self.cancel.set();raise RuntimeError('Phone helper authorization expired') from exc
                if exc.code==404:raise
            except (urllib.error.URLError,TimeoutError,http.client.RemoteDisconnected,ConnectionError):pass
            if self.cancel.is_set():raise RuntimeError('Job stopped')
            if attempt%6==0:atomic(self.out/'connection.json',{'state':'waiting_for_phone','updatedAt':time.time()})
            time.sleep(5)
    def preserve(self,track,doc):
        path=self.out/'before'/(str(track['id'])+'.json')
        if not path.exists():atomic(path,{'fingerprint':fingerprint(track),'doc':doc})
    def put(self,track,doc):
        current=self.local(lambda:self.phone.lyrics(track['id'],lookup=False))
        if kind(current)=='word':return False
        if kind(current)=='partial_word' and timed_coverage(doc)[0]<timed_coverage(current)[0]:raise RuntimeError('Newer partial timing appeared; retry from the current phone document')
        self.preserve(track,current);self.local(lambda:self.phone.put_lyrics(track['id'],doc));return True
    def prepare(self,track):
        if self.cancel.is_set():return
        old=self.results.get(str(track['id']))
        if old and old.get('fingerprint')==fingerprint(track) and old['status'] in TERMINAL:
            retry_improved=old['status'] in {'converted_partial','needs_review','plain_only','line_only','no_match'} and old.get('engineVersion',0)<ENGINE_VERSION
            if not retry_improved:return
        path=self.out/'existing'/(str(track['id'])+'.json')
        if not path.exists():raise RuntimeError('Run inventory.py before complete.py')
        snapshot=json.loads(path.read_text(encoding='utf-8'));assert snapshot['fingerprint']==fingerprint(track)
        # Saved inventory is a baseline, not permission to replace timing written since then.
        doc=self.local(lambda:self.phone.lyrics(track['id'],lookup=False));state=kind(doc)
        if state=='word':self.save(track,'existing_word');return
        if state=='instrumental':self.save(track,'instrumental');return
        if state in ('plain','missing'):
            candidate=self.lookup.find(track)
            if candidate and not (state=='plain' and candidate.get('instrumental')):
                found={'source':'LRCLIB','lrc':candidate.get('syncedLyrics') or '', 'plain':candidate.get('plainLyrics') or '', 'lyricsfile':'','instrumental':bool(candidate.get('instrumental'))}
                if not self.put(track,found):self.save(track,'existing_word');return
                doc=found;self.save(track,'lyrics_found',providerId=candidate['id'],form=kind(doc))
        if kind(doc)=='missing':self.save(track,'no_match');return
        if kind(doc)=='instrumental':self.save(track,'instrumental');return
        atomic(self.out/'ready'/(str(track['id'])+'.json'),doc);self.ready.put((track,doc))
    def retrieve(self):
        try:
            with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
                futures={pool.submit(self.prepare,t):t for t in self.tracks}
                for future in concurrent.futures.as_completed(futures):
                    track=futures[future]
                    try:future.result()
                    except Exception as exc:self.save(track,'lookup_error',error=type(exc).__name__,httpStatus=getattr(exc,'code',None))
        finally:self.done.set()
    def recover_line_times(self,doc,audio,track):
        """Recover only unenhanced line starts from the recording; keep timed words exact."""
        from verify import Whole
        if self.whole is None:self.whole=Whole(self.base)
        lines,head=align.parse_lines(doc['lrc'])
        if not lines:return doc,False
        em,step=self.whole.emission(audio);fitted,confidence=self.whole.fit(em,step,lines)
        if confidence<.25:return doc,False
        preserved={}
        for raw in doc['lrc'].splitlines():
            match=align.STAMP.match(raw)
            if match and align.WORD_STAMP.search(raw):preserved[align.lrc_ms(match.group(1),match.group(2))]=raw[match.end():]
        result=list(head);changed=False;last=-1
        for index,((timestamp,text),fit) in enumerate(zip(lines,fitted)):
            if timestamp in preserved:
                result.append('['+align.fmt(timestamp)+']'+preserved[timestamp]);last=timestamp;continue
            after=next((stamp for stamp,_ in lines[index+1:] if stamp in preserved),track['durationMs'])
            start=fit[0] if fit and fit[2]>=.18 and last<fit[0]<fit[1]<after else timestamp
            if start<last:start=timestamp
            changed=changed or abs(start-timestamp)>120
            result.append('['+align.fmt(start)+']'+text);last=start
        return dict(doc,lrc='\n'.join(result)+'\n'),changed
    def convert(self,track,doc):
        # Recheck immediately before expensive work: another player may have supplied timing.
        current=self.local(lambda:self.phone.lyrics(track['id'],lookup=False))
        if kind(current)=='word':self.save(track,'existing_word');return
        if kind(current)=='partial_word':doc=current
        if self.base is None:self.base=align.Aligner();print('GPU aligner:',self.base.device,flush=True)
        path=self.local(lambda:self.phone.audio(track))
        digest=hashlib.sha256(Path(path).read_bytes()).hexdigest()
        reusable=self.audio_results.get(digest)
        if reusable and kind(doc)!='partial_word':
            saved=self.put(track,reusable);os.remove(path);self.save(track,'converted' if saved else 'existing_word',identicalAudioReuse=True);return
        started=time.time()
        try:
            audio=self.base.load(path,vocals=True)
        finally:
            if os.path.exists(path):os.remove(path)
        source=dict(doc);previously_timed=timed_coverage(source)[0];had_line_times=bool(source.get('lrc'))
        if not source.get('lrc'):
            from verify import Whole
            if self.whole is None:self.whole=Whole(self.base)
            lines=[(None,line.strip()) for line in source.get('plain','').splitlines() if line.strip() and not re.fullmatch(r'\[[^\]]*\]',line.strip())]
            em,step=self.whole.emission(audio);fitted,confidence=self.whole.fit(em,step,lines)
            reliable=[(line,fit) for line,fit in zip(lines,fitted) if fit and fit[2]>=.18 and 0<=fit[0]<fit[1]<=track['durationMs']+500]
            if confidence<.25 or len(reliable)<max(1,len(lines)*.65):
                self.save(track,'plain_only',fit=round(confidence,3),reliableLines=len(reliable),totalLines=len(lines));return
            # Only acoustically located lines receive times. Never interpolate missing line times.
            source['lrc']='\n'.join('['+align.fmt(fit[0])+']'+line[1] for line,fit in reliable)+'\n'
            source['lyricsfile']=''
        original_lines,_=align.parse_lines(source['lrc'])
        if not original_lines:self.save(track,'plain_only');return
        backup=Path(align.BACKUP)/(str(track['id'])+'.json')
        if not backup.exists():atomic(backup,source)
        align.STATS.clear();lrc,placed,total=align.enhance(self.base,audio,source,track['durationMs'])
        if placed<total and had_line_times:
            recovered,changed=self.recover_line_times(dict(source,lrc=lrc),audio,track)
            if changed:lrc,placed,total=align.enhance(self.base,audio,recovered,track['durationMs'])
        if not placed:self.save(track,'line_only',alignedLines=0,totalLines=total);return
        if kind(source)=='partial_word' and placed<=previously_timed:
            self.save(track,'needs_review',alignedLines=placed,totalLines=total,reason='No additional lines aligned confidently; existing timing preserved');return
        updated=dict(source,lrc=lrc);updated.pop('sidecar',None)
        if self.put(track,updated):
            self.audio_results[digest]=updated
            stored=self.local(lambda:self.phone.lyrics(track['id'],lookup=False))
            if not align.WORD_STAMP.search((stored or {}).get('lrc') or ''):raise RuntimeError('Phone write verification did not contain word times')
            self.save(track,'converted' if placed==total else 'converted_partial',alignedLines=placed,totalLines=total,seconds=round(time.time()-started,1),verified=True)
        else:self.save(track,'existing_word')
    def run(self):
        worker=threading.Thread(target=self.retrieve,daemon=True);worker.start()
        while not self.done.is_set() or not self.ready.empty():
            if self.cancel.is_set():break
            try:track,doc=self.ready.get(timeout=1)
            except queue.Empty:continue
            try:self.convert(track,doc)
            except Exception as exc:self.save(track,'alignment_error',error=type(exc).__name__,message=str(exc)[:180])
        worker.join()
        counts=collections.Counter(r['status'] for r in self.results.values())
        report={'total':len(self.tracks),'coverage':dict(counts),'running':False,'authorizationBlocked':self.cancel.is_set(),'complete':not self.cancel.is_set() and len(self.results)==len(self.tracks) and not any(k.endswith('_error') for k in counts),'finishedAt':time.time(),'results':'results/','originals':'before/'}
        atomic(self.out/'progress.json',report);print(json.dumps(report),flush=True)

def main():
    ap=argparse.ArgumentParser();ap.add_argument('--phone',required=True);ap.add_argument('--out',required=True);args=ap.parse_args()
    out=Path(args.out);out.mkdir(exist_ok=True)
    # Prevent two copies of this full-library job from writing the same results concurrently.
    import msvcrt
    lock=open(out/'job.lock','a+b');lock.seek(0);lock.write(b'0');lock.flush();lock.seek(0)
    try:msvcrt.locking(lock.fileno(),msvcrt.LK_NBLCK,1)
    except OSError:raise SystemExit('This library job is already running')
    try:Job(args.phone,out).run()
    finally:lock.seek(0);msvcrt.locking(lock.fileno(),msvcrt.LK_UNLCK,1);lock.close()

if __name__=='__main__':main()
