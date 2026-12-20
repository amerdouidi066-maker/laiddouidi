"""
Quest Vault × @ce_starsbot — Telegram Bot One-Time Pairing Handler

Handles deep-link pairing sent from the Quest Vault Android app:
    https://t.me/ce_starsbot?start=link_qv_XXXXXXXXXXXX

Flow (100% original Quest Vault branding & zero-trust verification):
  1. App creates Firestore doc: telegramLinkRequests/{code} (status="pending", userId=uid)
  2. User taps "فتح @ce_starsbot والموافقة" -> opens Telegram with /start link_{code}
  3. Bot verifies the pending request in Firestore and shows Accept / Decline inline buttons
  4. On Accept -> bot updates telegramLinkRequests/{code} (status="approved", telegramId, telegramHandle)
     AND updates users/{uid} (telegramId, telegramHandle, telegramLinked=True)
  5. App receives real-time Firestore confirmation immediately and shows connected status!

Dependencies:
  pip install firebase-admin python-telegram-bot>=21.0
Environment variables (NEVER hardcode secrets!):
  - BOT_TOKEN             : Telegram bot token for @ce_starsbot
  - FIREBASE_CRED_PATH    : Path to Firebase Admin service-account JSON
  - FIRESTORE_DATABASE_ID : ai-studio-android-questhel-253145aa-4834-40e7-ba80-30b3e78419fd
"""

from __future__ import annotations

import os
from datetime import datetime, timezone

import firebase_admin
from firebase_admin import credentials, firestore
from telegram import InlineKeyboardButton, InlineKeyboardMarkup, Update
from telegram.ext import CallbackQueryHandler, CommandHandler, ContextTypes


def _get_firestore_db():
    if not firebase_admin._apps:
        cred_path = os.environ.get("FIREBASE_CRED_PATH", "").strip()
        if not cred_path:
            raise RuntimeError("FIREBASE_CRED_PATH environment variable is missing")
        firebase_admin.initialize_app(credentials.Certificate(cred_path))
    db_id = os.environ.get(
        "FIRESTORE_DATABASE_ID",
        "ai-studio-android-questhel-253145aa-4834-40e7-ba80-30b3e78419fd",
    ).strip()
    return firestore.client(database_id=db_id)


def _format_handle(user) -> str:
    if user.username:
        return f"@{user.username}"
    return f"tg_{user.id}"


async def handle_start_pairing(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    """Attach to CommandHandler('start', handle_start_pairing) or call inside your /start handler."""
    message = update.effective_message
    if not message or not context.args:
        return

    payload = context.args[0].strip()
    if not payload.startswith("link_"):
        return

    code = payload.removeprefix("link_").strip()
    if not code or len(code) > 64:
        await message.reply_text("⚠️ رمز الربط غير صالح. أعد المحاولة من تطبيق 𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕.")
        return

    db = _get_firestore_db()
    snap = db.collection("telegramLinkRequests").document(code).get()
    if not snap.exists:
        await message.reply_text("⏳ انتهت صلاحية رمز الربط أو تم استخدامه مسبقاً. أنشئ طلباً جديداً من التطبيق.")
        return

    data = snap.to_dict() or {}
    if data.get("status") != "pending":
        await message.reply_text("ℹ️ هذا الطلب تمت معالجته بالفعل.")
        return

    keyboard = InlineKeyboardMarkup(
        [
            [
                InlineKeyboardButton("✅ تأكيد الربط", callback_data=f"qv_ok:{code}"),
                InlineKeyboardButton("✖️ إلغاء", callback_data=f"qv_no:{code}"),
            ]
        ]
    )

    text = (
        "🔐 *طلب توثيق ربط تطبيق 𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕*\n\n"
        "هل ترغب في ربط حسابك على تيليجرام مع تطبيق الأندرويد لمزامنة الصناديق والإعدادات؟\n\n"
        "• 📦 فتح الصناديق: *إعلانان (2)*\n"
        "• 🏆 الجائزة الأسبوعية: *إعلان واحد (1)*\n"
        "• 🔒 لا يُطلب أي كلمة مرور مطلقاً"
    )
    await message.reply_text(text, parse_mode="Markdown", reply_markup=keyboard)


async def handle_pairing_callback(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    """Register via CallbackQueryHandler(handle_pairing_callback, pattern='^qv_(ok|no):')."""
    query = update.callback_query
    if not query or not query.data:
        return
    await query.answer()

    action, _, code = query.data.partition(":")
    code = code.strip()
    user = query.from_user
    if not code or not user:
        return

    db = _get_firestore_db()
    req_ref = db.collection("telegramLinkRequests").document(code)
    snap = req_ref.get()
    if not snap.exists:
        await query.edit_message_text("⏳ انتهت صلاحية الطلب. أعد الإرسال من داخل التطبيق.")
        return

    data = snap.to_dict() or {}
    if data.get("status") != "pending":
        await query.edit_message_text("ℹ️ تمت معالجة هذا الطلب مسبقاً.")
        return

    now = datetime.now(timezone.utc)
    if action == "qv_no":
        req_ref.update({"status": "rejected", "updatedAt": now})
        await query.edit_message_text("✖️ تم إلغاء ربط تطبيق 𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕.")
        return

    uid = data.get("userId", "")
    tg_id = str(user.id)
    tg_handle = _format_handle(user)

    batch = db.batch()
    batch.update(
        req_ref,
        {
            "status": "approved",
            "telegramId": tg_id,
            "telegramHandle": tg_handle,
            "updatedAt": now,
        },
    )
    if uid:
        user_ref = db.collection("users").document(uid)
        batch.update(
            user_ref,
            {
                "telegramId": tg_id,
                "telegramHandle": tg_handle,
                "telegramLinked": True,
                "updatedAt": now,
            },
        )
    batch.commit()

    await query.edit_message_text(
        "✅ *تم الربط بنجاح مع 𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕!*\n\n"
        f"الحساب المرتبط: `{tg_handle}`\n"
        "يمكنك الآن العودة إلى التطبيق — سيتم تحديث الحالة تلقائياً خلال ثوانٍ.",
        parse_mode="Markdown",
    )


def register_quest_vault_linking(application) -> None:
    """Attach both handlers to your existing python-telegram-bot Application."""
    application.add_handler(CommandHandler("start", handle_start_pairing))
    application.add_handler(CallbackQueryHandler(handle_pairing_callback, pattern=r"^qv_(ok|no):"))
