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
