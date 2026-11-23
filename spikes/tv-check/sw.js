/*
 * TV check spike (F-01). Minimal service worker: proves registration works and
 * whether the page can be reloaded offline. Network first, cache as fallback,
 * so edits to the page show up immediately while online.
 */
var CACHE = 'tv-check-v1';
var SHELL = ['./', 'index.html', 'app.js', 'media/test.jpg', 'media/test.png'];

self.addEventListener('install', function (event) {
  event.waitUntil(
    caches.open(CACHE).then(function (cache) {
      // Add one by one so a missing test file does not fail the whole install.
      return Promise.all(SHELL.map(function (url) {
        return cache.add(url).catch(function () { /* missing file is fine */ });
      }));
    }).then(function () { return self.skipWaiting(); })
  );
});

self.addEventListener('activate', function (event) {
  event.waitUntil(self.clients.claim());
});

self.addEventListener('fetch', function (event) {
  if (event.request.method !== 'GET') { return; }
  event.respondWith(
    fetch(event.request).catch(function () {
      return caches.match(event.request, { ignoreSearch: true });
    })
  );
});
