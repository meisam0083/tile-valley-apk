# Tile Valley — نسخهٔ اندروید

اپ اندروید بازی «Tile Valley · Mahjong Match Puzzle» که همان بازی HTML را داخل یک WebView آفلاین اجرا می‌کند. بدون اینترنت و بدون هیچ مجوز (permission) کار می‌کند و رکوردها در حافظهٔ خود گوشی ذخیره می‌شود.

فایل نصبی آماده (APK) در بخش [Releases](https://github.com/meisam0083/tile-valley-apk/releases/latest) همین ریپو هست: `Tile-Valley-1.1.apk`.

## فایل‌ها

- `Tile Valley 1.1.apk` — فایل نصبی آماده (امضاشده)
- `android/` — پروژهٔ کامل Android Studio

## نصب APK روی گوشی

1. فایل `Tile Valley 1.1.apk` را به گوشی منتقل یا از همین گفتگو دانلود کنید.
2. موقع نصب، اگر گوشی پرسید، اجازهٔ «نصب از این منبع / منبع ناشناس» را بدهید.
3. چون APK با کلید خودمان امضا شده، ممکن است Play Protect هشدار بدهد؛ گزینهٔ «Install anyway» را بزنید.

## ساختار پروژه

- `app/src/main/assets/index.html` — خود بازی (یک فایل HTML کامل)
- `app/src/main/java/com/tilevalley/game/MainActivity.java` — اکتیویتی WebView (تمام‌صفحه، نگه‌داشتن روشن ماندن صفحه، ذخیره/بازیابی وضعیت)
- `app/src/main/res/...` — آیکون‌ها، نام برنامه (`values/strings.xml`)، رنگ‌ها و تم
- `app/src/main/AndroidManifest.xml` — پیکربندی (پرتره، بدون مجوز، `exported=true`)
- `keystore/` — کلید امضا در این ریپوی عمومی نیست؛ برای امضای APK یک کلید خودت بساز (دستورش پایین آمده) یا از Android Studio استفاده کن.

## باز کردن در Android Studio

1. پوشهٔ `android` را با Android Studio باز کنید (File → Open).
2. بگذارید Gradle Sync تمام شود (خود Android Studio نسخهٔ لازم Gradle را دانلود می‌کند).
3. Run ▶ روی دستگاه یا شبیه‌ساز.

برای گرفتن خروجی نصبی: Build → Build App Bundle(s)/APK(s) → Build APK(s).

## تغییر بازی یا متادیتا

- تغییر بازی: فایل `app/src/main/assets/index.html` را جایگزین کنید و دوباره Build بگیرید.
- تغییر نام برنامه: `app/src/main/res/values/strings.xml`
- تغییر آیکون: فایل‌های `res/mipmap-*/ic_launcher.png` و `ic_launcher_fg.png`
- نسخه: `versionCode` و `versionName` در `app/build.gradle.kts` (و در `build-manual.sh`)
- نام پکیج: `com.tilevalley.game` (در `app/build.gradle.kts` و `build-manual.sh`)

## ساخت کلید امضا

اگر `keystore/tilevalley-release.keystore` را نداری، این دستور را در پوشهٔ `android` اجرا کن (JDK لازم دارد):

```bash
mkdir -p keystore
keytool -genkeypair -keystore keystore/tilevalley-release.keystore -alias tilevalley \
  -keyalg RSA -keysize 2048 -validity 10000 -storepass tilevalley -keypass tilevalley \
  -dname "CN=Tile Valley, O=Tile Valley, C=IR"
```

## ساخت بدون Android Studio (خط فرمان)

اسکریپت `build-manual.sh` همان مراحلی را که برای ساخت این APK استفاده شد اجرا می‌کند. نیاز دارد به: JDK 17+ (javac و keytool)، Android SDK با build-tools 35.0.0 و platform android-35، و دستور `zip`.

```bash
SDK_ROOT=/path/to/android-sdk ./build-manual.sh
```

خروجی: `Tile Valley 1.1.apk`
