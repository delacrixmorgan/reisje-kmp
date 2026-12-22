# Google Play release

Listing text, graphics and what's left before release. Checked on 24 December 2026.

| What | Where |
|---|---|
| Listing text, English (default) and Dutch | `en-GB/`, `nl-NL/` |
| App icon for the listing, 512 × 512 | `icon-512.png` |
| Graphics in three styles, per language: 6 screenshots (1080 × 1920) and a feature graphic (1024 × 500) each. `overview.png` is for looking, not for uploading | `en-GB/graphics/`, `nl-NL/graphics/` |
| The same three styles for foldables and tablets, 6 screenshots each | `foldable/` and `tablet/` inside each style |
| Layouts and app captures behind them | `screenshots-source/` |

## Search terms

The title counts most, so it holds the terms people search for and not only the name.

| | English | Dutch |
|---|---|---|
| Title (max 30) | Reisje: Dutch trains & widget | Reisje: treintijden & widget |
| Alternative | Reisje: Dutch train times | Reisje: trein vertrektijden |
| In the tagline and description | next direct train, Netherlands, live departure times, countdown, home screen, commuters, Intercity, Sprinter | trein, actuele vertrektijden, treintijden, directe trein, beginscherm, forenzen, Intercity, Sprinter |

What a look at Google Play (Netherlands) showed:

- **"trein widget"** returns NS, Rijden de Treinen and 9292, then crossings, train games and British train apps. No result has "widget" in its name, so it's the best opening.
- **"dutch trains"** returns NS, 9292, NS International and city transport apps, then foreign rail apps.
- **"trein vertrektijden"** is the most crowded: OVinfo, Rijden de Treinen, NS and 9292 lead.
- **"reisje"** returns holiday apps. No app has the name.

This comes from the result pages, not from search volumes. Play Console shows real search terms after launch: review the title after about a month.

NS is only named at the end of the description, as the source of the times and to say Reisje is independent.

## Store settings

| Setting | Value |
|---|---|
| Category | Travel & Local, the same as NS, 9292 and Rijden de Treinen |
| Default language | English (UK), plus Dutch |
| Contact email | reisje@dontsaybojio.com |
| Contains ads | No |
| App access | Everything works without signing in |

## Using the three styles

A listing shows one set at a time. Launch with one, then let Google Play compare them with a [store listing experiment](https://support.google.com/googleplay/android-developer/answer/12053285), which tests the live listing against up to two variants.

1. Launch with `b-pop-out`: it shows most clearly what the app does. Upload the English set to the English listing and the Dutch set to the Dutch one.
2. After launch, start a **localized** experiment for English and Dutch, with `a-big-type` and `c-character` as variants. A default graphics experiment leaves out people who see a listing with its own graphics, so it would miss the Dutch one.
3. Keep the set with the most installs.

Four of the English `a-big-type` screenshots, and two of the Dutch ones, have more text than the 20% of the image Google recommends. That can count against the app in recommendations, but doesn't block the release.

### Which file goes where

Each style has the same six messages on every device, so an experiment compares the styles and not the content. Upload them in number order.

| Section in Play Console | Files | Size |
|---|---|---|
| Phone | `<style>/1.png` to `6.png` | 1080 × 1920 |
| Foldable | `<style>/foldable/1.png`, `2.png` (1:1 inner screen) | 2160 × 2160 |
| | `<style>/foldable/3.png`, `4.png` (4:3 inner screen, landscape) | 2160 × 1620 |
| | `<style>/foldable/5.png`, `6.png` (10:16 outer screen, portrait) | 1620 × 2592 |
| 7-inch tablet and 10-inch tablet | `<style>/tablet/1.png` to `6.png`, the same files in both | 2560 × 1440 |

Google asks for 3 to 8 foldable screenshots with at least one of each of those three shapes, and at least 4 for tablets, in 16:9 or 9:16 ([preview assets](https://support.google.com/googleplay/android-developer/answer/9866151), read on 26 December 2026). For tablets it also says to leave out text that isn't part of the app, because it can be cut off on some Play pages. All three styles have headlines, so they don't follow that advice. It doesn't block the release.

In the experiment, replace the phone, foldable and tablet screenshots in a variant together, so nobody sees two styles mixed.

## Before release

### Blocks the release

- [ ] **Privacy policy is not public.** The app links to `github.com/delacrixmorgan/reisje-kmp/blob/main/PRIVACY.md`, which returns 404: the repository is private, and `PRIVACY.md` isn't on `main`. Play needs a public page. Make the repository public and merge to `main`, or host the policy elsewhere and change `Links.kt`. The app's "Source code" link has the same problem.
- [ ] **NS API terms are unread** (PLAN.md, `docs/phase-0-decisions.md`). Confirm that a public app, one key behind the proxy, and caching are allowed, and whether NS wants an attribution line.
- [ ] **Release signing.** Create an upload key, keep it and its passwords outside the repository, and add a signing config. `*.jks` and `keystore.properties` are already ignored by git.
- [ ] **Signed release bundle** (`./gradlew :androidApp:bundleRelease`), tested on a phone.
- [ ] **Closed test, if this is a personal developer account created after 13 November 2023:** at least 12 testers, opted in for 14 days in a row, before you can apply for production.

### Should be done first

- [ ] Version: `0.1.0` / code `1` in `androidApp/build.gradle.kts`. Choose the public version name.
- [ ] Code shrinking is off (`isMinifyEnabled = false`). Turning it on makes the download smaller but needs a full retest, because of serialization, Koin and Glance.
- [ ] **Widgets on narrow home screens.** On a 5-column emulator home screen (Android 12), the small widget cut off "Den Haag C." and "then …", and the medium one cut off "Amsterdam C." or fell back to the small layout. The screenshots use the widget preview from the app, which has more room.
- [ ] Production NS quota, and an alert when the proxy fails.
- [ ] Dutch text (app, listing and graphics) read by a native speaker.
- [ ] Update "Status" in the main README after launch.

The permanent app ID will be `com.dontsaybojio.reisje.android`. It can't change after the first upload.

## Data safety: draft answers

Based on PRIVACY.md and the code. You make this declaration, so check it against the current form.

| Question | Draft answer | Why |
|---|---|---|
| Location | Not collected | Compared with the station list on the phone; never sent |
| Personal info, contacts, photos, messages, financial, health | Not collected | The app doesn't ask for or read them |
| Saved routes and settings | Not collected | Stored on the phone (and in the phone's own backup) |
| Station codes sent for train times | Declare in the form as processed ephemerally, for app functionality | Sent to the Reisje server for each request. The server caches the train times for 30 seconds, without linking them to a person |
| IP address | Check the form's current guidance | Used briefly for rate limiting; not stored by Reisje. Cloudflare handles the request |
| Shared with third parties | No | NS gets the station codes, not who asked |
| Encrypted in transit | Yes | HTTPS; cleartext is only allowed to localhost |
| Users can ask for deletion | Reset app, or uninstall. No account exists | |

Location permission is only requested after "Use my location", while the app is open. There's no background location.

## Making the screenshots again

All app screens are real captures of the Android app with sample routes and NS timetable data for Monday 11 January 2027. The captures are in `screenshots-source/screens/`, the Dutch ones in `screens/nl/`. The English and Dutch text sit side by side in `a.js`, `b.js` and `c.js`, as `L(english, dutch)`.

From `screenshots-source/`, with `playwright` installed, run `node render.js a b c` for English, or add `--lang nl` for Dutch. Output goes to `out/en/` and `out/nl/`: copy it to `graphics/` in the language's folder. `render.js` points at a Playwright browser in this Mac's cache; change `executablePath` on another machine.

**Foldables and tablets.** Run `node render-large.js a b c`, and again with `--lang nl`. It writes straight to `graphics/<style>/foldable/` and `tablet/`, and prints a note when text leaves the image or touches the app's screens. The layouts are in `a-large.js`, `b-large.js` and `c-large.js`; the shared blocks and card positions are in `large.js`. The captures in `screens/large/` come from commit `c450ff7`, with the same routes and clock as the phone ones, in these windows: `sq` 850 × 850 dp, `wide` 880 × 660 dp, `out` 400 × 640 dp and `tab` 1280 × 800 dp. The widgets and the "Put on top at set times" panel are reused from the phone captures.
