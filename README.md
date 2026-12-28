# Tile Valley — نسخهٔ اندروید

اپ اندروید بازی «Tile Valley · Mahjong Match Puzzle» که همان بازی HTML را داخل یک WebView آفلاین اجرا می‌کند. بدون اینترنت هم بازی کار می‌کند و رکوردها در حافظهٔ خود گوشی ذخیره می‌شود.

فایل نصبی آماده (APK) در بخش [Releases](https://github.com/meisam0083/tile-valley-apk/releases/latest) همین ریپو هست: `Tile-Valley-1.2.apk`.

## درآمدزایی (تبلیغات و خرید درون‌برنامه‌ای)

بازی برای انتشار در گوگل پلی به این روش‌های درآمدی مجهز است:

- **تبلیغات AdMob**:
  - تبلیغ پاداش‌دار (Rewarded): گرفتن یک بوستر اضافه وقتی بوستر تمام شده، ۲۰ ثانیهٔ اضافه برای ادامه پس از باخت، و دوبرابر کردن سکه‌های پایان مرحله.
  - تبلیغ میان‌برنامه‌ای (Interstitial): بین مراحل (وقتی تعداد بردها زوج شود و «حذف تبلیغات» خریده نشده باشد).
- **خرید درون‌برنامه‌ای با Google Play Billing**: «حذف تبلیغات» (`remove_ads`) و بسته‌های سکه (`coins_500`، `coins_2000`، `coins_6000`).
- **اقتصاد سکه**: هر برد بر اساس ستاره‌ها سکه می‌دهد، هدیهٔ روزانه ۵۰ سکه، و فروشگاه داخل بازی برای خریدن بوستر و بسته‌های سکه.

### برای فعال کردن درآمد واقعی این کارها لازم است

1. در AdMob (`admob.google.com`) یک اپ اندروید بساز و دو واحد تبلیغاتی بساز: Rewarded و Interstitial.
2. شناسه‌ها را جایگزین کن:
   - `app/src/main/java/com/tilevalley/game/MainActivity.java` ← `REWARDED_AD_UNIT` و `INTERSTITIAL_AD_UNIT`
   - `app/src/main/AndroidManifest.xml` ← مقدار `com.google.android.gms.ads.APPLICATION_ID`
   (الان شناسه‌های تست رسمی گوگل هستند و تبلیغ آزمایشی نشان داده می‌شود.)
3. در Play Console → Monetize → Products → In-app products این محصولات را با همین شناسه‌ها بساز: `remove_ads`، `coins_500`، `coins_2000`، `coins_6000`. قیمت‌های نمایشی در بازی (`COIN_PACKS` و `REMOVE_ADS_PRICE` در `assets/index.html`) را با قیمت همان محصولات یکی کن.
4. سیاست حریم خصوصی و فرم Data safety (اعلام استفاده از شناسهٔ تبلیغاتی / Advertising ID).

## ساختار پروژه

- `app/src/main/assets/index.html` — خود بازی (شامل فروشگاه، سکه و قلاب تبلیغ/خرید)
- `app/src/main/java/com/tilevalley/game/MainActivity.java` — اکتیویتی WebView + AdMob + Google Play Billing + پل جاوااسکریپت (`AndroidAds`)
- `app/src/main/res/...` — آیکون‌ها، نام برنامه (`values/strings.xml`)، رنگ‌ها و تم
- `app/src/main/AndroidManifest.xml` — پیکربندی (پرتره، مجوز AD_ID، meta-data مربوط به AdMob)
- `app/build.gradle.kts` — نسخه، وابستگی‌ها (play-services-ads و billing) و تنظیم امضا

## باز کردن در Android Studio

1. پوشهٔ `android` را با Android Studio باز کنید (File → Open).
2. بگذارید Gradle Sync تمام شود.
3. Run ▶ روی دستگاه یا شبیه‌ساز.

برای خروجی نصبی: Build → Build App Bundle(s)/APK(s) → Build APK(s). یا در خط فرمان:

```bash
./gradlew assembleRelease   # APK
./gradlew bundleRelease     # AAB برای گوگل پلی
```

خروجی‌ها در `app/build/outputs/` ساخته می‌شوند.

## کلید امضا

کلید امضا در این ریپوی عمومی نیست. اگر `keystore/tilevalley-release.keystore` را نداری، در پوشهٔ `android` اجرا کن:

```bash
mkdir -p keystore
keytool -genkeypair -keystore keystore/tilevalley-release.keystore -alias tilevalley \
  -keyalg RSA -keysize 2048 -validity 10000 -storepass tilevalley -keypass tilevalley \
  -dname "CN=Tile Valley, O=Tile Valley, C=IR"
```

و فایل `keystore.properties` کنار `settings.gradle.kts` بساز:

```properties
storePassword=tilevalley
keyAlias=tilevalley
keyPassword=tilevalley
```

اگر این دو نبودند، خروجی بدون امضا ساخته می‌شود.

## تغییر بازی یا متادیتا

- تغییر بازی: فایل `app/src/main/assets/index.html` را جایگزین کنید.
- تغییر نام برنامه: `app/src/main/res/values/strings.xml`
- تغییر آیکون: فایل‌های `res/mipmap-*/ic_launcher.png` و `ic_launcher_fg.png`
- نسخه: `versionCode` و `versionName` در `app/build.gradle.kts`
