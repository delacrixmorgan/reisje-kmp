# Reisje: build plan (Kotlin Multiplatform)

**Goal:** an iOS and Android app that shows, for each saved route (e.g. Zaandam → Amsterdam Centraal), how many minutes until the next trains leave, plus home-screen widgets. Data comes from the NS Reisinformatie API.

**Design:** [DESIGN.md](DESIGN.md) · reference images in [`screenshots/`](screenshots/) · live canvas: [Reisje paper prototypes](https://claude.ai/artifact/6tayL7q9bZGNirKGxkssDL#page-flows) (Approach A).

---

## Product decisions

| Question | Decision | What it means for the build |
|---|---|---|
| Which trains? | **Direct trains only** | Drop every trip with a transfer. A route with no direct trains can't be saved (New favourite says so). |
| Cancelled trains? | **Don't show them** | Filter them out before the countdown. The next running train simply moves up. |
| Languages | **English + Dutch** from v1 | All strings in resources from phase 1 (`values/` + `values-nl/`), app and widgets. The phone's language decides until one is picked in Settings; English is the fallback. |
| Distribution | **Public store release** (App Store + Google Play) | The NS key must never ship in the app: a proxy holds it (phase 0). Check NS API terms, privacy policy and store listings in both languages before release. |

---

## Technical decisions

| Area | Choice | Why |
|---|---|---|
| UI | **Compose Multiplatform**: one UI for iOS and Android | The design uses custom components only, so nothing needs native controls |
| Shared logic | Kotlin in `shared` | API, caching, countdown and "on top" rules are written once |
| Networking | Ktor client + kotlinx.serialization | Standard for KMP |
| Time | kotlinx-datetime, `Europe/Amsterdam` | Countdown maths must be exact around midnight and DST |
| Storage | DataStore (KMP) for favourites and settings; a JSON file cache for departures | Small data; the cache must also be readable by widgets |
| State | androidx Lifecycle ViewModel (KMP) + `StateFlow` | Works in common code |
| Navigation | **Navigation 3** (Compose Multiplatform) | Phase 0: iOS edge-swipe back and Android predictive back both work out of the box |
| DI | Koin | Lightweight, KMP-ready |
| iOS widgets | **WidgetKit (SwiftUI)**, reading a cache shared through an App Group | Compose can't draw widgets. Phase 0: one timeline entry per minute change (no reload budget used; exact design). `Text(timerInterval:)` shows mm:ss, so it was rejected. |
| Android widgets | **Jetpack Glance**, same cache | Standard; the app can pin a widget with `requestPinAppWidget`. Phase 0: minutes recomputed on minute-aligned, non-wakeup alarms |
| Font | Figtree via Compose resources | See DESIGN.md §3 |
| API access | **Proxy** (e.g. a Cloudflare Worker) between the app and NS; the key lives only in the proxy's secrets | Required for a public release; also lets the proxy cache popular routes so thousands of users don't each hit NS |
| Strings | Compose resources (`composeResources/values`, `values-nl`) for the app; Android resources and an iOS String Catalog for widgets | English + Dutch from day one |

### Project layout

```
reisje/
├─ shared/                    # KMP module
│  ├─ commonMain/
│  │  ├─ data/                # NsApi (Ktor), DTOs, StationRepository, DepartureRepository, cache
│  │  ├─ domain/              # Favourite, Departure, Countdown, OnTopSchedule, NearestStation
│  │  ├─ ui/                  # Compose screens, components, theme (ReisjeTheme)
│  │  └─ di/
│  ├─ androidMain/            # location, App Group equivalent (files dir), WorkManager hooks
│  └─ iosMain/                # CoreLocation, App Group container path
├─ androidApp/                # Activity, Glance widgets, WorkManager
├─ iosApp/                    # SwiftUI host, WidgetKit extension (Swift), App Group entitlement
└─ proxy/                     # Cloudflare Worker: holds the NS key, forwards /trips and /stations, short edge cache
```

---

## NS API: what we need

NS base URL: `https://gateway.apiportal.ns.nl/reisinformatie-api/api`. Header: `Ocp-Apim-Subscription-Key`. Requests already set up in `Reisje.paw`.

**The app never calls NS directly.** It calls our proxy, which adds the key and forwards the request.

| Need | NS endpoint (through the proxy) | Notes |
|---|---|---|
| Station search and nearest station | `GET /v2/stations` (`q=`) | Download the full list once, cache it for a week, search locally. Coordinates give the nearest station. Proxy caches it for a day. |
| Next trains on a route | `GET /v3/trips?fromStation=ZD&toStation=ASD` | Keep **direct trips only** (0 transfers) and **drop cancelled trips**. Map each trip to: planned and actual departure, arrival, ride minutes, train type (IC/SPR). Proxy caches each route for about 30 s. |
| Later trains | Same, with `dateTime=` set to the last shown departure | Powers "Show later trains". |
| Language | `lang=nl` or `lang=en` on requests | Matches the app language where NS returns text. |

Field names were verified in phase 0: see `shared/.../data/NsDtos.kt` and docs/phase-0-decisions.md. NS times use a `+0100` offset without a colon.

**API key:** it's currently in `Reisje.paw` in plain text.
- Don't commit that file. Add it to `.gitignore` and get a new key before going public.
- The key lives **only** in the proxy's secrets. The app knows only the proxy URL.
- The proxy limits requests to NS per client (IP address) to protect the NS quota.

---

## Phases

Each phase lists its tasks, then **Done when**, which is how we know it's finished.

### Phase 0 · Foundations and spikes (about 1 week)

- [x] Create the project (Android + iOS, shared UI; iOS project from XcodeGen instead of the wizard). Set up Git, `.gitignore` (including `Reisje.paw` and `local.properties`), and CI building both apps. *CI is written but has not run: no GitHub repo yet.*
- [x] **Proxy:** a Cloudflare Worker (or similar) in `proxy/` with the NS key as a secret. It forwards `/trips` and `/stations` and caches responses briefly. *Runs locally; deploying the dev instance needs `wrangler login` (see `proxy/README.md`).*
- [x] A debug screen that calls `/v3/trips` for ZD → ASD **through the proxy** and prints the parsed result.
- [ ] **NS API terms:** read the NS API portal's terms for public apps (allowed use, attribution, quota). Ask NS for a production quota if needed. *The terms are behind the portal login; see docs/phase-0-decisions.md.*
- [x] **Spike: navigation back gestures.** Check iOS swipe-back and Android predictive back with Compose Multiplatform navigation. If iOS swipe-back isn't built in, choose a fallback (a library, or our own edge-drag handler).
- [x] **Spike: large text.** Confirm that Compose Multiplatform on iOS follows the system text size, and that `sp` scales at the accessibility sizes.
- [x] **Spike: widget countdown.**
  - **iOS:** a WidgetKit widget reading a JSON file in an App Group. (`Text(timerInterval:)` was rejected in phase 0: it shows mm:ss.)
  - **Android:** a Glance widget. Pick one approach and write it down:
    - (a) minutes recomputed on scheduled updates;
    - (b) a `Chronometer` in countdown mode through `AndroidRemoteViews`;
    - (c) show the departure time and update every few minutes.
- [x] **Spike: Figtree tabular figures** render correctly in Compose. If not, choose a numbers fallback.

**Done when:** both apps build in CI, the debug screen shows real ZD → ASD trips through the proxy (no key anywhere in the app), the NS terms allow a public app, and every spike has a written decision.

**Status (2026-12-20):** decisions are in [docs/phase-0-decisions.md](docs/phase-0-decisions.md). Still open: CI's first run (needs a GitHub repo), deploying the proxy, and the NS terms.

### Phase 1 · Design system in code (about 1 week)

- [x] `ReisjeTheme`: colours (light and dark), `FavouriteColor` with `onColor` and `chipLine`, typography (DESIGN.md §3), shapes, spacing.
- [x] Components (DESIGN.md §6):
  - AppBar, RoundIconButton, Primary/Secondary/Destructive pill buttons
  - TrainTypeChip, NameChip
  - CountdownHero, NextTrainsPanel, DepartureRow, SavedRouteRow
  - StationRouteField, ColourPicker, Toggle, DayButtons
  - MoreMenu, BottomDialog, UndoToast, OfflineBanner, Skeleton
- [x] A component gallery screen, in debug builds only, showing every component in light, dark and largest text.
- [x] Large-text rules: minimum heights, the main card stacks at large font scales, the countdown is capped at 1.25×.
- [x] **Strings set-up:** every visible string in `values/strings.xml` (English) and `values-nl/strings.xml` (Dutch) from the first component on, with plurals for "min". No hard-coded text in composables.

**Done when:** the gallery matches `screenshots/06-home.png` and `07a-route.png` piece by piece, in both themes, and passes a largest-text check with no clipping.

**Status (2026-12-20):** done, checked on Android and iOS. Notes, contrast fixes and follow-ups are in [docs/phase-1-notes.md](docs/phase-1-notes.md).

### Phase 2 · Data layer (about 1 week)

- [x] `NsApi` (Ktor, pointing at the proxy): stations, trips. DTOs and mapping to the domain `Departure(departure, arrival, rideMinutes, trainType)`.
- [x] Filters in the mapping: **keep direct trips only** (0 transfers) and **drop cancelled trips**, so nothing downstream ever sees them.
- [x] `StationRepository`: download and cache the full list, local search, nearest station from coordinates.
- [x] `DepartureRepository`:
  - fetch per favourite;
  - an in-memory and file cache that records when each result was fetched;
  - refresh every 60 s while a screen is visible;
  - back-off on errors.
- [x] `Countdown`: minutes until departure using **actual** departure time (fall back to planned); "Now" at 0; drop departed trains; "first train tomorrow" when none are left today.
- [x] `OnTopSchedule`: which favourite gets the main card right now (manual order, overridden by days + time range).
- [x] Unit tests:
  - Countdown: midnight, DST, delays.
  - Filtering: a cancelled train and a trip with a transfer never appear, and the next direct train moves up.
  - OnTopSchedule.

**Done when:** the tests pass, and a fake clock drives the countdown through 08:12 → "Now" → the next train.

**Status (2026-12-20):** done. 57 tests pass on Android and iOS; `CountdownClockTest` drives 08:12 → "Now" → the next train on a fake clock. Rules decided (round down, travel day from 04:00, on-top overlaps, station search and nearest), files and device checks are in [docs/phase-2-notes.md](docs/phase-2-notes.md).

### Phase 3 · Home and Route (about 1–2 weeks)

- [x] **Home** (`06-home.png`):
  - main card for the top favourite, next three trains in the inner panel;
  - "Also saved" rows, floating "New favourite", Edit button. *New favourite and Edit open their screens in phase 4.*
- [x] **Route** (`07a`–`07c`):
  - coloured header with the countdown and the Later list;
  - "Show later trains" (pages with `dateTime`);
  - Reverse (switch to the reverse favourite if it exists, otherwise a temporary reversed view);
  - ··· menu. *Delete works (with Undo on Home); Edit favourite is phase 4, Add as widget phase 6.*
- [x] **States** (`13-home-states.png`): loading skeleton; leaving now ("Now" + next up); offline banner with "Estimated"; no more trains; error.
- [x] Pull to refresh; "Updated …" only when times are more than a minute old.
- [x] Evening behaviour (`08-evening-home.png`): the main card follows OnTopSchedule; the clock label shows the hours.
- [x] Back gestures from phase 0 wired up.

**Done when:** you can open the app at 08:12 and see the right next train for Zaandam → Amsterdam Centraal on both platforms, matching the screenshots.

**Status (2026-12-20):** done, with sample favourites in memory until phase 4. Checked live on the Android emulator and the iOS simulator; the 08:12 case runs on a fake clock in `HomeViewModelTest`. Rules decided (on-top label, offline and error states, "Updated" after 90 s, Later list paging, Reverse), the iOS switch to a UIKit scene for status-bar colours, and what's left are in [docs/phase-3-notes.md](docs/phase-3-notes.md).

### Phase 4 · Managing favourites (about 1 week)

- [x] Replace `InMemoryFavouritesRepository` (phase 3's sample favourites) with favourites stored in DataStore.
- [x] **New favourite** (`04-new-favourite.png`):
  - From (nearest station prefilled when allowed), To with live search, swap; *location arrived in phase 5.*
  - colour, name, "Also save the way back" (creates the reverse favourite in the same colour).
  - Check for direct trains before saving. If a pair has none (e.g. Zaandam → Haarlem), say so: "No direct trains between these stations."
- [x] **Edit mode** (`10-edit-mode.png`): drag to reorder, delete, "Big countdown" badge on the top row.
- [x] **Edit favourite** (`11-edit-favourite.png`): stations, name, colour, "Put on top at set times" (days + range).
- [x] **Delete** (`12-delete-confirm.png`): confirmation dialog, then Undo toast for 5 s. Widgets showing it ask you to pick another route. *Widgets are phase 6.*
- [x] Touch-and-hold menu on favourites; swipe to delete.

**Done when:** you can create, edit, reorder and delete favourites, and they survive an app restart.

**Status (2026-12-20):** done, checked on the Android emulator and the iOS simulator with live NS answers. 102 unit tests pass on both platforms, and the new iOS UI test `testManageFavourites` runs the whole flow, including a restart. Rules decided (the direct-trains check, duplicates, the way back, swipe to delete, the Undo timer) are in [docs/phase-4-notes.md](docs/phase-4-notes.md).

### Phase 5 · First launch (about 3 days)

- [x] **Welcome** (`01-welcome.png`) → **Nearest station** (`02-nearest-station.png`) → **Empty home** (`03-empty-home.png`) → New favourite.
- [x] Location through expect/actual: CoreLocation on iOS, Fused Location on Android.
  - Ask only after "Use my location".
  - Write honest permission strings (`NSLocationWhenInUseUsageDescription`; Android rationale).
- [x] Skip works everywhere; the app is fully usable without location.

**Done when:** a fresh install goes from launch to a saved first favourite in under a minute, with or without location.

**Status (2026-12-20):** done. On the Android emulator a fresh install reached a saved Zaandam → Amsterdam Centraal in 22 s with location ("Nearest" filled in) and 25 s without. The iOS UI tests `testFirstLaunchWithLocation` and `testFirstLaunchWithoutLocation` check the same under a minute. 116 unit tests pass on both platforms. Rules decided (when it shows, any answer moves on, approximate location, what location is used for) are in [docs/phase-5-notes.md](docs/phase-5-notes.md). Open: no way yet to turn location on after skipping.

### Phase 6 · Widgets (about 2 weeks)

- [x] Shared cache: the app writes the next departures per favourite to a JSON file. On iOS it goes in the App Group container; on Android in app storage the widget can read.
- [x] **iOS WidgetKit** (`09-widgets.png`, `16`, `17`):
  - small and medium; Lock Screen circular and rectangular; *inline too.*
  - colour, dark and tinted rendering;
  - countdown with one timeline entry per minute change (phase 0 decision);
  - background refresh within WidgetKit's budget; *the widget fetches through the proxy itself.*
  - deep link to Route.
- [x] **Android Glance**: small and medium, same layout; countdown approach from phase 0; refresh with WorkManager; deep link.
- [x] **Add a widget** (`05a`–`05d`): iOS shows the preview and steps; Android calls `requestPinAppWidget`. Reachable after saving a favourite and from Route's ··· menu.
- [x] Choose a favourite per widget: iOS through widget configuration (App Intents); Android through a configuration activity.

**Done when:** a Zaandam → Amsterdam Centraal widget on both home screens shows the right minutes without opening the app for an hour.

**Status (2026-12-21):** built and checked on the Android emulator and the iOS simulator. 140 shared tests pass on both platforms, plus 18 Swift widget tests and 11 iOS UI tests. One of the UI tests places the widget on the simulator's Home Screen and taps it. *Done when* is met on Android: an hour with the app closed, background refreshes every 15 minutes, every minute right at the end. On iOS it's checked for minutes; the unattended hour (WidgetKit's reload budget) and the Lock Screen need a real iPhone. Rules decided are in [docs/phase-6-notes.md](docs/phase-6-notes.md): the snapshot, two pages of trains, merging, the 30 s Android lead, the route per widget, deleted routes, and Add a widget. So are what's left and one point for you to check: the small iPhone widget drops the train chip to fit "then 12".

### Phase 7 · Accessibility, dark mode, Dutch (about 1 week)

- [ ] Dark theme end to end (`15-dark-mode.png`).
- [ ] Screen reader pass: card sentences, button labels, quiet countdown updates, "Leaving now" announced.
- [ ] Largest text size on every screen (`14-extra-large-text.png`). Reduce motion respected.
- [ ] Dutch review: a native speaker checks every Dutch string (app, widgets, permission texts, store listing). Check every screen and widget at Dutch text lengths.
- [ ] Screen-reader sentences in both languages.

**Done when:** VoiceOver and TalkBack can complete "check my next train" and "add a favourite" in English and Dutch, and no screen clips at the largest text size in either language.

### Phase 8 · Release (about 1 week)

- [ ] App icon (the yellow arrow tile).
- [ ] Store listings in English and Dutch: name, description, screenshots (base them on `screenshots/`, re-captured from the real app).
- [ ] Privacy:
  - a privacy policy page (location used once to find the nearest station, nothing stored or shared);
  - App Store privacy labels and the Play data safety form;
  - permission texts in both languages.
- [ ] Production proxy: production NS key in secrets, monitoring, a quota alert, and a status message in the app if NS is down.
- [ ] Crash reporting with no personal data.
- [ ] Attribution: an "Information from NS" line if the NS terms require it.
- [ ] TestFlight and Play internal testing; fix; submit to both stores.

### Web

The browser version has its own plan, with phases W0 to W5: [docs/web-plan.md](docs/web-plan.md). It shares the proxy, the NS terms and the Dutch review with phases 7 and 8.

---

## Risks

| Risk | Mitigation |
|---|---|
| NS terms don't allow a public app, or the quota is too small | Check in phase 0, before building further; ask NS for a production quota |
| NS API limits or field changes | Proxy edge cache (about 30 s per route); one request per favourite per minute at most while visible; contract tests on DTOs |
| Proxy goes down, so every user loses data | Offline state already designed (`13-home-states.png`); monitoring and alerts on the proxy |
| Android widgets can't tick every minute cheaply | Decide in phase 0; worst case, show the departure time with a coarser countdown |
| iOS back gesture in Compose navigation | Phase 0 spike; budget time for a custom edge-drag handler |
| API key leaking | The key lives only in the proxy; `Reisje.paw` in `.gitignore`; new key before launch |
| Dutch strings don't fit | Strings in resources from phase 1; check Dutch lengths per screen; native-speaker review in phase 7 |
| Text on orange: ink chosen for looks and contrast (5.1:1) | Keep `FavouriteColor.onColor` as the single source of truth |

## References

- https://v2.departures.london/ (visual inspiration)
- https://www.rijdendetreinen.nl/en (the same data, but too much information for this use case)
- NS API portal: https://apiportal.ns.nl/
