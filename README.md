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

## Privacy and release checks

- Add a privacy policy that accurately discloses Appodeal and the selected mediation partners.
- Complete Google Play Data safety and advertising ID declarations based on the actual SDK/network configuration.
- Review Appodeal's GDPR/CCPA consent flow for the countries where the app is distributed.
- Test both ad placements in Appodeal test mode before switching to live ads.
