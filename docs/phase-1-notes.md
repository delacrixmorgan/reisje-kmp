# Phase 1: design system in code

Date: 2026-12-20. Checked on the Android emulator (set to a 411 dp-wide phone screen) and the iOS 27.2 simulator (iPhone 18 Pro), in light, dark, 2× text and Dutch.

## Where things are

| What | Where |
|---|---|
| Theme: colours, `FavouriteColor`, type, spacing, shapes, shadows, `cappedSp`, `isLargeText`, reduce motion | `shared/src/commonMain/kotlin/.../ui/theme/` |
| Components | `.../ui/components/`: `Basics` (Text, Icon, Divider), `Buttons`, `Chips`, `Bars`, `Countdown`, `Rows`, `FormControls`, `Overlays`, `Skeleton`, `Train` (`TrainUi` + formatting) |
| Icons (14, stroke, 24 grid) | `composeResources/drawable/ic_*.xml` |
| Strings, English and Dutch | `composeResources/values/strings.xml`, `values-nl/strings.xml` (same keys; plurals for "min", ride time and screen-reader sentences) |
| Component gallery, debug builds only | `.../ui/gallery/`, opened from **Components** on the debug menu |
| Contrast check | `shared/src/commonTest/.../ui/theme/ContrastTest.kt`, runs on Android and iOS |

The gallery's **Home (06)** and **Route (07a)** buttons open full-screen mock-ups assembled only from components. They use the screenshots' sample times, so they can be compared side by side. In the Route mock-up, the ··· menu → Delete → dialog → Undo toast flow works. The gallery can force light or dark and a text scale of 1×, 1.3×, 1.5× or 2×.

## Checked against the screenshots

Measured in dp against `06-home.png` and `07a-route.png`: card padding, chip and route positions, countdown size and baseline, inner panel (40 dp rows), saved-route rows (76 dp), Later rows (53 dp), app bar, buttons and menu position all agree within 1–2 dp. Dark mode was compared with `15-dark-mode.png` and large text with `14-extra-large-text.png`. Nothing clips at 2× on any gallery section.

## Decisions and deviations from DESIGN.md

DESIGN.md has been updated to match. **The canvas still shows the old values**, so update it if it should stay the source of truth.

1. **Contrast fixes found by `ContrastTest`:**
   - Orange's inner panel stays **white @ 16% in dark mode**. Black @ 18% under ink text gave 3.5:1.
   - Green's name chip and inner panel use **white @ 12%** instead of 20% / 16%. White text was at 4.1:1 and 4.4:1.
   - In dark mode, colour-picker rings and the route line use each colour's **dark accent**. Blue and green fills were below 3:1 on the dark background.
   - One accepted exception: the orange selection ring on the light background is 2.84:1 (UI needs 3:1). The selected swatch is also bigger, and it is announced as selected.
2. **Dark tokens the design didn't list** were chosen and pass the test: `destructiveText` #FF8F84, `toast` #3A3C3B (#202221 vanished on the dark background), `textBody` #C9CBCA, `iconMuted` #7A7E7C, `controlOff` #4A4D4B, `dashedBorder` #5A5D5B, `destructiveTint` #4A2522.
3. **Two styles for Route's list:** the screenshot uses smaller type there than in the main card's panel. These are `listTime` 16/20 800 and `listDetail` 14/18 500. The train chip is 11/14 with padding in sp, so it keeps its shape at large text.
4. **Countdown box:** the big number's box is trimmed to its figures (cap top to baseline). Otherwise a 104 sp line box adds about 26 dp of empty space above the digits, and the amount differs per platform.
5. **Large text:** cards stack and rows go two-line from font scale **1.3**. The main card also stacks whenever the time column wouldn't fit next to the countdown, e.g. "1 h 12 min" or "Now". At large text the inner panel shows 2 trains instead of 3, as in `14`. Saved-route rows move the minutes to the top line.
6. **Day buttons** are 40 dp tall visually, inside a 44 dp tap target (DESIGN §9).
7. **Gallery text scale** is applied linearly. On Android 14+ that is slightly harsher than the system's own nonlinear scaling, so it's a worst case.

## Left for later phases

- **Status bar colour per screen (phase 3):** on the coloured Route header, the status bar icons stay dark on Android. Compose Multiplatform has no common API for this, so each screen needs a small expect/actual.
- **Floating buttons over lists (phase 3):** reserve the button's measured height at the end of the scroll content. The mock-ups use a fixed padding, which is tight at 2×.
- **Screen readers (phase 7):** `BottomDialog` is drawn inside the screen. It handles back and the scrim tap, but doesn't yet stop focus from reaching the screen behind it. Cards already read as one sentence, and only "leaving now" is announced.
- **Reduce motion** is read when the app starts. Changing it while the app is open takes effect on the next launch.
- **Dutch wording** is a first pass ("Ook bewaard", "11 min rit", "Toch bewaren", …), for the native-speaker review in phase 7.
- `TrainUi` is the components' input. Phase 2's `Countdown` should produce it from `Departure`.
