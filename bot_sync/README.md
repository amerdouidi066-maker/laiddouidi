# ربط البوت بتطبيق 𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕 🖤 (مزامنة فورية)

هذا السكربت (`firestore_sync.py`) يربط قاعدة بيانات البوت (`MongoDB`) بقاعدة بيانات التطبيق السحابية (`Firebase Firestore`) بشكل آمن وفوري:

- **صناديق الألعاب (`games` → `botBoxes`):** كل لعبة أو صندوق مضاف أو معدّل في البوت يظهر تلقائياً داخل التطبيق مع مهامه وتفاصيله وشارة **بوت / BOT**.
- **بيانات المستخدم (`users` → `users/{uid}`):** عند ربط **Telegram ID** في التطبيق يتزامن الرصيد الفعلي (`tokens`)، عدد الدعوات (`invites`)، حالة الصندوق الأول المجاني (`first_box_free`)، اللغة، واسم المستخدم.
- **الحسابات المسجّلة (`accounts` → `users/{uid}/trackedAccounts`):** تُنقل فقط المعلومات الآمنة لكل بريد مسجّل (`email`, `displayName`, `tier`, `points`) دون نقل أي كلمات مرور أو توكنات Google أو `cookies` أو `gsf_id` أبداً.

## المتطلبات
```bash
pip install firebase-admin pymongo
```

## متغيرات البيئة (على خادم البوت فقط)
1. من **Firebase Console → Project Settings → Service accounts** أنشئ ملف مفتاح حساب خدمة (`service-account.json`).
2. شغّل السكربت بجانب البوت:
```bash
export MONGO_URI="mongodb+srv://..."
export MONGO_DB_NAME="quest_cloud_bot"
export FIREBASE_CREDENTIALS_PATH="/path/to/service-account.json"
export FIRESTORE_DATABASE_ID="ai-studio-android-questhel-253145aa-4834-40e7-ba80-30b3e78419fd"
python3 firestore_sync.py
```

> **ملاحظة أمنية مهمة:** لا تضع `BOT_TOKEN` أو `MONGO_URI` أو `service-account.json` داخل ملف APK أبداً. كما يُنصح بشدة بتدوير (تغيير) توكن البوت وكلمة مرور MongoDB اللذَين سبق ظهورهما في ملف البوت.
