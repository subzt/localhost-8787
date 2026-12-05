const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
let clock=10000,reads=0,draws=[],waveLive;
const canvas={hidden:false,bottom:3},audio={paused:false,ended:false};
const ink={beginPath(){draws=[]},moveTo(x,y){draws.push([x,y])},lineTo(x,y){draws.push([x,y])},closePath(){},fill(){},stroke(){}};
const source=fs.readFileSync('tmp/namida-web/artist-player.js','utf8');
const context={console,Float32Array,Uint8Array,performance:{now:()=>clock},document:{querySelector:()=>null,body:{classList:{toggle(){}}}},
  mw:{preferences:{}},mwNativeValue:(key,fallback)=>fallback,nmlAlbumCell(){},renderMusic(){},mwApplyPhonePreferences(){},setupNamidaWeb(){},
  npl:{active:3,userAt:0,els:Array.from({length:9},()=>({outside:false,classList:{toggle(name,value){this.owner.outside=value}}}))},
  nplTick(){},nplSing(){},nplGlide(){},npDrawWave(){waveLive=context.np.live},npMeasure(){return {H:800,f:{titleTop:500,artistTop:530,waveTop:600,timesY:650,bottomTop:732,bottomH:60,art:300,heart:{y:500},play:{cy:700},prev:{cy:700},next:{cy:700}}}},npRender(){},
  getComputedStyle:element=>({bottom:element.bottom+'px'}),
  np:{g:{W:400,H:800},still:false,live:.85,txtRgb:[50,50,50]},npTerms:()=>({bcp:1,qcp:0}),npCanvas:()=>ink,
  viz:{ctx:{sampleRate:48000},an:{fftSize:1024,frequencyBinCount:512,getByteFrequencyData(data){reads++;data.forEach((_,i)=>data[i]=(i*13)%250)}}},
  $:id=>id==='np-spectrum'?canvas:id==='audio'?audio:null};
context.npl.els.forEach(e=>e.classList.owner=e);
vm.createContext(context);vm.runInContext(source,context);
context.npDrawWave();assert.equal(waveLive,0);assert.equal(context.np.live,.85);
canvas.bottom=37;let measured=context.npMeasure();assert(measured.f.bottomTop+measured.f.bottomH<=800-34-34,'player controls must clear the bottom wave and phone safe area');canvas.bottom=3;
context.npRender();assert.equal(canvas.hidden,false);assert.equal(reads,1);assert(new Set(draws.map(p=>p[1])).size>5,'actual spectrum should vary with the analyser signal');
clock+=40;audio.paused=true;context.npRender();assert(draws.every(p=>p[1]===17),'paused music must settle to a neutral baseline');
clock+=40;audio.paused=false;context.np.still=true;context.npRender();assert.equal(reads,1,'reduced motion must not animate the audio wave');assert(draws.every(p=>p[1]===17));
for(const [count,expected] of [[3,3],[5,5],[0,9]]){context.mw.preferences.lyricsVisibleLines=count;context.nplTick();assert.equal(context.npl.els.filter(e=>!e.outside).length,expected);}
console.log('Static seek waveform, analyser-driven bottom wave, paused/reduced-motion baseline, and lyric line counts passed.');
