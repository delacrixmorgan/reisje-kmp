# Phase 4: Managing favourites

Date: 2026-12-20. Checked on the Android emulator and the iOS 27.2 simulator (iPhone 18 Pro) with live NS answers through the local proxy. 102 unit tests pass on both platforms (24 new). All 7 iOS UI tests pass, including the new `testManageFavourites`.

## Where things are

| What | Where |
|---|---|
| Favourites interface, list operations, in-memory version (tests, gallery) | `shared/.../data/FavouritesRepository.kt` |
| Favourites stored with DataStore, file format | `.../data/DataStoreFavouritesRepository.kt` |
| Direct-trains check before saving | `.../data/DirectTrainCheck.kt` |
| Form rules (what can be saved, the way back, default colour, on-top rule) | `.../presentation/FavouriteForm.kt` |
| New favourite and Edit favourite (one ViewModel) | `.../presentation/FavouriteFormViewModel.kt`, `.../ui/favourite/FavouriteFormScreen.kt` |
| Edit mode | `.../presentation/EditFavouritesViewModel.kt`, `.../ui/edit/EditFavouritesScreen.kt` |
| Undo, now timed app-wide | `.../presentation/UndoDelete.kt` |
| New components | `EditFavouriteRow`, `DashedButton`, `NameField`, `StationResultsList`, `TimeRangeRow`, `TimeWheels` (`Editing.kt`); `SwipeToDelete`, `LongPress`/`pressable`, `onPressDown`, `animatePlacement` (`Gestures.kt`); `UndoToastHost`, and `MoreMenu(touchPoint = …)` (`Overlays.kt`) |
| Navigation | `App.kt`: `Screen.NewFavourite`, `Screen.EditFavourites`, `Screen.EditFavourite(id)` |
| Tests | `commonTest/.../data/FavouritesRepositoryTest.kt`, `.../presentation/FavouriteFormTest.kt`; iOS `SpikeUITests.testManageFavourites` |

## Storage

- **Typed DataStore (`datastore-core-okio` 1.3.0) holding plain JSON**, not Preferences or a protobuf. The file is `favourites.json` in the same data folder as the caches: app storage on Android, the **App Group container on iOS**. The Swift widget in phase 6 can decode it directly.
- Format: `{"version":1,"favourites":[{"id","from":{"code","name","shortName"},"to":{…},"name","color":"blue|orange|green|ink","onTop":{"days":["MONDAY",…],"start":"06:00","end":"10:00"}}]}`. List order is the manual order.
- Every change updates the in-memory list at once; one background writer then stores the newest list. Writes that pile up are merged, and a failed write keeps the list in memory.
- An unreadable file starts an empty list instead of crashing on every launch. An entry this version can't read (an unknown colour, say) is skipped. Unknown fields are ignored.
- The app shows only the background until the file has been read (a few ms), so an empty Home never flashes before the stored list.
- **A fresh install starts empty.** The sample favourites are gone from the app. In debug builds the developer menu has **Add sample favourites** and **Delete all favourites**.

## Rules decided for this phase

| Rule | Decision |
|---|---|
| Direct-trains check | Asked as soon as both stations are set. First the trips leaving now (which also fills the cache, so the new card has times at once). If none of those is direct, the trains after 07:59 on the next weekday. Only if both have none: "No direct trains between these stations.", and Save is off. Zaandam → Haarlem shows it live. |
| Check fails (offline, server error) | "Couldn't check for direct trains. You can still save." **Saving is allowed.** A favourite without direct trains later shows "No direct trains right now" on its card, which is honest. Blocking would stop someone on a train with no signal from saving a route. |
| Save while checking | Save stays on and waits for the answer. A pair with no direct trains still isn't saved. |
| Same station twice | "Pick two different stations." Save off. |
| A route that's already saved | "You've already saved this route." Save off (edit the existing one instead). Editing a favourite may keep its own route. |
| The way back | On by default. Same colour, **no name** (the user can name it later). The toggle is hidden when the way back is already a favourite. Its caption names the route once both stations are set. |
| Default colour | Blue for the first favourite, then the first colour not in use yet, then blue again. |
| Name | Optional, at most 24 characters (it has to fit a name chip on a small widget). Trimmed on save. A chip next to the field previews it in the chosen colour. |
| Station search | Before typing: the stations already in your favourites. Then the phase 2 local search, 8 results. The keyboard's search key takes the best match for the text in the field (searched afresh, not taken from the list on screen, which can lag a fast typist). Picking From moves straight on to an empty To. Results show under "Stations" with a yellow check on the station already chosen. |
| "Nearest" | Wired up (`NearestStationSource`): the nearest station fills an empty From with the "Nearest" tag, and the search starts at To. **Phase 5 provides location.** Until then From starts empty. Swapping removes the tag. |
| On top | Only in Edit favourite, as in the designs. Turning it on the first time gives Mon–Fri 06:00–10:00. With no day chosen it says "Pick at least one day." and saves as off. Times come from two snapping wheels (hours, and minutes in steps of 5) in a bottom dialog. Ranges across midnight are allowed (phase 2 rule). |
| "Big countdown" badge | On the first favourite in the manual order, which is **pinned** at the top (changed 2026-12-22; it used to follow the main card). It can't be dragged and nothing can be dragged above it. **Make big countdown** on another row puts that one first and moves the old one to second. A favourite whose on-top hours give it the main card right now stays in its place and shows those hours. Rechecked every minute. |
| Reorder | All but the pinned first row: drag the ≡ handle, or touch and hold the row. Rows swap when the dragged row's middle passes a neighbour's. The new order is stored once you let go. Haptic tick on each swap. Screen readers get **Move up / Move down** actions. Reduced motion: neighbours jump instead of sliding. |
| Delete from Edit mode | Swipe a row left: deleted at once, with the Undo toast on Edit mode (changed 2026-12-22; the round button and its dialog are gone). Screen readers get a **Delete** action. |
| Delete from Edit favourite | Dialog → back to where Edit favourite was opened, with Undo. A Route screen for that favourite closes too. From Route's ··· menu that means Home ("Home, with Undo" in the flow map). |
| Touch-and-hold menu (Home) | On the main card and the "Also saved" rows: Edit favourite · Add as widget · Delete (then the dialog). It opens **where the finger is**, or above it when there's no room below. Screen readers get "More actions", plus Edit favourite and Delete as direct actions. |
| Swipe to delete | "Also saved" rows on Home (not the big card: too easy to hit) and every row in Edit mode, the pinned one included (added 2026-12-22). Swipe left: red Delete shows behind. Past 40% (or a quick flick) it deletes **at once, with Undo, no dialog**. A swipe is deliberate, Undo covers mistakes, and a dialog after a swipe feels like being asked twice. DESIGN.md §10 says "one confirmation dialog for Delete". That still holds for the menu and buttons. Change `FavouriteActions.deleteNow` if you want the dialog here too. |
| Undo timer | The 5 seconds now run in `UndoDelete` (app scope), not on Home, so they carry on across screens (Edit mode → Done → Home). A newer delete restarts them. |
| Saving New favourite | Closes back to where it was opened (Home, the empty Home, or Edit mode). **Phase 6** puts "Add a widget" between saving and going back. |
| Unsaved changes | Close (×) or Back discards them without asking. |
| Empty Home | A white card: "No routes yet", the `03-empty-home.png` text, and "Add your first route". The floating button and Edit are hidden. **Phase 5** brings the full design (route-line picture, tips). |

## Changes to existing components

- **`PillButton` disabled state:** the label fades to 45%, and the fill stays. It used to fade everything through `Modifier.alpha`. On the Android emulator, a button that went from disabled to enabled then lost its yellow fill (the Save button). Drawing without the alpha layer fixed it.
- `CountdownHero`, `MessageHero` and `SavedRouteRow` take an optional `longPress`.
- `StationRouteField` takes `onSearchDone` (the keyboard's search key). Its field uses word capitals, no autocorrect, and the Search IME action.
- `StationEnd` moved from `ui.components` to `domain`.
- New dependency: `androidx.datastore:datastore-core-okio` 1.3.0 (plus `okio` 3.18.2), in `shared` common code.

## Checked on devices

- **Android emulator, live data:** fresh install → empty Home → New favourite: "zaan" → Zaandam, "ams c" + search key → Amsterdam Centraal, name "To work" (chip preview), orange, way back on → Home shows both with live times. Zaandam → Haarlem: "No direct trains between these stations.", Save off. Airport saved without its way back. Force-stop and relaunch: all three back. `favourites.json` read with `run-as` is the JSON above. Edit mode: dragged Airport to the top (lifted row with shadow, badge followed, order stored). Edit favourite: named the way back "Home", turned on on-top hours (Mon–Fri plus Sunday, 13:00–10:00 via the wheel). Home then put it on the main card with "On top 13:00–10:00". Touch and hold on Airport → menu at the finger → Delete → dialog → toast. Swipe on To work → deleted → Undo brought it back. At 2× text, Edit mode and Edit favourite don't clip.
- **iOS simulator:** `testManageFavourites` runs the same flow. It includes the no-direct case, a drag on the handle, Edit favourite with on-top hours, delete with Undo, and a terminate and relaunch. Screenshots are attached to the test result. The other 6 UI tests now set up sample favourites first through the debug menu.

## Not done, or left for later phases

- **Location (phase 5):** "Nearest" works once a `NearestStationSource` provides a station. Bind the real one in `AppModule`.
- **Add as widget (phase 6):** still does nothing, in Route's ··· menu and the new touch-and-hold menu. Deleting a favourite doesn't tell widgets yet. The dialog already says "any widget showing it goes blank".
- **Dark mode (phase 7):** the new screens use theme colours throughout, but they haven't been looked at in dark mode on a device.
- **Screen readers (phase 7):** the time wheels are adjusted with custom Earlier/Later actions rather than an adjustable control. Check that with VoiceOver and TalkBack.
- **Dutch** strings for this phase are a first pass for the phase 7 review.
- Dragging doesn't scroll the list when it reaches the screen's edge. With a handful of favourites it fits, but a long list would need it.
