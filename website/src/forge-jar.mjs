// Forge format 1: the base was compiled with immutable, non-inlined packaged tuning.
// Only the profile resources and the compiler's generated Minecraft registry data are updated.
import {specs,defaults,validateProfile,sha,unzip,zip} from './kit.mjs';
const enc=new TextEncoder(),dec=new TextDecoder();
const sorted=m=>Object.entries(m).sort(([a],[b])=>a<b?-1:a>b?1:0);
const canonical=m=>'{'+sorted(m).map(([k,v])=>k+'='+JSON.stringify(v)).join(', ')+'}';
const world=m=>Object.fromEntries(Object.entries(m).filter(([k])=>!['maps.','mobs.','ember.','gameplay.'].some(p=>k.startsWith(p))));
const expanded=m=>{const out={};for(const [k,v] of Object.entries(m)){const parts=k.split('.');let at=out;for(const p of parts.slice(0,-1))at=at[p]??={};at[parts.at(-1)]=v}return out};
const json=(f,k)=>{if(!f.has(k))throw Error('Missing JAR resource: '+k);return JSON.parse(dec.decode(f.get(k)))};
const put=(f,k,v)=>f.set(k,enc.encode(JSON.stringify(v,null,2)+'\n'));
const equal=(a,b)=>a instanceof Uint8Array&&b instanceof Uint8Array&&a.length===b.length&&a.every((v,i)=>v===b[i]);
const props=m=>enc.encode(sorted(m).map(([k,v])=>k+'='+JSON.stringify(v)+'\n').join(''));
const classPath='fr/lotaku/radiantisles/world/';
const prefix='data/radiant_isles/';
const presetPaths=['floating_islands','floating_islands_volume','floating_islands_vanilla_terrain'].map(x=>prefix+'worldgen/world_preset/'+x+'.json');
const salts={cache:565401,drypond:565402,igloopond:565403,pond:565404,secret:565405,cherry_rest:565406,lava_complex:565407,treerock:565408,floating_plants:565409,rocky_talus:565410};
export function eligibleBase(registry,profile,target,metadata){
 if(target.status!=='official'||target.minecraft!=='26.3'||!metadata?.forgeFormat)return null;
 return registry.find(b=>b.format===1&&b.edition===profile.edition&&b.version===profile.sourceVersion&&b.minecraft===target.minecraft&&b.sourceRevision===metadata.revision&&b.schemaSha256===metadata.schemaSha256&&b.loader===target.loader&&b.fabricApi===target.fabricApi&&b.java===target.java&&b.loom===target.loom&&/^[a-f0-9]{64}$/.test(b.sha256))??null
}
export async function makeForgeJar(base,entry,metadata,catalog,p,t,update=()=>{}){
 if(!eligibleBase([entry],p,t,metadata))throw Error('No matching qualified base JAR.');
 const effective=validateProfile(p,catalog,{edition:p.edition,minecraft:t.minecraft,sourceVersion:metadata.versions[p.edition]});
 const original={schemaVersion:1,...defaults(specs(catalog,p.edition))};
 const values={schemaVersion:1,...effective};
 const fingerprint=await sha(canonical(values)),defaultFingerprint=await sha(canonical(original));
 const wh=await sha(canonical(world(values))),dw=await sha(canonical(world(original))),worldKey=wh===dw?'official':wh;
 if(base.byteLength!==entry.size||await sha(base)!==entry.sha256)throw Error('Base JAR integrity mismatch.');
 update('verifying','Verifying the compiled base and profile compatibility…');
 const files=await unzip(base);
 const meta=json(files,'radianite-build.json'),mod=json(files,'fabric.mod.json');
 if(meta.forgeFormat!==1||meta.edition!==p.edition||meta.version!==p.sourceVersion||meta.minecraft!==t.minecraft||meta.sourceRevision!==metadata.revision||meta.compatibility!=='official'||meta.type!=='official'||meta.fingerprint!==defaultFingerprint||mod.id!=='radiant_isles'||mod.version!==p.sourceVersion||mod.depends.minecraft!==t.minecraft||mod.depends.fabricloader!=='>='+t.loader||![t.fabricApi,'>='+t.fabricApi].includes(mod.depends['fabric-api'])||!files.has(classPath+'TuningResource.class')||!files.has(classPath+'BuildTuning.class')||!files.has(classPath+'IslandChunkGenerator.class'))throw Error('Base JAR was not built for this Forge format.');
 if(!equal(files.get('radianite-tuning.properties'),props(original)))throw Error('Base tuning does not match the current schema.');
 if([...files.keys()].some(k=>/^META-INF\/[^/]+\.(SF|RSA|DSA|EC)$/i.test(k)))throw Error('Signed JARs cannot be repackaged.');
 const config=expanded(values);
 update('assembling','Applying the selected gameplay settings and Minecraft registries…');
 files.set('radianite-tuning.properties',props(values));
 put(files,'radianite-config.json',config);
 const type=fingerprint===defaultFingerprint?'official':'custom';
 put(files,'radianite-build.json',{...meta,type,fingerprint});
 for(const path of presetPaths){const data=json(files,path);data.dimensions['minecraft:overworld'].generator.build_profile=worldKey;put(files,path,data)}
 const dimPath=prefix+'dimension_type/islands.json',dim=json(files,dimPath);
 dim.min_y=values['world.minY'];dim.height=dim.logical_height=values['world.topExclusive']-dim.min_y;put(files,dimPath,dim);
 if(p.edition==='chocolate'){
  const cookingPath=prefix+'context_int_provider/ember_cooking.json',cooking=json(files,cookingPath);cooking.left=config.ember.burnTicks;put(files,cookingPath,cooking);
  put(files,prefix+'context_int_provider/ember_brewing.json',config.ember.brewingUses);
  for(const [name,settings] of Object.entries(config.sites)){
   if(!Object.hasOwn(salts,name))throw Error('Unsupported structure registry: '+name);
   const set=prefix+'worldgen/structure_set/'+name+'.json';
   if(settings.enabled)put(files,set,{placement:{type:'minecraft:random_spread',spacing:settings.spacing,separation:Math.trunc(settings.spacing/3),salt:salts[name]},structures:[{structure:'radiant_isles:'+name,weight:1}]});
   else files.delete(set);
   const elements=Object.entries(settings.weights).map(([id,weight])=>{
    if(name==='cherry_rest'||id==='lavacomplex'||['treerock','rocky_talus','floating_plants'].includes(name))id='variants/'+id;
    return {weight,element:{element_type:'minecraft:single_pool_element',projection:'rigid',location:'radiant_isles:'+id,processors:name==='cache'?'radiant_isles:cache_weathering':'minecraft:empty'}}
   });
   put(files,prefix+'worldgen/template_pool/sites/'+name+'.json',{fallback:'minecraft:empty',elements});
  }
 }
 update('assembling','Packaging the installable JAR…');
 const bytes=await zip(files).arrayBuffer();
 update('verifying','Checking the complete generated JAR and configuration…');
 const check=await unzip(bytes);
 if(check.size!==files.size||[...files].some(([k,v])=>!equal(v,check.get(k))))throw Error('Generated JAR did not pass its ZIP integrity check.');
 const digest=await sha(bytes);
 const name='radianite-'+p.edition+'-'+p.sourceVersion+(type==='official'?'':'-mc'+t.minecraft+'-custom-'+fingerprint.slice(0,12))+'.jar';
 return {name,blob:new Blob([bytes],{type:'application/java-archive'}),sha256:digest,fingerprint,worldKey};
}
