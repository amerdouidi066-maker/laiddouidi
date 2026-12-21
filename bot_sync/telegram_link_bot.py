"""
Quest Vault × @ce_starsbot — Secure Telegram Bot Pairing & Live Sync Bridge

Handles deep-link pairing sent from the Quest Vault Android app:
    https://t.me/ce_starsbot?start=link_qv_XXXXXXXXXXXX

Works cleanly in TWO modes:
  1) Embedded inside your existing @ce_starsbot (RECOMMENDED):
       from telegram_link_bot import handle_start_pairing, register_quest_vault_linking

       async def start(update, context):
           if await handle_start_pairing(update, context):
               return
           # ... your existing /start menu ...

       register_quest_vault_linking(app, stats_provider=get_user_stats)

  2) Standalone polling runner (uses BOT_TOKEN from env):
       python3 telegram_link_bot.py

Dependencies:
  pip install firebase-admin "python-telegram-bot>=21.0"
  Optional (auto-sync balances & saved account summaries from MongoDB):
  pip install pymongo

Environment variables (NEVER hardcode secrets!):
  - BOT_TOKEN                 : Telegram bot token for @ce_starsbot (standalone mode)
  - FIREBASE_CREDENTIALS_PATH : Path to Firebase Admin service-account JSON
                                (also accepts FIREBASE_CRED_PATH / GOOGLE_APPLICATION_CREDENTIALS
                                 / FIREBASE_CRED_JSON raw JSON string)
  - FIRESTORE_DATABASE_ID     : Default: ai-studio-android-questhel-253145aa-4834-40e7-ba80-30b3e78419fd
  - MONGO_URI                 : (Optional) Your bot's MongoDB connection string
  - MONGO_DB_NAME             : (Optional) Default: quest_cloud_bot
"""

from __future__ import annotations

import hashlib
import html
import json
import logging
import os
import re
from datetime import datetime, timezone
from typing import Any, Callable, Optional

import firebase_admin
from firebase_admin import credentials, firestore
from google.cloud.firestore_v1 import SERVER_TIMESTAMP
from telegram import InlineKeyboardButton, InlineKeyboardMarkup, Update
from telegram.ext import Application, CallbackQueryHandler, CommandHandler, ContextTypes

logger = logging.getLogger(__name__)

PAIRING_CODE_RE = re.compile(r"^[a-zA-Z0-9_-]{6,64}$")
FIRESTORE_ID_RE = re.compile(r"^[a-zA-Z0-9_-]{1,128}$")
PAIRING_TTL_SECONDS = 15 * 60  # 15 minutes
VALID_TIERS = ("BRONZE", "SILVER", "GOLD", "PLATINUM", "DIAMOND")
VALID_LANGS = ("AR", "EN")

DEFAULT_FIRESTORE_DB_ID = "ai-studio-android-questhel-253145aa-4834-40e7-ba80-30b3e78419fd"
DEFAULT_MONGO_DB_NAME = "quest_cloud_bot"

StatsProvider = Callable[[Any], dict[str, Any]]
_custom_stats_provider: Optional[StatsProvider] = None
_mongo_client_cache = None


def set_bot_stats_provider(provider: StatsProvider) -> None:
    """
    Register your own function returning live user info from your bot database.

    Expected return dict (all keys optional):
        {
            "tokenBalance": int,    # 0..1_000_000
            "invitesCount": int,    # 0..100_000
            "firstBoxFree": bool,
            "language": str,        # "AR" | "EN"
            "playTier": str,        # "BRONZE" | "SILVER" | "GOLD" | "PLATINUM" | "DIAMOND"
            "playPoints": int,      # 0..10_000_000
            "vipActive": bool,
        }
    """
    global _custom_stats_provider
    _custom_stats_provider = provider


def _resolve_firebase_credential() -> credentials.Base:
    raw_json = os.environ.get("FIREBASE_CRED_JSON", "").strip()
    if raw_json:
        return credentials.Certificate(json.loads(raw_json))

    for env_key in (
        "FIREBASE_CREDENTIALS_PATH",
        "FIREBASE_CRED_PATH",
        "GOOGLE_APPLICATION_CREDENTIALS",
    ):
        cred_path = os.environ.get(env_key, "").strip()
        if cred_path:
            if not os.path.isfile(cred_path):
                raise RuntimeError(f"{env_key} points to a missing file: {cred_path}")
            return credentials.Certificate(cred_path)

    raise RuntimeError(
        "Missing Firebase credentials. Set FIREBASE_CREDENTIALS_PATH (or FIREBASE_CRED_JSON)."
    )


def _get_firestore_db():
    if not firebase_admin._apps:
        firebase_admin.initialize_app(_resolve_firebase_credential())
    db_id = os.environ.get("FIRESTORE_DATABASE_ID", DEFAULT_FIRESTORE_DB_ID).strip()
    return firestore.client(database_id=db_id or DEFAULT_FIRESTORE_DB_ID)


def _get_mongo_db():
    global _mongo_client_cache
    mongo_uri = os.environ.get("MONGO_URI", "").strip()
    if not mongo_uri:
        return None
    try:
        from pymongo import MongoClient  # type: ignore

        if _mongo_client_cache is None:
            _mongo_client_cache = MongoClient(mongo_uri, serverSelectionTimeoutMS=3000)
        db_name = os.environ.get("MONGO_DB_NAME", DEFAULT_MONGO_DB_NAME).strip()
        return _mongo_client_cache[db_name or DEFAULT_MONGO_DB_NAME]
    except Exception as exc:
        logger.warning("MongoDB unavailable for live bot sync: %s", exc)
        return None


def _format_handle(user) -> str:
    username = getattr(user, "username", None)
    if username:
        clean = str(username).lstrip("@").strip()
        if clean:
            return f"@{clean}"[:64]
    return f"tg_{user.id}"[:64]


def _parse_tier(raw_value: Any) -> Optional[str]:
    text = str(raw_value or "").strip().lower()
    if not text:
        return None
    if "diamond" in text or "ماس" in text:
        return "DIAMOND"
    if "platinum" in text or "بلاتين" in text:
        return "PLATINUM"
    if "gold" in text or "ذهب" in text:
        return "GOLD"
    if "silver" in text or "فض" in text:
        return "SILVER"
    if "bronze" in text or "برونز" in text:
        return "BRONZE"
    upper = text.upper()
    return upper if upper in VALID_TIERS else None


def _parse_points(raw_value: Any) -> Optional[int]:
    if raw_value is None or isinstance(raw_value, bool):
        return None
    if isinstance(raw_value, (int, float)):
        return max(0, min(10_000_000, int(raw_value)))
    match = re.search(r"(\d{1,7})", str(raw_value).replace(",", ""))
    if not match:
        return None
    return max(0, min(10_000_000, int(match.group(1))))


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

    if raw.get("tokenBalance") is not None and not isinstance(raw["tokenBalance"], bool):
        try:
            clean["tokenBalance"] = max(0, min(1_000_000, int(raw["tokenBalance"])))
        except (TypeError, ValueError):
            pass

    if raw.get("invitesCount") is not None and not isinstance(raw["invitesCount"], bool):
        try:
            clean["invitesCount"] = max(0, min(100_000, int(raw["invitesCount"])))
        except (TypeError, ValueError):
            pass

    if isinstance(raw.get("firstBoxFree"), bool):
        clean["firstBoxFree"] = raw["firstBoxFree"]

    lang = raw.get("language")
    if isinstance(lang, str) and lang.strip().upper() in VALID_LANGS:
        clean["language"] = lang.strip().upper()

    parsed_pts = _parse_points(raw.get("playPoints"))
    if parsed_pts is not None:
        clean["playPoints"] = parsed_pts

    parsed_tier = _parse_tier(raw.get("playTier"))
    if parsed_tier is not None:
        clean["playTier"] = parsed_tier

    if isinstance(raw.get("vipActive"), bool):
        clean["vipActive"] = raw["vipActive"]

    return clean


def _default_mongo_stats_provider(user) -> dict[str, Any]:
    mdb = _get_mongo_db()
    if mdb is None:
        return {}
    try:
        tg_id_str = str(user.id)
        doc = mdb["users"].find_one(
            {"$or": [{"user_id": user.id}, {"user_id": tg_id_str}, {"_id": user.id}]}
        )
        if not doc:
            return {}
        result: dict[str, Any] = {}
        for key in ("tokens", "tokenBalance", "balance", "coins"):
            if doc.get(key) is not None:
                result["tokenBalance"] = doc[key]
                break
        if doc.get("invites") is not None:
            result["invitesCount"] = doc["invites"]
        if isinstance(doc.get("first_box_free"), bool):
            result["firstBoxFree"] = doc["first_box_free"]
        if doc.get("lang"):
            result["language"] = str(doc["lang"]).upper()
        for key in ("play_points", "playPoints", "points"):
            if doc.get(key) is not None:
                result["playPoints"] = doc[key]
                break
        for key in ("play_tier", "playTier", "tier", "rank", "level"):
            if doc.get(key):
                result["playTier"] = str(doc[key])
                break
        if "vip" in doc:
            result["vipActive"] = bool(doc["vip"])
        elif "is_vip" in doc:
            result["vipActive"] = bool(doc["is_vip"])
        return result
    except Exception as exc:
        logger.warning("Failed reading bot user stats from MongoDB: %s", exc)
        return {}


def _load_bot_stats(user) -> dict[str, Any]:
    provider = _custom_stats_provider or _default_mongo_stats_provider
    try:
        return _sanitize_stats(provider(user))
    except Exception as exc:
        logger.warning("Stats provider error: %s", exc)
        return {}


def _bot_account_doc_id(email: str) -> str:
    digest = hashlib.sha1(email.strip().lower().encode("utf-8")).hexdigest()[:16]
    return f"bot_{digest}"


def _sync_safe_accounts_from_mongo(fs, uid: str, tg_user_id: int) -> int:
    """
    Mirrors ONLY safe display metadata (email, displayName, tier, points) from
    MongoDB `accounts` into `users/{uid}/trackedAccounts`.
    Never copies tokens, cookies, passwords, gsf_id, or signatures.
    """
    mdb = _get_mongo_db()
    if mdb is None:
        return 0
    synced = 0
    try:
        tracked_col = fs.collection("users").document(uid).collection("trackedAccounts")
        existing_snaps = list(tracked_col.stream())
        existing_by_email: dict[str, Any] = {}
        has_active = False
        for snap in existing_snaps:
            d = snap.to_dict() or {}
            em = str(d.get("email") or "").strip().lower()
            if em:
                existing_by_email[em] = snap
            if d.get("active") is True:
                has_active = True

        tg_id_str = str(tg_user_id)
        for mongo_acc in mdb["accounts"].find(
            {"$or": [{"user_id": tg_user_id}, {"user_id": tg_id_str}]}
        ):
            raw_email = str(mongo_acc.get("email") or "").strip()
            if len(raw_email) < 3 or "@" not in raw_email:
                continue
            email_key = raw_email.lower()
            display_name = str(
                mongo_acc.get("display_name") or raw_email.split("@")[0]
            ).strip()[:120]
            parsed_tier = _parse_tier(mongo_acc.get("tier") or mongo_acc.get("rank"))
            raw_points = mongo_acc.get("points")
            if raw_points is None:
                raw_points = mongo_acc.get("balance")
            parsed_points = _parse_points(raw_points)

            existing_snap = existing_by_email.get(email_key)
            if existing_snap is not None:
                old_data = existing_snap.to_dict() or {}
                updates: dict[str, Any] = {}
                if parsed_tier and parsed_tier != old_data.get("tier"):
                    updates["tier"] = parsed_tier
                if parsed_points is not None and parsed_points != old_data.get("points"):
                    updates["points"] = parsed_points
                if display_name and not old_data.get("displayName"):
                    updates["displayName"] = display_name
                if updates:
                    updates["updatedAt"] = SERVER_TIMESTAMP
                    existing_snap.reference.update(updates)
                    synced += 1
            else:
                doc_id = _bot_account_doc_id(raw_email)
                make_active = not has_active
                if make_active:
                    has_active = True
                tracked_col.document(doc_id).set(
                    {
                        "userId": uid,
                        "email": raw_email[:200],
                        "displayName": display_name,
                        "tier": parsed_tier or "BRONZE",
                        "points": parsed_points if parsed_points is not None else 0,
                        "active": make_active,
                        "createdAt": SERVER_TIMESTAMP,
                        "updatedAt": SERVER_TIMESTAMP,
                    }
                )
                synced += 1
    except Exception as exc:
        logger.warning("Failed mirroring bot accounts to Firestore: %s", exc)
    return synced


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

    try:
        db = _get_firestore_db()
        snap = db.collection("telegramLinkRequests").document(code).get()
    except Exception as exc:
        logger.exception("Firestore read error during pairing start: %s", exc)
        await message.reply_text("⚠️ تعذّر الاتصال بقاعدة البيانات حالياً. حاول بعد لحظات.")
        return True

    if not snap.exists:
        await message.reply_text(
            "⏳ انتهت صلاحية رمز الربط أو تم استخدامه مسبقاً. أنشئ طلباً جديداً من التطبيق."
        )
        return True

    data = snap.to_dict() or {}
    now = datetime.now(timezone.utc)
    if data.get("code") != code or data.get("status") != "pending":
        await message.reply_text("ℹ️ هذا الطلب تمت معالجته بالفعل.")
        return True
    if _is_expired(data, now):
        snap.reference.update({"status": "rejected", "updatedAt": SERVER_TIMESTAMP})
        await message.reply_text(
            "⏳ انتهت صلاحية رمز الربط (أكثر من 15 دقيقة). أنشئ طلباً جديداً من التطبيق."
        )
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
        "• 📦 فتح الصندوق: <b>4 نقط (إعلانان × 2 نقطة)</b>\n"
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

    try:
        db = _get_firestore_db()
        req_ref = db.collection("telegramLinkRequests").document(code)
        snap = req_ref.get()
    except Exception as exc:
        logger.exception("Firestore read error during pairing callback: %s", exc)
        await query.edit_message_text("⚠️ تعذّر الاتصال بقاعدة البيانات حالياً. حاول مرة أخرى.")
        return

    if not snap.exists:
        await query.edit_message_text("⏳ انتهت صلاحية الطلب. أعد الإرسال من داخل التطبيق.")
        return

    data = snap.to_dict() or {}
    now = datetime.now(timezone.utc)
    if data.get("code") != code or data.get("status") != "pending":
        await query.edit_message_text("ℹ️ تمت معالجة هذا الطلب مسبقاً.")
        return
    if _is_expired(data, now):
        req_ref.update({"status": "rejected", "updatedAt": SERVER_TIMESTAMP})
        await query.edit_message_text("⏳ انتهت صلاحية هذا الطلب. أنشئ رمزاً جديداً من التطبيق.")
        return

    if action == "qv_no":
        req_ref.update({"status": "rejected", "updatedAt": SERVER_TIMESTAMP})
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
        "updatedAt": SERVER_TIMESTAMP,
    }
    user_update: dict[str, Any] = {
        "telegramId": tg_id,
        "telegramHandle": tg_handle,
        "telegramLinked": True,
        "updatedAt": SERVER_TIMESTAMP,
    }
    for key in ("tokenBalance", "playTier", "playPoints", "vipActive"):
        if key in stats:
            req_update[key] = stats[key]
            user_update[key] = stats[key]
    for key in ("invitesCount", "firstBoxFree", "language"):
        if key in stats:
            user_update[key] = stats[key]

    try:
        batch = db.batch()
        batch.update(req_ref, req_update)
        if uid and FIRESTORE_ID_RE.match(uid):
            user_ref = db.collection("users").document(uid)
            # merge=True avoids NotFound errors for first-time app users
            batch.set(user_ref, user_update, merge=True)
        batch.commit()
    except Exception as exc:
        logger.exception("Firestore commit error during pairing approval: %s", exc)
        await query.edit_message_text("⚠️ تعذّر حفظ الربط حالياً. أعد المحاولة بعد قليل.")
        return

    synced_accounts = 0
    if uid and FIRESTORE_ID_RE.match(uid):
        synced_accounts = _sync_safe_accounts_from_mongo(db, uid, user.id)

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
    if synced_accounts > 0:
        summary_lines.append(f"• الحسابات المتزامنة: <b>{synced_accounts}</b>")
    summary_lines.append("")
    summary_lines.append("يمكنك الآن العودة إلى التطبيق — ظهرت نفس معلوماتك تلقائياً.")

    await query.edit_message_text("\n".join(summary_lines), parse_mode="HTML")


async def _standalone_start(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    handled = await handle_start_pairing(update, context)
    if not handled and update.effective_message:
        await update.effective_message.reply_text(
            "👋 أهلاً بك في جسر ربط <b>Quest Vault</b>!\n"
            "افتح التطبيق واضغط <b>«ربط البوت»</b> لإرسال رابط التوثيق إلى هنا.",
            parse_mode="HTML",
        )


def register_quest_vault_linking(
    application,
    stats_provider: Optional[StatsProvider] = None,
    register_start_command: bool = False,
) -> None:
    """Attach Quest Vault pairing callbacks cleanly to your existing bot Application."""
    if stats_provider is not None:
        set_bot_stats_provider(stats_provider)
    if register_start_command:
        application.add_handler(CommandHandler("start", _standalone_start))
    application.add_handler(CallbackQueryHandler(handle_pairing_callback, pattern=r"^qv_(ok|no):"))


def main() -> None:
    """Standalone runner if you prefer running the pairing bridge separately."""
    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
    )
    bot_token = os.environ.get("BOT_TOKEN", "").strip()
    if not bot_token:
        raise RuntimeError("BOT_TOKEN environment variable is required to run standalone.")

    app = Application.builder().token(bot_token).build()
    register_quest_vault_linking(app, register_start_command=True)
    logger.info("Quest Vault Telegram pairing bridge started.")
    app.run_polling(drop_pending_updates=True)


if __name__ == "__main__":
    main()
