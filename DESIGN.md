# Reisje design language

The design language of Reisje, as set up in the [design canvas](https://claude.ai/artifact/6tayL7q9bZGNirKGxkssDL#page-flows) ("Approach A · Flows" page). Every screen it describes has a reference image in [`screenshots/`](screenshots/). If this file and the canvas disagree, the canvas is the source of truth: update this file.

Reisje is a Kotlin Multiplatform app with one shared Compose UI for iOS and Android. Apple's Human Interface Guidelines (HIG) shape the UX: tap targets, hierarchy, large text, accessibility. The components are our own, not iOS-native or Material ones, so both platforms look the same.

---

## 1. Principles

1. **The countdown is the primary information.** "How many minutes until my train leaves" is the reason the app exists. It is always the biggest, boldest thing in its group, and it **always sits on the right**.
2. **One reading order everywhere:** departure time → ride time → train type … **minutes (right-aligned)**. The main card, departure rows, saved routes and widgets all follow it.
3. **One loud thing per screen.** Home's loud thing is the coloured main card; Route's is the coloured header. Everything else stays quiet: white cards on a warm grey background.
4. **Colour means one thing.**
   - Each **favourite colour** identifies a route.
   - **Yellow** means "an action you can take" (and the logo).
   - **Train type is never colour-coded.**
5. **Minimal information.** No platforms, no delay labels, no crowding info. Use real-time departure times for the countdown, but don't show the delay itself. **Only direct trains** appear, and **cancelled trains are never shown**: the next running train simply moves up.

---

## 2. Colour

### 2.1 Palette

| Token | Hex | Role |
|---|---|---|
| `orange` | `#F26522` | Favourite colour. Text on it is **ink**. |
| `yellow` | `#FFC80B` | Primary actions, logo tile, toggle "on". Text on it is ink (10.3:1). |
| `green` | `#00712A` | Favourite colour. Text on it is white (6.2:1). |
| `blue` | `#005599` | Favourite colour; the default for the first favourite. Text on it is white (7.6:1). |
| `ink` | `#202221` | All primary text; also a favourite colour (white text, 16:1). |

### 2.2 Light theme

| Token | Hex | Used for |
|---|---|---|
| `background` | `#F5F3EE` | Screen background (warm grey) |
| `surface` | `#FFFFFF` | Cards, rows, lists, round buttons on the background |
| `separator` | `#EEECE6` | Row dividers inside cards; skeleton bars |
| `textPrimary` | `#202221` | Titles, times, minutes (14.4:1 on background) |
| `textSecondary` | `#5F6361` | Labels, ride times, captions (6.1:1 on white, 5.5:1 on background) |
| `textBody` | `#404442` | Longer descriptive copy (onboarding, empty states) |
| `iconMuted` | `#A8ABA9` | Chevrons, reorder handles (non-text only) |
| `controlOff` | `#DAD7CF` | Toggle track when off |
| `dashedBorder` | `#B9B5AB` | "New favourite" placeholder tile |
| `chipLine` | `#C9CBCA` | Train-type chip outline on white |
| `destructive` | `#B42318` | Delete button and menu item; white text on it |
| `destructiveTint` | `#FDECEA` | Background behind a destructive icon (unused since Edit mode deletes by swipe) |
| `scrim` | `#202221` @ 55% | Behind dialogs |
| `toast` | `#202221` | Undo toast and offline banner background |

### 2.3 Dark theme

The app follows the phone's appearance setting, unless Light or Dark is picked in Settings. Widgets always follow the phone, like everything around them on the home screen. Favourite colours stay the same; backgrounds and surfaces go dark.

| Token | Hex | Notes |
|---|---|---|
| `background` | `#18191A` | |
| `surface` | `#2C2E2D` | |
| `separator` | `#3A3C3B` | |
| `textPrimary` | `#F2F1EC` | 12.1:1 on surface |
| `textSecondary` | `#A8ABA9` | 5.9:1 on surface |
| `chipLine` / chip text | `#5A5D5B` / `#C9CBCA` | |
| Inner panel on the main card | `#000000` @ 18% | Instead of white @ 16%. **Orange keeps white @ 16%**: black under ink text drops to 3.5:1 |
| `destructiveText` | `#FF8F84` | Delete text and icons on dark surfaces (6.2:1); the Delete button fill stays `#B42318` |
| `toast` | `#3A3C3B` | Lifted so the toast and banner show on the dark background |
| `textBody` / `iconMuted` / `controlOff` / `dashedBorder` / `destructiveTint` | `#C9CBCA` / `#7A7E7C` / `#4A4D4B` / `#5A5D5B` / `#4A2522` | Chosen in phase 1 |
| Colour-picker ring, route line | Each favourite's dark accent (below) | The fills are under 3:1 on the dark background |
| Dark-widget countdown | blue `#6FB1EA`, orange `#FF9B6B`, green `#5CC47F`, ink `#F2F1EC` | In dark widgets the colour field is dropped; the favourite colour stays on the number only |

### 2.4 Colour on coloured surfaces

These rules apply on the main card, the Route header, favourite icons and widgets.

| Surface | Text | Train chip outline | Name chip ("To work") |
|---|---|---|---|
| blue / green / ink | `#FFFFFF` | white @ 60% | white @ 20% background |
| orange | `#202221` | ink @ 55% | white @ 20% background, ink text |

Inner panel (next trains on the main card): white @ 16% on every favourite colour.

**Green exception:** green's name chip and inner panel use white @ **12%**. At 20% / 16%, white text falls to 4.1:1 / 4.4:1.

> **Implementation note:** all of this lives in `FavouriteColor` (`onColor`, `chipLine`, `tint`, `panel()`, `outline()`). Never hard-code "white text" on a favourite surface. `ContrastTest` checks every pair in this section; run it after any colour change.

---

## 3. Typography

**Typeface:** [Figtree](https://fonts.google.com/specimen/Figtree) (SIL Open Font License), bundled through Compose resources at weights 500, 600, 700 and 800. Use **tabular figures** (`fontFeatureSettings = "tnum"`) for every time and minute value, so columns line up. If Figtree's tabular figures turn out unreliable, use a figures-only fallback for numbers (see PLAN, phase 0).

All sizes are in `sp` and must scale with the system text size (see §9).

| Style | Size / line height | Weight | Used for |
|---|---|---|---|
| `countdownXL` | 104 / 104, tracking −4% | 800 | The number on Home's main card |
| `countdownL` | 80 / 84, tracking −4% | 800 | The number in Route's header |
| `countdownWidget` | 56 / 58, tracking −3% | 800 | The number in widgets |
| `countdownUnit` | 26 (XL), 22 (L), 17 (widget) | 700 | "min" next to the number |
| `brand` | 26 | 800 | "Reisje" wordmark in the app bar |
| `titleL` | 26 / 31 | 800 | Route header title, empty-state title |
| `titleM` | 24 | 800 | Page titles (New favourite, Edit favourite, Add a widget) |
| `heroTime` | 26 | 800 | Departure time on the main card (22 for "08:14 → 08:25") |
| `routeName` | 18 | 700 | "Zaandam → Amsterdam Centraal" on cards |
| `sectionHeader` | 17 | 800 | "Also saved", "Later" |
| `rowTime` | 17 / 22 | 800 | Departure time in the main card's inner panel |
| `listTime` | 16 / 20 | 800 | Departure and arrival time in Route's Later list |
| `listDetail` | 14 / 18 | 500 | "14 min ride" in Route's Later list |
| `rowMinutes` | 18 (rows), 20 (saved routes) | 800 | Minutes, right-aligned |
| `body` | 15–17 / 21–24 | 500–600 | Descriptions, ride time on cards |
| `caption` | 13 | 600–700 | Labels ("To work", "Home"), secondary lines |
| `chip` | 11 / 14 | 700 | Train-type chip (16 tall with its border; padding in sp so it scales) |
| `button` | 17 | 800 | Pill buttons |
| `buttonSmall` | 15 | 700 | "Edit", filter pills |

Never go below 11 sp. Capitalisation is **sentence case** everywhere ("New favourite", "Add as widget").

The countdown's box is trimmed to its figures (cap top to baseline; Figtree figures are 0.713 em), so the spacing around the big number is the same on both platforms.

---

## 4. Spacing, shape and elevation

**Spacing scale:** 4 · 6 · 8 · 10 · 12 · 14 · 16 · 18 · 20 · 24 · 28.

| Measure | Value |
|---|---|
| Screen side padding | 16 |
| Top inset | Safe area (54 in the 390×844 mock-ups) |
| Bottom inset | Safe area (34 in mock-ups) |
| Gap between sections on Home | 16 |
| Main card padding | 18 top · 20 sides · 12 bottom |
| White card padding | 12–16 |

| Shape | Radius |
|---|---|
| Main card (Home) | 28 |
| Route header | 0 0 32 32 (bottom corners only) |
| Cards, rows, list groups | 20 |
| Inner panel on main card | 16 |
| Favourite icon tile | 13 (44 tile) |
| Widgets | 24 |
| Bottom dialog | 32 |
| Pill buttons | Full (height / 2) |
| Train chip | 5 |
| Name chip ("To work") | Full |

| Elevation | Value |
|---|---|
| Floating "New favourite" button | `0 6 16` ink @ 16% |
| Menu | `0 16 40` ink @ 28% |
| Dragged row in Edit mode | `0 8 20` ink @ 12% |
| Everything else | Flat, no shadows on cards |

---

## 5. Layout and reading order

```
Main card (Home)
┌───────────────────────────────────────┐
│ (To work)                             │  name chip
│ Zaandam → Amsterdam Centraal          │  routeName
│                                       │
│ 08:14                          2 min  │  heroTime ← left · countdownXL → right
│ 11 min ride [IC]                      │  body + train chip
│ ┌───────────────────────────────────┐ │
│ │ 08:19  14 min ride [SPR]    7 min │ │  inner panel: next 3 trains
│ │ 08:23  11 min ride [IC]    11 min │ │
│ │ 08:29  14 min ride [SPR]   17 min │ │
│ └───────────────────────────────────┘ │
└───────────────────────────────────────┘

Saved route row
┌───────────────────────────────────────┐
│ [■]  Home                       6 min │  44 tile · caption · rowMinutes →
│      Amsterdam C. → Zaandam           │
│      08:18 · 11 min ride [IC]         │
└───────────────────────────────────────┘

Departure row (Route › Later)
│ 08:19 → 08:33                   7 min │  rowTime + arrival in textSecondary
│ 14 min ride [SPR]                     │
```

Row minimum heights (never fixed heights):

| Row | Minimum height |
|---|---|
| Inner panel rows | 40 |
| Route rows | 52 |
| Saved route rows | 76 |
| Form rows | 48–52 |

### Wide windows

Landscape phones, unfolded foldables, split screen and browser windows. The layout depends only on the size of the window,
never on the device or its orientation (`WindowLayout.kt`).

| Window | Layout |
|---|---|
| Narrower than 640 | One column, at most 600 wide and centred |
| 640 or wider (840 with text at 1.3× or larger) | Two halves side by side |
| Lower than 480 ("short") | Tighter spacing, time wheels show 3 rows instead of 5, the Delete dialog puts its buttons side by side |

```
Home, wide                              Route, wide
┌──────────────────┬──────────────────┐ ┌──────────────────┬──────────────────┐
│ [→] Reisje       │ Also saved   (⚙) │ │ ←          ⇅ ··· │ Later            │
│ ┌──────────────┐ │ ┌──────────────┐ │ │ ┌──────────────┐ │ ┌──────────────┐ │
│ │ main card    │ │ │ saved routes │ │ │ │ header as    │ │ │ departures   │ │
│ │              │ │ └──────────────┘ │ │ │ a card       │ │ └──────────────┘ │
│ └──────────────┘ │ (New favourite)  │ │ └──────────────┘ │ (Later trains)   │
└──────────────────┴──────────────────┘ └──────────────────┴──────────────────┘
```

- **Still one loud thing per screen.** Home and Route each split within themselves. They are never shown
  next to each other, because that would put two big countdowns on screen.
- The countdown is on the left, the list and the main button on the right. The halves scroll separately.
- The halves are 16 apart and meet in the middle of the window, so nothing lies across the fold. In a short
  window they share the width left between the insets equally instead.
- **Each half is at most 600 wide.** Above 1184 the halves stay together in the middle and the free space goes to
  the outer sides, equally. The mouse wheel works in that space too: it belongs to the half beside it.
- In two halves, Home's countdown uses Route's smaller size when the window is short or narrower than 760.
- Forms: what you're filling in on the left, results, options and Save on the right.
- Dialogs are at most 480 wide.
- Safe areas can differ from side to side: iPhone Duo has its clock and camera down the right edge. Lists and
  cards keep clear of them. A full-width button at the bottom of a single column doesn't need to, so it is
  centred on the whole screen.
- Folding, unfolding and rotating keep the screen, typed text and any open dialog.

---

## 6. Components

| Component | Spec | Reference |
|---|---|---|
| **App bar** | Logo tile 34×34, radius 10, yellow, ink arrow icon; "Reisje" in `brand`. Right side: Settings, a round icon button; on the web, Refresh before it. (The mock-up still has "Edit" there: it moved below "Also saved".) | `06-home.png` |
| **Round icon button** | 44×44 circle. On the background: white fill, ink icon. On colour: white @ 20% fill, white icon. Active (menu open): white fill, ink icon. Always has a content description. | `07a-route.png` |
| **Primary pill button** | 52 tall, full radius, yellow fill, ink `button` text, optional 18 icon. Floating version on Home (centred, shadow). | `06-home.png` |
| **Secondary pill button** | Same size, white fill (dark: surface). E.g. "Show later trains", and "Edit" after the last "Also saved" row. | `07a-route.png` |
| **Destructive button** | 54 tall, `destructive` fill, white text. Text-only variant in Edit favourite. | `12-delete-confirm.png` |
| **Main card** | §5 layout. Fill = favourite colour. The whole card taps through to Route and is read as one sentence by screen readers. | `06-home.png` |
| **Route header** | Full-bleed favourite colour, bottom radius 32. Back · Reverse · More (···) round buttons; on the web, Refresh before Reverse. Name label, `titleL` route, then time/ride on the left and `countdownL` on the right. | `07a-route.png` |
| **More menu** | 230 wide, radius 20, 6 padding, items 48 tall with a 20 icon: Edit favourite · Add as widget · divider · Delete (destructive). Anchored under the ··· button. | `07b-route-menu-open.png` |
| **Departure row** | §5. Divider `separator` between rows, none after the last. | `07a-route.png` |
| **Saved route row** | §5. White card, radius 20, chevron optional. | `06-home.png` |
| **Settings row** | In a white card: label in `body` at 700, the current choice in `textSecondary`, then an 18 icon in `iconMuted`: a chevron stays in the app, an arrow up and out leaves it. 52 tall. The choice moves under the label at large text. **Reset app**, in a card of its own at the end: label and trash icon in `destructiveText`. | (not in the mock-up) |
| **Radio row** | In a bottom dialog, 52 tall, the whole row selects. Mark 24: yellow with an ink dot when selected, a 2 px `textSecondary` ring otherwise. A choice applies at once and closes the dialog. | (not in the mock-up) |
| **Train-type chip** | Outline only, **identical for IC and SPR**: 1 px inset border, radius 5, 5 horizontal padding, `chip` text. It always comes after the ride time; it is never filled and never colour-coded. | everywhere |
| **Name chip** | "To work", "Home": white @ 20% background, full radius, 13/700, inherits the card's text colour. | `06-home.png` |
| **Station route field** | White card: a route line on the left (ink ring at top, line and dot in the favourite colour), From / To rows (52 tall), round swap button. "Nearest" tag next to the location-filled station. | `04-new-favourite.png` |
| **Colour picker** | 4 swatches: blue, orange, green, ink. 36 circles in 48 tap targets; the selected one gets a 3 px gap ring plus a 3 px ring in its own colour (dark accent in dark mode). | `04-new-favourite.png` |
| **Toggle** | Track 56×32, radius 16; yellow when on, `controlOff` when off. White knob 26 with a soft shadow. | `11-edit-favourite.png` |
| **Day buttons** | 7 equal buttons, 40 tall inside a 44 tap target, radius 12. On = favourite colour with its on-colour text; off = background colour. | `11-edit-favourite.png` |
| **Bottom dialog** | Inset 12 from the sides, 24 from the bottom, radius 32, 24/20 padding. Drag handle at the top: 36×4 pill in `iconMuted`, 8 from the edge and 16 above the content (not in the mock-up). Favourite icon 56, title `titleL`, body, Delete + "Keep it". | `12-delete-confirm.png` |
| **Undo toast** | 60 tall, full radius, `toast` background, white text, yellow "Undo" pill inside. Bottom of screen, 5 seconds. | `13-home-states.png` |
| **Offline banner** | `toast` background, radius 18, wifi-off icon in yellow, "No connection · times from 08:10", yellow "Retry". | `13-home-states.png` |
| **Skeleton** | Main card shape in its favourite colour with white @ 25% bars; rows with `separator` bars. | `13-home-states.png` |
| **Leaving now** | At 0 min: "Now" in the countdown's place, "Leaving [IC]" instead of the ride time, and the panel shrinks to one row on a solid surface: "08:19 next up [SPR] … 5 min". | `13-home-states.png` |
| **Estimated card** | While a refresh fails: yellow "Estimated" badge under the route, "may have changed [IC]" instead of the ride time, no inner panel. The offline banner sits above it. | `13-home-states.png` |
| **Message card** | The main card (or Route header) without a train: `titleL` message, then body text left and, for "No more trains tonight", the first train's time right (`countdownWidget` size). The body wraps beside the time. Errors add a "Retry" pill (white @ 20%, 44 tall). | `13-home-states.png` |
| **On top label** | Clock icon 16 + "On top 16:00–20:00" in `caption`, on-colour, top right of the main card. Only when an "on top" rule moved the favourite above the first one. | `08-evening-home.png` |
| **Pull to refresh** | 40 round surface with a 2.4 stroke arc that follows the pull (72 to trigger) and spins while refreshing; shadow as the floating button. | — |
| **Edit mode row** | Reorder handle (≡, 36×44) · colour tile 40 · name/route. Swipe left to delete, no delete button. On the web the handle is a button too (Move up · Move down · Make big countdown) and each row ends with a round Delete button, which asks first. The top row is pinned: a pin instead of the handle, and a yellow "Big countdown" badge under the route. The other rows have an outlined "Make big countdown" button there (44 tap target). A row standing in during its "on top" hours also shows "On top 16:00–20:00". The mock-up is older: badge beside the name, handle and delete button on every row. | `10-edit-mode.png` |

### Icons

Use one stroke icon set throughout: 2–2.6 stroke, rounded caps and joins, on a 24 grid, drawn at 18–22.

| Icon | Used for |
|---|---|
| logo arrow | Logo tile and app icon. Bolder than the rest (see App icon) |
| arrow-left | Back |
| swap (↑↓) | Reverse direction / swap stations |
| more (···) | Route menu |
| plus | New favourite |
| pencil | Edit favourite |
| trash | Delete |
| widget grid | Add as widget |
| train front | Favourite icon |
| clock | "On top" hours |
| wifi-off | Offline |
| close (×) | Close a page |
| check | Saved, selected |
| reorder (≡) | Edit mode handle |
| pin | Edit mode, the pinned big countdown |
| refresh (↻) | Refresh, on the web |
| arrow-up, arrow-down | Move up, Move down in Edit mode, on the web |

Ship them as vector resources in `composeResources/drawable`.

### App icon

The logo tile, full size: one ink arrow on yellow, flat (on iOS, the arrow is Liquid Glass). On a 1024 grid the shaft runs from 204 to 796 at y 512, the head opens 250 up and down at 45°, and the stroke is 124 with round caps and joins. The arrow sits 12 left of centre, because its heavy head makes a centred one look too far right.

| Version | Background | Arrow | File |
|---|---|---|---|
| iOS | yellow | ink, Liquid Glass | `iosApp/iosApp/AppIcon.icon` |
| iOS, dark | ink | yellow, Liquid Glass | the same file |
| iOS, clear and tinted | glass, drawn by iOS | white; iOS adds the tint | the same file |
| Android | yellow | ink; themed icons tint it | `mipmap-anydpi/ic_launcher.xml` |
| Logo tile in the app | yellow (ink on Welcome) | ink (yellow on Welcome) | `ic_logo.xml` |
| Launch screen, iOS | yellow | ink | `LaunchArrow.imageset`, `LaunchBackground.colorset` |
| Launch screen, Android | yellow | ink | `ic_launcher_foreground.xml`, through `Theme.Reisje.Launch` |
| Animated splash | yellow | ink | drawn in `ui/splash/Splash.kt` |
| Loading page, web | yellow | ink | `webApp/.../resources/index.html` |
| Browser tab and installed site, web | yellow, tile corners | ink | `icons/icon.svg`, `icon-192.png`, `icon-512.png` |
| Home screen, web | yellow, no corners (the phone cuts them) | ink | `icons/icon-maskable-512.png`, `icons/apple-touch-icon.png` |

`AppIcon.icon` is an Icon Composer file (Xcode 26 or later): the arrow is one glass layer, outlined instead of stroked, over a plain background. Its translucency is 0.2, because more turns the ink olive on yellow. iOS draws the highlights, shadow and corners, so the artwork stays flat. Xcode makes the flat icons for iOS 18 from the same file.

Change the arrow in all of them together.

---

## 7. Screens

| Screen | What it shows | Image |
|---|---|---|
| **Welcome** | Yellow screen (in dark mode too), sample main card, "Your next train, at a glance.", ink "Get started". The sample is the real main card, so it shows the train-type chip. | `01-welcome.png` |
| **Nearest station** | Explains location before the system asks. "Use my location" (yellow) / "I'll pick stations myself" / Skip. Any answer to the system prompt moves on to the empty Home. | `02-nearest-station.png` |
| **Empty home** | "No routes yet", route-line illustration, "Add your first route", three tips. On the web the third one says how long the browser keeps your routes, instead of the widget. | `03-empty-home.png` |
| **New favourite** | Route field, station search results, colour picker, name, "Also save the way back", "Save favourite". | `04-new-favourite.png` |
| **Add a widget** | Saved confirmation (after New favourite only) · size chips · live preview using the widget components · steps. The app shows only the phone it runs on, so the iPhone/Android chips in the mock-ups are left out. On Android the button is "Add to home screen" (the app pins the widget itself). | `05a`–`05d` |
| **Home** | App bar · main card for the top favourite · "Also saved" rows · floating "New favourite". | `06-home.png` |
| **Route** | Coloured header with the countdown · "Later" list · "Show later trains" · ··· menu. | `07a`–`07c` |
| **Evening home** | The "on top" hours move another favourite to the main card (clock label shows the hours). | `08-evening-home.png` |
| **Edit mode** | Big countdown pinned at the top, "Make big countdown" on the others, reorder, delete, tap through to Edit favourite, dashed "New favourite". | `10-edit-mode.png` |
| **Edit favourite** | Stations, name, colour, "Put on top at set times" (days + time range), delete, save. | `11-edit-favourite.png` |
| **Delete?** | Bottom dialog over a scrim. | `12-delete-confirm.png` |
| **Home states** | Loading, leaving now ("Now" + next up), offline (estimated), no more trains (first train tomorrow), deleted with Undo. | `13-home-states.png` |
| **Extra large text** | The card stacks: time and ride first, then the countdown, still right-aligned, capped at 1.25×. Rows become two lines. | `14-extra-large-text.png` |
| **Dark mode** | Home, Route and widgets at night. | `15-dark-mode.png` |
| **Flow map** | Every screen and how they connect. | `00-flow-map.png` |

---

## 8. Widgets

There's one design per size, built once and reused (`16-widget-small-component.png`, `17-widget-medium-component.png`):

| Widget | Layout |
|---|---|
| **Small 170×170** | Route (2 lines, top-left) → countdown right-aligned → bottom row "08:14 [IC]" left, "then 7, 11" right. |
| **Medium 364×170** | Left column, 134 wide: route with "08:14 [IC]" right under it, top-left; the countdown alone at the bottom right. Right panel (white @ 16%) with 3 rows sharing its height equally: time [chip] … minutes, chips aligned. Android: from 190 tall the number grows from 52 to 68. (`17-widget-medium-component.png` still shows the older layout: time under the countdown, rows bunched in the middle.) |
| **iOS Lock Screen, circular 72** | Ring that fills as departure nears, number + "min". |
| **iOS Lock Screen, rectangular 158×72** | "→ Amsterdam C." / "08:14 · in 2 min" / "then 7, 11 min". |

**Modes:**
- **colour:** the favourite colour fills the widget, with on-colour text.
- **dark:** surface `#2C2E2D`, with the favourite colour on the number only.
- **tinted:** drawn by iOS from the same layout; use no colour-only meaning.

Tapping a widget opens that route.

Fixed in phase 6: "then" shows two numbers only when they have three digits or fewer between them ("then 7, 11", but "then 13"), and never wraps. iPhone small widgets are narrower than 170, so iOS also drops the second number, then the train chip, to fit (docs/phase-6-notes.md).

Tapping a widget whose route was deleted asks for another route (Android: the route picker; iOS: Edit Widget). Widget colours live in `FavouriteColor.widgetColors`.

---

## 9. Accessibility

- **Tap targets:** at least 44×44 pt.
- **Contrast:** checked for every text pair above. Recheck whenever a colour changes.
- **Large text:** all text in `sp`, rows use minimum heights, cards stack from font scale 1.3 (or sooner, if the countdown doesn't fit beside the time), and the countdown stops growing at 1.25×. Test at the largest accessibility size; the component gallery can force 2×.
- **Screen readers:** each card is read as one sentence, e.g. "To work. Zaandam to Amsterdam Centraal. 08:14, 11 minute ride, leaves in 2 minutes." Icon buttons have labels. The countdown updates quietly; only "Leaving now" is announced.
- **Reduce motion:** with it on, the countdown changes and the next-train slide-up happen without animation, Welcome's orange card starts fanned out, and the splash only fades.
- **No colour-only meaning:** routes have names as well as colours; train type is written out ("IC", "SPR").

### Mouse and keyboard

For the web, and for a mouse or keyboard on a phone or tablet. New buttons and rows get `Modifier.tapTarget`
(`Focus.kt`), new screens `Modifier.screenKeys`.

- **Every gesture has another way in** on the web: Refresh for pull to refresh; a right-click for touch and hold; Delete
  and the handle's menu for the swipe and the drag in Edit mode.
- **Hover:** the hand cursor, and 8% of the element's own text colour over it. Pressed: 30% black.
- **Focus:** a ring round the element, 2 px white and then 2 px ink, so that one of them shows on every colour. It is drawn
  inside the edge of a row that fills a card. Only while the keyboard is in use, never after a click.
- **Tab** goes through a screen in reading order, starting at its first button. What scrolls into view stays clear of
  the floating button.

| Key | Does |
|---|---|
| Enter, Space | Press |
| Escape | Closes the menu or dialog, then ends a station search, then goes back |
| ↑ ↓ | Scroll. In a menu, the station results and the time wheels: the next one up or down. On a handle in Edit mode: move the row |
| Page Up, Page Down, Space, Home, End | Scroll |
| Shift+F10, or holding Enter | A favourite's menu on Home |

- **Text size:** the web follows the browser's own text size, from 0.85× to 3×, like the phone's. Zoom works to 400%
  (320 wide).

---

## 10. Motion and behaviour

| Behaviour | Spec |
|---|---|
| Splash | The phone's own launch screen is a still ink arrow (on a 192 tile) in the middle of full yellow, in light and dark mode. On the web, the page shows that picture while the app downloads, with a thin moving line under the arrow after 1.5 seconds. The app takes over with the same picture and holds it until the first screen is ready underneath. Then the arrow leans back, leaves over the right edge, stretching with speed, and comes back in from the left while the yellow shrinks into Home's logo tile (900 ms, strong ease-in-out). On Welcome, which is yellow already, the arrow only leaves and the screen fades in (560 ms). A widget tap skips the trip: a 200 ms fade to its route. Once per launch: not again on rotation. |
| Welcome | The blue card is there from the start; 250 ms after the splash the orange one fans out from behind it to its tilt, with a soft spring (damping 0.7, low stiffness). Once per visit: not again on rotation or on coming back. |
| Countdown change | Crossfade of the digits, about 200 ms |
| Leaving now | At 0 min the number becomes "Now"; about a minute later the next train slides up into the main card |
| Back | Swipe from the left edge on iOS; predictive back on Android, where the page shrinks with 32 radius corners over the previous one (Route morphs back into its card instead). With a menu or bottom dialog open, the swipe previews closing that instead of the screen: the menu shrinks towards its button, the dialog sinks about a third of its height and the scrim fades with it. Taking the swipe back restores it. With reduce motion they stay put until the swipe ends. |
| Refresh | Pull to refresh on Home and Route. Automatic refresh while the app is open. "Updated 08:10" (caption, `textSecondary`, under the main card) shows only when times are more than 90 s old: the regular refresh lands just after 60 s, and the label shouldn't flash on every one. |
| Later trains | Route lists 6 trains after the header's; "Show later trains" is pinned at the bottom, on the background colour with a 16 fade above it so the list never runs into it, and always loads the next page, then scrolls to the new trains. It keeps its label and place; there is no "Show fewer trains" (this differs from `07c`). It is disabled while loading and when there are no later trains, and reads "Retry" after a failure. |
| Reverse | Opens the way-back favourite if there is one; otherwise a temporary reversed view in the same colour, with no name and no ··· menu. Back always returns to Home. |
| Status bar | Light icons over blue, green and ink headers and in dark mode; dark icons over orange, the splash and the light background, also once Route's header has scrolled away. |
| Shortcuts | Touch and hold a favourite, or right-click it, for Edit, Add as widget and Delete. Swipe a row on Home or in Edit mode to delete. |
| Closing a bottom dialog | Drag it down (past 40% of its height, or a quick flick), tap the scrim, or go back. It follows the finger and the scrim fades with it; a shorter drag springs back. On the time wheels a drag turns the wheel instead. |
| Undo | Undo, not confirmation, for anything reversible; one confirmation dialog for Delete, followed by Undo |

---

## 11. Copy

| Rule | Example |
|---|---|
| British spelling | favourite, colour |
| Sentence case for buttons and titles | "New favourite", "Add as widget" |
| 24-hour times | "08:14" |
| Minutes as "7 min" | Over an hour: "1 h 2 min" |
| The arrow "→" joins stations | "Zaandam → Amsterdam Centraal" |
| "Amsterdam C." where space is tight | Saved rows, widgets |
| Buttons say what happens | "Save favourite", "Use my location", "Keep it" |
| The app ships in **English and Dutch**; the phone's language decides | Dutch strings run about 30% longer: test every screen and widget in Dutch |
| A route with no direct trains can't be saved | "No direct trains between these stations." (NL: "Geen directe treinen tussen deze stations.") |

---

## 12. Compose starting point

```kotlin
object ReisjeColors {
    val Orange = Color(0xFFF26522)
    val Yellow = Color(0xFFFFC80B)
    val Green  = Color(0xFF00712A)
    val Blue   = Color(0xFF005599)
    val Ink    = Color(0xFF202221)

    val Background    = Color(0xFFF5F3EE)
    val Surface       = Color(0xFFFFFFFF)
    val Separator     = Color(0xFFEEECE6)
    val TextSecondary = Color(0xFF5F6361)
    val Destructive   = Color(0xFFB42318)

    val DarkBackground    = Color(0xFF18191A)
    val DarkSurface       = Color(0xFF2C2E2D)
    val DarkTextPrimary   = Color(0xFFF2F1EC)
    val DarkTextSecondary = Color(0xFFA8ABA9)
}

enum class FavouriteColor(val fill: Color, val darkAccent: Color) {
    Blue(ReisjeColors.Blue, Color(0xFF6FB1EA)),
    Orange(ReisjeColors.Orange, Color(0xFFFF9B6B)),
    Green(ReisjeColors.Green, Color(0xFF5CC47F)),
    Ink(ReisjeColors.Ink, Color(0xFFF2F1EC));

    /** Text and icon colour on this fill. Orange takes ink; the others take white. */
    val onColor: Color get() = if (this == Orange) ReisjeColors.Ink else Color.White
    val chipLine: Color get() = if (this == Orange) ReisjeColors.Ink.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.6f)
}
```
