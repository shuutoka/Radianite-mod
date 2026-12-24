// ZIP reader/writer for trusted, SHA-256 verified source archives. ZIP64 and encrypted entries are not supported.
const enc = new TextEncoder(), dec = new TextDecoder();
const bytes = s => typeof s === 'string' ? enc.encode(s) : s;
const crcTable = Uint32Array.from({length:256},(_,i)=>{for(let j=0;j<8;j++)i=(i>>>1)^((i&1)?0xedb88320:0);return i>>>0});
const crc = b => {let n=0xffffffff;for(const c of b)n=(n>>>8)^crcTable[(n^c)&255];return (n^0xffffffff)>>>0};
export async function sha(b){return [...new Uint8Array(await crypto.subtle.digest('SHA-256',bytes(b)))].map(x=>x.toString(16).padStart(2,'0')).join('')}
export async function unzip(buf){
 const b=new Uint8Array(buf),v=new DataView(b.buffer,b.byteOffset,b.byteLength);let end=b.length-22;
 while(end>=Math.max(0,b.length-65557)&&v.getUint32(end,true)!==0x06054b50)end--;
 if(end<0||v.getUint32(end,true)!==0x06054b50)throw Error('Invalid source ZIP');
 let pos=v.getUint32(end+16,true), count=v.getUint16(end+10,true),total=0;const files=new Map();
 for(let i=0;i<count;i++){
  if(v.getUint32(pos,true)!==0x02014b50)throw Error('Invalid ZIP directory');
  const flag=v.getUint16(pos+8,true),method=v.getUint16(pos+10,true),checksum=v.getUint32(pos+16,true),len=v.getUint32(pos+20,true),size=v.getUint32(pos+24,true),n=v.getUint16(pos+28,true),extra=v.getUint16(pos+30,true),comment=v.getUint16(pos+32,true),at=v.getUint32(pos+42,true);
  const name=dec.decode(b.slice(pos+46,pos+46+n));pos+=46+n+extra+comment;
  if(name.endsWith('/'))continue;
  if(flag&1||name.startsWith('/')||name.includes('\\')||name.split('/').includes('..')||files.has(name)||size>32e6||(total+=size)>100e6)throw Error('Unsafe ZIP entry: '+name);
  if(v.getUint32(at,true)!==0x04034b50)throw Error('Invalid ZIP entry');
  const start=at+30+v.getUint16(at+26,true)+v.getUint16(at+28,true),raw=b.slice(start,start+len);
  let data=raw;
  if(method===8)data=new Uint8Array(await new Response(new Blob([raw]).stream().pipeThrough(new DecompressionStream('deflate-raw'))).arrayBuffer());
  else if(method!==0)throw Error('Unsupported ZIP compression');
  if(data.length!==size||crc(data)!==checksum)throw Error('ZIP integrity failure: '+name);
  files.set(name,data);
 }return files;
}
export function zip(files){
 const locals=[],dir=[];let offset=0,dl=0;
 for(const [name,value] of files){const n=bytes(name),b=bytes(value),c=crc(b),h=new Uint8Array(30+n.length),d=new Uint8Array(46+n.length),v=new DataView(h.buffer),w=new DataView(d.buffer);
  v.setUint32(0,0x04034b50,true);v.setUint16(4,20,true);v.setUint16(6,0x800,true);v.setUint16(12,33,true);v.setUint32(14,c,true);v.setUint32(18,b.length,true);v.setUint32(22,b.length,true);v.setUint16(26,n.length,true);h.set(n,30);
  w.setUint32(0,0x02014b50,true);w.setUint16(4,0x314,true);w.setUint16(6,20,true);w.setUint16(8,0x800,true);w.setUint16(14,33,true);w.setUint32(16,c,true);w.setUint32(20,b.length,true);w.setUint32(24,b.length,true);w.setUint16(28,n.length,true);w.setUint32(38,(name.endsWith('.sh')||name.endsWith('/gradlew')?0x81ed:0x81a4)<<16,true);w.setUint32(42,offset,true);d.set(n,46);
  locals.push(h,b);dir.push(d);offset+=h.length+b.length;dl+=d.length;
 }
 const e=new Uint8Array(22),v=new DataView(e.buffer);v.setUint32(0,0x06054b50,true);v.setUint16(8,files.size,true);v.setUint16(10,files.size,true);v.setUint32(12,dl,true);v.setUint32(16,offset,true);
 return new Blob([...locals,...dir,e],{type:'application/zip'});
}
export const warning='Successful compilation does not guarantee runtime compatibility, world generation stability, modpack compatibility or save integrity. Unofficial Minecraft targets are experimental and used at your own risk. Back up your worlds before using unofficial builds. Official support is limited to Minecraft versions explicitly approved by the project maintainer.';
export const specs=(catalog,edition)=>Object.fromEntries(Object.entries(catalog.settings).filter(([,s])=>s.editions.includes(edition)&&s.minecraft.includes('26.3')).map(([k,s])=>[k,{...s,...s.overrides?.[edition]}]));
export const defaults=s=>Object.fromEntries(Object.entries(s).map(([k,v])=>[k,v.default]));
export function validateValue(s,v,k){
 const bad=msg=>{throw Error(k+': '+msg)};
 switch(s.type){
 case 'boolean': if(typeof v!=='boolean')bad('expected boolean');break;
 case 'enum':if(!s.options.some(x=>JSON.stringify(x)===JSON.stringify(v)))bad('choose an available option');break;
 case 'integer':case 'decimal':
  if(typeof v!=='number'||!Number.isFinite(v)||(s.type==='integer'&&!Number.isInteger(v))||v<s.min||v>s.max||(s.step&&Math.abs((v-s.min)/s.step-Math.round((v-s.min)/s.step))>1e-8))bad('expected '+s.min+'–'+s.max+', step '+(s.step??'any'));break;
 case 'list':case 'range':if(!Array.isArray(v))bad('expected array');v.forEach((x,i)=>validateValue(s.items,x,k+'['+i+']'));if(s.type==='range'&&(v.length!==2||v[0]>v[1]))bad('expected ordered pair');break;
 case 'object':if(!v||typeof v!=='object'||Array.isArray(v)||Object.keys(v).sort().join()!==Object.keys(s.fields).sort().join())bad('unexpected fields');Object.entries(s.fields).forEach(([f,r])=>validateValue(r,v[f],k+'.'+f));break;
 default:bad('unknown type');
 }
}
export function validateProfile(p,catalog,expected){
 if(!p||typeof p!=='object'||Array.isArray(p)||Object.keys(p).some(k=>!['format','edition','schemaVersion','name','minecraft','sourceVersion','parameters'].includes(k)))throw Error('Unexpected profile field');
 if(p.format!==1||p.schemaVersion!==catalog.schemaVersion||p.edition!==expected.edition||p.minecraft!==expected.minecraft||p.sourceVersion!==expected.sourceVersion||typeof p.name!=='string'||!p.name.trim()||!p.parameters||typeof p.parameters!=='object'||Array.isArray(p.parameters))throw Error('Profile format, edition, source version or target mismatch. Explicit migration is required.');
 const s=specs(catalog,p.edition),m={...defaults(s),...p.parameters},n=k=>m[k],fail=(ok,msg)=>{if(!ok)throw Error(msg)};
 for(const [k,v] of Object.entries(m)){if(!Object.hasOwn(s,k))throw Error('Unknown or unavailable setting: '+k);validateValue(s[k],v,k)}
 fail(n('mobs.minY')<=n('mobs.maxY')&&n('mobs.minY')>=n('world.minY')&&n('mobs.maxY')<n('world.topExclusive'),'Mob boundaries must be ordered and inside dimension');
 let starters=0;
 for(const k of Object.keys(s).filter(k=>k.startsWith('categories.')&&k.endsWith('.starter'))){const c=k.slice(0,-7);for(const x of ['Radius','Depth','Y'])fail(n(c+'min'+x)<=n(c+'max'+x),c+'min'+x+' exceeds max');if(n(k)){fail(n(c+'enabled')&&n(c+'minRadius')>=16,k+' requires safe enabled category');starters++}}
 fail(starters>0,'At least one safe starter category');fail(Object.keys(s).some(k=>k.startsWith('starterBiomes.')&&n(k)),'At least one starter biome');
 fail(n('caves.minY')<=n('caves.maxY'),'Cave boundaries reversed');
 fail(n('world.minY')%16===0&&n('world.topExclusive')%16===0,'Dimension boundaries must be multiples of 16');
 fail(n('water.lakePercent')+n('water.riverPercent')<=100,'Lake + river probability exceeds 100%');
 fail(['ordinary','lush','dripstone','deepDark'].reduce((t,k)=>t+n('caves.'+k),0)>0,'Empty cave biome pool');
 if(p.edition==='chocolate'){
  fail(n('gameplay.featherMinTicks')<=n('gameplay.featherMaxTicks'),'Feather duration reversed');
  const top=n('snow.top'),low=top-n('snow.upperAmplitude')-n('snow.thickness')+1;
  fail(n('snow.minimum')<=n('snow.thickness')&&top+n('snow.upperAmplitude')+n('snow.clearance')< -64&&low>n('world.minY'),'Invalid snow thickness or clearance');
  fail(n('lower.roof')+n('lower.variation')+n('lower.separation')<low&&n('lower.roof')-n('lower.variation')-n('world.minY')>=52,'Lower World requires rock thickness and snow gap');
 }return m;
}
const esc=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
export function guide(p,t,file){return `<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Radianite local build</title><style>body{font:18px/1.6 system-ui;max-width:740px;margin:3rem auto;padding:0 1rem;color:#17262e}code{overflow-wrap:anywhere}li{margin:0.6em 0}</style><h1>Build Radianite ${esc(p.edition)} ${esc(p.sourceVersion)}</h1><p>Minecraft ${esc(t.minecraft)} · ${esc(t.status)} · JDK ${esc(t.java)} · Loader ${esc(t.loader)} · Fabric API ${esc(t.fabricApi)}</p>${t.status!=='official'?'<p><strong>'+esc(warning)+'</strong></p>':''}<ol><li>Install a <a href="https://adoptium.net/temurin/releases/">JDK</a> ${esc(t.java)} (not the Java runtime included with Minecraft). Set JAVA_HOME or make java and javac available on PATH.</li><li>Download and extract the entire source ZIP into a writable folder. Do not execute a file inside the ZIP viewer.</li><li>Open the extracted folder. Windows: double-click BUILD-WINDOWS.bat. Linux/macOS: open a terminal there and run <code>sh BUILD-LINUX.sh</code> or <code>sh BUILD-MACOS.sh</code>. To execute directly use chmod +x first.</li><li>Wait; first build needs internet for dependencies. A verified new JAR will be copied to output/. Expected: <code>${esc(file)}</code>.</li><li>Install <a href="https://fabricmc.net/use/installer/">Fabric Loader</a> ${esc(t.loader)} for Minecraft ${esc(t.minecraft)} and <a href="https://modrinth.com/mod/fabric-api">Fabric API</a> ${esc(t.fabricApi)}.</li><li>Put only the generated JAR and required dependencies into the Minecraft mods folder (%appdata%/.minecraft/mods on Windows). Never install both Radianite editions or multiple builds.</li><li>Launch Minecraft and select the Radianite world preset in a new world.</li></ol><h2>Troubleshooting</h2><p>The ZIP is source code, not a mod. BUILD FAILED means no new verified JAR; check Java version, extracted files, network and build log. Unsupported targets may require source changes. Do not install an old or partial JAR by mistake. See docs/BUILDING.md.</p></html>`}
export async function makeKit(source,metadata,catalog,p,t,ack=false){
 if(t.status!=='official'&&!ack)throw Error('Acknowledge unofficial target warning first');
 if(p.minecraft!==t.minecraft||!/^\d[\w.+-]*$/.test(t.minecraft)||!/^\d[\w.+-]*$/.test(t.loader)||!/^\d[\w.+-]*$/.test(t.fabricApi)||!/^\d[\w.+-]*$/.test(t.loom)||!Number.isInteger(t.java)||t.java<25||t.mappings!=='official unobfuscated')throw Error('Invalid or missing dependency combination; only unobfuscated adapters are available');
 const effective=validateProfile(p,catalog,{edition:p.edition,minecraft:t.minecraft,sourceVersion:metadata.versions[p.edition]});
 if(await sha(source)!==metadata.archiveSha256)throw Error('Source archive SHA-256 mismatch');
 const old=await unzip(source),files=new Map(),prefix='Radianite-mod/';
 for(const [k,v] of old)if(k.startsWith(prefix))files.set(k,v);
 for(const k of ['gradlew','gradlew.bat','gradle/wrapper/gradle-wrapper.jar','build.gradle','config/schema/settings.json'])if(!files.has(prefix+k))throw Error('Source archive missing '+k);
 if(await sha(files.get(prefix+'config/schema/settings.json'))!==metadata.schemaSha256)throw Error('Source/schema mismatch');
 const changed=Object.keys(effective).some(k=>JSON.stringify(effective[k])!==JSON.stringify(specs(catalog,p.edition)[k].default));
 const fingerprint=await sha('{'+Object.entries({...effective,schemaVersion:1}).sort(([a],[b])=>a<b?-1:a>b?1:0).map(([k,v])=>k+'='+JSON.stringify(v)).join(', ')+'}');
 const type=t.status==='official'?(changed?'custom':'official'):'experimental';
 const filename='radianite-'+p.edition+'-'+p.sourceVersion+(type==='official'?'':'-mc'+t.minecraft+'-'+type+'-'+fingerprint.slice(0,12))+'.jar';
 const manifest={edition:p.edition,version:p.sourceVersion,minecraft:t.minecraft,java:t.java,loader:t.loader,fabricApi:t.fabricApi,loom:t.loom,status:t.status,type,sourceRevision:metadata.revision,archiveSha256:metadata.archiveSha256,schemaVersion:catalog.schemaVersion,configurationFingerprint:fingerprint,effectiveConfiguration:effective,expectedJar:filename,warning:t.status==='official'?null:warning};
 files.set(prefix+'config/presets/'+p.edition+'.json',JSON.stringify(p,null,2)+'\n');
 files.set(prefix+'build-manifest.json',JSON.stringify(manifest,null,2)+'\n');
 files.set(prefix+'build-selection.properties',Object.entries({edition:p.edition,minecraftTarget:t.minecraft,targetJava:t.java,targetLoader:t.loader,targetApi:t.fabricApi,targetLoom:t.loom,acknowledgeUnsupported:t.status!=='official'}).map(([k,v])=>k+'='+v).join('\n')+'\n');
 files.set(prefix+'START-HERE.html',guide(p,t,filename));
 return {blob:zip(files),manifest};
}
