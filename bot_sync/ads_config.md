# Quest Vault — دليل ربط الإعلانات (Start.io + AppLovin MAX + بوت تيليجرام)

## 1. إعلانات تطبيق أندرويد (نظام Waterfall الذكي)
النظام يعمل تلقائياً بالترتيب التالي داخل `app/src/main/res/values/strings.xml`:

1. **الأساسي: Start.io (`com.startapp:inapp-sdk:5.5.2`)**
   - السحب عبر **PayPal** بحد أدنى **50$** (NET 45) — للوصول إلى أول سحب بأسرع وقت بدون حساب بنكي جزائري.
   - الصق **App ID** من [portal.start.io](https://portal.start.io/) في `startio_app_id`.
2. **الاحتياطي التلقائي: AppLovin MAX (`com.applovin:applovin-sdk:13.7.1`)**
   - يعمل تلقائياً إذا لم يتوفر إعلان عند Start.io (أو لم يُحمّل).
   - السحب عبر **PayPal / Payoneer** بحد أدنى **100$** (**NET 15**).
   - انسخ من [dash.applovin.com](https://dash.applovin.com/) (باستخدام الحزمة `com.aistudio.questhelper.kqzmpw`):
     - `applovin_sdk_key`
     - `applovin_rewarded_box_unit_id`
     - `applovin_rewarded_weekly_unit_id`
3. **التجريبي المؤقت: Google AdMob**
   - يعمل فقط عندما تكون مفاتيح **Start.io** و**AppLovin** فارغة أثناء الاختبار.

*(قواعد الفتح: **فتح الصندوق = إعلانان**، **الجائزة الأسبوعية = إعلان واحد**).*

---

## 2. إعلانات بوت تيليجرام (`@ce_starsbot`)
| المنصة | الأفضل لـ | الدفع | الحد الأدنى |
|---|---|---|---|
| **[Adsgram](https://adsgram.ai/)** | الأفضل للبوتات وMini Apps | USDT (شبكة TON) → Bybit | 10 USDT (من 1 إلى 5 شهرياً) |
| **[Monetag](https://monetag.com/)** | طرق دفع تقليدية | PayPal / Payoneer / Skrill / USDT | 5$ (PayPal) |
| **[RichAds](https://richads.com/)** | مستخدمو Telegram Premium | USDT / تحويل بنكي | حسب الحساب |

### ربط البوت بملف `ad_rewards_webhook.py`
ضع في إعدادات بيئة السيرفر فقط (وليس داخل التطبيق أو GitHub):
- `AD_WEBHOOK_SECRET`
- `MONGO_URI`
- `MONGO_DB_NAME`
