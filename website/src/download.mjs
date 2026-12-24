import {sha} from './kit.mjs';
export const ROOT=new URL('../',import.meta.url);
export const rootURL=path=>new URL(path,ROOT);
export const json=async path=>{const r=await fetch(rootURL(path));if(!r.ok)throw Error('Cannot load '+path);return r.json()};
export function haptic(pattern=12){try{navigator.vibrate?.(pattern)}catch{}}
export function bindHaptics(){document.addEventListener('pointerdown',e=>{if(e.target.closest('button:not(:disabled),.release-action,.choice,.game-option,.nav-forge,.forge-cta'))haptic(9)},{passive:true})}
export function saveBlob(name,blob){const a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download=name;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(a.href),30000)}
export function safeArtifact(path,folder){
 const url=rootURL(path),base=rootURL(folder);
 if(url.origin!==base.origin||!url.pathname.startsWith(base.pathname)||url.search||url.hash)throw Error('Invalid artifact location.');
 return url;
}
export async function readBytes(url,report,signal){
 const response=await fetch(url,{signal});if(!response.ok)throw Error('File unavailable (HTTP '+response.status+').');
 let total=Number(response.headers.get('content-length'))||0,received=0;
 if(!response.body){const bytes=await response.arrayBuffer();report?.(bytes.byteLength,bytes.byteLength);return bytes}
 const reader=response.body.getReader(),chunks=[];
 for(;;){const {done,value}=await reader.read();if(done)break;chunks.push(value);received+=value.length;report?.(received,total)}
 const out=new Uint8Array(received);let offset=0;for(const chunk of chunks){out.set(chunk,offset);offset+=chunk.length}return out.buffer;
}
export async function checkedJar(entry,folder,report,signal){
 if(!/^[a-f0-9]{64}$/i.test(entry.sha256)||!/^radianite-[\w.+-]+\.jar$/i.test(entry.filename))throw Error('Invalid JAR manifest.');
 const bytes=await readBytes(safeArtifact(entry.url,folder),report,signal);
 if(entry.size&&entry.size!==bytes.byteLength)throw Error('Unexpected file size.');
 return bytes;
}
export async function verifyJar(entry,bytes){
 if(await sha(bytes)!==entry.sha256.toLowerCase())throw Error('The JAR failed its SHA-256 check.');
 return new Blob([bytes],{type:'application/java-archive'});
}
export function transferPanel(parent,{label,saveLabel,run,onSaved,onState}){
 const wrap=document.createElement('div');wrap.className='transfer';
 const action=document.createElement('button');action.type='button';action.className='release-action';action.textContent=label;
 const status=document.createElement('div');status.className='transfer-state';status.setAttribute('role','status');status.setAttribute('aria-live','polite');
 const progress=document.createElement('progress');progress.className='transfer-progress';progress.hidden=true;progress.max=100;progress.setAttribute('aria-label','File preparation progress');
 const mark=document.createElement('span');mark.className='transfer-status-icon';mark.setAttribute('aria-hidden','true');
 const line=document.createElement('div');line.className='transfer-status-line';line.append(mark,status);
 wrap.append(action,progress,line);parent.append(wrap);
 let result=null,busy=false;
 function state(name,message,percent){
  wrap.dataset.state=name;status.textContent=message;mark.textContent=name==='ready'||name==='saved'?'✓':name==='error'?'!':'';
  progress.hidden=!['fetching','verifying','assembling'].includes(name);
  if(percent==null)progress.removeAttribute('value');else progress.value=Math.max(0,Math.min(100,percent));
  onState?.(name); 
 }
 const update=(name,msg,percent)=>state(name,msg,percent);
 action.onclick=async()=>{
  if(busy)return;
  if(result){try{saveBlob(result.name,result.blob);state('saved','Download requested. Check your browser downloads.');action.textContent='Save again';haptic([15,45,25]);onSaved?.(result)}catch(e){state('error',e.message)}return}
  busy=true;action.disabled=true;action.textContent='Preparing…';state('fetching','Requesting file…');
  try{
   result=await run(update,(n,total)=>update('fetching',total?'Receiving '+Math.round(n/1024)+' / '+Math.round(total/1024)+' KB':'Receiving '+Math.round(n/1024)+' KB',total?n/total*100:null));
   state('ready','Verified file prepared · '+Math.round(result.blob.size/1024)+' KB'+(result.sha256?' · SHA-256 '+result.sha256.slice(0,12)+'…':''));if(result.sha256)status.title=result.sha256;action.textContent=saveLabel;haptic([12,45,25]);
  }catch(e){result=null;state('error','Could not prepare file: '+e.message);action.textContent='Retry '+label.toLowerCase()}
  finally{busy=false;action.disabled=false}
 };
 return {wrap,action};
}
export function registerWorker(){if('serviceWorker'in navigator)navigator.serviceWorker.register(rootURL('sw.js')).catch(()=>{})}

// Cache only a small number of verified public Forge bases, never user profiles.
// The digest is rechecked on every read; a stale/altered cache cannot produce a JAR.
export async function getForgeBase(entry,report){
 const url=safeArtifact(entry.url,'./assets/jars/');const key=new URL(url);key.searchParams.set('sha256',entry.sha256);
 let cache;
 try{cache=await globalThis.caches?.open('forge-public-bases-v1')}catch{}
 if(cache){try{const cached=await cache.match(key);if(cached){const bytes=await cached.arrayBuffer();if(bytes.byteLength===entry.size&&await sha(bytes)===entry.sha256){report?.(bytes.byteLength,bytes.byteLength);return bytes}await cache.delete(key)}}catch{}}
 const bytes=await checkedJar(entry,'./assets/jars/',report);await verifyJar(entry,bytes);
 if(cache){try{await cache.put(key,new Response(bytes));const keys=await cache.keys();for(const old of keys.slice(0,Math.max(0,keys.length-4)))await cache.delete(old)}catch{}}
 return bytes;
}
