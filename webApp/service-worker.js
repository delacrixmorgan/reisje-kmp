/*
 * Keeps the site in the browser, so it opens without a connection. Train times aren't kept here: the app does
 * that itself, and its requests to the proxy pass by untouched.
 *
 * The :webApp:site task fills in every file of this version with its SHA-256. A changed file changes this one,
 * which is how the browser notices a new version. It downloads that next to the old one (only what differs),
 * and the new version takes over at the next visit, never under a page that's in view (launch.js).
 */
const FILES = {/* files */};

/** One for all versions: a file is kept under its name and hash, so what didn't change is shared. */
const CACHE = 'reisje-site';
const SCOPE = self.registration.scope;

const keyOf = (path) => `${SCOPE}${path}?${FILES[path]}`;

async function keep(cache, path) {
    const key = keyOf(path);
    if (await cache.match(key, { ignoreVary: true })) return;
    // The page itself by its own address: some hosts redirect index.html, and a page can't come from a redirect.
    const url = SCOPE + (path === 'index.html' ? '' : path);
    const integrity = `sha256-${FILES[path]}`;
    // The browser may still have the old version's file for this name. That one is refused, and then the server's is asked for.
    const response = await fetch(url, { integrity }).catch(() => fetch(url, { integrity, cache: 'reload' }));
    await cache.put(key, response);
}

self.addEventListener('install', (event) => {
    // All or nothing: when one file fails, the old version stays and the browser tries again later.
    event.waitUntil(caches.open(CACHE).then((cache) => Promise.all(Object.keys(FILES).map((path) => keep(cache, path)))));
});

self.addEventListener('activate', (event) => {
    event.waitUntil((async () => {
        const cache = await caches.open(CACHE);
        const current = new Set(Object.keys(FILES).map(keyOf));
        for (const request of await cache.keys()) if (!current.has(request.url)) await cache.delete(request);
        // The first visit too: an icon it only needs once it's offline.
        await self.clients.claim();
    })());
});

self.addEventListener('message', (event) => {
    if (event.data !== 'take over') return;
    event.waitUntil((async () => {
        const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
        // A forgotten tab in the background doesn't count: it would hold back every update, and it has loaded all but
        // the odd icon, which it then gets from the new version.
        const inUse = windows.some((window) =>
            window.id !== event.source.id && window.url.startsWith(SCOPE) && window.visibilityState === 'visible');
        event.ports[0].postMessage(!inUse);
        if (!inUse) await self.skipWaiting();
    })());
});

self.addEventListener('fetch', (event) => {
    const { request } = event;
    if (request.method !== 'GET' || !request.url.startsWith(SCOPE)) return;
    const path = new URL(request.url).pathname.slice(new URL(SCOPE).pathname.length) || 'index.html';
    if (!Object.hasOwn(FILES, path)) return;
    event.respondWith((async () => {
        const cache = await caches.open(CACHE);
        return (await cache.match(keyOf(path), { ignoreVary: true })) ?? fetch(request);
    })());
});
