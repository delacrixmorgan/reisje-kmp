# Phase 2: data layer

Date: 2026-12-20. Unit tests run on the Android host and the iOS simulator (57 tests, all passing). The repositories were also run on live proxy data on the Android emulator and the iOS 27.2 simulator, through the **Data layer** debug screen.

## Where things are

| What | Where |
|---|---|
| `NsApi` (interface) and `ProxyNsApi` (Ktor, proxy only) | `shared/src/commonMain/kotlin/.../data/NsApi.kt` (was `ProxyApi.kt`) |
| DTOs for trips and stations | `.../data/NsDtos.kt` |
| Direct-only and no-cancelled filter | `.../data/TripMapping.kt` (phase 0, unchanged) |
| `StationRepository`: station list cached for a week, local search, nearest station | `.../data/StationRepository.kt`, with search and distance in `.../domain/Station.kt` |
| `DepartureRepository`: per route, memory and file cache, 60 s refresh while observed, back-off | `.../data/DepartureRepository.kt` |
| Files (atomic writes) | `.../data/FileStore.kt`; folder from `PlatformHooks.dataDirectory` |
| Error kinds (Offline / Server) | `.../data/Errors.kt` |
| `Countdown`, `TravelDay` | `.../domain/Countdown.kt`, `.../domain/TravelDay.kt` |
| `Favourite`, `RouteKey`, `OnTopRule`, `OnTopSchedule` | `.../domain/Favourite.kt`, `.../domain/OnTopSchedule.kt` |
| `TrainCountdown` → `TrainUi` | `toTrainUi()` in `.../ui/components/Train.kt` |
| Koin module | `.../di/AppModule.kt`, started from `App()` |
| Debug screen and ViewModel | `.../ui/debug/DataDebugScreen.kt`, `DataDebugViewModel.kt` |
| Tests | `shared/src/commonTest/.../domain/` and `.../data/`; fakes and fixtures in `.../testing/` |

## Rules decided for this phase

| Rule | Decision |
|---|---|
| Rounding | **Down.** At 08:12:40 a train at 08:20 shows 7. Each number shows for a full minute that starts on the boundary, so exactly 8:00 before departure already shows 7. A tick scheduled on the boundary therefore lands on the change. |
| "Now" | Shown in the last minute before departure, and for one minute after it. Then the train is dropped and the next one moves up. |
| Time used | Actual departure, falling back to planned. Trains are re-sorted by it, so a train delayed past the next one moves behind it. |
| Travel day | **04:00–04:00 Amsterdam time.** Only trains on today's travel day are listed. When none are left, the card shows `NoMoreToday(firstTomorrow)`. At 01:12 the 05:58 is "tomorrow", as in `13-home-states.png`. |
| On top | First in manual order, unless a rule is active. If several rules are active, the highest favourite wins. The end time is exclusive. A range across midnight (22:00–01:00) belongs to the day it starts. Start equal to end means the whole day. No days chosen means never. |
| Stations | All 785 are searchable (direct trains abroad exist). Results come in tiers: exact code, name or synonym; name starts with the query; every query word starts a word; contains. Within a tier: Dutch first, then bigger stations (`stationType`), then A–Z. Accents and punctuation are ignored. |
| Nearest station | Dutch stations only, within **25 km**. Further away gives no suggestion. |
| Station cache | 7 days. If a refresh fails, the old list is used and the download isn't tried again for an hour, so searching offline doesn't wait on the network for every keystroke. |
| Departure refresh | Every **60 s while observed**. When a screen opens, a cache younger than 30 s isn't refetched. Pull-to-refresh (`refresh()`) fetches now and restarts the timer. Two screens on the same route share one loop. |
| Back-off | 15 s, 30 s, 1 min, 2 min, then every 5 min. The last good departures and their fetch time stay, so the offline banner can say "times from 08:10". |
| Language | `lang=nl` on a Dutch phone, `en` otherwise (`appLanguage()`). The proxy drops it, because nothing the app uses from NS is translated and it would split the cache. |
| Later trains | `later(route, after)` sends `dateTime=` as Amsterdam time with offset (`2026-12-21T08:30:00+01:00`, the shape the proxy allows). A page that follows on from the known trains is cached with them (see the next row); any other page isn't. NS's `scrollRequestForwardContext` token is still available if phase 3 prefers it. |
| Clock moved back | A saved time that is still to come has an unknown age, so it counts as expired: the app fetches at once instead of waiting for the clock to catch up. |
| Old files | At start, departure files are deleted for routes that are neither a favourite nor a favourite's way back. |
| Offline depth | NS's first page is only 30–60 minutes of trains. A new page replaces everything up to the last trip in it, cancelled ones included, so a cancelled train never comes back; known trains after that stay. For Home's main card only, a second page is fetched when the known trains end within **45 minutes**, at most every **10 minutes** (`fetchAhead`). At most 24 trains per route. |

## Files

- Android: `filesDir/data/`. iOS: `<App Group container>/data/`, falling back to Application Support if the entitlement is missing. The widgets in phase 6 can read the same folder.
- `stations.json` (114 KB, mapped stations only) and `departures-<FROM>-<TO>.json` per route. Both have a `version` and times in epoch seconds, like `WidgetSnapshot`. A corrupt or old-version file is ignored.

## Checked on devices

- **Android emulator:** live ZD ↔ ASD trains. The 16:00–23:00 rule put "Home" on top at 18:15. A train 5 minutes late counted to its actual time and showed "Now" in its last minute. Zaandam → Haarlem showed no trains (no direct ones). The list refreshed 61 s after the previous fetch (60 s plus request time). The station list loaded in 336 ms on first launch. "ams c" found Amsterdam Centraal, and Zaanstad centre gave Zaandam at 0.9 km. With the proxy port forward removed, all three routes showed **Offline**, kept their trains, and retried 15 s later.
- **iOS simulator:** new UI test `SpikeUITests.testDataLayer`. Live trains load, one favourite is on top, 785 stations load, and "den bosch" finds 's-Hertogenbosch. On the second launch the station list came from the App Group file in 35 ms.

## Left for later phases

- **Phase 3:** a "Now" train is dropped one minute after departure. If a fetch lands in that minute, NS may still list it, which is consistent. Decide in phase 3 whether "Show later trains" uses `dateTime` or NS's scroll token.
- **Phase 4:** `Favourite` isn't persisted yet. DataStore is still to be added.
- **Phase 6:** widgets keep reading `WidgetSnapshot`. The app should write it from `DepartureRepository` results. `cached(route)` reads the cache without the network, for background work.
- The nearest-station limit (25 km) and the travel-day start (04:00) are constants in `domain/`. Change them there if needed.
