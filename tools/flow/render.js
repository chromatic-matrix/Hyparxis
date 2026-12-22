/* node render.js <registry.json> <out dir>: the page's data file and the plain-text packs, from the same composer the page uses. */
const fs=require('fs'),path=require('path'),C=require('./compose.js'),{KITS}=require('./kits.js');const [,,reg,out]=process.argv,R=JSON.parse(fs.readFileSync(reg));
fs.mkdirSync(out,{recursive:true});fs.writeFileSync(path.join(out,'data.js'),'const REG='+JSON.stringify({meta:R.meta,items:R.items,own:R.own}).replace(/</g,'\\u003c')+';');
for(const f of ['compose.js','kits.js'])fs.copyFileSync(path.join(__dirname,f),path.join(out,f));
const head=t=>`${t}\n${'='.repeat(t.length)}\n\n`;let a=head('HYPARXIS FLOW: MASTER AND PROMPT KIT');KITS.forEach(k=>a+=head(k.t)+`When: ${k.when}\n\n${k.p}\n\n\n`);fs.writeFileSync(path.join(out,'Hyparxis_Flow_Master_and_Kit.txt'),a);
const one=i=>`### ${i.t}\nFile: ${C.fileName(i)}\nSettings: ${C.settings(i)}${i.r?'\nAttach: '+i.r:''}${i.src?'\nSource: '+i.src:''}\n\n${C.compose(i)}\n\n\n`;
[1,2,3].forEach(p=>{let t=head(`HYPARXIS FLOW: PROMPTS, PART ${p} OF 3 (${{1:'first',2:'next',3:'later'}[p]})`),c='';R.items.filter(i=>i.pr==p).forEach(i=>{if(i.c!=c){c=i.c;t+=head(c)}t+=one(i)});fs.writeFileSync(path.join(out,`Hyparxis_Flow_Prompts_${p}.txt`),t)});
const bad=R.items.filter(i=>/undefined|null|\[object/.test(C.compose(i)));if(bad.length)throw Error('bad prompts: '+bad.map(b=>b.k));
console.log(R.items.length,'prompts,',R.own.length,'own; longest',Math.max(...R.items.map(i=>C.compose(i).length)));
