import fs from 'node:fs/promises';
import {makeForgeJar} from '../../website/src/forge-jar.mjs';
import {sha} from '../../website/src/kit.mjs';
import assert from 'node:assert/strict';
const [site,tmp,editor,basePath]=process.argv.slice(2);
const gen=site+'/assets/generated/';
const metadata=JSON.parse(await fs.readFile(gen+'metadata.json')),catalog=JSON.parse(await fs.readFile(gen+'settings.json'));
const t=JSON.parse(await fs.readFile(gen+'targets.json')).targets.find(x=>x.status==='official');
const base=await fs.readFile(basePath),entry={format:1,edition:editor,version:metadata.versions[editor],minecraft:t.minecraft,sourceRevision:metadata.revision,schemaSha256:metadata.schemaSha256,loader:t.loader,fabricApi:t.fabricApi,java:t.java,loom:t.loom,size:base.length,sha256:await sha(base)};
const tests=[
 ['default',{}],
 ['gameplay',editor==='vanilla'?{'mobs.mode':'adaptive','mobs.densityPercent':70}:{'gameplay.feathers':false,'gameplay.drinkableStack':3,'mobs.mode':'adaptive'}],
 ['world',{'world.minY':-176,'layout.cellBlocks':48,'villages.density':90,...(editor==='chocolate'?{'sites.cache.enabled':false,'sites.drypond.spacing':48,'sites.cache.weights.cache':7,'ember.burnTicks':1200,'ember.brewingUses':4}:{} )}]
];
const results=[];
for(const [id,parameters] of tests){
 const p={name:'Qualification '+id,format:1,edition:editor,sourceVersion:entry.version,minecraft:t.minecraft,schemaVersion:1,parameters};
 const output=await makeForgeJar(base,entry,metadata,catalog,p,t);
 if(id!=='world')assert.equal(output.worldKey,'official');else assert.notEqual(output.worldKey,'official');
 const dest=tmp+'/'+editor+'-'+id+'.jar';
 await fs.writeFile(dest,new Uint8Array(await output.blob.arrayBuffer()));
 await fs.writeFile(tmp+'/'+editor+'-'+id+'.json',JSON.stringify(p));
 results.push({id,path:dest,profile:tmp+'/'+editor+'-'+id+'.json',fingerprint:output.fingerprint,worldKey:output.worldKey,official:id==='default',name:output.name});
}
const bad=Uint8Array.from(base);bad[128]^=0xff;
await assert.rejects(makeForgeJar(bad,entry,metadata,catalog,JSON.parse(await fs.readFile(tmp+'/'+editor+'-default.json')),t),/integrity/);
await fs.writeFile(tmp+'/'+editor+'-qualification.json',JSON.stringify({entry,results}));
