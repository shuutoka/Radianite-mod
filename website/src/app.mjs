import {specs,defaults,validateValue,validateProfile,makeKit,warning} from './kit.mjs';
const $=id=>document.getElementById(id), el=(tag,text,cls)=>{const n=document.createElement(tag);if(text!=null)n.textContent=text;if(cls)n.className=cls;return n};
const button=(text,fn,cls='secondary')=>{let b=el('button',text,cls);b.type='button';b.onclick=fn;return b};
const fetchJson=async url=>{let r=await fetch(url);if(!r.ok)throw Error('Cannot load '+url);return r.json()};
const save=(name,blob)=>{const a=el('a');a.href=URL.createObjectURL(blob);a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(a.href),30000)};
let metadata,catalog,matrix,step=0,profile,target,advanced=false,search='',category='',ack=false,verified=false,changing=false;
const storage='radianite-profile-v1';
const error=msg=>{$('builder-error').hidden=!msg;$('builder-error').textContent=msg||''};
const initial=(edition='vanilla',mc='26.3')=>({name:'My '+edition+' build',format:1,edition,sourceVersion:metadata.versions[edition],minecraft:mc,schemaVersion:catalog.schemaVersion,parameters:{}});
function store(){try{localStorage.setItem(storage,JSON.stringify({profile,target,advanced}))}catch{}}
function select(label,values,current,fn){let wrap=el('label',label+' '),s=el('select');for(const [v,t] of values){let o=el('option',t);o.value=v;s.append(o)}s.value=current;s.onchange=()=>fn(s.value);wrap.append(s);return wrap}
function check(label,value,fn){let l=el('label',null,'row'),i=el('input');i.type='checkbox';i.checked=value;i.onchange=()=>fn(i.checked);l.append(i,document.createTextNode(label));return l}
function textInput(label,val,fn,type='text'){let l=el('label',label+' '),i=el('input');i.type=type;i.value=val;i.onchange=()=>fn(i.value);l.append(i);return l}
function setTarget(t){if(changing)return;if(profile.minecraft!==t.minecraft&&Object.keys(profile.parameters).length&&!confirm('Target change: keep current settings as a baseline schema attempt? Unsupported adapters may require source changes.')){render();return}target={...t};profile.minecraft=t.minecraft;ack=false;verified=false;store();render()}
function editionChange(v){if(v===profile.edition)return;const next=specs(catalog,v),missing=Object.keys(profile.parameters).filter(k=>!Object.hasOwn(next,k));if(missing.length&&!confirm('These settings are unavailable in '+v+' and will be removed: '+missing.join(', '))){render();return}
 profile={...profile,edition:v,sourceVersion:metadata.versions[v],parameters:Object.fromEntries(Object.entries(profile.parameters).filter(([k])=>Object.hasOwn(next,k)))};store();render()}
function profileCheck(){return validateProfile(profile,catalog,{edition:profile.edition,minecraft:target.minecraft,sourceVersion:metadata.versions[profile.edition]})}
function go(n){error('');try{if(n>step&&step===1){if(!target.loader||!target.fabricApi||!target.loom)throw Error('Select a complete dependency combination');if(target.status!=='official'&&!ack)throw Error('Acknowledge the unofficial target warning.');if(target.status!=='official'&&!matrix.targets.some(t=>t.minecraft===target.minecraft&&t.loader===target.loader&&t.fabricApi===target.fabricApi&&t.loom===target.loom&&t.java===target.java)&&!verified)throw Error('Verify custom dependencies before continuing.')}if(n>step&&step>=2&&step<4)profileCheck();step=n;render()}catch(e){error(e.message)}}
function change(k,v,s){try{validateValue(s,v,k);if(JSON.stringify(v)===JSON.stringify(s.default))delete profile.parameters[k];else profile.parameters[k]=v;store();error('');renderSettings()}catch(e){error(e.message)}}
function field(s,v,onChange){
 if(s.type==='boolean')return check('Enabled',v,onChange);
 if(s.type==='enum')return select('',s.options.map(v=>[JSON.stringify(v),String(v)]),JSON.stringify(v),v=>onChange(JSON.parse(v)));
 if(['integer','decimal'].includes(s.type)){
  const r=el('div',null,'row'),i=el('input');i.type='number';i.min=s.min;i.max=s.max;i.step=s.step??'any';i.value=v;i.setAttribute('aria-label',s.displayName??'Value');i.onchange=()=>onChange(i.valueAsNumber);r.append(i);
  if(s.step&&((s.max-s.min)/s.step)<=200){const slider=el('input');slider.type='range';slider.min=s.min;slider.max=s.max;slider.step=s.step;slider.value=v;slider.setAttribute('aria-label',(s.displayName??'Value')+' slider');slider.oninput=()=>i.value=slider.value;slider.onchange=()=>onChange(slider.valueAsNumber);r.append(slider)}return r;
 }
 if(s.type==='range'||s.type==='list'){
  const r=el('div');v.forEach((value,i)=>{const row=el('div',null,'row');row.append(field(s.items,value,x=>onChange(v.map((a,j)=>j===i?x:a))));if(s.type==='list')row.append(button('Remove',()=>onChange(v.filter((_,j)=>i!==j))));r.append(row)});if(s.type==='list')r.append(button('Add',()=>onChange([...v,s.items.default??s.items.min??false])));return r;
 }if(s.type==='object'){const r=el('div');for(const [k,f] of Object.entries(s.fields)){r.append(el('label',k),field(f,v[k],x=>onChange({...v,[k]:x})))}return r}throw Error('Unsupported schema field '+s.type)
}
function renderSettings(){
 const root=$('settings');if(!root)return;root.replaceChildren();let all=specs(catalog,profile.edition);
 for(const [k,s] of Object.entries(all)){
  if((!advanced&&s.advanced)||category&&category!==s.category||search&&!([k,s.displayName,s.description,s.category].join(' ').toLowerCase().includes(search.toLowerCase())))continue;
  const row=el('div',null,'setting'),desc=el('div'),fields=el('div'),changed=Object.hasOwn(profile.parameters,k);
  desc.append(el('strong',s.displayName+' · '+k),el('small',s.description),el('small','Default: '+JSON.stringify(s.default)+(s.unit?' '+s.unit:'')+(s.min!=null?' · '+s.min+'–'+s.max:'')));
  if(s.requires?.length)desc.append(el('small','Requires: '+s.requires.map(x=>typeof x==='string'?x:JSON.stringify(x)).join(', ')));
  for(const w of [s.compatibilityWarning,s.performanceWarning])if(w)desc.append(el('small',w,'warn'));
  if(changed)desc.append(el('small','Modified','changed'));
  fields.append(field(s,changed?profile.parameters[k]:s.default,v=>change(k,v,s)),button('Reset',()=>change(k,s.default,s)));row.append(desc,fields);root.append(row)
 }if(!root.children.length)root.append(el('p','No matching settings. Try Advanced mode or another category.'));
}
async function verifyDeps(){
 try{
  const [games,loaders,api,loom]=await Promise.all([
   fetchJson('https://meta.fabricmc.net/v2/versions/game'),fetchJson('https://meta.fabricmc.net/v2/versions/loader/'+encodeURIComponent(target.minecraft)),
   fetch('https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/'+encodeURIComponent(target.fabricApi)+'/fabric-api-'+encodeURIComponent(target.fabricApi)+'.pom'),
   fetch('https://maven.fabricmc.net/net/fabricmc/fabric-loom/'+encodeURIComponent(target.loom)+'/fabric-loom-'+encodeURIComponent(target.loom)+'.pom')]);
  if(!games.some(x=>x.version===target.minecraft)||!loaders.some(x=>x.loader.version===target.loader)||!api.ok||!loom.ok||!target.fabricApi.endsWith('+'+target.minecraft)||target.java<25)throw Error('Dependency combination not verified. Check versions and APIs.');
  verified=true;error('');$('dependency-check').textContent='Available metadata verified; adapter/runtime compatibility is still unproven.';
 }catch(e){verified=false;error('Dependency validation failed: '+e.message+' (network or cross-origin policy may prevent verification).')}
}
function render(){
 error('');const root=$('wizard');root.replaceChildren();$('steps').replaceChildren(...['Edition','Target','Settings','Review','Download','Install'].map((l,i)=>el('li',(i+1)+'. '+l,i===step?'active':'')));
 $('prev').disabled=step===0;$('prev').onclick=()=>go(step-1);$('next').hidden=step>=4;$('next').onclick=()=>go(step+1);
 if(step===0){root.append(el('h3','Select source and edition'),select('Source snapshot',[[metadata.revision,metadata.revision.slice(0,12)+' · Vanilla '+metadata.versions.vanilla+' / Chocolate '+metadata.versions.chocolate]],metadata.revision,()=>{}),select('Edition',[['vanilla','Vanilla'],['chocolate','Chocolate']],profile.edition,editionChange),el('p','Cinnamon is planned and unavailable.'));
 const bar=el('div',null,'toolbar'),imp=el('input');imp.type='file';imp.accept='.json,application/json';imp.setAttribute('aria-label','Import profile');imp.onchange=async()=>{try{const p=JSON.parse(await imp.files[0].text()),t=matrix.targets.find(t=>t.minecraft===p.minecraft);if(!t)throw Error('Select a matching known target before importing.');validateProfile(p,catalog,{edition:p.edition,minecraft:t.minecraft,sourceVersion:metadata.versions[p.edition]});profile=p;target={...t};ack=false;store();render()}catch(e){error(e.message)}};
 bar.append(textInput('Profile name',profile.name,v=>{profile.name=v;store()}),button('Export profile',()=>{try{profileCheck();save('radianite-profile.json',new Blob([JSON.stringify(profile,null,2)],{type:'application/json'}))}catch(e){error(e.message)}}),imp);root.append(bar)}
 if(step===1){root.append(el('h3','Minecraft target'),select('Target',matrix.targets.map(t=>[t.minecraft,t.minecraft+' · '+t.status]).concat(matrix.targets.some(t=>t.minecraft===target.minecraft)?[]:[[target.minecraft,target.minecraft+' · manual']]),target.minecraft,v=>setTarget(matrix.targets.find(t=>t.minecraft===v)??target)));
 root.append(el('p','JDK '+target.java+' · Loader '+target.loader+' · API '+target.fabricApi+' · Loom '+target.loom+' · Gradle '+(target.gradle??'9.7.1')));
 if(target.status!=='official'){root.append(el('p',warning,'notice'),el('p','No validated adapter: baseline controls are shown for an attempted port. Manual source changes may be necessary.'),check('I acknowledge the unofficial target risks',ack,v=>ack=v))}
 root.append(check('Advanced manual target',advanced,v=>{advanced=v;store();render()}));
 if(advanced){let t=el('div',null,'toolbar');for(const [k,l] of [['minecraft','Minecraft'],['loader','Loader'],['fabricApi','Fabric API'],['loom','Loom'],['java','JDK']])t.append(textInput(l,target[k],v=>{const next={...target,[k]:k==='java'?Number(v):v,status:'unsupported',adapter:null};setTarget(next)},k==='java'?'number':'text'));
 root.append(t,el('p','Mappings: official unobfuscated names only. Older obfuscated releases require a new adapter.'),button('Verify available dependencies',verifyDeps),el('p','',null));root.lastChild.id='dependency-check'}
 }
 if(step===2){root.append(el('h3','Customize settings'));const all=specs(catalog,profile.edition),cats=[...new Set(Object.values(all).map(s=>s.category))],bar=el('div',null,'toolbar'),q=el('input');q.type='search';q.placeholder='Search settings';q.value=search;q.oninput=()=>{search=q.value;renderSettings()};
 bar.append(q,select('Category',[['','All categories'],...cats.map(x=>[x,x])],category,v=>{category=v;renderSettings()}),check('Advanced settings',advanced,v=>{advanced=v;store();renderSettings()}),button('Reset category',()=>{if(!category){error('Select a category first');return}if(confirm('Reset '+category+'?')){for(const [k,s] of Object.entries(all))if(s.category===category)delete profile.parameters[k];store();renderSettings()}}),button('Reset all',()=>{if(confirm('Restore official defaults?')){profile.parameters={};store();renderSettings()}}));root.append(bar);const area=el('div');area.id='settings';root.append(area);renderSettings()}
 if(step===3){root.append(el('h3','Review and prerequisites'),el('p',profile.edition+' '+profile.sourceVersion+' · Minecraft '+target.minecraft+' · JDK '+target.java),el('p','Install a JDK, extract the ZIP, run a build script, wait for the output JAR, install matching Fabric Loader/API and create a Radianite world.'));
 const changes=Object.entries(profile.parameters);root.append(el('h4',changes.length+' modified settings'),el('pre',changes.length?changes.map(([k,v])=>k+': '+JSON.stringify(v)).join('\n'):'Official defaults'));if(target.status!=='official')root.append(el('p',warning,'notice'))}
 if(step===4){root.append(el('h3','Download custom build kit'),el('p','The pinned source archive is integrity checked. Download requires connectivity unless the archive is already cached. This ZIP contains source, not a compiled mod.'));
 if(target.status!=='official')root.append(el('p',warning,'notice'));
 const b=button('Generate and download ZIP',async()=>{b.disabled=true;error('');try{profileCheck();const r=await fetch('./assets/generated/source.zip');if(!r.ok)throw Error('Pinned source unavailable');const kit=await makeKit(await r.arrayBuffer(),metadata,catalog,profile,target,ack);save('radianite-'+profile.edition+'-'+profile.sourceVersion+'-mc'+target.minecraft+'-kit-'+kit.manifest.configurationFingerprint.slice(0,12)+'.zip',kit.blob);step=5;render()}catch(e){error(e.message)}finally{b.disabled=false}},'');root.append(b)}
 if(step===5){root.append(el('h3','Compile and install'),el('p','Extract the entire ZIP. Open START-HERE.html inside the extracted folder for the exact JDK and dependencies. Windows: double-click BUILD-WINDOWS.bat. Linux/macOS: run sh BUILD-LINUX.sh or sh BUILD-MACOS.sh. After BUILD SUCCESSFUL, copy the JAR from output/ into mods alongside matching Fabric API, install Fabric Loader, and choose the Radianite preset. Do not install multiple editions.'),button('Create another kit',()=>go(0)))}
}
async function init(){
 try{
  [metadata,catalog,matrix]=await Promise.all([fetchJson('./assets/generated/metadata.json'),fetchJson('./assets/generated/settings.json'),fetchJson('./assets/generated/targets.json')]);
  profile=initial();target={...matrix.targets.find(t=>t.status==='official')};
  try{const prior=JSON.parse(localStorage.getItem(storage));if(prior){validateProfile(prior.profile,catalog,{edition:prior.profile.edition,minecraft:prior.target.minecraft,sourceVersion:metadata.versions[prior.profile.edition]});profile=prior.profile;target=prior.target;advanced=prior.advanced}}catch(e){error('Stored profile cannot be restored: '+e.message)}
  $('release-info').textContent='Development snapshot: Vanilla '+metadata.versions.vanilla+' · Chocolate '+metadata.versions.chocolate+' · Minecraft 26.3. See GitHub for published assets.';
  const tab=el('table'),head=el('tr');for(const k of ['Minecraft','Status','Java / Loader','Fabric API / Loom','Validation'])head.append(el('th',k));tab.append(head);
  for(const t of matrix.targets){const row=el('tr');for(const v of [t.minecraft,t.status,t.java+' / '+t.loader,t.fabricApi+' / '+t.loom,t.compilation+'; '+t.gameplay])row.append(el('td',v));tab.append(row)}const tw=el('div',null,'table-wrap');tw.append(tab);$('matrix').append(tw);
  for(const f of ['README','BUILDING','CONFIGURATION','COMPATIBILITY','COMMANDS','KNOWN_ISSUES','CHANGELOG']){const a=el('a',f);a.href='./assets/docs/'+f+'.md';$('docs').append(a)}
  render();
  try{const releases=await fetchJson('https://api.github.com/repos/shuutoka/Radianite-mod/releases?per_page=5');if(releases.length){const list=el('ul');for(const r of releases){const li=el('li'),a=el('a',r.name||r.tag_name);a.href='https://github.com/shuutoka/Radianite-mod/releases/tag/'+encodeURIComponent(r.tag_name);li.append(a,document.createTextNode(r.prerelease?' (pre-release)':''));list.append(li)}$('release-info').after(list)}}catch{}
 }catch(e){error('Builder unavailable: '+e.message+'. Check the deployed source metadata or internet connection.')}
}
init();if('serviceWorker'in navigator){navigator.serviceWorker.register('./sw.js').then(reg=>{reg.addEventListener('updatefound',()=>{$('offline-state').textContent='An update is available; reload after it installs.'})}).catch(()=>{});navigator.serviceWorker.addEventListener('controllerchange',()=>{$('offline-state').textContent='Updated app ready. Reload to use the new version.'})}
