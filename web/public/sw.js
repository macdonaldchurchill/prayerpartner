// Network first, then the saved copy, so the app opens without internet.
const CACHE = "prayer-partner-v5";
self.addEventListener("install", (event) => {
  event.waitUntil(caches.open(CACHE).then((c) => c.addAll(["./", "./manifest.webmanifest"])).then(() => self.skipWaiting()));
});
self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k.startsWith("prayer-partner-") && k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim()),
  );
});
self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET" || new URL(req.url).origin !== self.location.origin) return;
  event.respondWith(
    fetch(req)
      .then((res) => {
        if (res.status === 200) {
          const copy = res.clone();
          event.waitUntil(caches.open(CACHE).then((c) => c.put(req, copy)));
        }
        return res;
      })
      .catch(async () => (await caches.match(req)) ?? (req.mode === "navigate" ? await caches.match("./") : undefined) ?? Response.error()),
  );
});
// The page sends its own file list once it has loaded, so the first visit is enough to work offline.
self.addEventListener("message", (event) => {
  if (event.data?.type === "keep") event.waitUntil(caches.open(CACHE).then((c) => Promise.allSettled(event.data.urls.map((u) => c.add(u)))));
});
