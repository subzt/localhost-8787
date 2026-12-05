// Emulator fixture check. Never sends playback commands to a physical phone.
const {execFileSync}=require('node:child_process');
const fs=require('node:fs');
const assert=require('node:assert/strict');
const adb='C:/Users/periy/AppData/Local/Android/Sdk/platform-tools/adb.exe';
const serial='emulator-5580', app='dev.periy.bridge.debug';
const api='http://127.0.0.1:8797/api/music/native';
const delay=ms=>new Promise(resolve=>setTimeout(resolve,ms));
const run=(...args)=>execFileSync(adb,['-s',serial,...args],{stdio:'pipe'});
async function state(){const r=await fetch(api);assert.equal(r.status,200);return(await r.json()).phone;}
async function pause(){const r=await fetch(api+'/transport',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({action:'pause'})});assert.equal(r.status,200);}
async function ready(){for(let n=0;n<30;n++){try{const s=await state();if(s.ids.length&&s.index>=0)return s;}catch{}await delay(500);}throw Error('Emulator music did not initialize');}
async function verify(kind,index){
  const samples=[];
  for(let n=0;n<12;n++){
    const s=await state();
    assert.equal(s.playing,false,kind+' started playback');
    assert.equal(s.index,index,kind+' changed tracks');
    samples.push({playing:s.playing,index:s.index,positionMs:s.positionMs});
    await delay(500);
  }
  assert(Math.abs(samples.at(-1).positionMs-samples[0].positionMs)<250,kind+' advanced the paused position');
  return{kind,samples};
}
(async()=>{
  await pause();const before=await ready(),checks=[];
  for(let n=0;n<2;n++){
    run('shell','am','force-stop',app);
    run('shell','am','start','-n',app+'/dev.periy.bridge.ui.MainActivity','--ez','serve','true','--ei','tab','6');
    await ready();checks.push(await verify('cold open '+(n+1),before.index));
    run('shell','am','start','-n',app+'/dev.periy.bridge.ui.MainActivity','--ez','serve','true','--ei','tab','6');
    await ready();checks.push(await verify('warm open '+(n+1),before.index));
  }
  const result={passed:true,checks};
  fs.writeFileSync('tmp/namida-audit/startup-validation.json',JSON.stringify(result,null,2));
  console.log(JSON.stringify({passed:true,checks:checks.map(c=>({kind:c.kind,samples:c.samples.length,playing:false,index:c.samples[0].index}))},null,2));
})().catch(e=>{console.error(e);process.exitCode=1;});
