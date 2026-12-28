# Tile Valley — Android

The game runs locally in an Android WebView. The HTML game and its saved progress remain unchanged.

## Android application ID

`com.tilevalley.meisam`

Changing the application ID creates a separate Android app identity. It is not an update to an existing Play Store listing published with `com.tilevalley.game`.

## Advertising — Appodeal

Appodeal SDK 4.4.0 is integrated for the two formats currently called by the game:

- Rewarded video: extra booster, +20 seconds after a loss, and double level coins.
- Interstitial: shown at the existing between-level trigger.

The app key configured in `MainActivity.java` must belong to an Appodeal dashboard app whose Android package/bundle ID is exactly `com.tilevalley.meisam`. If the key was created for the old package, update the package in Appodeal or create a new Appodeal app/key.

The project includes Appodeal core plus selected demand adapters (Amazon, AppLovin, BidMachine, Bigo, Chartboost, DT Exchange, InMobi, Meta, Mintegral, MobileFuse, Moloco, Unity Ads, Vungle and Yandex). AdMob is intentionally not included. Keep the corresponding networks enabled in the Appodeal dashboard and connect any network accounts the dashboard requests. Appodeal recommends at least 2–3 enabled networks.

## Google Play Billing

The existing in-app products remain:

- `remove_ads` — non-consumable
- `coins_500`, `coins_2000`, `coins_6000` — consumable

Create these exact product IDs in Play Console before testing purchases. Purchases should be tested using an internal testing track and a licensed tester account.

## Build

Open the project root in Android Studio and allow Gradle sync to finish.

- APK: Build → Build Bundle(s) / APK(s) → Build APK(s)
- AAB: Build → Build Bundle(s) / APK(s) → Build Bundle(s)

Outputs are under `app/build/outputs/`.

A release signing key is not included in this public repository. Configure a private keystore locally before creating a release build for Google Play. Do not commit the keystore or its passwords to this repository.

Command line:

- `./gradlew assembleRelease` — signed APK (needs `keystore.properties` and `keystore/tilevalley-release.keystore` in the project root)
- `./gradlew bundleRelease` — signed AAB

## Release 1.3

- Package: `com.tilevalley.meisam` · versionName `1.3` · versionCode `4` · compileSdk 36 · targetSdk 36 (Google Play requires API 36 for new apps and updates since Aug 31, 2026)
- Immersive fullscreen also set through `WindowInsetsController` for Android 11+ (edge-to-edge is enforced from targetSdk 35)
- Appodeal SDK 4.4.0 (rewarded video + interstitial), initialized in `MainActivity`
- Fixed the manifest (broken literal `\n` characters and missing `INTERNET` / `ACCESS_NETWORK_STATE` permissions)
- Fixed the Appodeal initialization callback imports for SDK 4.x (`com.appodeal.ads.initializing.*`)
- AdMob mediation adapter removed: it needs an AdMob App ID meta-data entry in the manifest, otherwise AdMob crashes at init. Add it back (with `com.google.android.gms.ads.APPLICATION_ID` meta-data) once an AdMob app ID is available.

## Privacy and release checks

- Add a privacy policy that accurately discloses Appodeal and the selected mediation partners.
- Complete Google Play Data safety and advertising ID declarations based on the actual SDK/network configuration.
- Review Appodeal's GDPR/CCPA consent flow for the countries where the app is distributed.
- Test both ad placements in Appodeal test mode before switching to live ads.
