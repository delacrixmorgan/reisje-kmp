# Reisje proxy

A Cloudflare Worker between the app and NS. It is the **only** place the NS subscription key exists.

- Forwards `GET /v3/trips` (`fromStation`, `toStation`, `dateTime`, `lang`) and `GET /v2/stations`. Every other path or parameter is rejected, so the key can't be used for other NS APIs.
- Caches at the edge: trips about 30 s per route, stations for a day. `lang` is accepted but dropped, so every language shares one entry. The cache key is our own normalised URL and never includes the key. Clients get `no-store`: the app and widgets keep their own caches.
- Limits each client to 120 requests to NS per minute, then answers 429 with `Retry-After`. Cached answers don't count. A client is an IPv4 address or an IPv6 /64, because the app has no accounts and an ID it sent could be faked. Cloudflare counts approximately and per location, so this isn't a cap on total NS use. Set in `wrangler.jsonc` (`ratelimits`); code in `src/rateLimit.ts`.
- Lets a browser read the answers, errors too, only on `dontsaybojio.com`, its subdomains and localhost (CORS, `src/cors.ts`). The apps don't need it. It isn't protection: anyone can still send requests, and the rate limit covers those.
- Maps NS errors to 502 (and 429 to 503) without passing NS's error body through.
- `GET /health` for monitoring.

## Local

```sh
npm install
echo "NS_API_KEY=<key>" > .dev.vars   # git-ignored
npm run dev                           # 127.0.0.1:8787 only, so the key isn't exposed on your network
npm test && npm run typecheck
```

## Deploy (dev instance)

```sh
npx wrangler login                    # once, opens the browser
npx wrangler secret put NS_API_KEY    # paste the key, ideally a fresh one (the old one sat in Reisje.paw)
npm run deploy                        # prints https://reisje-proxy.<account>.workers.dev
```

Then put that URL in `androidApp/build.gradle.kts` (release `PROXY_BASE_URL`) and `iosApp/Configuration/Release.xcconfig`.

**Caching note:** the Workers Cache API does nothing on `*.workers.dev`. It works once the Worker runs on a route on our own domain, which production should use. Until then every request goes to NS.

**Later (phase 8):** a quota alert and a status message endpoint for when NS is down.
