# Web (Wasm): build plan

Date: 2026-12-26. Status: W0 to W4 are built and tested, also by CI's web job on GitHub. Still open from W1: deploy the proxy (on 26 December it still answered without CORS headers), and open the site on a real iPhone. Still open from W3: Firefox, a real iPhone and Android phone, and listening with VoiceOver and NVDA. Still open from W4: a real iPhone and Android phone. W5: the workflow and the texts are ready; going live waits for NS, the proxy and the domain.

**Goal:** Reisje in the browser, from the same `shared` code and Compose UI, through the `wasmJs` target. Everything the app does except home-screen widgets. Hosted on **GitHub Pages**.

It follows the shape of [PLAN.md](../PLAN.md): each phase has tasks and a **Done when**. The phases are W0 to W5, so they don't clash with phases 7 and 8, which are still open.

---

## What a trial build showed

Before writing this, the target was added to a throwaway copy of the repo, with the web parts stubbed. It ran in Chromium with live NS trains: Welcome, Home and Route in the right font and layout, including two panes. The countdown and the later trains worked.

| Question | Answer |
|---|---|
| Do the libraries support Wasm? | **Yes, all of them, at today's versions.** No upgrades needed. Only `ktor-client-js`, `kotlinx-browser` and one npm package are new. |
| How much shared code blocks compiling? | **Three files**, all storage: `FileStore.kt`, `SettingsRepository.kt`, `DataStoreFavouritesRepository.kt`. Plus an `actual` for each of the 7 `expect` functions. |
| Do the shared tests pass? | **175 of 175 in Chromium.** The other 15 (`DirectoryFileStoreTest`, `FavouritesRepositoryTest`, `SettingsRepositoryTest`) use real files, so they were left out. |
| How big is the download? | **About 4.9 MB gzipped.** 3.0 MB is Skiko, the drawing engine, which our code can't shrink. |

Five things compile but go wrong when the app runs:

| Problem | What happens | Fixed in |
|---|---|---|
| **No time zone data** | `TimeZone "Europe/Amsterdam"` throws, and the app crashes on reaching Home. Welcome still looks fine. The npm package `@js-joda/timezone` fixes it (about 35 KB gzipped). | W1 |
| **Offline isn't recognised** | Ktor's browser engine throws a Kotlin `Error`, not an `IOException`. `catch (e: Exception)` misses it: refreshing fails, "Show later trains" stays disabled, and no offline banner appears. The countdown does keep running. | W1 |
| **The proxy has no CORS headers** | A browser on another address may not read its answers. The trial went around this with a local forwarder. | W1 |
| **A font comes from Google** | Compose downloads a fallback font from `fonts.gstatic.com`, so Google sees the visitor's IP address. That clashes with PRIVACY.md. Figtree has every character in our texts, so the likely cause is text drawn before Figtree has loaded. | W1 |
| **Browser Back leaves the app** | Opening a route adds nothing to the browser's history. | W2 |

The build also runs unchanged from a sub-path (`/reisje-kmp/`), which is how GitHub Pages serves a project.

**Not tried yet:** a real GitHub Pages deploy, Safari, Firefox, phones, a separate `webApp` module, changing the language, location, and screens wider than 1024.

---

## Decisions

Hosting is decided: GitHub Pages. The first four below are yours to confirm; the plan assumes the recommendation.

| Question | Recommendation | Why |
|---|---|---|
| What is the web version for? | **The full app**, not a demo | Nearly everything already works |
| How does Pages get the site? The repo is **private**, and Pages for a private repo needs a paid GitHub plan. | **Make this repo public** before launch | Settings already links to its source code and privacy policy, which only work once it's public. No key files or NS key were found in its git history. Otherwise: a paid plan, or a second public repo that holds only the built site. |
| Which address? | **A subdomain of `dontsaybojio.com`, pointing at Pages**, not `delacrixmorgan.github.io/reisje-kmp/` | Saved routes belong to the address and don't move along, so your own domain keeps them if hosting ever changes. On `github.io`, all your project sites also share one browser storage and one CORS origin. |
| When does it go public? | **After the NS terms are settled** (still open from phase 0) | It's one more public use of the same key and quota |
| Proxy access | CORS with an allow-list of our own origins | A small change, and it works in local development. CORS only limits browsers; the rate limit is still what protects the quota. |
| Module | A new `webApp/`, like `androidApp/` | `shared` stays a library |
| Storage | `localStorage`, through DataStore's `WebLocalStorage` | Takes the two existing serializers unchanged. The station list is about 115 KB. |
| Older browsers | No JavaScript fallback; show a clear "please update" page | A second build to test, for few people. Needs WasmGC: roughly Chrome 119, Firefox 120, Safari 18.2. |
| Widgets | Left out, including every mention of them | Browsers have none |

---

## What GitHub Pages means for the app

| Pages | So |
|---|---|
| Serves files only | Fine: the app is static. The proxy stays on Cloudflare, so CORS is required. |
| A project lives under `/reisje-kmp/` unless it has its own domain | Relative paths everywhere, including the manifest and service worker, so both addresses work |
| No rewrites: an unknown path gives a 404 | Screens go after `#` in the address, if they get addresses at all |
| Response headers can't be set; files are cached for 10 minutes | The service worker does the long caching. The Content-Security-Policy goes in a `<meta>` tag. |
| Soft limit of 100 GB a month | Roughly 20,000 first visits at 4.9 MB each. The service worker keeps repeat visits off it. |
| Always public, with no previews per pull request | Pull requests attach the built site to the CI run instead |
| Not for online businesses or commercial services | Fine for a free app without ads |
| GitHub logs visitors' IP addresses | Goes in PRIVACY.md |

Pages compresses `.wasm` files: another project's file of 12.1 MB arrives as 4.6 MB (checked on `egui.rs`, 26 December). Without that, our download would be about 14 MB. Still to check with our own files on the first deploy.

---

## Phases

### Phase W0 · The target builds

- [x] Add `wasmJs { browser() }` to `shared`, and a `webApp` module with `main()`, `ComposeViewport` and `index.html`. Add it to `settings.gradle.kts`.
- [x] Put storage behind the platform: one function gives DataStore its `Storage<T>`, another the `FileStore`.
  - Android and iOS keep `OkioStorage` and `DirectoryFileStore`, **with the same file names and format**, so existing routes and the iOS widget aren't affected.
  - Web gets `WebLocalStorage` and a small `localStorage` `FileStore`.
- [x] Move the three file-based test classes to a source set for Android and iOS only. If the Android KMP plugin makes a shared one awkward, use one per platform.
- [x] Add simple web versions of the 7 `expect` functions; W1 and W2 finish them.
- [x] CI: a `web` job that runs `:shared:wasmJsBrowserTest`, builds the site and attaches it to the run. Commit the generated `kotlin-js-store/` lockfile, or the build stops.
- [x] Note in `development.md` that `allTests` now needs Chrome or `CHROME_BIN`. Node can't run these tests, because Skiko doesn't load there.

**Done when:** CI builds the site and runs the shared tests in a browser, all 190 tests still pass on Android and iOS, and an app updated from the old version keeps its routes.

### Phase W1 · Real trains, reliably

- [x] **Time zones** (done in W0, because the tests need it): `@js-joda/timezone`. Without it, 114 of the 175 shared tests fail in the browser, so CI notices if it goes missing.
- [x] **Errors:** on web only, turn failed fetches into `IOException` inside `ProxyNsApi`. Do the same for a full or blocked `localStorage`. (`browserErrorsAsIo`. With storage blocked, the app works from memory.)
- [x] **Proxy:** send `Access-Control-Allow-Origin` for our own origins and localhost, with `Vary: Origin`. Include error and 429 answers. Add it after the cache, so origins share one entry. Tests in `proxy/test/`. Allowed: `https://dontsaybojio.com`, all its subdomains, and localhost.
- [ ] **Deploy the proxy** (`npm run deploy`). Until then, a local build shows no trains.
- [x] **Fonts:** wait for Figtree before drawing text, and check that nothing is requested from Google. Waiting covers our own texts and every station name, but an emoji or Chinese in a route's name still asked Google, so that download is off: such a character shows as an empty box. Hosting the fallback fonts ourselves (`fontFallbackUrl`) would fix that.
- [x] **Storage tests** for web: round trip, unreadable data, storage full, Reset app.
- [x] **Two tabs:** the repository reads favourites once, then writes its whole list, so a second tab can overwrite the first one's changes. Follow the store's updates on web. (It now makes each change to the stored list, on phones too. Settings aren't followed: the last tab to change one wins.)
- [x] Coming back to a hidden tab refreshes straight away, and so does getting the connection back.
- [ ] Open the site on a real iPhone (see Risks).

**Done when:** on a local build that calls the proxy directly, a saved route survives a reload. Turning the network off shows the offline banner with estimated times; turning it on again recovers without a reload. The only requests go to our own site and the proxy.

### Phase W2 · Feels like a web app

- [x] **Back and Forward** follow the app's screens, and a reload stays on the same screen. The library's `BrowserInput` turned out to be internal, and it undoes Forward, so `BrowserHistory` syncs the back stack to the History API itself: one entry per screen, each holding the whole stack. A deleted route or first launch can't be reopened. Back always leaves the screen, also with a dialog open; Escape closes only the dialog.
- [x] **Replace `isIos`** with a platform type (`currentPlatform`). "Not iOS" meant Android, so the web would offer Google Play under Rate us. The web leaves Rate us out.
- [x] **Hide widgets:** Add a widget after saving a route, Route's and Home's menus, the tip on empty Home, and the delete and reset texts. Don't start `WidgetSync`. (It also cleared the train times of routes that are gone; the web now does that by itself.)
- [x] **Text:** replace "Your phone…" where it's wrong, in English and Dutch (the texts ending in `_web`). "Tap" and "swipe" in Edit mode followed in W3.
- [x] **Language:** Compose resources follow the browser's language, so the one picked in Settings replaces `navigator.languages` for the page. Also sets `<html lang>`. Texts are downloaded per language and are blank until then, so both languages load in the background at the start.
- [x] **Location** through `navigator.geolocation`: asked only after "Use my location". Needs HTTPS or localhost. A browser that forgets the yes (Safari may) isn't asked again, so there the nearest station stops being filled in.
- [x] Theme colour, reduce motion, external links and email. A browser doesn't say whether a `mailto:` opened anything: if the page still has the focus after 1.5 seconds, the address is shown.

**Done when:** first launch → save a route → edit → delete → Undo works in English and Dutch using only the browser, with and without location, and nothing mentions a widget or a phone wrongly.

### Phase W3 · Mouse, keyboard, wide screens, accessibility

- [x] **Every touch gesture gets another way in:** a refresh button on Home and Route; right-click, Ctrl-click, Shift+F10 or holding Enter for touch and hold; a Delete on each row in Edit mode, which asks first; and a menu and the arrow keys on its handle, next to dragging with the mouse. The wheel at the top of a page no longer counts as pulling it down. Phones keep their screens as they were (`hasButtonsForGestures`).
- [x] **Hover, focus, cursor, Tab, Enter and Escape** (`Focus.kt`, DESIGN.md §9). Compose has no focus ring or hand cursor of its own. Until something in the app is clicked, the browser keeps the focus on the page, so `Main.kt` passes the first key press on.
- [x] **Maximum width:** each half at most 600, together in the middle (DESIGN.md §5). Checked at 375, 768, 1024, 1440 and 1920.
- [x] **Zoom and large text:** zoom to 400% (320 wide) reflows. Compose ignores the text size set in the browser, so `ProvideTextSize` measures it; checked at 200%.
- [ ] **Screen readers.** What the page publishes is checked: every button has a name, radio buttons and switches say whether they're on, the time wheels are sliders, and dialogs and menus are marked as such. **Still to do: listen to it** with VoiceOver in Safari and NVDA in Firefox or Chrome. Known limit: Compose keeps the browser's focus on its canvas, so Tab moves the ring without a screen reader saying where it is. Moving with the screen reader's own keys should work.
- [ ] **Safari, Firefox and phones.** Both flows work with the keyboard only in Chromium and in the Mac's WebKit, Safari's engine. By touch, adding a favourite works in Safari on the iOS 26.5 simulator, on-screen keyboard included. There the station field gets the cursor but needs a tap before the keyboard opens, also when the search moves on to "To": Safari opens it only for a direct tap. **Still to do:** Firefox, Safari itself on the Mac, and a real iPhone and Android phone.

**Done when:** "check my next train" and "add a favourite" work with keyboard only and with a screen reader, in Chrome, Safari and Firefox.

### Phase W4 · Fast, installable, offline

- [x] **Loading page:** plain HTML with the yellow background and arrow while the app downloads, so the splash carries on from it. A thin line moves under the arrow when it takes longer than 1.5 seconds. A browser without WasmGC gets "your browser is too old", a failed download gets "Try again", both in English and Dutch (`launch.js`).
- [x] **Size and speed:** 5.09 MB gzipped, of which Skiko 3.04 MB. CI stops above 5.25 MB (`:webApp:checkSiteSize`). First load in Chromium with the processor slowed down 4 times: **5 seconds on 4G** (9 Mbit/s), **26 on slow 4G** (1.6 Mbit/s); the arrow is there within 0.3 seconds. The second visit downloads nothing. Wasm and the fonts are preloaded. The debug screens and gallery are out of the web build; that saved only 30 kB. In Android's release build they can't be opened, as before, but they're still inside, because it doesn't shrink its code (`isMinifyEnabled = false`).
- [x] **Web app manifest and icons.** Installed from Safari in the iOS 26.5 simulator, where it opens without the browser's bars. Chrome on an Android emulator offers "Install Reisje" by itself.
- [x] **A service worker that keeps the app itself** (`webApp/service-worker.js`), with the hash of every file, so files of two versions never mix. After one visit the site opens without a server in Chromium, Safari and Chrome on Android, and the offline banner has its icon. Train times stay in the app's own cache.
- [x] **A safe update path:** a new version downloads during a visit, only the files that changed, and replaces the old one at the next. It waits while the site is in view in another window. Checked in Chromium and Safari.
- [x] **Ask the browser to keep the data** (`navigator.storage.persist()`), when a route is added and at the start of an installed site. Safari can delete a site's data after about a week without a visit, **including saved routes**; installing the app avoids that. An installed copy on an iPhone starts empty (checked: Safari's routes don't move along), so the advice comes before the first route: a tip on the empty Home, and **Where your routes are kept** in Settings. Not shown once it's installed.
- [ ] **On a real iPhone and Android phone:** install it, then open it in flight mode. On the Android emulator the page stays blank with the Mac's GPU, a mode the emulator itself calls deprecated; with software drawing it's right.

**Done when:** after one visit, the site opens in flight mode and shows the last known times, it can be installed on iOS and Android, and Lighthouse has no serious findings.

**Lighthouse** (phone, slow 4G): SEO 100, best practices 96, accessibility 77, performance 41. What's left isn't in our code:
- *Accessibility:* three findings about the page Compose generates: headings without a level (browsers then assume 2), a direction on scrolling lists, and `role="generic"` on the canvas.
- *Performance:* the size of the download, and about 2 seconds of starting up.
- *Best practices:* the proxy without CORS headers, until it's deployed (W1).

### Phase W5 · Release

- [ ] **NS terms** cover a public website, and the quota allows for it.
- [x] Make the repo public (or pick another option above), then set Pages' source to **GitHub Actions**.
- [x] A `pages.yml` workflow: test, build, `upload-pages-artifact`, `deploy-pages`. **Started by hand only**, from `main`. It hasn't run yet: GitHub only shows it once it's on `main`. How to start it, and the steps before the first time: [development.md](development.md#publish-the-website).
- [ ] The subdomain (suggested: `reisje.dontsaybojio.com`): verify the domain on GitHub, set it in the Pages settings, and only then add a CNAME record to `delacrixmorgan.github.io`; enforce HTTPS. Location and the service worker need HTTPS.
- [ ] Deploy the proxy. Its code allows every subdomain of `dontsaybojio.com` (`proxy/src/cors.ts`; `github.io` isn't in there), but the deployed one doesn't have that yet.
- [ ] First deploy: check `.wasm` compression, fonts, and a hard reload.
- [x] Update PRIVACY.md (browser storage, location in the browser, GitHub's logs), README, PLAN.md and `development.md`.
- [ ] Once they're live: the site's address and links to the stores in the README.
- [ ] Dutch review of the new texts, together with phase 7's.

**Done when:** the public address works in the supported browsers on a fresh device, and older ones get the "please update" page (built in W4).

---

## Order

W0 → W1 → W2 must go in that order. W3 and W4 can overlap. W5 waits for NS.

W0 touches storage on Android and iOS, so merge it either well before their store release or after it, not in the last week. **A good first stop is after W1:** a real, reliable build to judge before investing in the rest.

## Risks

| Risk | Mitigation |
|---|---|
| The storage change loses routes on phones | Same files and format; upgrade test on both platforms in W0 |
| 5 MB is slow for a glance at the time | HTML loading screen and service worker; later visits load from cache. Measured in W4: 5 seconds on 4G, 26 on slow 4G, once. |
| Safari behaves differently from Chromium | W0 build: Welcome looks right in the Mac's WebKit. In the iOS 27.2 simulator's Safari the page stays white, although the app draws without errors; on 26.5 it looks right. **Open it on a real iPhone early in W1**, before building on it. |
| Saved routes disappear with the browser's data | Persistent storage and installing, and the app says so (W4). There are no accounts, so nothing can be restored. |
| Blocked CORS looks the same as offline | Proxy tests, and one check against the deployed proxy after each deploy |
| Pages turns out too slow or limited | It's only static files on our own domain, so they can move to another host without losing saved routes |
| More traffic on the NS quota | Existing 30 s cache and rate limit; the quota alert from phase 8 |
