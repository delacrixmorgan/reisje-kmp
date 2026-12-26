<p align="center">
  <img src="docs/images/icon.png" width="96" alt="Reisje app icon: a black arrow on a yellow tile">
</p>

<h1 align="center">Reisje</h1>

<p align="center">
  <strong>Your next train, at a glance.</strong><br>
  Minutes until your next direct train in the Netherlands, for the routes you take, on iOS and Android.
</p>

<p align="center">
  <img src="docs/images/morning.png" width="250" alt="Home at 08:11: a large blue card counts down 5 minutes to the 08:17 from Haarlem to Amsterdam Centraal, with the next three trains and three more saved routes below">
  <img src="docs/images/evening.png" width="250" alt="Home at 17:01: the orange card for the way home is now on top, 4 minutes to the 17:06 from Amsterdam Centraal to Haarlem">
  <img src="docs/images/leaving-now.png" width="250" alt="Home in dark mode at 21:35: the card says Now for the 21:36, with the 21:41 next up">
</p>

<p align="center"><sub>One phone, three moments: on the way to work, on the way home, and leaving now.</sub></p>

If you take the same train every week, you don't need a journey planner. You need one number: **how many minutes until it leaves?**

Reisje (Dutch for "little trip") shows that number, big, the moment you open it, or on your home screen without opening anything. Save the routes you take once, and there is nothing left to search, plan or scroll through.

> **Status:** in development (0.1.0), and not in the App Store or on Google Play yet. A version for the browser is built, but not online yet. What's left is in [PLAN.md](PLAN.md) and the [web plan](docs/web-plan.md).

## What it does

### Counts down to the train you can still catch

The countdown follows the actual departure time, so a delay changes the number. It rounds down, so you never think you have longer than you do. In the last minute it says **Now**, and then the next train moves up.

Below it are the trains after that. Tap a route for later ones with their arrival times, or flip it to see the way back.

### Puts the right route on top

Work in the morning, home in the evening. Give a route days and hours, and it takes the big countdown by itself at those times.

<p align="center">
  <img src="docs/images/on-top-hours.png" width="250" alt="Edit favourite: the route home, its name and colour, and a switch that puts it on top Monday to Friday from 16:00 to 20:00">
  <img src="docs/images/later-trains.png" width="250" alt="Route: the 08:17 from Haarlem to Amsterdam Centraal arrives at 08:35, with a list of five later trains and their arrival times">
</p>

<p align="center"><sub>Left: the route home goes on top on weekdays from 16:00 to 20:00. Right: later trains on the way to work.</sub></p>

### Lives on your home screen

Each widget shows the route you pick, in that route's colour. There are two sizes on both platforms, plus Lock Screen widgets on iOS.

<p align="center">
  <img src="docs/images/widgets.png" width="760" alt="Three widgets: a medium blue one for Haarlem to Amsterdam with the next three trains, and small green and black ones for Leiden to Schiphol and Utrecht to Den Haag">
</p>

<p align="center"><sub>Widget previews from the app: medium on the left, small on the right.</sub></p>

### Keeps working when the signal doesn't

Without a connection, Reisje keeps counting down from the last known times and marks them as estimates.

### Keeps to itself

No account, no ads, no tracking. Your routes stay on your phone. Location is optional: it only fills in the nearest station, and the comparison happens on your phone ([privacy policy](PRIVACY.md)).

It comes in English and Dutch, light and dark, and uses the extra space on a foldable or a phone on its side.

## What it leaves out

Reisje is small on purpose. Each of these was a choice:

| Not in Reisje | Why |
|---|---|
| Trips with a change | It's for trains you already know. If two stations have no direct trains, the app says so and won't save the route. |
| Cancelled trains | You can't take them. The next train that runs moves up. |
| Delay labels | The countdown already includes the delay. |
| Platforms, crowding, tickets | Other apps do this well. Here, they would compete with the one number that matters. |

## How it was made

### 1. Start from one question

"How many minutes until my train leaves?" came first, and it decides what gets in. It also became the first design rule: the countdown is always the biggest thing in its group, and always on the right. The product decisions are at the top of [PLAN.md](PLAN.md).

### 2. Design every flow before building

Every flow was drawn before the app was built, including the less happy moments: loading, offline, no more trains tonight, and the largest text size. [DESIGN.md](DESIGN.md) turns those drawings into rules for colour, type, wording and motion, and the reference images are in [`screenshots/`](screenshots/).

<p align="center">
  <img src="screenshots/00-flow-map.png" width="760" alt="Flow map with four lanes: first launch, daily check, save a favourite, and manage favourites">
</p>

<p align="center">
  <img src="screenshots/06-home.png" width="250" alt="The design for Home, with sample times">
  <img src="docs/images/morning.png" width="250" alt="Home in the finished app">
</p>

<p align="center"><sub>Left: the design. Right: the app.</sub></p>

### 3. Try the riskiest parts first

Before any real screen, small experiments answered the questions that could have sunk the idea. Widgets were the biggest one, because phones limit how often they can update:

- **iOS:** the built-in timer counts in minutes and seconds ("8:12"), not "8 min". So the widget prepares one picture for every minute, ahead of time.
- **Android:** updates arrived 7 to 45 seconds late, which would show a minute too many. So the widget counts from 30 seconds ahead: better a little early than a missed train.

Each answer, and what was rejected, is in the [phase 0 decisions](docs/phase-0-decisions.md).

### 4. Build in phases that end with proof

The work is split into phases, and each one has a **Done when** you can check. For example:

| Phase | Done when | Result |
|---|---|---|
| [First launch](docs/phase-5-notes.md) | From a fresh install to a saved route in under a minute, with or without location | 22 seconds with location and 25 without, on an Android emulator with scripted taps |
| [Widgets](docs/phase-6-notes.md) | The right minutes after an hour without opening the app | Met on an Android emulator. On iOS, the full hour still needs a real iPhone |

### 5. Write the rules down, then test them

"Next train" sounds simple until midnight, a delay that lets another train overtake, or the clock change. Each rule is written in the phase notes and covered by automated tests for exactly those moments, run on both platforms. Colour contrast is tested too, which caught several combinations that were too hard to read.

### 6. Let real use change the design

Where the app taught us something the drawings didn't, the design changed and [DESIGN.md](DESIGN.md) with it. Deleting a route while editing, for example, went from a button and a dialog to a swipe with Undo.

**What's next:** a screen-reader check, a native speaker's review of the Dutch, tests on real phones, and the store releases.

## Under the hood

One Kotlin Multiplatform codebase, with the same Compose Multiplatform UI on iOS, Android and the web (Kotlin/Wasm). The widgets are native: WidgetKit on iOS, Jetpack Glance on Android. The web has none.

```mermaid
flowchart LR
    app["App<br/>shared Compose UI"] --> proxy
    widgets["Widgets<br/>WidgetKit · Glance"] --> proxy
    app -- "saved routes and times" --> widgets
    proxy["Proxy<br/>Cloudflare Worker, holds the NS key"] --> ns["NS Reisinformatie API"]
```

The app and widgets never call NS directly. A small proxy adds the API key, caches answers for a short while and limits requests per client.

**Built with** Kotlin, Compose Multiplatform, Navigation 3, Ktor, kotlinx.serialization, DataStore and Koin; Swift and WidgetKit; Jetpack Glance and WorkManager; TypeScript on Cloudflare Workers.

**Try it on Android:** with a JDK (CI uses 21), Android Studio and a phone or emulator on Android 8.0 or later, run:

```sh
./gradlew :androidApp:installDebug
```

iOS, the web, the proxy, tests and deployment are in the [development guide](docs/development.md).

## Read more

- [PLAN.md](PLAN.md): product and technical decisions, phases, and what's still to do
- [Web plan](docs/web-plan.md): the same for the browser version
- [DESIGN.md](DESIGN.md): the design language
- [Development guide](docs/development.md): run, test and deploy
- [PRIVACY.md](PRIVACY.md): the privacy policy
- [Phase 0 decisions](docs/phase-0-decisions.md), and notes on phases [1](docs/phase-1-notes.md), [2](docs/phase-2-notes.md), [3](docs/phase-3-notes.md), [4](docs/phase-4-notes.md), [5](docs/phase-5-notes.md) and [6](docs/phase-6-notes.md)

## Credits

- Train times come from the [NS](https://www.ns.nl/) Reisinformatie API. Reisje is an independent project, not made or endorsed by NS.
- The typeface is [Figtree](https://fonts.google.com/specimen/Figtree), under the [SIL Open Font License](licenses/Figtree-OFL.txt).
- App screenshots are from the Android app, with sample routes and NS timetable data for 11 January 2027.

## Licence

Reisje's code is available under the [MIT License](LICENSE). The bundled Figtree font keeps its own licence (see [Credits](#credits)).
