// Keep only successful game responses, isolated from other sites on this origin.
const cacheName="easyhypse-v1";
self.addEventListener("install",e=>e.waitUntil(self.skipWaiting()));
self.addEventListener("activate",e=>e.waitUntil(self.clients.claim()));
self.addEventListener("fetch",e=>{
 const u=new URL(e.request.url);
 if(!u.href.startsWith(self.registration.scope)||e.request.method!=="GET"||/\.(jar|jnlp|apk)$/.test(u.pathname))return;
 e.respondWith((async()=>{
  const c=await caches.open(cacheName);
  try{
   const r=await fetch(e.request);
   if(r.ok)await c.put(e.request,r.clone());
   return r;
  }catch(err){return await c.match(e.request,{ignoreSearch:true})||Response.error();}
 })());
});
