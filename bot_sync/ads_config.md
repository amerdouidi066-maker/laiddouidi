# Quest Vault — دليل ربط الإعلانات (تطبيق أندرويد + بوت تيليجرام)

## 1. إعلانات تطبيق أندرويد (مربوطة جاهزة عبر Google AdMob)
التطبيق مدمج فعلياً مع مكتبة **Google Mobile Ads SDK (`play-services-ads:25.6.0`)**:
- **فتح الصندوق:** يتطلب مشاهدة **إعلانين (2)** بنجاح.
- **فتح الجائزة الأسبوعية:** يتطلب مشاهدة **إعلان واحد (1)** بنجاح.
- حالياً يستخدم التطبيق **مُعرّفات الاختبار الرسمية من Google** حتى لا يحدث أي حظر لحسابك أثناء التجربة.

### كيف تفعّل الأرباح الحقيقية؟
1. أنشئ حساباً في **[Google AdMob](https://admob.google.com/)** وأضف تطبيق Android.
2. أنشئ وحدة إعلانية من نوع **Rewarded (بمكافأة)**.
3. افتح الملف `app/src/main/res/values/strings.xml` واستبدل القيم التالية بمُعرّفاتك الحقيقية:
   - `admob_app_id` → معرّف التطبيق (`ca-app-pub-XXXXXXXXXXXXXXXX~XXXXXXXXXX`)
   - `admob_rewarded_box_unit_id` → وحدة الإعلان للصناديق (`ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX`)
   - `admob_rewarded_weekly_unit_id` → وحدة الإعلان للجائزة الأسبوعية (`ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX`)

---

## 2. أفضل شبكات الإعلانات لبوت تيليجرام / Mini App
لربط **البوت نفسه** بإعلانات بمكافأة (نفس القاعدة: **إعلانان للصندوق** و**إعلان واحد للجائزة الأسبوعية**)، هذه أفضل 3 منصات حالياً:

| المنصة | الأفضل لـ | الدفع | الحد الأدنى |
|---|---|---|---|
| **[Adsgram](https://adsgram.ai/)** | الأفضل للبوتات وMini Apps (إعلانات فيديو ومهام داخل تيليجرام) | USDT (شبكة TON) | ~10 USDT |
| **[Monetag](https://monetag.com/)** | أسهل دمج وسحب أسبوعي بطرق تقليدية | PayPal / Payoneer / Crypto | $5 |
| **[RichAds](https://richads.com/)** | توسّع عالمي واستهداف مستخدمي Telegram Premium | USDT / تحويل بنكي | حسب الحساب |

### كيف تربط البوت بملف `ad_rewards_webhook.py`؟
1. ضع المتغيرات التالية في بيئة السيرفر (لا تضعها داخل الكود أو GitHub):
   - `AD_WEBHOOK_SECRET` — المفتاح السري من لوحة Adsgram / Monetag للتحقق من توقيع الإعلان (`HMAC-SHA256`).
   - `MONGO_URI` — رابط قاعدة بيانات MongoDB للبوت.
   - `MONGO_DB_NAME` — اسم قاعدة البيانات (افتراضياً `quest_vault`).
2. عند وصول callback من شبكة الإعلانات بعد إكمال الفيديو:
   - تحقّق من التوقيع عبر `verify_webhook_signature(raw_body, header_sig)`.
   - استدعِ `record_verified_ad_view(telegram_id, action, target_id, provider, event_id)`:
     - إذا كان `action = "box_unlock"` → يعيد `"unlocked": True` بعد **إعلانين (2)**.
     - إذا كان `action = "weekly_prize"` → يعيد `"unlocked": True` بعد **إعلان واحد (1)**.
   - بعد منح الفتح، استدعِ `reset_ad_progress(...)`.
