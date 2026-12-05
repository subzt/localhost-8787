const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const client=fs.readFileSync('tmp/namida-web/desktop-client.js','utf8');
const artists=[{name:'Small',tracks:[1]},{name:'Zed',tracks:[1,2,3]},{name:'Alpha',tracks:[1,2,3]},{name:'Filtered',tracks:[0]}];
const sort={mw:{sort:'default',reverse:false},mwOriginal:{artistMatches:()=>artists.slice()},mwFilter:n=>n>0,mwSort:rows=>rows.slice().sort((a,b)=>a.name.localeCompare(b.name))};
vm.createContext(sort);vm.runInContext(client.split('\n').find(line=>line.startsWith('artistMatches=function')),sort);
assert.deepEqual(Array.from(sort.artistMatches(),a=>a.name),['Alpha','Zed','Small']);
sort.mw.reverse=true;assert.deepEqual(Array.from(sort.artistMatches(),a=>a.name),['Small','Zed','Alpha']);
sort.mw.sort='title';sort.mw.reverse=false;assert.deepEqual(Array.from(sort.artistMatches(),a=>a.name),['Alpha','Small','Zed']);
assert.equal(artists[0].name,'Small','sorting must not reorder the catalogue');
class Element{
 constructor(tag,text,cls){this.tag=tag;this.textContent=text;this.className=cls;this.children=[];this.attributes={};this.hidden=false}
 append(...items){this.children.push(...items)} appendChild(item){this.append(item);return item} replaceChildren(...items){this.children=items} setAttribute(k,v){this.attributes[k]=v} querySelector(){return this.caption}
}
const context={mw:{},music:{view:'albums'},mwText:(...args)=>new Element(...args),mwButton:t=>new Element('button',t),nmlAlbumCell:album=>{let cell=new Element('div');cell.album=album;cell.caption={children:[{},{},{}]};Object.defineProperty(cell.caption,'lastElementChild',{get:()=>cell.caption.children[2]});return cell}};
vm.createContext(context);vm.runInContext(fs.readFileSync('tmp/namida-web/artist-player.js','utf8').split('// Artist composition')[0],context);
const albums=Array.from({length:23},(_,i)=>({album:'Album '+i,year:2000+i})),host=new Element('main');
context.mwReleaseSection(host,'Albums',albums,'artist:albums');let block=host.children[0],head=block.children[0],grid=block.children[1],button=head.children[1];
assert.equal(grid.children.length,6);assert.equal(button.attributes['aria-expanded'],'false');
button.onclick();assert.equal(grid.children.length,23);assert.equal(button.attributes['aria-expanded'],'true');assert.equal(button.textContent,'Show fewer');assert.equal(grid.children[22].album,albums[22]);
const redraw=new Element('main');context.mwReleaseSection(redraw,'Albums',albums,'artist:albums');assert.equal(redraw.children[0].children[1].children.length,23,'expansion should survive page redraw');
button.onclick();assert.equal(grid.children.length,6);assert.equal(albums.length,23);
const small=new Element('main');context.mwReleaseSection(small,'Singles & EPs',albums.slice(0,2),'small');assert.equal(small.children[0].children[0].children.length,1,'short sections do not need a false expansion affordance');
const nav={MW_VIEWS:['home','albums','artists','smart','videos','folders','genres','moods','tags','rating','languages','history','mostplayed','queue','statistics','settings'].map(key=>[key]),NML_ORDER:[]};
vm.createContext(nav);vm.runInContext(fs.readFileSync('tmp/namida-web/reference-library.js','utf8').split('(function()')[0],nav);
assert.deepEqual(Array.from(nav.NML_ORDER),['home','albums','artists','genres','mostplayed','statistics','settings']);
console.log('Artist count defaults, explicit sort/filter behavior, expandable complete release grids, redraw persistence, and removed navigation entries passed.');
