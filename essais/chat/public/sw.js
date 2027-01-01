// La page seulement (jamais les messages ni les fichiers) : réseau d'abord, copie si hors ligne.
const PAGE = ["./", "style.css", "app.js"];
self.addEventListener("install", (e) => e.waitUntil(caches.open("page").then((c) => c.addAll(PAGE)).then(() => self.skipWaiting())));
self.addEventListener("fetch", (e) => {
  const url = new URL(e.request.url);
  if (e.request.method !== "GET" || url.origin !== location.origin || url.pathname.startsWith("/api/")) return;
  e.respondWith(fetch(e.request).then((r) => {
    if (r.ok) { const copie = r.clone(); caches.open("page").then((c) => c.put(e.request, copie)); }
    return r;
  }).catch(() => caches.match(e.request, { ignoreSearch: true })));
});
