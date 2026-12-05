"""Snapshot the whole phone library and its existing lyric documents. No lyric text is logged."""
import argparse, collections, concurrent.futures, hashlib, json, os, time
from pathlib import Path
from align import Phone, WORD_STAMP, STAMP

def timed_coverage(doc):
    lines=[line for line in (doc.get('lrc') or '').splitlines() if STAMP.match(line) and WORD_STAMP.sub('',STAMP.sub('',line)).strip()]
    return sum(bool(WORD_STAMP.search(line)) for line in lines),len(lines)

def kind(doc):
    if not doc or doc.get('source') == 'none': return 'missing'
    if doc.get('instrumental'): return 'instrumental'
    if doc.get('lyricsfile'):return 'word'
    if WORD_STAMP.search(doc.get('lrc') or ''):
        timed,total=timed_coverage(doc)
        return 'word' if timed==total else 'partial_word'
    if doc.get('lrc'): return 'line'
    if doc.get('plain'): return 'plain'
    return 'missing'

def fingerprint(track):
    return hashlib.sha256(json.dumps([track.get(k) for k in ['id','title','artist','album','durationMs','size']], ensure_ascii=False).encode()).hexdigest()

def atomic(path, value):
    path = Path(path); path.parent.mkdir(parents=True, exist_ok=True)
    temp = path.with_suffix(path.suffix + '.part')
    temp.write_text(json.dumps(value, ensure_ascii=False, indent=2), encoding='utf-8'); os.replace(temp, path)

def main():
    ap=argparse.ArgumentParser(); ap.add_argument('--phone',required=True); ap.add_argument('--out',required=True);args=ap.parse_args()
    phone=Phone(args.phone);out=Path(args.out);docs=out/'existing';docs.mkdir(parents=True,exist_ok=True)
    tracks=phone.tracks();atomic(out/'tracks.json',tracks);counts=collections.Counter();errors=[];completed=0
    def one(track):
        path=docs/(str(track['id'])+'.json')
        if path.exists():
            saved=json.loads(path.read_text(encoding='utf-8'))
            if saved.get('fingerprint')==fingerprint(track):return kind(saved['doc'])
        for attempt in range(3):
            try:
                doc=phone.lyrics(track['id'],lookup=False);atomic(path,{'fingerprint':fingerprint(track),'doc':doc});return kind(doc)
            except Exception:
                if attempt==2:raise
                time.sleep(2**attempt)
    print('Inventory:',len(tracks),'tracks',flush=True)
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        futures={pool.submit(one,t):t for t in tracks}
        for future in concurrent.futures.as_completed(futures):
            track=futures[future]
            try:counts[future.result()]+=1
            except Exception as e:errors.append({'id':track['id'],'error':type(e).__name__});counts['error']+=1
            completed+=1
            if completed%100==0 or completed==len(tracks):
                report={'total':len(tracks),'scanned':completed,'coverage':dict(counts),'errors':errors,'updatedAt':time.time()}
                atomic(out/'inventory.json',report);print(json.dumps(report|{'errors':len(errors)}),flush=True)

if __name__=='__main__':main()
