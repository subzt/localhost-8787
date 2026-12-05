const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const html=fs.readFileSync('app/src/main/assets/bridge.html','utf8');
function extract(name){const start=html.indexOf('function '+name+'(');assert(start>=0);return html.slice(start,html.indexOf('\n}',start)+2)}
class Audio {
  constructor(){this.listeners={};this.readyState=4;this.duration=240;this.currentTime=85;this.paused=false;this._src='old-song';}
  addEventListener(name,fn,options){(this.listeners[name]??=[]).push({fn,once:options?.once})}
  removeEventListener(name,fn){this.listeners[name]=(this.listeners[name]||[]).filter(x=>x.fn!==fn)}
  emit(name){for(const entry of [...this.listeners[name]||[]]){if(entry.once)this.removeEventListener(name,entry.fn);entry.fn()}}
  set src(value){this._src=value;this.readyState=0;this.currentTime=0}
  get src(){return this._src}
  pause(){this.paused=true}
  play(){
    if(this.blockNext){this.blockNext=false;this.paused=true;return Promise.reject({name:'NotAllowedError'})}
    this.paused=false;this.emit('play');
    if(this.paused)return Promise.reject({name:'AbortError'});
    this.emit('playing');return Promise.resolve()
  }
}
async function check(blocked){
 const audio=new Audio(),track={id:42,title:'Test song',durationMs:240000};let resolvePlan,acks=0,now=100000;
 audio.blockNext=blocked;
 const plan=new Promise(resolve=>resolvePlan=resolve),timers=[];
 const ctx=vm.createContext({console,Date:{now:()=>now},NAMIDA_GLYPHS:{},music:{loaded:true,tracks:[track],view:'songs'},player:{blobs:{},queue:[],pos:0},
   $:()=>audio,currentTrack:()=>ctx.player.queue[ctx.player.pos],buildOrder:()=>{},vizEnsure:()=>{},slowLink:()=>true,planFor:()=>plan,
   streamUrl:id=>'new-song/'+id,playRefused:e=>{if(!['NotAllowedError','AbortError'].includes(e.name))throw e},showPlayer:()=>{},markPlaying:()=>{},prefetchAhead:()=>{},warmNext:()=>{},
   setShuffle:()=>{},setTimeout:(fn,ms)=>timers.push({fn,ms}),clearTimeout:()=>{},nmlToast:()=>{},
   api:async url=>url.includes('/claim')?{ok:true,json:async()=>({id:'offer-1',ids:[42],index:0,posMs:23000,playing:blocked})}:{ok:true,json:async()=>{acks++;return{ok:true}}}});
 const continuation=html.slice(html.indexOf('// Continue the real queue on a paired device;'),html.lastIndexOf('</script>'));
 vm.runInContext(extract('startQueue')+'\n'+extract('playCurrent')+'\n'+continuation,ctx);
 await ctx.handoffClaim('offer-1');
 assert.equal(audio.src,'old-song');audio.emit('playing');await Promise.resolve();assert.equal(acks,0,'Old source must never confirm a new handoff');assert.equal(audio.currentTime,85,'Do not seek the previous buffered song');
 resolvePlan();await Promise.resolve();await Promise.resolve();
 assert.equal(audio.src,'new-song/42');assert.equal(audio.paused,true);audio.emit('playing');assert.equal(acks,0,'New source must seek before confirming');
 audio.readyState=1;audio.emit('loadedmetadata');assert.equal(audio.currentTime,23);assert.equal(acks,0,'Metadata alone is not playback');
 audio.emit('seeked');await new Promise(setImmediate);
 if(blocked){
   assert.equal(acks,0);assert.equal(audio.paused,true);now+=20000;
   await audio.play().catch(error=>assert.equal(error.name,'AbortError'));
   assert.equal(audio.currentTime,43,'A later normal Play catches up with the source');assert.equal(acks,0,'Resuming must finish its fresh seek before ACK');
   audio.emit('seeked');await new Promise(setImmediate);
 }
 assert.equal(acks,1);assert.equal(audio.paused,false);
 // A stale metadata/seek event after another selection cannot restart or confirm the transfer.
 audio._musicSourceToken={};audio.emit('seeked');audio.emit('playing');await Promise.resolve();assert.equal(acks,1);
}
(async()=>{await check(false);await check(true);console.log('Continuation waits for the new source/seek, rejects stale ACKs, and catches up after blocked autoplay on normal Play.');})().catch(error=>{console.error(error);process.exitCode=1});
