// The deployment builder replaces the revision token for every source snapshot.
const CACHE='radianite-__REVISION__';
const shell=['./','./index.html','./style.css','./icon.svg','./isles.svg','./src/app.mjs','./src/kit.mjs','./manifest.webmanifest','./icon-192.png','./icon-512.png','./assets/generated/metadata.json','./assets/generated/settings.json','./assets/generated/targets.json'];
self.addEventListener('install',e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(shell))));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith('radianite-')&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
 if(e.request.method!=='GET'||new URL(e.request.url).origin!==self.location.origin)return;
 e.respondWith(fetch(e.request).then(async r=>{if(r.ok && !e.request.url.endsWith('/source.zip')){const c=await caches.open(CACHE);await c.put(e.request,r.clone())}return r}).catch(async()=>await caches.match(e.request)||(e.request.mode==='navigate'?await caches.match('./index.html'):Response.error())));
});
