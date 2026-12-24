import fs from 'node:fs/promises';
import {makeKit,validateProfile,specs,sha,unzip} from '../../website/src/kit.mjs';
import assert from 'node:assert/strict';
const root=(process.argv[2]??'website/dist')+'/assets/generated/',meta=JSON.parse(await fs.readFile(root+'metadata.json')),catalog=JSON.parse(await fs.readFile(root+'settings.json')),targets=JSON.parse(await fs.readFile(root+'targets.json')).targets;
const source=await fs.readFile(root+'source.zip'),t=targets.find(x=>x.minecraft==='26.3');
for(const edition of ['vanilla','chocolate']){
 const p={name:'Example '+edition,format:1,edition,sourceVersion:meta.versions[edition],minecraft:t.minecraft,schemaVersion:1,parameters:{'villages.density':90}};
 const round=JSON.parse(JSON.stringify(p));
 assert.equal(validateProfile(round,catalog,{edition,minecraft:t.minecraft,sourceVersion:meta.versions[edition]})['villages.density'],90);
 const kit=await makeKit(source,meta,catalog,p,t);
 if(process.argv[3])await fs.writeFile(process.argv[3]+'/'+edition+'-kit.zip',new Uint8Array(await kit.blob.arrayBuffer()));
 const files=await unzip(await kit.blob.arrayBuffer());assert(files.has('Radianite-mod/gradle/wrapper/gradle-wrapper.jar'));assert(files.has('Radianite-mod/START-HERE.html'));
 console.log(edition,Object.keys(specs(catalog,edition)).length,kit.manifest.expectedJar,files.size);
 assert.throws(()=>validateProfile({...p,parameters:{'unknown':true}},catalog,p));
 assert.throws(()=>validateProfile({...p,parameters:{'villages.density':9999}},catalog,p));
 assert.throws(()=>validateProfile({...p,parameters:{'water.lakePercent':100,'water.riverPercent':100}},catalog,p));
 assert.throws(()=>validateProfile({...p,format:2},catalog,p));
 await assert.rejects(makeKit(source,{...meta,archiveSha256:'wrong'},catalog,p,t),/SHA-256/);
 const u=targets.find(x=>x.minecraft==='26.4');await assert.rejects(makeKit(source,meta,catalog,{...p,minecraft:'26.4'},u),/Acknowledge/);
 const experiment=await makeKit(source,meta,catalog,{...p,minecraft:'26.4'},u,true);assert.equal(experiment.manifest.type,'experimental');
}
console.log('PASS profile validation, schema filtering, source pin, unsupported acknowledgement, ZIP and instructions');
const presetData=JSON.parse(await fs.readFile((process.argv[2]??'website/dist')+'/data/forge-presets.json'));
for(const edition of ['vanilla','chocolate'])for(const [id,preset] of Object.entries(presetData)){
 const p={name:preset.name,format:1,edition,sourceVersion:meta.versions[edition],minecraft:t.minecraft,schemaVersion:catalog.schemaVersion,parameters:preset.parameters};
 const effective=validateProfile(p,catalog,p);
 for(const [key,value] of Object.entries(preset.parameters))assert.deepEqual(effective[key],value);
 const kit=await makeKit(source,meta,catalog,p,t);
 assert.equal(kit.manifest.type,id==='balanced'?'official':'custom');
 assert(kit.manifest.expectedJar.endsWith('.jar'));
 console.log('PASS Forge preset',edition,id,kit.manifest.expectedJar)
}
const manifest=JSON.parse(await fs.readFile(root+'screenshots.json'));
assert(Array.isArray(manifest.images));
const jarCatalog=JSON.parse(await fs.readFile(root+'jars.json'));
assert(Array.isArray(jarCatalog.jars));
const {availableCards,applyOption,activeOption,optionValues}=await import('../../website/src/gameplay.mjs');
for(const edition of ['vanilla','chocolate']){
 const all=specs(catalog,edition),cards=availableCards(all),p={name:'Gameplay tests',format:1,edition,sourceVersion:meta.versions[edition],minecraft:t.minecraft,schemaVersion:catalog.schemaVersion,parameters:{}};
 let count=0;
 for(const c of cards)for(const opt of c.options){
   const parameters=applyOption(c,opt,all,{});
   const effective=validateProfile({...p,parameters},catalog,p);
   for(const [k,v] of Object.entries(optionValues(c,opt,all)))assert.deepEqual(effective[k],v,c.id+' '+opt.label+' '+k);
   assert(activeOption(c,all,parameters)>=0,c.id+' '+opt.label);count++;
 }
 console.log('PASS gameplay card options',edition,cards.length,count)
}
const official=JSON.parse(await fs.readFile(root+'releases.json'));
for(const j of official.releases){
 const bytes=await fs.readFile(new URL(j.url.replace(/^\.\//,''),'file://'+process.cwd()+'/'+(process.argv[2]??'website/dist')+'/'));
 assert.equal(bytes.length,j.size);assert.equal(await sha(bytes),j.sha256);
}
console.log('PASS verified release catalog',official.releases.length);
