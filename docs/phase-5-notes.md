# Phase 5: First launch

Date: 2026-12-20. Checked on the Android emulator and the iOS 27.2 simulator (iPhone 18 Pro) with live NS answers through the local proxy. 116 unit tests pass on both platforms (14 new). All 9 iOS UI tests pass, including the new `testFirstLaunchWithLocation` and `testFirstLaunchWithoutLocation`.

## Where things are

| What | Where |
|---|---|
| Welcome and Nearest station screens | `shared/.../ui/firstlaunch/FirstLaunchScreens.kt` |
| The full empty Home (`03-empty-home.png`) | `.../ui/home/EmptyHome.kt` |
| When the first launch shows, and the work it starts early | `.../presentation/FirstLaunch.kt` |
| Stored setting "first launch done" (`settings.json`) | `.../data/SettingsRepository.kt` |
| Location interface and the permission prompt (expect) | `.../platform/Location.kt` |
| Android: Fused Location and the prompt | `androidMain/.../platform/Location.android.kt` |
| iOS: CoreLocation and the prompt | `iosMain/.../platform/Location.ios.kt` |
| "Nearest" from location (replaces phase 4's `NoNearestStation`) | `.../data/LocationNearestStation.kt` |
| Which station to suggest for a reading and its accuracy | `NearestStation.suggest` in `.../domain/Station.kt` |
| Navigation | `App.kt`: `Screen.Welcome`, `Screen.NearestStation`; the start screen is picked once both stores are read |
| Permission texts | Android: none in the system prompt (see below). iOS: `NSLocationWhenInUseUsageDescription` in `Info.plist`, `en.lproj` and `nl.lproj/InfoPlist.strings` |
| Tests | `commonTest/.../data/LocationNearestStationTest.kt`, `SettingsRepositoryTest.kt`, `.../presentation/FirstLaunchTest.kt`, two new cases in `StationSearchTest.kt`; iOS `testFirstLaunchWithLocation`, `testFirstLaunchWithoutLocation` |

## Rules decided for this phase

| Rule | Decision |
|---|---|
| When the first launch shows | Until the user leaves Nearest station, by any of its three buttons. Stored as `firstLaunchDone` in `settings.json` (DataStore, plain JSON, next to `favourites.json`). An install that already has favourites never sees it, so phase 4 test installs go straight to Home. Quitting halfway shows Welcome again next time. |
| Back | Welcome is the root (Back leaves the app). Back on Nearest station returns to Welcome. Leaving Nearest station replaces the whole stack with Home, so Back from the empty Home doesn't return to the first launch. |
| When location is asked for | Only after "Use my location". Skip and "I'll pick stations myself" never ask, and nothing else in the app asks. |
| Any answer moves on | Allowed, approximate, denied, or "don't ask again" on Android all lead to the empty Home. No second request and no "go to Settings" nag: the app works fully without location. |
| What location is used for | One reading when New favourite opens (and once right after the user allows it, so it's ready in time). It's matched against the station list on the phone. Nothing is stored or sent: the proxy never sees a location. The station found is reused for 2 minutes; a miss isn't, so the next New favourite tries again. |
| Accuracy | About 100 m is enough to tell stations apart, so neither platform switches on GPS. Android uses Fused Location at "balanced" accuracy and accepts a reading up to 2 minutes old. Without Google Play services it falls back to Android's own `LocationManager`. iOS uses `kCLLocationAccuracyHundredMeters`, with the same 2 minutes. Both give up after 10 s. |
| Approximate location | A reading counts as approximate when its accuracy is worse than 200 m (Android "Approximate", iOS with Precise Location off). Then a station is suggested only if no other station could be nearer from anywhere in the accuracy circle: the runner-up must be more than twice the accuracy further away. In Zaandam an approximate reading suggests nothing, because Kogerveld is only 2 km away. In Den Bosch it still suggests 's-Hertogenbosch. A wrong "Nearest" is worse than an empty From. |
| Abroad | As in phase 2: no Dutch station within 25 km means no suggestion. |
| Early work | While Welcome shows, the station list downloads, so the first search is instant. Once location is allowed, the nearest station is looked up straight away. |
| Android prompt | Asks for precise and approximate together, so the user can choose either. Android shows no text of ours in the prompt. The Nearest station screen before it is the rationale ("Your phone asks for permission next."). |
| iOS prompt text | EN: "Reisje uses your location once, to fill in the nearest station when you add a route. It isn't stored or shared." NL: "Reisje gebruikt je locatie één keer, om het dichtstbijzijnde station in te vullen als je een route toevoegt. Je locatie wordt niet bewaard of gedeeld." It matches the privacy policy line planned for phase 8. |
| Welcome in dark mode | Stays yellow with ink text. It's the brand screen, and ink on yellow reads in both themes. Status-bar icons are dark on it. |
| Welcome's example card | The real main card component with example times ("To work", 08:14, 11 min ride, 2 min), on a tilted orange card. It includes the IC chip, which `01-welcome.png` leaves out: the component always shows it. Screen readers skip the card (the times aren't real) and read the headline. |
| Wide screens | The first-launch screens are at most 560 dp wide and centred. The Nearest station picture takes at most 36% of the screen height, so the buttons stay on screen on short, wide screens (checked on an unfolded foldable). |
| Large text | All three screens scroll when the text is too tall. Weighted spacers share out the free height when there is some. Scrolled content stays below the status bar. |
| Step indicator | Two bars, the first one current, as drawn. Read as "Step 1 of 2". |

## Checked on devices

- **Android emulator, live data:** fresh install (`pm clear`) → Welcome → Get started → Nearest station → Use my location → the system prompt (Precise / Approximate) → While using the app → empty Home (`03` design, tips) → Add your first route → **From "Zaandam", "Nearest"**, focus on To → "ams c" + search key → Save → Home with live times and the way back. **22 s from launch to saved**, with scripted taps. Force-stop and relaunch: Home, not Welcome.
- **Without location:** Skip → no prompt, no permission granted (`dumpsys package`), From empty → "zaandam", "ams c" → saved in **25 s**. "Don't allow" also goes on to the empty Home, with no "Nearest".
- **Abroad:** with the emulator at its default location (Mountain View), New favourite starts with an empty From, as it should.
- **Dutch** (per-app language `nl-NL`): all three screens fit, after the picture height fix.
- **Dark mode at 2× text:** Welcome stacks the card; Nearest station and the empty Home scroll and don't clip.
- **iOS simulator:** `testFirstLaunchWithLocation` puts the simulator about 100 m from Zaandam station and resets location permission. It goes Welcome → Nearest station → the system prompt, with our text ("Reisje uses your location once, …") → Allow While Using App → empty Home → New favourite with "Zaandam · Nearest" → "ams c" → saved. It asserts under 60 s; the whole test took 32 s. A relaunch then opens on Home. `testFirstLaunchWithoutLocation` (Skip, no prompt, both stations by hand) took 26 s. Screenshots are attached to the test result.

The emulator needed a mock location (`cmd location providers set-test-provider-location`) to stand in Zaandam. `adb emu geo fix` only reaches the GPS provider, and the app deliberately doesn't switch GPS on.

## Fixed along the way

- On the wide emulator screen the Nearest station picture overflowed under the title: its aspect ratio and height cap disagreed. It now works out its height from the width and the cap.
- Scrolled first-launch content drew under the status bar ("Skip" over the signal icons).

## Changes to existing code

- `PlatformHooks` takes `location` and, for UI tests in debug builds, `launchFlags`: `-reisjeFirstLaunch` starts as a fresh install, `-reisjeSkipFirstLaunch` goes straight to Home. iOS reads them from the launch arguments. On Android: `adb shell am start -n com.dontsaybojio.reisje.android/.MainActivity --esa reisje -reisjeFirstLaunch`.
- All iOS UI tests launch with `-reisjeSkipFirstLaunch`, so a fresh simulator doesn't stop them on Welcome.
- Debug menu: **Replay first launch** (keeps favourites).
- New components and styles: `PillStyle.Ink`, `PlainTextButton`, `LogoTile(onYellow)`, type styles `display`, `titleXL`, `bodySmall`.
- New dependencies, Android only: `play-services-location` 21.4.0, `kotlinx-coroutines-play-services`, and `activity-compose` in `shared` (for the permission launcher). Manifest: `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`.
- Run `xcodegen` after pulling: the project now includes the `InfoPlist.strings` files.

## Not done, or left for later phases

- **No way to turn location on later.** Someone who skipped (or said no) never gets "Nearest", unless they allow location in the phone's Settings; New favourite then uses it. A "Use my location" row in the station search would be the place for it, but it isn't in the designs. Decide before release.
- **"Any route can sit on your home screen as a widget"** (empty Home tip) becomes true in phase 6.
- **Screen readers (phase 7):** the first-launch screens have headings and a step label, and the example pictures are skipped. Not yet tried with VoiceOver or TalkBack.
- **Dutch** strings for this phase are a first pass for the phase 7 review, including the iOS permission text.
- **Privacy (phase 8):** the privacy policy, App Store privacy label and Play data-safety form should say: approximate or precise location, used on the device only, once per new route, not collected.
