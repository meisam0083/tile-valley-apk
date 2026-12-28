# درآمدزایی Tile Valley — الگو از بازی‌های مشابه در گوگل پلی

## بازی‌های مشابه چه می‌کنند؟

**Vita Mahjong (Vita Studio)** — رایگان با تبلیغات و خرید درون‌برنامه‌ای؛ ۴۵۰ میلیون+ نصب و امتیاز ۴.۸۶ از ۵ (AppBrain).
- «حذف تبلیغات» یک‌باره **۵.۹۹ دلار** (در فهرست خرید App Store؛ در Play هم مشابه)
- اشتراک: هفتگی ۲.۹۹ / ماهانه ۵.۹۹ / سالانه ۱۹.۹۹ دلار
- بسته‌های مصرفی (سکه و بوستر) از ۰.۹۹ تا ۱۴.۹۹ دلار
- نظرات کاربران: تبلیغ پاداش‌دار برای «زنده کردن بازی» بعد از باخت، گرفتن Hint، Shuffle و Undo؛ خرید سکه
- طبق تحلیل LinkedIn، اولین جلسهٔ بازی بدون تبلیغ است تا بازیکن بماند

**Mahjong Treasure Quest (Vizor)** — خرید درون‌برنامه‌ای از ۱.۹۹ تا ۹۹.۹۹ دلار (حتی بستهٔ سکهٔ ۴۹.۹۹)، بوستر و جان/انرژی؛ «تماشای تبلیغ برای جایزه» هم دارد که برای تعادل اقتصاد بازی محدود شده است.

**Mahjong Solitaire (MobilityWare)** — رایگان با تبلیغات و IAP، و در گوگل Play Pass هم هست (درآمد از اشتراک Play Pass).

**الگوی مشترک این دسته (پازل/سولیتیر):**
1. تبلیغ پاداش‌دار اختیاری در لحظه‌های سخت: ادامه پس از باخت (Revive)، بوستر وقتی تمام شده (Hint / Shuffle / Undo)، دوبرابر کردن جایزه
2. تبلیغ میان‌برنامه‌ای بعد از مرحله — در نقاط طبیعی، با فاصله و سقف، نه در اولین جلسه
3. «حذف تبلیغات» یک‌باره به‌عنوان خرید درون‌برنامه‌ای + اشتراک اختیاری
4. اقتصاد سکه و بوستر: سکه از برد/ستاره/هدیهٔ روزانه؛ خرید بوستر با سکه؛ بسته‌های سکهٔ پولی
5. تعادل: تبلیغ پاداش‌دار زیاد و اختیاری، تبلیغ اجباری کم

## چه چیزی در بازی پیاده شد

- **سکه**: هر برد ۲۰ سکه به ازای هر ستاره (۳ ستاره = ۶۰)؛ هدیهٔ روزانه ۵۰ سکه؛ نمایش سکه در منو و فروشگاه
- **فروشگاه**: بستهٔ ۳تایی Hint / Shuffle / Undo هر کدام ۱۲۰ سکه؛ «حذف تبلیغات» ۲.۹۹ دلار؛ بسته‌های سکه ۵۰۰ / ۲۰۰۰ / ۶۰۰۰ به قیمت ۰.۹۹ / ۲.۹۹ / ۴.۹۹ دلار
- **بوستر تمام‌شده**: پنجرهٔ انتخاب — تماشای تبلیغ (+۱) یا خرید ۱ بوستر با ۵۰ سکه؛ بوسترهای خریداری‌شده در مرحلهٔ بعد خودکار مصرف می‌شوند
- **تبلیغ پاداش‌دار (AdMob)**: +۱ بوستر، ادامه پس از باخت با ۲۰+ ثانیه (یک بار در هر مرحله)، دوبرابر کردن سکه‌های پایان مرحله
- **تبلیغ میان‌برنامه‌ای**: بعد از برد، وقتی تعداد بردها زوج شود و «حذف تبلیغات» خریده نشده باشد — پیش از رفتن به مرحلهٔ بعد / تکرار / منو
- **اندروید**: AdMob (با شناسه‌های تست رسمی گوگل) + Google Play Billing برای `remove_ads`, `coins_500`, `coins_2000`, `coins_6000`؛ پل جاوااسکریپت `AndroidAds`
- **نسخهٔ وب/HTML**: وقتی اپ اندروید نباشد، به‌جای تبلیغ واقعی یک «تبلیغ آزمایشی» ۴ ثانیه‌ای نشان داده می‌شود تا رفتار بازی قابل تست باشد

## کارهای سمت تو (برای درآمد واقعی)

1. **AdMob** (admob.google.com): یک اپ اندروید بساز → App ID + دو واحد تبلیغاتی Rewarded و Interstitial؛ جایگزین کن در `AndroidManifest.xml` و `MainActivity.java` (`REWARDED_AD_UNIT`, `INTERSTITIAL_AD_UNIT`). الان شناسه‌ها تستی هستند.
2. **Play Console → Monetize → In-app products**: محصولات `remove_ads` (غیرمصرفی)، `coins_500`, `coins_2000`, `coins_6000` (مصرفی). قیمت‌ها را با `COIN_PACKS` و `REMOVE_ADS_PRICE` در `assets/index.html` یکی کن.
3. **Play Console → App content**: سیاست حریم خصوصی (URL) + فرم Data safety (اعلام Advertising ID و خریدها).
4. برای نسخهٔ وب/PWA: تبلیغ واقعی وب به حساب AdSense/AdMob وب نیاز دارد؛ در نسخهٔ فعلی تبلیغ آزمایشی است.

## منابع
- Vita Mahjong — App Store (فهرست خرید درون‌برنامه‌ای): https://apps.apple.com/ca/app/vita-mahjong/id6468921495
- Vita Mahjong review 2026 (قیمت‌ها و اشتراک‌ها): https://iosapplists.com/vita-mahjong-review-2026/
- Vita Mahjong — AppBrain (نصب و امتیاز): https://www.appbrain.com/app/vita-mahjong/com.vitastudio.mahjong
- What's Wrong With Vita Mahjong? (اولین جلسهٔ بدون تبلیغ): https://www.linkedin.com/pulse/whats-wrong-vita-mahjong-michael-khripin-xr2xf
- Mahjong Treasure Quest — Sensor Tower / Play / FAQ: https://app.sensortower.com/overview/1098189387 ، https://play.google.com/store/apps/details?id=com.vizorapps.mahjong
- Mahjong Solitaire — Play Store (Play Pass): https://play.google.com/store/apps/details?id=com.mobilityware.MahjongSolitaire
- Mahjong Solitaire Classic — Play Store: https://play.google.com/store/apps/details?id=mahjong.free.games
