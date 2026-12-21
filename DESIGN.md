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
| `destructiveTint` | `#FDECEA` | Background of the round delete button in Edit mode |
| `scrim` | `#202221` @ 55% | Behind dialogs |
| `toast` | `#202221` | Undo toast and offline banner background |

### 2.3 Dark theme

The app follows the phone's appearance setting, with no switch in the app. Favourite colours stay the same; backgrounds and surfaces go dark.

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

---

## 6. Components

| Component | Spec | Reference |
|---|---|---|
| **App bar** | Logo tile 34×34, radius 10, yellow, ink arrow icon; "Reisje" in `brand`. Right side: "Edit" text pill (44 tall, white). | `06-home.png` |
| **Round icon button** | 44×44 circle. On the background: white fill, ink icon. On colour: white @ 20% fill, white icon. Active (menu open): white fill, ink icon. Always has a content description. | `07a-route.png` |
| **Primary pill button** | 52 tall, full radius, yellow fill, ink `button` text, optional 18 icon. Floating version on Home (centred, shadow). | `06-home.png` |
| **Secondary pill button** | Same size, white fill (dark: surface). E.g. "Show later trains". | `07a-route.png` |
| **Destructive button** | 54 tall, `destructive` fill, white text. Text-only variant in Edit favourite. | `12-delete-confirm.png` |
| **Main card** | §5 layout. Fill = favourite colour. The whole card taps through to Route and is read as one sentence by screen readers. | `06-home.png` |
| **Route header** | Full-bleed favourite colour, bottom radius 32. Back · Reverse · More (···) round buttons. Name label, `titleL` route, then time/ride on the left and `countdownL` on the right. | `07a-route.png` |
| **More menu** | 230 wide, radius 20, 6 padding, items 48 tall with a 20 icon: Edit favourite · Add as widget · divider · Delete (destructive). Anchored under the ··· button. | `07b-route-menu-open.png` |
| **Departure row** | §5. Divider `separator` between rows, none after the last. | `07a-route.png` |
| **Saved route row** | §5. White card, radius 20, chevron optional. | `06-home.png` |
| **Train-type chip** | Outline only, **identical for IC and SPR**: 1 px inset border, radius 5, 5 horizontal padding, `chip` text. It always comes after the ride time; it is never filled and never colour-coded. | everywhere |
| **Name chip** | "To work", "Home": white @ 20% background, full radius, 13/700, inherits the card's text colour. | `06-home.png` |
| **Station route field** | White card: a route line on the left (ink ring at top, line and dot in the favourite colour), From / To rows (52 tall), round swap button. "Nearest" tag next to the location-filled station. | `04-new-favourite.png` |
| **Colour picker** | 4 swatches: blue, orange, green, ink. 36 circles in 48 tap targets; the selected one gets a 3 px gap ring plus a 3 px ring in its own colour (dark accent in dark mode). | `04-new-favourite.png` |
| **Toggle** | Track 56×32, radius 16; yellow when on, `controlOff` when off. White knob 26 with a soft shadow. | `11-edit-favourite.png` |
| **Day buttons** | 7 equal buttons, 40 tall inside a 44 tap target, radius 12. On = favourite colour with its on-colour text; off = background colour. | `11-edit-favourite.png` |
| **Bottom dialog** | Inset 12 from the sides, 24 from the bottom, radius 32, 24/20 padding. Favourite icon 56, title `titleL`, body, Delete + "Keep it". | `12-delete-confirm.png` |
| **Undo toast** | 60 tall, full radius, `toast` background, white text, yellow "Undo" pill inside. Bottom of screen, 5 seconds. | `13-home-states.png` |
| **Offline banner** | `toast` background, radius 18, wifi-off icon in yellow, "No connection · times from 08:10", yellow "Retry". | `13-home-states.png` |
| **Skeleton** | Main card shape in its favourite colour with white @ 25% bars; rows with `separator` bars. | `13-home-states.png` |
| **Leaving now** | At 0 min: "Now" in the countdown's place, "Leaving [IC]" instead of the ride time, and the panel shrinks to one row on a solid surface: "08:19 next up [SPR] … 5 min". | `13-home-states.png` |
| **Estimated card** | While a refresh fails: yellow "Estimated" badge top right, "may have changed [IC]" instead of the ride time, no inner panel. The offline banner sits above it. | `13-home-states.png` |
| **Message card** | The main card (or Route header) without a train: `titleL` message, then body text left and, for "No more trains tonight", the first train's time right (`countdownWidget` size). The body wraps beside the time. Errors add a "Retry" pill (white @ 20%, 44 tall). | `13-home-states.png` |
| **On top label** | Clock icon 16 + "On top 16:00–20:00" in `caption`, on-colour, top right of the main card. Only when an "on top" rule moved the favourite above the first one. | `08-evening-home.png` |
| **Pull to refresh** | 40 round surface with a 2.4 stroke arc that follows the pull (72 to trigger) and spins while refreshing; shadow as the floating button. | — |
| **Edit mode row** | Reorder handle (≡, 36×44) · colour tile 40 · name/route · round delete button (44, `destructiveTint` / `destructive`). The top row shows a yellow "Big countdown" badge. | `10-edit-mode.png` |

### Icons

Use one stroke icon set throughout: 2–2.6 stroke, rounded caps and joins, on a 24 grid, drawn at 18–22.

| Icon | Used for |
|---|---|
| arrow-right | Logo |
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

Ship them as vector resources in `composeResources/drawable`.

---

## 7. Screens

| Screen | What it shows | Image |
|---|---|---|
| **Welcome** | Yellow screen (in dark mode too), sample main card, "Your next train, at a glance.", ink "Get started". The sample is the real main card, so it shows the train-type chip. | `01-welcome.png` |
| **Nearest station** | Explains location before the system asks. "Use my location" (yellow) / "I'll pick stations myself" / Skip. Any answer to the system prompt moves on to the empty Home. | `02-nearest-station.png` |
| **Empty home** | "No routes yet", route-line illustration, "Add your first route", three tips. | `03-empty-home.png` |
| **New favourite** | Route field, station search results, colour picker, name, "Also save the way back", "Save favourite". | `04-new-favourite.png` |
| **Add a widget** | Saved confirmation (after New favourite only) · size chips · live preview using the widget components · steps. The app shows only the phone it runs on, so the iPhone/Android chips in the mock-ups are left out. On Android the button is "Add to home screen" (the app pins the widget itself). | `05a`–`05d` |
| **Home** | App bar · main card for the top favourite · "Also saved" rows · floating "New favourite". | `06-home.png` |
| **Route** | Coloured header with the countdown · "Later" list · "Show later trains" · ··· menu. | `07a`–`07c` |
| **Evening home** | The "on top" hours move another favourite to the main card (clock label shows the hours). | `08-evening-home.png` |
| **Edit mode** | Reorder, delete, tap through to Edit favourite, dashed "New favourite". | `10-edit-mode.png` |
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
| **Medium 364×170** | Left column as small, 134 wide; right panel (white @ 16%) with 3 rows: time [chip] … minutes. |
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
- **Reduce motion:** with it on, the countdown changes and the next-train slide-up happen without animation.
- **No colour-only meaning:** routes have names as well as colours; train type is written out ("IC", "SPR").

---

## 10. Motion and behaviour

| Behaviour | Spec |
|---|---|
| Countdown change | Crossfade of the digits, about 200 ms |
| Leaving now | At 0 min the number becomes "Now"; about a minute later the next train slides up into the main card |
| Back | Swipe from the left edge on iOS; predictive back on Android |
| Refresh | Pull to refresh on Home and Route. Automatic refresh while the app is open. "Updated 08:10" (caption, `textSecondary`, under the main card) shows only when times are more than 90 s old: the regular refresh lands just after 60 s, and the label shouldn't flash on every one. |
| Later trains | Route lists 6 trains after the header's; "Show later trains" expands the list and loads the next page, then reads "Show fewer trains". More pages come from a "Show later trains" button at the end of the list. |
| Reverse | Opens the way-back favourite if there is one; otherwise a temporary reversed view in the same colour, with no name and no ··· menu. Back always returns to Home. |
| Status bar | Light icons over blue, green and ink headers and in dark mode; dark icons over orange and the light background. |
| Shortcuts | Touch and hold a favourite for Edit, Add as widget and Delete. Swipe a row to delete. |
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
