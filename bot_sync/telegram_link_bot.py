"""
Quest Vault × @ce_starsbot — Secure Telegram Bot Pairing & Live Sync Bridge

Handles deep-link pairing sent from the Quest Vault Android app:
    https://t.me/ce_starsbot?start=link_qv_XXXXXXXXXXXX

Security & Reliability Guarantees:
  - Uses safe HTML formatting (html.escape) — no Markdown injection/breakage
  - Validates pairing code format & 15-minute expiry window
  - Uses set(..., merge=True) on users/{uid} so first-time users never crash
  - Syncs live bot balance / VIP / optional Play Points tier & balance from your DB
    to BOTH telegramLinkRequests/{code} and users/{uid} atomically

Dependencies:
  pip install firebase-admin python-telegram-bot>=21.0
  Optional (only if your bot stores balances in MongoDB):
  pip install pymongo

Environment variables (NEVER hardcode secrets!):
  - BOT_TOKEN             : Telegram bot token for @ce_starsbot
  - FIREBASE_CRED_PATH    : Path to Firebase Admin service-account JSON
  - FIRESTORE_DATABASE_ID : ai-studio-android-questhel-253145aa-4834-40e7-ba80-30b3e78419fd
  - MONGO_URI             : (Optional) Your bot's MongoDB connection string
  - MONGO_DB_NAME         : (Optional) Your bot's MongoDB database name
"""

from __future__ import annotations

import html
import os
import re
from datetime import datetime, timezone
from typing import Any, Callable, Optional

import firebase_admin
from firebase_admin import credentials, firestore
from telegram import InlineKeyboardButton, InlineKeyboardMarkup, Update
from telegram.ext import CallbackQueryHandler, CommandHandler, ContextTypes

PAIRING_CODE_RE = re.compile(r"^[a-zA-Z0-9_-]{6,64}$")
PAIRING_TTL_SECONDS = 15 * 60  # 15 minutes
VALID_TIERS = {"BRONZE", "SILVER", "GOLD", "PLATINUM", "DIAMOND"}

StatsProvider = Callable[[Any], dict[str, Any]]
_custom_stats_provider: Optional[StatsProvider] = None


def set_bot_stats_provider(provider: StatsProvider) -> None:
    """
    Register your own function that returns live user info from your bot DB.

    Expected return dict (all keys optional):
        {
            "tokenBalance": int,   # 0..1_000_000 (tokens/coins shown in bot)
            "playTier": str,       # "BRONZE" | "SILVER" | "GOLD" | "PLATINUM" | "DIAMOND"
            "playPoints": int,     # 0..10_000_000 (Play Points recorded in bot)
            "vipActive": bool,     # True if user has VIP / perks in bot
        }
    """
    global _custom_stats_provider
    _custom_stats_provider = provider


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
    if getattr(user, "username", None):
        return f"@{user.username}"
    return f"tg_{user.id}"


def _is_expired(data: dict[str, Any], now: datetime) -> bool:
    created_at = data.get("createdAt")
    if not created_at:
        return False
    if created_at.tzinfo is None:
        created_at = created_at.replace(tzinfo=timezone.utc)
    return (now - created_at).total_seconds() > PAIRING_TTL_SECONDS


def _sanitize_stats(raw: dict[str, Any] | None) -> dict[str, Any]:
    if not isinstance(raw, dict):
        return {}
    clean: dict[str, Any] = {}

    if "tokenBalance" in raw and raw["tokenBalance"] is not None:
        try:
            tokens = int(raw["tokenBalance"])
            clean["tokenBalance"] = max(0, min(1_000_000, tokens))
        except (TypeError, ValueError):
            pass

    if "playPoints" in raw and raw["playPoints"] is not None:
        try:
            pts = int(raw["playPoints"])
            clean["playPoints"] = max(0, min(10_000_000, pts))
        except (TypeError, ValueError):
            pass

    tier = raw.get("playTier")
    if isinstance(tier, str) and tier.strip().upper() in VALID_TIERS:
        clean["playTier"] = tier.strip().upper()

    if "vipActive" in raw and isinstance(raw["vipActive"], bool):
        clean["vipActive"] = raw["vipActive"]

    return clean


def _default_mongo_stats_provider(user) -> dict[str, Any]:
    """Optional automatic MongoDB lookup if MONGO_URI is set in the bot environment."""
    mongo_uri = os.environ.get("MONGO_URI", "").strip()
    if not mongo_uri:
        return {}
    try:
        from pymongo import MongoClient  # type: ignore

        client = MongoClient(mongo_uri, serverSelectionTimeoutMS=3000)
        db_name = os.environ.get("MONGO_DB_NAME", "").strip()
        db = client[db_name] if db_name else client.get_default_database()
        if db is None:
            return {}
        doc = db["users"].find_one({"$or": [{"user_id": user.id}, {"_id": user.id}]})
        if not doc:
            return {}
        result: dict[str, Any] = {}
        for key in ("tokens", "tokenBalance", "balance", "coins"):
            if doc.get(key) is not None:
                result["tokenBalance"] = doc[key]
                break
        for key in ("play_points", "playPoints", "points"):
            if doc.get(key) is not None:
                result["playPoints"] = doc[key]
                break
        for key in ("play_tier", "playTier", "tier", "level"):
            if doc.get(key):
                result["playTier"] = str(doc[key]).upper()
                break
        if "vip" in doc:
            result["vipActive"] = bool(doc["vip"])
        elif "is_vip" in doc:
            result["vipActive"] = bool(doc["is_vip"])
        return result
    except Exception:
        return {}


def _load_bot_stats(user) -> dict[str, Any]:
    provider = _custom_stats_provider or _default_mongo_stats_provider
    try:
        return _sanitize_stats(provider(user))
    except Exception:
        return {}


async def handle_start_pairing(update: Update, context: ContextTypes.DEFAULT_TYPE) -> bool:
    """
    Call at the TOP of your existing /start handler:
        if await handle_start_pairing(update, context):
            return
    Returns True if this /start message contained a Quest Vault pairing link.
    """
    message = update.effective_message
    if not message or not context.args:
        return False

    payload = context.args[0].strip()
    if not payload.startswith("link_"):
        return False

    code = payload.removeprefix("link_").strip()
    if not PAIRING_CODE_RE.match(code):
        await message.reply_text("⚠️ رمز الربط غير صالح. أعد المحاولة من تطبيق Quest Vault.")
        return True

    db = _get_firestore_db()
    snap = db.collection("telegramLinkRequests").document(code).get()
    if not snap.exists:
        await message.reply_text("⏳ انتهت صلاحية رمز الربط أو تم استخدامه مسبقاً. أنشئ طلباً جديداً من التطبيق.")
        return True

    data = snap.to_dict() or {}
    now = datetime.now(timezone.utc)
    if data.get("code") != code or data.get("status") != "pending":
        await message.reply_text("ℹ️ هذا الطلب تمت معالجته بالفعل.")
        return True
    if _is_expired(data, now):
        snap.reference.update({"status": "rejected", "updatedAt": now})
        await message.reply_text("⏳ انتهت صلاحية رمز الربط (أكثر من 15 دقيقة). أنشئ طلباً جديداً من التطبيق.")
        return True

    keyboard = InlineKeyboardMarkup(
        [
            [
                InlineKeyboardButton("✅ تأكيد الربط والمزامنة", callback_data=f"qv_ok:{code}"),
                InlineKeyboardButton("✖️ إلغاء", callback_data=f"qv_no:{code}"),
            ]
        ]
    )

    text = (
        "🔐 <b>طلب توثيق ربط تطبيق Quest Vault</b>\n\n"
        "هل ترغب في ربط حسابك على تيليجرام مع تطبيق الأندرويد لمزامنة رصيدك وصناديق المهام؟\n\n"
        "• 📦 فتح الصندوق: <b>إعلانان (2)</b>\n"
        "• 🏆 الجائزة الأسبوعية: <b>إعلان واحد (1)</b>\n"
        "• 🔒 لا يُطلب أي كلمة مرور مطلقاً"
    )
    await message.reply_text(text, parse_mode="HTML", reply_markup=keyboard)
    return True


async def handle_pairing_callback(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    """Register via CallbackQueryHandler(handle_pairing_callback, pattern=r'^qv_(ok|no):')."""
    query = update.callback_query
    if not query or not query.data:
        return
    await query.answer()

    action, _, code = query.data.partition(":")
    code = code.strip()
    user = query.from_user
    if not PAIRING_CODE_RE.match(code) or not user:
        return

    db = _get_firestore_db()
    req_ref = db.collection("telegramLinkRequests").document(code)
    snap = req_ref.get()
    if not snap.exists:
        await query.edit_message_text("⏳ انتهت صلاحية الطلب. أعد الإرسال من داخل التطبيق.")
        return

    data = snap.to_dict() or {}
    now = datetime.now(timezone.utc)
    if data.get("code") != code or data.get("status") != "pending":
        await query.edit_message_text("ℹ️ تمت معالجة هذا الطلب مسبقاً.")
        return
    if _is_expired(data, now):
        req_ref.update({"status": "rejected", "updatedAt": now})
        await query.edit_message_text("⏳ انتهت صلاحية هذا الطلب. أنشئ رمزاً جديداً من التطبيق.")
        return

    if action == "qv_no":
        req_ref.update({"status": "rejected", "updatedAt": now})
        await query.edit_message_text("✖️ تم إلغاء ربط تطبيق Quest Vault.")
        return

    uid = str(data.get("userId", "")).strip()
    tg_id = str(user.id)
    tg_handle = _format_handle(user)
    stats = _load_bot_stats(user)

    req_update: dict[str, Any] = {
        "status": "approved",
        "telegramId": tg_id,
        "telegramHandle": tg_handle,
        "updatedAt": now,
    }
    user_update: dict[str, Any] = {
        "telegramId": tg_id,
        "telegramHandle": tg_handle,
        "telegramLinked": True,
        "updatedAt": now,
    }
    for key in ("tokenBalance", "playTier", "playPoints", "vipActive"):
        if key in stats:
            req_update[key] = stats[key]
            user_update[key] = stats[key]

    batch = db.batch()
    batch.update(req_ref, req_update)
    if uid and PAIRING_CODE_RE.match(uid):
        user_ref = db.collection("users").document(uid)
        # Use merge=True so first-time users never crash with NotFound
        batch.set(user_ref, user_update, merge=True)
    batch.commit()

    safe_handle = html.escape(tg_handle)
    summary_lines = [
        "✅ <b>تم الربط والمزامنة بنجاح مع Quest Vault!</b>",
        "",
        f"• الحساب: <code>{safe_handle}</code>",
        f"• Telegram ID: <code>{html.escape(tg_id)}</code>",
    ]
    if "tokenBalance" in stats:
        summary_lines.append(f"• الرصيد المتزامن: <b>{stats['tokenBalance']} توكن</b>")
    if "playTier" in stats:
        summary_lines.append(f"• المستوى: <b>{html.escape(stats['playTier'])}</b>")
    if "playPoints" in stats:
        summary_lines.append(f"• نقاط Play Points: <b>{stats['playPoints']}</b>")
    if stats.get("vipActive"):
        summary_lines.append("• الحالة: <b>VIP مفعّل ⭐</b>")
    summary_lines.append("")
    summary_lines.append("يمكنك الآن العودة إلى التطبيق — ظهرت نفس معلوماتك تلقائياً.")

    await query.edit_message_text("\n".join(summary_lines), parse_mode="HTML")


async def _standalone_start(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    await handle_start_pairing(update, context)


def register_quest_vault_linking(
    application,
    stats_provider: Optional[StatsProvider] = None,
    register_start_command: bool = False,
) -> None:
    """
    Attach Quest Vault pairing callbacks cleanly without hijacking your existing /start handler.

    Recommended usage inside your bot:
        from telegram_link_bot import handle_start_pairing, register_quest_vault_linking

        def get_user_stats(user):
            return {
                "tokenBalance": get_db_tokens(user.id),
                "vipActive": is_user_vip(user.id),
                # Optional if your bot stores them:
                # "playTier": "GOLD",
                # "playPoints": 420,
            }

        async def start(update, context):
            if await handle_start_pairing(update, context):
                return
            # ... your normal /start menu code here ...

        register_quest_vault_linking(app, stats_provider=get_user_stats)
    """
    if stats_provider is not None:
        set_bot_stats_provider(stats_provider)
    if register_start_command:
        application.add_handler(CommandHandler("start", _standalone_start))
    application.add_handler(CallbackQueryHandler(handle_pairing_callback, pattern=r"^qv_(ok|no):"))
