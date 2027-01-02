# App Store release

What's ready, what blocks the release, and every step from here to the App Store. Checked against Apple's pages on 2 January 2027.

| What | Where |
|---|---|
| Listing text, English (default) and Dutch. One file per field in App Store Connect | `en-GB/`, `nl-NL/` |
| Screenshots from the real app, 1206 × 2622 (the required size), 4 per language | `screenshots/` inside each language |
| Notes for App Review | `review_information/notes.txt` |
| Support page, for the Support URL | [`SUPPORT.md`](../../SUPPORT.md) |
| Privacy policy | [`PRIVACY.md`](../../PRIVACY.md) |
| Version and build number, for app and widget | `iosApp/Configuration/Shared.xcconfig` |
| Your team ID, not in git | `iosApp/Configuration/Signing.local.xcconfig` |
| Privacy manifest: the restricted iOS functions the app uses, and why | `iosApp/iosApp/PrivacyInfo.xcprivacy` |
| Upload settings for the command line | `iosApp/ExportOptions.plist` |

## Blocks the release

- [ ] **NS API terms are unread** ([phase 0 decisions](../../docs/phase-0-decisions.md)). App Review can ask for proof that an app may use another company's service (guideline 5.2.2). Get NS's answer in writing: a public app, one key behind the proxy, 30 seconds of caching, the quota, and any attribution line.
- [ ] **Apple Developer Program membership**, paid yearly, on your own account. With an individual account, the App Store shows your legal name as the seller.
- [ ] **EU trader status** in App Store Connect. Without it, you can't submit a new app, and it can't be sold in the EU, so not in the Netherlands either.
- [ ] **`SUPPORT.md` on `main`.** The Support URL gives a 404 until then.
- [ ] **`APP_STORE_ID` in `Links.kt`** (step 3). Until then, **Rate us** says the app isn't in the store yet, which a reviewer can see as unfinished.
- [ ] **The widgets on a real iPhone**: an hour without opening the app, and the Lock Screen. Neither has been checked yet ([phase 6 notes](../../docs/phase-6-notes.md)).

## Could cause a rejection

- **The Nearest station screen.** It explains location before iOS asks, and has **Skip** and **I'll pick stations myself**. Apple sometimes rejects a screen before a permission prompt that lets people put the prompt off (guideline 5.1.1). Here it's a real choice between two ways to start, and the review notes say so. If Apple objects, leave the screen out of the first launch and ask only when someone taps a location button in New favourite.
- **Widgets in the description.** The reviewer may try them, so test them in the TestFlight build and not only from Xcode.

## Steps

### 1. Set your team

```sh
cp iosApp/Configuration/Signing.local.xcconfig.example iosApp/Configuration/Signing.local.xcconfig
```

Fill in the Team ID from [your Apple account](https://developer.apple.com/account) ▸ **Membership details**, and sign in to the same account in **Xcode ▸ Settings ▸ Accounts**.

Open `iosApp/iosApp.xcodeproj`. Under **Signing & Capabilities**, `iosApp` and `ReisjeWidgetExtension` should both show your team without errors. Xcode registers these; if it can't, add them by hand under [Identifiers](https://developer.apple.com/account/resources/identifiers/list):

| Kind | Identifier |
|---|---|
| App ID, with App Groups | `com.dontsaybojio.reisje.ios` |
| App ID, with App Groups | `com.dontsaybojio.reisje.ios.widget` |
| App Group | `group.com.dontsaybojio.reisje` |

The bundle ID can't change after the first upload.

### 2. Create the app in App Store Connect

[App Store Connect](https://appstoreconnect.apple.com) ▸ **Apps ▸ + ▸ New App**:

| Field | Value |
|---|---|
| Platform | iOS |
| Name | `en-GB/name.txt`. Names are unique in the store: if it's taken, try "Reisje: Dutch train times" |
| Primary language | English (U.K.) |
| Bundle ID | `com.dontsaybojio.reisje.ios` |
| SKU | `reisje-ios` |

Set the trader status under **Business** now, because Apple may take time to check it.

### 3. Fill in the app's number

Copy the **Apple ID** (a number) from **App Information** to `APP_STORE_ID` in `shared/src/commonMain/kotlin/com/dontsaybojio/reisje/platform/Links.kt`:

```kotlin
private val APP_STORE_ID: String? = "1234567890"
```

### 4. Choose the version

In `iosApp/Configuration/Shared.xcconfig`:

- `MARKETING_VERSION` is `2026.1`, the same as Android. Choose the final one before the first release: after it, the number can only go up, so `1.0` is no longer possible.
- `CURRENT_PROJECT_VERSION` goes up by one for every upload, also for the same version.

### 5. Test on an iPhone

Run the `iosApp` scheme with the **Release** configuration on a real iPhone (**Product ▸ Scheme ▸ Edit Scheme ▸ Run**; set it back to Debug after). Check first launch with and without location, trains on mobile data, airplane mode, both languages, and the widgets for an hour.

### 6. Upload

**In Xcode:** choose **Any iOS Device** ▸ **Product ▸ Archive** ▸ **Distribute App ▸ App Store Connect**.

**Or on the command line,** from the root of the repository:

```sh
xcodebuild archive -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release \
  -destination 'generic/platform=iOS' -archivePath build/Reisje.xcarchive -allowProvisioningUpdates
xcodebuild -exportArchive -archivePath build/Reisje.xcarchive -exportPath build/export \
  -exportOptionsPlist iosApp/ExportOptions.plist -allowProvisioningUpdates
```

The second command uploads straight away. Apple processes the build and emails you about problems, such as a missing privacy reason.

### 7. TestFlight

Add yourself under **Internal Testing**: no review needed. Testers outside your team need a short review of the first build. Use it for a few days, widgets included.

### 8. Fill in the listing

On the version's page, in **English (U.K.)**, and again after adding **Dutch**:

| Field | File |
|---|---|
| Screenshots, iPhone with Dynamic Island (medium display) | `screenshots/1-home.jpg` to `4-dark.jpg`, in order |
| Promotional text | `promotional_text.txt` |
| Description | `description.txt` |
| Keywords | `keywords.txt` |
| Support URL | `support_url.txt` |
| Marketing URL | `marketing_url.txt` |
| What's New (from the second version on) | `release_notes.txt` |
| Name, subtitle and privacy policy URL (under **App Information** and **App Privacy**) | `name.txt`, `subtitle.txt`, `privacy_url.txt` |

And once for the whole app:

| Setting | Value |
|---|---|
| Category | Travel. Second: Navigation |
| Price | Free |
| Availability | All countries, or only the Netherlands and its neighbours |
| Copyright | `2027`, then your name or company |
| Content rights | Contains third-party content (train times from NS). Only say you have the rights once NS has confirmed it |
| Sign-in required | No |
| Review notes | `review_information/notes.txt`, plus your name, phone number and email |
| Release | Manually, so you choose the moment |

### 9. Privacy, age and encryption

You make these declarations, so check them against the current forms.

| Question | Draft answer | Why |
|---|---|---|
| App Privacy | **Data Not Collected** | Apple counts data as collected when it's kept longer than it takes to answer the request. The station codes and IP address aren't, and location never leaves the phone. This is no longer true if you add crash reporting or turn on logs in Cloudflare |
| Tracking | No | No ads, no analytics |
| Age rating | No to everything | Should give the lowest rating. The links in Settings open outside the app |
| Encryption | Not asked | `ITSAppUsesNonExemptEncryption` is off: the app only uses HTTPS |

### 10. Submit

Choose the build, then **Add for Review ▸ Submit**. If Apple rejects it, reply in App Store Connect; often an explanation is enough. After approval, press **Release This Version**.

### 11. After the release

- Tag the commit, for example `ios-2026.1`.
- Update "Status" in the main README.
- Raise both numbers in `Shared.xcconfig` for the next version.

## Coming up

**April 2027:** Apps built with the iOS 27.1 SDK or later need **iPhone Duo screenshots**: 1398 × 2034 (outer display) and 2007 × 2853 (inner). Xcode 27.3 has such an SDK, so the first update after that needs them. Check the app on the Duo simulator at the same time.

## Making the screenshots again

They're captures of the Release build on an iPhone 18 Pro simulator, with sample routes and live trains. App Store Connect refuses images with transparency, and simulator captures have it, so save them as JPEG:

```sh
xcrun simctl io booted screenshot home.png
sips -s format jpeg -s formatOptions 100 home.png --out home.jpg
```

For Dutch, launch the app with `xcrun simctl launch booted com.dontsaybojio.reisje.ios -AppleLanguages "(nl)"`. Some captures leave out the Dynamic Island. In this set it's in all of them, added from a second capture with `--mask=black` where needed.

The Google Play graphics can't be used here: they show Android captures and have other sizes.

## Sources

- [Screenshot sizes](https://developer.apple.com/help/app-store-connect/reference/app-information/screenshot-specifications)
- [Upcoming requirements](https://developer.apple.com/news/upcoming-requirements/)
- [App privacy details](https://developer.apple.com/app-store/app-privacy-details/)
- [EU trader status](https://developer.apple.com/news/?id=einwn76m)
- [Privacy manifests in Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform/multiplatform-privacy-manifest.html)
- [App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
