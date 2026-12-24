import {json,rootURL,safeArtifact,transferPanel,checkedJar,verifyJar,bindHaptics,registerWorker} from './download.mjs';
const $=id=>document.getElementById(id),el=(tag,text,cls)=>{const n=document.createElement(tag);if(text!=null)n.textContent=text;if(cls)n.className=cls;return n};
const editions={vanilla:{name:'Vanilla',caption:'The original floating worlds',desc:'Explore Minecraft terrain, biomes and structures in a vertical Overworld.'},chocolate:{name:'Chocolate',caption:'More than the skies',desc:'Discover the Lower World, expanded exploration, alchemy and Living Villages.'}};
async function init(){
 let metadata=null,registry=[],scenes={};
 try{metadata=await json('./assets/generated/metadata.json')}catch{}
 try{const r=await json('./assets/generated/releases.json');registry=Array.isArray(r.releases)?r.releases:[]}catch{}
 try{const r=await json('./assets/generated/screenshots.json');scenes=r.scenes??{}}catch{}
 $('release-info').textContent=metadata?'Published downloads and development builds are separate. Current source: Vanilla '+metadata.versions.vanilla+' / Chocolate '+metadata.versions.chocolate+'.':'Published releases are separate from custom Forge builds.';
 const root=$('official-downloads');root.replaceChildren();
 for(const [id,edition] of Object.entries(editions)){
  const entry=registry.find(e=>e.edition===id),card=el('article',null,'release-card '+id);
  const art=el('div',null,'release-art'),img=el('img');if(scenes[id]){try{img.src=safeArtifact(scenes[id],'./assets/screenshots/');img.alt='Radianite development screenshot';img.loading='lazy';art.append(img)}catch{}}
  const title=el('div',null,'release-art-title');title.append(el('small',edition.caption),el('h3',edition.name));art.append(title);
  const body=el('div',null,'release-body'),line=el('div',null,'release-version');
  line.append(el('strong',entry?'Version '+entry.version:'No mirrored JAR'),el('span',entry?(entry.prerelease?'Published pre-release':'Published release'):'Check GitHub','release-badge'));body.append(line,el('p',edition.desc));
  if(entry){
   const spec=el('div',null,'release-specs');for(const v of ['Minecraft '+entry.minecraft,'Fabric','Java '+entry.java,Math.round(entry.size/1024)+' KB · JAR'])spec.append(el('span',v));body.append(spec);
   if(metadata&&entry.version!==metadata.versions[id])body.append(el('p','Earlier published version. The current development source is '+metadata.versions[id]+'.','release-note'));
   transferPanel(body,{label:'Prepare download',saveLabel:'Download JAR',run:async(update,progress)=>{const bytes=await checkedJar(entry,'./assets/releases/',progress);update('verifying','Verifying release SHA-256…');return {name:entry.filename,blob:await verifyJar(entry,bytes)}}});
   const source=el('a','Original release on GitHub ›','release-upstream');source.href='https://github.com/shuutoka/Radianite-mod/releases/tag/'+encodeURIComponent(entry.releaseTag);body.append(source)
  }else{body.append(el('p','No verified published file is bundled with this deployment. Browse the actual releases on GitHub.','release-note'));const a=el('a','Browse GitHub releases ›','button secondary release-action');a.href='https://github.com/shuutoka/Radianite-mod/releases';body.append(a)}
  const forge=el('a','Customize '+edition.name+' in the Forge ›','release-upstream');forge.href='./forge/?edition='+id;body.append(forge);card.append(art,body);root.append(card);
 }
}
async function docs(){try{const m=await json('./assets/generated/targets.json'),tab=el('table'),head=el('tr');for(const k of ['Minecraft','Status','Java / Loader','Fabric API / Loom','Validation'])head.append(el('th',k));tab.append(head);for(const t of m.targets){const row=el('tr');for(const v of [t.minecraft,t.status,t.java+' / '+t.loader,t.fabricApi+' / '+t.loom,t.compilation+'; '+t.gameplay])row.append(el('td',v));tab.append(row)}const tw=el('div',null,'table-wrap');tw.append(tab);$('matrix').append(tw)}catch{$('matrix').textContent='Compatibility metadata unavailable.'}
 for(const f of ['README','BUILDING','CONFIGURATION','COMPATIBILITY','COMMANDS','KNOWN_ISSUES','CHANGELOG']){const a=el('a',f.replaceAll('_',' ').toLowerCase().replace(/^./,c=>c.toUpperCase())+' ›');a.href=rootURL('./assets/docs/'+f+'.md');$('docs').append(a)}
}
bindHaptics();init();docs();registerWorker();
