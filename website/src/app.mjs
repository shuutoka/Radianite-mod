import {eligibleBase,makeForgeJar} from './forge-jar.mjs';
import {specs,defaults,validateValue,validateProfile,makeKit,warning,sha} from './kit.mjs';
import {ROOT,rootURL,json as fetchJson,haptic,bindHaptics,saveBlob,transferPanel,checkedJar,verifyJar,readBytes,registerWorker,getForgeBase} from './download.mjs';
import {GROUPS,availableCards,optionValues,activeOption,applyOption} from './gameplay.mjs';
const $=id=>document.getElementById(id), el=(tag,text,cls)=>{const n=document.createElement(tag);if(text!=null)n.textContent=text;if(cls)n.className=cls;return n};
const button=(text,fn,cls='secondary')=>{let b=el('button',text,cls);b.type='button';b.onclick=fn;return b};
const save=saveBlob;
let metadata,catalog,matrix,presets={},jars=[],forgeBases=[],step=0,profile,target,advanced=false,search='',category='',ack=false,verified=false,changing=false,gameGroup='Landscape',transferBusy=false;
const storage='radianite-profile-v1';
const error=msg=>{const node=$('builder-error');node.hidden=!msg;node.textContent=msg||'';};
const initial=(edition='vanilla',mc='26.3')=>({name:'My '+edition+' build',format:1,edition,sourceVersion:metadata.versions[edition],minecraft:mc,schemaVersion:catalog.schemaVersion,parameters:{}});
function store(){try{localStorage.setItem(storage,JSON.stringify({profile,target,advanced}))}catch{}}
function select(label,values,current,fn){let wrap=el('label',label+' '),s=el('select');for(const [v,t] of values){let o=el('option',t);o.value=v;s.append(o)}s.value=current;s.onchange=()=>fn(s.value);wrap.append(s);return wrap}
function check(label,value,fn){let l=el('label',null,'row'),i=el('input');i.type='checkbox';i.checked=value;i.onchange=()=>fn(i.checked);l.append(i,document.createTextNode(label));return l}
function textInput(label,val,fn,type='text'){let l=el('label',label+' '),i=el('input');i.type=type;i.value=val;i.onchange=()=>fn(i.value);l.append(i);return l}
function setTarget(t){if(changing)return;if(profile.minecraft!==t.minecraft&&Object.keys(profile.parameters).length&&!confirm('Target change: keep current settings as a baseline schema attempt? Unsupported adapters may require source changes.')){render();return}target={...t};profile.minecraft=t.minecraft;ack=false;verified=false;store();render()}
function editionChange(v){if(v===profile.edition)return;const next=specs(catalog,v),missing=Object.keys(profile.parameters).filter(k=>!Object.hasOwn(next,k));if(missing.length&&!confirm('These settings are unavailable in '+v+' and will be removed: '+missing.join(', '))){render();return}
 profile={...profile,edition:v,sourceVersion:metadata.versions[v],parameters:Object.fromEntries(Object.entries(profile.parameters).filter(([k])=>Object.hasOwn(next,k)))};store();render()}
function profileCheck(){return validateProfile(profile,catalog,{edition:profile.edition,minecraft:target.minecraft,sourceVersion:metadata.versions[profile.edition]})}
function targetCheck(){
 if(!target.loader||!target.fabricApi||!target.loom)throw Error('Select a complete dependency combination.');
 const official=matrix.targets.find(t=>t.minecraft===target.minecraft&&t.status==='official');
 if(official&&!['loader','fabricApi','loom','java'].every(k=>target[k]===official[k]))throw Error('The supported Minecraft version requires its pinned Fabric and Java versions. Restore the official target from the version selector.');
 if(target.status!=='official'&&!ack)throw Error('Acknowledge the unofficial target warning.');
 if(target.status!=='official'&&!matrix.targets.some(t=>['minecraft','loader','fabricApi','loom','java'].every(k=>t[k]===target[k]))&&!verified)throw Error('Verify custom dependencies before continuing.');
}
const STAGES=['Edition','World style','Customize','Download','Install'];
function go(n){if(transferBusy||n<0||n>4)return;error('');try{if(n>step&&n<=3){targetCheck();if(n===3)profileCheck()}step=n;render(true);$('wizard').focus({preventScroll:true});}catch(e){error(e.message)}}
function transferStatus(state){transferBusy=['fetching','verifying','assembling'].includes(state);document.querySelector('.forge-screen').dataset.transfer=state;$('prev').disabled=step===0||transferBusy;$('next').disabled=transferBusy;for(const b of document.querySelectorAll('.forge-screen button.release-action'))b.disabled=transferBusy}
function refreshPreview(){if(!profile)return;$('forge-name').textContent='Radianite '+profile.edition[0].toUpperCase()+profile.edition.slice(1);$('forge-meta').textContent='Minecraft '+target.minecraft+' · '+profile.sourceVersion+' · Fabric';const n=Object.keys(profile.parameters).length;$('forge-changes').textContent=n?n+' custom setting'+(n===1?'':'s'):'Original settings';}
function change(k,v,s){try{validateValue(s,v,k);if(JSON.stringify(v)===JSON.stringify(s.default))delete profile.parameters[k];else profile.parameters[k]=v;store();error('');refreshPreview();renderSettings()}catch(e){error(e.message)}}
function field(s,v,onChange){
 if(s.type==='boolean')return check(v?'Enabled':'Disabled',v,onChange);
 if(s.type==='enum')return select('',s.options.map(v=>[JSON.stringify(v),String(v)]),JSON.stringify(v),v=>onChange(JSON.parse(v)));
 if(['integer','decimal'].includes(s.type)){
  const r=el('div',null,'row'),i=el('input');i.type='number';i.min=s.min;i.max=s.max;i.step=s.step??'any';i.value=v;i.setAttribute('aria-label',s.displayName??'Value');i.onchange=()=>onChange(i.valueAsNumber);r.append(i);
  if(s.step&&((s.max-s.min)/s.step)<=200){const slider=el('input');slider.type='range';slider.min=s.min;slider.max=s.max;slider.step=s.step;slider.value=v;slider.setAttribute('aria-label',(s.displayName??'Value')+' slider');slider.oninput=()=>i.value=slider.value;slider.onchange=()=>onChange(slider.valueAsNumber);r.append(slider)}return r;
 }
 if(s.type==='range'||s.type==='list'){
  const r=el('div');v.forEach((value,i)=>{const row=el('div',null,'row');row.append(field(s.items,value,x=>onChange(v.map((a,j)=>j===i?x:a))));if(s.type==='list')row.append(button('Remove',()=>onChange(v.filter((_,j)=>i!==j))));r.append(row)});if(s.type==='list')r.append(button('Add',()=>onChange([...v,s.items.default??s.items.min??false])));return r;
 }if(s.type==='object'){const r=el('div');for(const [k,f] of Object.entries(s.fields)){r.append(el('label',k),field(f,v[k],x=>onChange({...v,[k]:x})))}return r}throw Error('Unsupported schema field '+s.type)
}
const simple={
 'layout.archipelagoPercent':['Island clusters','How often island generation favours archipelagos instead of isolated islands. Higher values mean more clusters.'],
 'layout.cellBlocks':['Island spacing','Larger values generally create more space between island generation cells.'],
 'layout.verticalOverlap':['Islands above one another','Allow multiple islands to occupy different heights in the same area.'],
 'water.lakePercent':['Lake frequency','Chance for eligible dry islands to contain a lake. Lake and river chances must total 100% or less.'],
 'water.riverPercent':['River frequency','Chance for eligible large dry islands to contain a river. Lake and river chances must total 100% or less.'],
 'water.waterfallOneIn':['Waterfall rarity','One chance in this many attempts to connect to a lower pool. A smaller number means more frequent waterfalls.'],
 'caves.enabled':['Underground caves','Generate caves and underground passages inside islands.'],
 'caves.tunnelDensityPercent':['Cave tunnel density','100% is the original amount. A higher value increases tunnel density.'],
 'biomes.external':['Biomes from other mods','Allow compatible external Overworld biomes when another biome mod is installed.'],
 'villages.adaptive':['Adaptive villages','Let villages adapt their layout to island terrain.'],
 'villages.density':['Village density','100% is the original housing target. Increase for larger potential settlements.'],
 'mobs.enabled':['Hostile mob regulation','Apply Radianite mob regulation in the selected mode. Turning off stops regulation, not all hostile spawning.'],
 'mobs.densityPercent':['Hostile mob density','100% is the original target for Radianite mob regulation.'],
 'lower.enabled':['Lower World','Include the Lower World feature of Chocolate.'],
 'snow.enabled':['Powder snow layer','Include the powder snow layer in Chocolate.'],
 'gameplay.feathers':['Feather mechanics','Enable the Chocolate feather gameplay feature.'],
 'gameplay.alchemyRecipes':['Alchemy recipes','Enable Chocolate alchemy recipes.'],
 'gameplay.clericHealing':['Cleric healing','Allow clerics to heal as part of Living Villages.'],
 'sites.cache.enabled':['Hidden caches','Allow natural cache structure starts in Chocolate.'],
 'gameplay.fortuneWheat':['Fortune wheat','Enable the Chocolate wheat harvest bonus.']
};
const groups={'Island generation':'Landscape','Water and oceans':'Waters','Underground generation':'Underground','Biomes':'Biomes','Villages':'Settlements','Mob spawning':'Difficulty','Lower World':'Lower World','Structures':'Exploration','Gameplay':'Gameplay','Living Villages':'Living Villages','Brewing':'Alchemy','General':'World limits'};
function renderSettings(){
 const root=$('settings');if(!root)return;const scrollTop=root.scrollTop,focus=document.activeElement,focusId=focus?.id;root.replaceChildren();const all=specs(catalog,profile.edition);
 let shown=Object.entries(all).filter(([k,s])=>(advanced||simple[k])&&(!category||category===s.category)&&(!search||[k,s.displayName,s.description,s.category,...(simple[k]??[])].join(' ').toLowerCase().includes(search.toLowerCase())));
 shown.sort((a,b)=>Object.keys(groups).indexOf(a[1].category)-Object.keys(groups).indexOf(b[1].category));
 let group='';
 for(const [k,s] of shown){
  if(group!==s.category){group=s.category;root.append(el('h4',groups[group]??group,'group-heading'))}
  const row=el('div',null,'setting'),desc=el('div'),fields=el('div',null,'setting-fields'),changed=Object.hasOwn(profile.parameters,k),friendly=simple[k];
  let label=friendly?.[0]??s.displayName;
  if(advanced&&!friendly&&/^sites\./.test(k))label=k.split('.')[1].replaceAll('_',' ')+' · '+s.displayName;
  desc.append(el('strong',label));if(advanced)desc.append(el('small',k,'setting-id'));desc.append(el('small',friendly?.[1]??s.description),el('small','Original: '+JSON.stringify(s.default)+(s.unit?' '+s.unit:'')+(advanced&&s.min!=null?' · '+s.min+'–'+s.max:'')));
  if(advanced&&s.requires?.length)desc.append(el('small','Requires: '+s.requires.map(x=>typeof x==='string'?x:JSON.stringify(x)).join(', ')));
  for(const w of [s.compatibilityWarning,s.performanceWarning])if(w)desc.append(el('small',w,'warn'));
  if(changed)desc.append(el('small','Modified','changed'));
  const control=field(s,changed?profile.parameters[k]:s.default,v=>change(k,v,s));
  [...(control.matches?.('input,select')?[control]:control.querySelectorAll('input,select'))].forEach((input,i)=>{input.id='setting-'+k.replace(/[^a-z0-9]/gi,'-')+'-'+i;input.setAttribute('aria-label',label+(i?' · alternative control':''))});
  fields.append(control);if(changed)fields.append(button('Restore original',()=>change(k,s.default,s)));row.append(desc,fields);root.append(row)
 }if(!root.children.length)root.append(el('p','No matching settings. Try Expert mode or another category.'));
 root.scrollTop=scrollTop;if(focusId)document.getElementById(focusId)?.focus({preventScroll:true});
}
function renderGameplay(){
 const root=$('settings');if(!root)return;const all=specs(catalog,profile.edition),cards=availableCards(all);root.replaceChildren();
 const groups=GROUPS.filter(g=>cards.some(c=>c.group===g));if(!groups.includes(gameGroup))gameGroup=groups[0];
 const nav=el('div',null,'game-groupbar');nav.setAttribute('aria-label','Gameplay categories');
 for(const group of groups){const b=button(group,()=>{gameGroup=group;renderGameplay()},'secondary');b.setAttribute('aria-pressed',String(group===gameGroup));nav.append(b)}
 root.append(nav,el('p','Choose an option to change real world-generation or gameplay settings. Expert values that do not match a choice are shown as Custom. Unrelated settings are preserved.','gameplay-note'));
 const current=cards.filter(c=>c.group===gameGroup);
 for(const card of current){
  const index=activeOption(card,all,profile.parameters),off=card.requires.filter(k=>(profile.parameters[k]??all[k].default)!==true),box=el('article',null,'gameplay-card'+(off.length?' disabled':''));box.dataset.card=card.id;
  const heading=el('div');heading.append(el('h4',card.title),el('p',card.desc,'game-desc'));box.append(heading);
  const choices=el('div',null,'game-options');choices.setAttribute('role','group');choices.setAttribute('aria-label',card.title);
  for(const [i,o] of card.options.entries()){
   const b=button(o.label,()=>{try{const updated=applyOption(card,o,all,profile.parameters);validateProfile({...profile,parameters:updated},catalog,{edition:profile.edition,minecraft:target.minecraft,sourceVersion:profile.sourceVersion});profile.parameters=updated;store();refreshPreview();error('');const scroll=$('wizard').scrollTop;renderGameplay();$('wizard').scrollTop=scroll;root.querySelector('[data-card="'+card.id+'"] button[data-option="'+i+'"]')?.focus({preventScroll:true})}catch(e){error(e.message)}},'game-option');b.dataset.option=i;b.setAttribute('aria-pressed',String(index===i));b.disabled=!!off.length;choices.append(b)
  }
  box.append(choices);
  const selected=card.options[index];box.append(el('p',off.length?'Inactive until the related feature is enabled.':selected?selected.label+': '+selected.effect:'Custom values (from a preset or Expert mode). Choose an option to replace only these settings.','game-effect'));
  if(!off.length){const raw=card.keys.map(k=>k.split('.').slice(-1)[0]+': '+JSON.stringify(profile.parameters[k]??all[k].default)).join(' · ');const info=el('details');info.append(el('summary','Actual settings'),el('p',card.keys.map(k=>k+' = '+JSON.stringify(profile.parameters[k]??all[k].default)).join(' · '),'game-details'));box.append(info)}
  root.append(box)
 }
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
function choice(name,desc,value,current,fn,groupName){
 const wrap=el('label',null,'choice'+(current===value?' is-selected':'')),input=el('input');input.type='radio';input.name=groupName;input.value=value;input.checked=current===value;input.onchange=()=>fn(value);wrap.append(input,el('strong',name),el('small',desc));return wrap;
}
function matchPreset(){if(!profile||!catalog)return null;const all=specs(catalog,profile.edition);return Object.entries(presets).find(([,p])=>Object.keys(all).every(k=>JSON.stringify(profile.parameters[k]??all[k].default)===JSON.stringify(p.parameters[k]??all[k].default)))?.[0]??null}
function matchJar(){
 if(target.status!=='official'||!matrix.targets.some(t=>t.status==='official'&&['minecraft','loader','fabricApi','loom','java'].every(k=>t[k]===target[k])))return null;
 const preset=matchPreset();return jars.find(j=>j.edition===profile.edition&&j.preset===preset&&j.version===profile.sourceVersion&&j.minecraft===target.minecraft&&j.sourceRevision===metadata.revision)??null;
}
function applyPreset(key){if(Object.keys(profile.parameters).length&&matchPreset()!==key&&!confirm('Apply this world style? Your existing custom changes will be replaced.'))return;profile.parameters=Object.fromEntries(Object.entries(presets[key].parameters).filter(([k])=>Object.hasOwn(specs(catalog,profile.edition),k)));store();render()}
function addJar(root,j){
 return transferPanel(root,{label:'Prepare verified JAR',saveLabel:'Save JAR',onState:transferStatus,onSaved:()=>{lastDownload='jar';go(4)},run:async(update,progress)=>{profileCheck();const bytes=await checkedJar(j,'./assets/jars/',progress);update('verifying','Checking the precompiled JAR against its SHA-256…');const blob=await verifyJar(j,bytes);return {name:j.filename,blob}}})
}
let lastDownload='kit';
function targetControls(root){
 const d=el('details');d.append(el('summary','Version compatibility and advanced targets'));d.append(el('p','Minecraft 26.3 is the only supported target. Select another version only if you intend to port and compile the source manually.'),select('Minecraft target',matrix.targets.map(t=>[t.minecraft,t.minecraft+' · '+t.status]).concat(matrix.targets.some(t=>t.minecraft===target.minecraft)?[]:[[target.minecraft,target.minecraft+' · manual']]),target.minecraft,v=>setTarget(matrix.targets.find(t=>t.minecraft===v)??target)),el('p','JDK '+target.java+' · Loader '+target.loader+' · Fabric API '+target.fabricApi+' · Loom '+target.loom,'form-note'));
 if(target.status!=='official'){d.open=true;d.append(el('p',warning,'notice'),check('I acknowledge the unofficial target risks',ack,v=>ack=v))}
 const manual=el('details');manual.append(el('summary','Manual dependency versions'));const t=el('div',null,'toolbar');for(const [k,l] of [['minecraft','Minecraft'],['loader','Loader'],['fabricApi','Fabric API'],['loom','Loom'],['java','JDK']])t.append(textInput(l,target[k],v=>setTarget({...target,[k]:k==='java'?Number(v):v,status:'unsupported',adapter:null}),k==='java'?'number':'text'));manual.append(t,el('p','Official unobfuscated names only. Older versions require mapping adapters.'),button('Verify available dependencies',verifyDeps));const status=el('p');status.id='dependency-check';manual.append(status);if(target.status!=='official')manual.open=true;d.append(manual);root.append(d)
}
function downloadKit(root){
 return transferPanel(root,{label:'Forge source kit (.zip)',saveLabel:'Save source ZIP',onState:transferStatus,onSaved:()=>{lastDownload='kit';go(4)},run:async(update,progress)=>{targetCheck();profileCheck();const bytes=await readBytes(rootURL('./assets/generated/source.zip'),progress);update('verifying','Checking the pinned source archive…');if(await sha(bytes)!==metadata.archiveSha256)throw Error('Source archive integrity mismatch.');update('assembling','Assembling the ZIP and writing your configuration…');const kit=await makeKit(bytes,metadata,catalog,profile,target,ack);return {name:'radianite-'+profile.edition+'-'+profile.sourceVersion+'-mc'+target.minecraft+'-kit-'+kit.manifest.configurationFingerprint.slice(0,12)+'.zip',blob:kit.blob}}})
}
function render(resetScroll=false){
 error('');refreshPreview();const root=$('wizard'),scroll=resetScroll?0:root.scrollTop;root.tabIndex=-1;root.replaceChildren();delete document.querySelector('.forge-screen').dataset.transfer;$('stage-caption').textContent=STAGES[step];$('stage-count').textContent=(step+1)+' / '+STAGES.length;$('steps').replaceChildren(...STAGES.map((l,i)=>{const item=el('li',null,i===step?'active':i<step?'done':'');item.append(el('span',i<step?'✓':String(i+1),'step-num'),el('span',l));if(i===step)item.setAttribute('aria-current','step');return item}));
 $('prev').disabled=step===0;$('next').disabled=false;$('prev').onclick=()=>go(step-1);$('next').hidden=step>=3;$('next').onclick=()=>go(step+1);
 if(step===0){
  root.append(el('h3','Choose an edition'),el('p','Start with Minecraft’s original content or unlock Chocolate’s expanded features.'));
  const grid=el('div',null,'choice-grid');grid.append(choice('Vanilla','Floating islands using Minecraft blocks, biomes and structures.','vanilla',profile.edition,editionChange,'edition'),choice('Chocolate','Everything in the floating worlds experience, with the Lower World, custom structures and expanded gameplay.','chocolate',profile.edition,editionChange,'edition'));root.append(grid,el('p','Cinnamon is still in development. Install only one edition.','form-note'));
  const v=el('div',null,'subtle');v.append(el('strong','Minecraft '+target.minecraft+' · Fabric'),el('p',target.status==='official'?'Recommended and supported version. No need to change the technical settings.':'Unofficial target — manual development required.','form-note'));root.append(v);targetControls(root);
  const bar=el('div',null,'toolbar'),imp=el('input');imp.type='file';imp.accept='.json,application/json';imp.setAttribute('aria-label','Import profile');imp.onchange=async()=>{try{if(!imp.files[0])return;const p=JSON.parse(await imp.files[0].text());const from=p.sourceVersion,to=metadata.versions[p.edition];if((from==='0.5.17'&&to==='0.5.18')||(from==='0.9.5'&&to==='0.9.6')){if(!confirm('Upgrade this profile to '+to+'? Settings and world identity are preserved.'))return;p.sourceVersion=to}const t=matrix.targets.find(t=>t.minecraft===p.minecraft);if(!t)throw Error('Select a matching known target before importing.');validateProfile(p,catalog,{edition:p.edition,minecraft:t.minecraft,sourceVersion:metadata.versions[p.edition]});profile=p;target={...t};ack=false;verified=false;store();render()}catch(e){error(e.message)}};
  const details=el('details');details.append(el('summary','Profile import and export'),textInput('Profile name',profile.name,v=>{profile.name=v;store()}),bar);bar.append(button('Export profile',()=>{try{profileCheck();save('radianite-profile.json',new Blob([JSON.stringify(profile,null,2)],{type:'application/json'}))}catch(e){error(e.message)}}),imp);root.append(details)
 }
 if(step===1){
  root.append(el('h3','Find your world style'),el('p','Pick a starting point. You can adjust every choice in the next step.'));
  const grid=el('div',null,'choice-grid preset-grid');for(const [id,p] of Object.entries(presets)){const available=jars.some(j=>j.edition===profile.edition&&j.preset===id&&j.sourceRevision===metadata.revision&&j.minecraft===target.minecraft)&&target.status==='official';grid.append(choice(p.name,p.description+(available?' • Ready-to-install JAR available.':''),id,matchPreset(),applyPreset,'preset'))}root.append(grid);
  if(!matchPreset())root.append(el('p','Your previously customized settings are kept until you select a new style.','notice'));
  root.append(el('p','Presets adjust actual Radianite parameters. They do not change your world seed.','form-note'))
 }
 if(step===2){
  root.append(el('h3','Tailor your adventure'),el('p',advanced?'Expert mode — every schema setting for this edition, including build-time and technical fields.':'Choose how Radianite feels to play. Each choice has an explanation and applies supported configuration values.'));
  const all=specs(catalog,profile.edition),cats=[...new Set(Object.values(all).map(s=>s.category))];
  const options=el('div',null,'toolbar');
  options.append(button('Simple mode',()=>{advanced=false;search='';category='';store();render(true)},advanced?'secondary':''),button('Expert mode',()=>{advanced=true;search='';category='';store();render(true)},advanced?'':'secondary'));root.append(options);
  if(advanced){const bar=el('div',null,'toolbar'),q=el('input');q.type='search';q.placeholder='Find a setting…';q.setAttribute('aria-label','Find a setting');q.value=search;q.oninput=()=>{search=q.value;renderSettings()};root.append(q);
   if(category&&!cats.includes(category))category='';bar.append(select('Category',[['','All categories'],...cats.map(x=>[x,groups[x]??x])],category,v=>{category=v;renderSettings()}),button('Reset category',()=>{if(!category){error('Select a category first');return}if(confirm('Reset this category to original values?')){for(const [k,s] of Object.entries(all))if(s.category===category)delete profile.parameters[k];store();refreshPreview();renderSettings()}}),button('Reset all',()=>{if(confirm('Restore original settings?')){profile.parameters={};store();refreshPreview();renderSettings()}}));root.append(bar);
  }else{root.append(button('Restore all original values',()=>{if(confirm('Reset all settings, including Expert changes?')){profile.parameters={};store();refreshPreview();renderGameplay()}},'secondary'))}
  const area=el('div');area.id='settings';root.append(area);advanced?renderSettings():renderGameplay()
 }
 if(step===3){
  root.append(el('h3','Forge your Radianite'),el('p','Radianite '+profile.edition+' '+profile.sourceVersion+' · Minecraft '+target.minecraft));
  if(target.status!=='official')root.append(el('p',warning,'notice'));
  const j=matchJar(),base=eligibleBase(forgeBases,profile,target,metadata),panel=el('div',null,'forge-download');
  if(j){panel.append(el('strong','Ready-to-install JAR'),el('p','An exact precompiled artifact matches this edition, target and configuration. The Forge will fetch it and verify SHA-256 before offering it to save.'));addJar(panel,j)}
  else if(base){panel.append(el('strong','Your custom JAR · Minecraft 26.3'),el('p','Forge applies your selected settings to a verified compiled base and regenerates the Minecraft data inside the JAR. No Java installation or developer tools are needed to create it.'));transferPanel(panel,{label:'Forge custom JAR',saveLabel:'Save custom JAR',onState:transferStatus,onSaved:()=>{lastDownload='jar';go(4)},run:async(update,progress)=>{targetCheck();profileCheck();const bytes=await getForgeBase(base,progress);return makeForgeJar(bytes,base,metadata,catalog,profile,target,update)}})}
  else{panel.append(el('strong','Custom source kit · ZIP'),el('p','No exact precompiled JAR is available for this configuration. Forge assembles the real source kit; compiling it locally with JDK 25 is still required.'));downloadKit(panel)}
  root.append(panel);
  if(j||base){const alternative=el('details');alternative.append(el('summary','Prefer to build from source?'));downloadKit(alternative);root.append(alternative)}
  else{const releases=el('a','Get a published standard JAR instead ›','text-link');releases.href='../#downloads';root.append(releases)}
  const changes=Object.entries(profile.parameters),review=el('details');review.append(el('summary',changes.length?changes.length+' modified settings · review configuration':'Original settings · review configuration'));
  if(changes.length){const l=el('ul',null,'review-list');for(const [k,v] of changes){const li=el('li');li.append(el('span',simple[k]?.[0]??k),el('span',JSON.stringify(v)));l.append(li)}review.append(l)}
  root.append(review,el('p','The source ZIP is not an installable mod. The custom JAR is assembled from a previously compiled, verified base. The ready status requires successful packaging and integrity checks.','form-note'));
 }
 if(step===4){
  root.append(el('h3','Begin your adventure'));
  if(lastDownload==='jar'){
   root.append(el('p','Your ready-to-install JAR was prepared and the download requested. No Gradle build is needed.'));
   const list=el('ol');for(const [label,url,extra] of [['Install Fabric Loader','https://fabricmc.net/use/installer/',' for Minecraft '+target.minecraft+' (loader '+target.loader+').'],['Download Fabric API','https://modrinth.com/mod/fabric-api',' for Minecraft '+target.minecraft+' (use the pinned version '+target.fabricApi+' or a compatible version).']]){const li=el('li'),a=el('a',label,'text-link');a.href=url;a.target='_blank';a.rel='noopener noreferrer';li.append(a,document.createTextNode(extra));list.append(li)}
   list.append(el('li','Place the generated Radianite JAR and Fabric API in your .minecraft/mods folder. Start the Fabric profile in Minecraft.'));root.append(list)
  }else root.append(el('p','Extract the entire source ZIP. Open START-HERE.html for the exact instructions. Windows: double-click BUILD-WINDOWS.bat; Linux/macOS: run the included shell script. After BUILD SUCCESSFUL, copy the JAR from output/ into mods alongside matching Fabric API.'));
  root.append(el('p','Use a new world and select the Radianite world preset. Do not install multiple Radianite editions or builds together.'),button('Change my world',()=>go(0)))
 }
 root.scrollTop=scroll;if(resetScroll){root.classList.remove('stage-transition');void root.offsetWidth;root.classList.add('stage-transition')}

}
async function init(){
 try{
  [metadata,catalog,matrix,presets]=await Promise.all([fetchJson('./assets/generated/metadata.json'),fetchJson('./assets/generated/settings.json'),fetchJson('./assets/generated/targets.json'),fetchJson('./data/forge-presets.json')]);
  try{const registry=await fetchJson('./assets/generated/jars.json');jars=Array.isArray(registry.jars)?registry.jars:[]}catch{}
  try{const r=await fetchJson('./assets/generated/forge-bases.json');forgeBases=Array.isArray(r.bases)?r.bases:[]}catch{}
  profile=initial();target={...matrix.targets.find(t=>t.status==='official')};
  try{const prior=JSON.parse(localStorage.getItem(storage));if(prior){const from=prior.profile.sourceVersion,to=metadata.versions[prior.profile.edition];if((from==='0.5.17'&&to==='0.5.18')||(from==='0.9.5'&&to==='0.9.6'))prior.profile.sourceVersion=to;validateProfile(prior.profile,catalog,{edition:prior.profile.edition,minecraft:prior.target.minecraft,sourceVersion:metadata.versions[prior.profile.edition]});profile=prior.profile;target=prior.target;advanced=!!prior.advanced}}catch(e){error('Stored profile cannot be restored: '+e.message)}
  const requested=new URL(location.href).searchParams.get('edition');
  if(['vanilla','chocolate'].includes(requested)&&requested!==profile.edition)editionChange(requested);
  render(true);
 }catch(e){error('Forge unavailable: '+e.message+'. Check the deployed source metadata or internet connection.');$('wizard').replaceChildren(el('p','Unable to load the Forge. Please retry from the deployed site.'));$('next').disabled=true;$('prev').disabled=true}
}
bindHaptics();init();registerWorker();
