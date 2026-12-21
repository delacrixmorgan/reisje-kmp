# Phase 6: Widgets

Date: 2026-12-21. Checked on the Android emulator (Pixel 10 Pro Fold image) and the iOS 27.2 simulator (iPhone 18 Pro), with live NS answers through the local proxy. 140 shared unit tests pass on both platforms (24 new), and 18 new Swift unit tests pass for the widget extension. All 11 iOS UI tests pass, including the new `testAddWidgetAndWidgetLink` and `HomeScreenWidgetUITests.testWidgetOnHomeScreen`, which puts the widget on the simulator's Home Screen. Android lint has no errors.

## Where things are

| What | Where |
|---|---|
| The snapshot file both widgets read (version 2) | `shared/.../domain/WidgetSnapshot.kt`; Swift copy `iosApp/ReisjeWidget/Model/WidgetSnapshot.swift` |
| What a widget shows at a moment (countdown, "then 7, 11", ring, merging) | `.../domain/WidgetContent.kt`; Swift copy `ReisjeWidget/Model/WidgetContent.swift` |
| Keeping the snapshot up to date; the background refresh | `.../data/WidgetSync.kt` (started by `initKoin`) |
| Widget colours, light and dark | `FavouriteColor.widgetColors` in `.../ui/theme/ReisjeColors.kt`; checked by `ContrastTest.widgetTextMeetsAA` |
| Add a widget, and the preview components | `.../ui/widget/AddWidgetScreen.kt`, `WidgetPreviews.kt`, `.../presentation/AddWidgetViewModel.kt` |
| Android's route picker for a widget | `.../ui/widget/ChooseRouteScreen.kt`, hosted by `androidApp/.../widget/RouteWidgetConfigActivity.kt` |
| Links into the app | `.../platform/DeepLinks.kt`; `MainActivity` (Android), `SceneDelegate.swift` (iOS) |
| Android widget (Glance), receivers, minute ticks, WorkManager, pinning | `androidApp/.../widget/`: `RouteWidget.kt`, `WidgetTicker.kt`, `WidgetRefreshWorker.kt`, `RouteWidgets.kt`, `AndroidWidgetBridge.kt` |
| Android widget resources | `res/xml/route_widget_{small,medium}_info.xml`, `res/layout/widget_preview_*.xml`, `res/drawable{,-night}/widget_chip_*.xml`, widget strings in `res/values{,-nl}/strings.xml` |
| iOS widget (WidgetKit + App Intents) | `iosApp/ReisjeWidget/RouteWidget.swift`, `Views/RouteWidgetView.swift`, `Model/TripFetcher.swift`, `Model/WidgetData.swift`, `Localizable.xcstrings`, `Fonts/` |
| Tests | `commonTest/.../domain/WidgetContentTest.kt`, `.../data/WidgetSyncTest.kt`, `.../platform/DeepLinksTest.kt`, `ContrastTest.widgetTextMeetsAA`; `iosApp/ReisjeWidgetTests/`; iOS UI tests `testAddWidgetAndWidgetLink`, `testWidgetSnapshotIsWrittenToAppGroup`, `HomeScreenWidgetUITests.testWidgetOnHomeScreen` |

## How the data flows

1. **The app** writes `widget-snapshot.json` into its data folder: app storage on Android, `<App Group>/data/` on iOS. It lists every favourite in the user's order, with its compact station names, colour, station codes, when its trains were fetched, and the direct, running trains still to come.
2. `WidgetSync` rewrites it whenever the favourites change (new, edited, reordered, deleted, undone) or a route's trains are fetched, then asks the host to redraw: `WidgetCenter.reloadAllTimelines()` on iOS (free while the app is in front), a Glance update on Android. Nothing is written when nothing changed.
3. **Without the app**, the widgets fetch for themselves, always through the proxy. Each fetch takes NS's first page plus a second page from its last train. That's **about an hour of trains**; one page is only about half an hour.
   - Android: WorkManager, every 15 minutes while a widget exists (its shortest period, network required), and once straight after a widget is added or pointed at another route. It runs the shared code (`WidgetSync.refresh`) for the routes on the home screen.
   - iOS: the widget extension fetches in its timeline provider when the known trains are over 10 minutes old or cover less than 45 minutes ahead, and never within 10 minutes of its own last fetch (the app reloads the widget each time it writes the snapshot). It keeps its own results in `<App Group>/data/widget-fetched.json`, so it never writes the app's file.
4. **Merging:** when two lists of the same route meet (the app's first page and an earlier second page, or the app's snapshot and the widget's own fetch), the newer one is the truth for the time it covers, and the older one only adds trains after it (`WidgetCountdown.merge`, the same in Swift). An empty newer answer ("no direct trains") wins outright. Trains that have left are dropped when the file is written.

## Rules decided for this phase

| Rule | Decision |
|---|---|
| Which route a widget shows | The one picked for it. On iOS that's the widget's Edit menu (App Intents, "Route"); on Android it's the route picker, which the launcher opens when the widget is placed from its widget list and from "Widget settings". Pinned from Add a widget, it shows the favourite it was added for, and the picker doesn't open. Unset (iOS before editing): the first favourite. |
| A deleted favourite | Its widgets show "Route deleted" with how to pick another: on Android a tap opens the route picker; on iOS "Touch and hold, then Edit Widget". Undo within the 5 s brings the widget back as it was. The delete dialog now says "any widget showing it asks for another route". |
| No favourites, or no snapshot yet | "No routes yet · Tap to add one in Reisje" / "No times yet · Open Reisje to update the times". A tap opens the app. |
| Tap | `reisje://route/<favourite id>` opens that Route on top of Home, so Back goes Home. An unknown id, or a widget without a route, opens Home. Links that arrive during the first launch are ignored (no widget can exist yet). |
| Countdown on iOS | As decided in phase 0: one timeline entry for every moment a shown number changes, up to 2 hours ahead (`WidgetCountdown.entryDates`, from the same rules as the app: round down, "Now" for a minute after departure, the travel day from 04:00). The timeline asks for a reload every 15 minutes, or 10 minutes before the known trains run out. WidgetKit decides the real schedule; how often it actually reloads is still to be checked on a real iPhone. |
| Countdown on Android | As decided in phase 0: minute-aligned, non-wakeup alarms, now **counting from 30 s ahead** (`WidgetTicker.LEAD`). On the emulator, with the screen on, ticks landed 18–33 s late (7 ticks), so the widget almost never shows a minute too many. The cost: for up to 30 s of each minute it shows one minute fewer than the app. With the screen off nothing ticks; the overdue tick fires when the screen comes on. Ticks stop when no train is left or no widget exists. |
| Small and medium on Android | One Glance widget with two entries in the widget list: "Next train" (2 × 2) and "Next trains" (4 × 2). The layout follows the widget's width: from 250 dp it uses the medium layout, so a small one stretched wide becomes medium. |
| Colours | From `FavouriteColor.widgetColors`, for the preview, Glance and SwiftUI alike: light fills the widget with the favourite colour; dark uses `#2C2E2D` with the favourite colour on the number only, and the route and "then" in grey. iOS's tinted Home Screen is drawn from the dark layout, with the number marked as the accent. |
| Type | iOS bundles Figtree in the extension (tabular figures for times and minutes, fixed sizes). Glance can't load fonts: Android widgets use the system font, Roboto Black for the number, so they look slightly different from the app and iOS. |
| "then 7, 11" (DESIGN.md §8 known issue) | Shared rule: two numbers only when they have at most three digits between them ("then 7, 11", but "then 13"), and none an hour or more away. iPhone small widgets are narrower than the 170 mock-up (about 114 pt of content on an iPhone 18 Pro), so iOS also steps down to fit: the second number goes first, then the train-type chip, then the "then" text. **Please check:** on that phone the small widget reads "09:49 then 12" without the chip. |
| Sizes on iOS | Small, medium, and on the Lock Screen circular, rectangular and inline. Inline ("08:14 · in 2 min" above the clock) is the line in `09-widgets.png`'s mock-up; it isn't in DESIGN.md's table but costs nothing. The circular ring fills over the last 30 minutes. |
| Add a widget | After saving a New favourite it takes New favourite's place (with "… is saved."), and Done goes back to where New favourite was opened. It also opens from Route's ··· menu and Home's touch-and-hold menu. The iPhone / Android chips in `05a`–`05d` are left out: the app shows the phone it runs on. iOS: Small · Medium · Lock Screen, the steps, Done. Android: Small · Medium, "Add to home screen" (`requestPinAppWidget`, the phone's own dialog). Once the widget is placed the screen closes, like Done; cancelling the dialog leaves it open. On a launcher that can't pin, it shows the manual steps and Done. |
| The preview | The favourite's own trains, ticking like the widget; sample trains (2, 7, 11, 17 min, with a note) until its trains have loaded. It's a picture of the widget at its real size: its text doesn't grow with the app's text size, and a medium widget is scaled down to fit a narrow phone. Screen readers hear "Preview of the widget." plus the main card's sentence. |
| Widget text | Android widgets use `androidApp/res` strings, and iOS uses the extension's String Catalog (`Localizable.xcstrings`); Glance and WidgetKit can't read Compose resources. English and Dutch ("dan 7, 11", "Nu", "over 2 min"). Screen readers get one sentence per widget, as on the main card. |

## Checked on devices

- **Android emulator:**
  - Save a first favourite, then Add a widget with "is saved.".
  - The Small and Medium previews with live trains.
  - Add to home screen: the launcher's dialog shows our preview layout, and the widget appears with live times, no route picker.
  - A second widget for the way back, from Home's touch-and-hold menu.
  - Delete that favourite: its widget turns to "Route deleted", a tap opens the route picker, and picking Zaandam → Amsterdam C. redraws it at once.
  - Dark mode.
  - Ticks for 7 minutes (above).
  - After the pin, WorkManager fetched the second page: Zaandam → Amsterdam C. went to 09:55, about 50 minutes ahead.
  - A widget tap opens Route, and Back goes Home.
- **iOS simulator:** `HomeScreenWidgetUITests.testWidgetOnHomeScreen` drives SpringBoard:
  1. Edit, then Add Widget, then search "Reisje", then small, and again for medium.
  2. It checks both widgets' screen-reader sentences, photographs them, and photographs them again a minute later (9 → 8 min).
  3. It taps a widget (To work's Route opens), then removes the widgets.
  - Run once in light mode and once in dark. Screenshots are attached to the test result.
  - It takes about 4–7 minutes. SpringBoard's labels change between iOS versions, so check this test first after an iOS update.
- **"Done when", Android:** an hour with Reisje closed (process killed, emulator left alone), checked every 10 minutes:
  - WorkManager fetched on its own at 09:52, 10:07, 10:22 and 10:37, every 15 minutes. It always had trains 40–60 minutes ahead, and it picked up a delay (10:39 → 10:41).
  - At 10:07:36 the medium Zaandam → Amsterdam C. widget read "Now · 11 · 17 · 27 min". At 10:47:43, an hour after the app was closed, it read 10:49 "1 min" · 7 · 20 · 31 min. Every number matched the real time.
  - The emulator's screen stayed on, so the screen-off case rests on the phase 0 measurement: no ticks while off, then the overdue one at wake.
- **"Done when", iOS:** checked for minutes, not the hour (see "Not done").
  - In the simulator the widget kept counting down from its timeline. It also fetched through the proxy itself: its `widget-fetched.json` held two pages, 09:49 to 10:49, fetched at 09:51.
  - Whether WidgetKit keeps reloading it for a full hour unattended needs a real iPhone; the simulator doesn't apply the reload budget the way a phone does.

## Fixed along the way

- Android's widget-list preview showed "Couldn't add widget": a plain `<View>` isn't allowed in a widget layout. Spacers are `FrameLayout`s now.
- The small widget's bottom row overflowed on both platforms; see the "then" rule above.
- The snapshot listed a delayed train before an earlier one; it's sorted by departure now.
- The in-app preview cut "then 13" short beside an SPR chip; it now picks the first version that fits, as the iOS widget does.
- While the app was open, every snapshot write reloaded the iOS widget, and each reload would have fetched again. The widget now fetches at most every 10 minutes.
- Android lint: `app_name` is marked untranslatable (its missing Dutch copy was an error before this phase), and the widget-list previews use the "min" and "then" strings.

## Changes to existing code

- `PlatformHooks` is a data class with `isIos`. `WidgetBridge` is now `reloadWidgets()`, `canPinWidgets` and `requestPinWidget(favouriteId, size)`; the shared code writes the snapshot itself. `NoWidgets` is a do-nothing bridge.
- Android starts the shared graph in `ReisjeApplication` (widgets, their picker and WorkManager need it without the activity). `MainActivity` is `singleTop` and passes link intents on.
- `DepartureRepository.fetched`: each route as it's fetched, for `WidgetSync`.
- `FavouriteFormViewModel.savedFavouriteId`, for Add a widget after saving.
- The phase 0 widget spike is gone (`CountdownWidget`, `CountdownTicker`, the "Reisje countdown (spike)" widgets). The debug Trips screen's widget buttons are now **Refresh widgets** (fetch every favourite, write the snapshot, show what was written).
- iOS: the app registers the `reisje` URL scheme. The widget's `Info.plist` has the proxy URL and Figtree. There's a new `ReisjeWidgetTests` target (the extension's model code, without a host app), and CI runs it. Run `xcodegen` after pulling.
- Android: `kotlinx-datetime` and `koin-core` added to `androidApp` (the widget code uses the shared rules and graph).
- Gallery: a "Widgets (09)" section.

## Not done, or left for later phases

- **A real iPhone** (as in phase 0): how often WidgetKit reloads a timeline that asks for 15 minutes, and whether minute entries land on time on the Lock Screen. The Lock Screen widgets build, and their in-app preview is checked, but they weren't placed in the simulator (its Lock Screen editor wasn't scripted). The tinted Home Screen wasn't tried either; the widget marks the number as its accent and uses the dark layout there.
- **A real Android phone:** repeat the tick measurement (phase 0 follow-up 3). Exact alarms (follow-up 2) weren't added: the 30 s lead covered every tick measured except one, which was 3 s past it.
- **Android widget previews on Android 15+** could use Glance's generated previews (`setWidgetPreviews`) instead of the static layouts.
- **Screen readers (phase 7):** each widget reads as one sentence; not yet tried with VoiceOver or TalkBack. Widgets use fixed text sizes; check them at the largest text sizes in phase 7.
- **Dutch** widget strings are a first pass for the phase 7 review.
- **The NS quota (phase 8):** each widget refresh is two requests per route: every 15 minutes on Android while a widget exists, and at most every 15 minutes on iOS. The proxy's 30 s cache helps only when several people refresh the same route at once. Include this in the request to NS.
