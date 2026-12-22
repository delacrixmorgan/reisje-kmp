# Phase 3: Home and Route

Date: 2026-12-20. Checked on the Android emulator and the iOS 27.2 simulator (iPhone 18 Pro) with live trains through the local proxy. 78 unit tests pass on both platforms (21 new), and the 6 iOS UI tests pass, including a new Home → Route test.

## Where things are

| What | Where |
|---|---|
| Card states and their rules (pure, unit-tested) | `shared/.../presentation/CardState.kt` |
| Home: what it shows, and when it changes by itself | `.../presentation/HomeContent.kt`, `HomeViewModel.kt` |
| Route: header, Later list, later pages, Reverse | `.../presentation/RouteContent.kt`, `RouteViewModel.kt` |
| Delete, then Undo (app-wide, so Route's delete is undone on Home) | `.../presentation/UndoDelete.kt` |
| Favourites (in memory, with sample favourites until phase 4) | `.../data/FavouritesRepository.kt` |
| Screens | `.../ui/home/HomeScreen.kt`, `.../ui/route/RouteScreen.kt`, shared state text in `.../ui/StateUi.kt` |
| New components | `MessageHero`, `NextUpPanel`, `OnTopLabel` (`Countdown.kt`), `PullToRefreshBox` (`PullToRefresh.kt`), `DepartureListSkeleton` |
| Status bar icons per screen | `.../platform/SystemBars.kt` (expect), Android and iOS actuals; iOS root view controller `iosMain/.../ReisjeRootViewController.kt` |
| Navigation | `App.kt`: Home is the start screen; `Screen.Route(favouriteId, reversed)` |
| Tests | `commonTest/.../presentation/HomeContentTest.kt`, `RouteContentTest.kt`, `HomeViewModelTest.kt` |

The component gallery has a new **Card states (13)** section with every state at the screenshots' sample times.

## Rules decided for this phase

| Rule | Decision |
|---|---|
| Favourites | **Sample favourites in memory** until phase 4 brings New favourite, Edit and DataStore: To work (ZD → ASD, blue), Home (ASD → ZD, orange, on top 16:00–20:00 every day), Airport (ZD → SHL, green). A delete lasts until the app restarts. |
| "On top" label | Shown only when a rule moved the favourite **above the first one** in the manual order (`08-evening-home.png`). A favourite that is first anyway shows no label (`06-home.png`). Start equal to end reads "On top today". |
| Loading | Skeletons until a route's first answer. An old cache whose trains have all left also shows the skeleton, because the refresh on open is already running. |
| Leaving now | At 0 min the card says "Now", the ride line says "Leaving", and the panel shows only the next train ("next up", on a solid surface). A minute after departure the next train slides up (crossfade and slide, none with reduced motion). |
| Offline / server error with times | The cards keep counting down from the last good times: "Estimated" badge, "may have changed" instead of the ride time, and no inner panel (as in `13`). One banner above the main card, dated by the **oldest** fetch on screen. A server error says "Can't update · times from 08:10". |
| Error without times | The card says "No connection" or "Times unavailable" with a Retry button on the card. No banner. |
| No direct trains | NS answered but listed no direct trains: "No direct trains right now". Saved rows show the state as a quiet line instead of the train. |
| No more trains | "No more trains tonight", "First train tomorrow · 14 min ride" and the time large on the right. The text wraps beside the time and only stacks below it when even its longest word doesn't fit. |
| "Updated 08:10" | Under the main card (and Route's list) when the times are **more than 90 s old** and there's no banner. The regular refresh lands at 60 s plus the request time, so a 60 s threshold would flash on every refresh. It shows when a refresh is late, or the app opens on an old cache. |
| Pull to refresh | Our own component (no Material dependency): pull 72 dp past the top and let go. Refreshes every route on Home, or the one route on Route. The spinner stays at least 0.6 s so a fast answer doesn't flicker. Screen readers get a "Refresh" action. Retry on the banner or a card does the same. |
| Later list | Route shows **6** trains after the one in its header (`07a`). "Show later trains" expands the list and fetches one page with `dateTime=` set to the last known train. The button stays pinned with the same label and fetches another page on each tap (changed later: `07c` had it read "Show fewer trains"). A page that adds nothing says "No later direct trains found". `dateTime` was chosen over NS's scroll token: it needs no state from an earlier response and the proxy already allows it. |
| Reverse | Goes to the favourite for the way back if there is one (To work ↔ Home). Otherwise it opens a **temporary reversed view**: same colour, no name, no ··· menu. Reverse from there returns to the favourite. Reverse replaces the screen, so Back always goes to Home. |
| Delete on Route | ··· → Delete → confirmation → back to Home with "To work deleted · Undo" for 5 s. The New favourite button hides while the toast shows. |
| Status bar | Light icons over blue, green and ink headers and in dark theme; dark icons over orange (ink text) and on the light background. |
| Debug screens | Home is now the start screen. In debug builds, touch and hold the logo for the developer menu. Release builds have no way in. |

## Platform changes

- **iOS now uses a UIKit scene lifecycle** (`AppDelegate.swift`, `SceneDelegate.swift`, `UIApplicationSceneManifest` in Info.plist) instead of SwiftUI's `App`. The window's root is `ReisjeRootViewController` (Kotlin), which hosts Compose as a child and sets the status bar style. Compose Multiplatform 1.13 deprecated its own status-bar delegate in favour of a parent view controller, and a SwiftUI host doesn't pass a child's style through. Run `xcodegen` after pulling (the project file is regenerated and committed).
- **New dependency:** `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` 2.11.0, so each Route screen gets its own ViewModel that is cleared when the screen leaves the back stack.

## Checked on devices

- **Android emulator, live data at 18:54:** Home on top with "On top 16:00–20:00" and its next trains; To work and Airport in Also saved. Route for Home with 3 later trains; "Show later trains" fetched a page (19:43 to 20:13, "1 h 14 min" past the hour). Reverse went to To work, which was leaving: "Now" and "Leaving". Light status-bar icons on blue, dark on orange. ··· → Delete → dialog → Home with the Undo toast; Undo put the favourite back. With the proxy unplugged (`adb reverse --remove`), a pull to refresh showed the spinner, then the offline banner, "Estimated" and "may have changed". Retry brought everything back. At 2× text the cards stack and nothing clips.
- **iOS simulator:** UI test `testHomeAndRoute` (Home with a live countdown → Route → Show later trains → Reverse → swipe back to Home). The screenshots show white status-bar icons on the blue header. All 6 UI tests pass, with the debug menu now behind a long press on the logo.
- **Done when, "open the app at 08:12":** covered by `HomeViewModelTest`. On a fake clock at 08:12 with NS's real response shape, Home shows Zaandam → Amsterdam Centraal with the 08:19 Sprinter in 6 min (the cancelled 08:14 and the 08:16 with a transfer are dropped), then "Now" at 08:18 with the 08:23 next up. On devices it was checked live in the evening, not at 08:12.

## Not done, or left for later phases

- **Buttons that lead to later phases do nothing yet:** New favourite and Edit (phase 4), Edit favourite in the ··· menu (phase 4), Add as widget (phase 6).
- **iOS swipe-back preview:** phase 0 asked whether the edge swipe shows the previous screen while dragging. The swipe works (UI test), but XCUITest can't pause mid-drag, so check it by hand on a device. If it only pops at the end, add an iOS `NavDisplay` transition.
- **Screen readers (phase 7):** the state cards have sentences ("No more trains tonight. First train tomorrow · 14 min ride, 05:58."), but "estimated" isn't spoken yet, and the Undo toast isn't announced as an action.
- **Dutch** strings for the new states are a first pass, for the phase 7 review.
- The Later list's page trains aren't refreshed (only the first page is), also when they come from the cache. Their delays can go stale until the first page reaches them, or Home fetches ahead.
