"""
Bot <-> Quest Vault (Android App) Real-Time Firestore Sync Bridge.

Mirrors your bot's MongoDB database into Firebase Firestore in real time so:
  1. Every game box in `games` appears automatically in the app (`botBoxes`).
  2. Linked Telegram users stay synced with their real token balance (`tokens`),
     `invites`, `first_box_free`, `lang`, and `username`.
  3. Every email registered in `accounts` for that Telegram user appears inside
     the app (`users/{uid}/trackedAccounts`) with SAFE display metadata only:
     `email`, `displayName`, `tier`, and `points`.

Security boundary:
  - Sensitive fields (`token`, `cookies`, `gsf_id`, `consistency_tok`, `sig`)
    are NEVER copied to Firestore or the Android app.
  - No credentials are hardcoded here. Configure environment variables:
      MONGO_URI                 Your MongoDB connection string (rotate if shared)
      MONGO_DB_NAME             Database name (default: quest_cloud_bot)
      FIREBASE_CREDENTIALS_PATH Path to Firebase Admin service account JSON
      FIRESTORE_DATABASE_ID     ai-studio-android-questhel-253145aa-4834-40e7-ba80-30b3e78419fd
      SYNC_INTERVAL_SECONDS     Polling interval in seconds (default: 5)
"""

import hashlib
import os
import re
import time
import firebase_admin
from firebase_admin import credentials, firestore
from google.cloud.firestore_v1 import SERVER_TIMESTAMP
from pymongo import MongoClient

MONGO_URI = os.environ["MONGO_URI"]
MONGO_DB_NAME = os.getenv("MONGO_DB_NAME", "quest_cloud_bot")
FIREBASE_CREDENTIALS_PATH = os.environ["FIREBASE_CREDENTIALS_PATH"]
FIRESTORE_DATABASE_ID = os.getenv(
    "FIRESTORE_DATABASE_ID",
    "ai-studio-android-questhel-253145aa-4834-40e7-ba80-30b3e78419fd",
)
SYNC_INTERVAL = max(3, int(os.getenv("SYNC_INTERVAL_SECONDS", "5")))

PALETTES = [
    (0xFF10B981, 0xFF047857),
    (0xFF0EA5E9, 0xFF2563EB),
    (0xFFF59E0B, 0xFFB45309),
    (0xFF6366F1, 0xFF4338CA),
    (0xFFEC4899, 0xFFBE185D),
    (0xFF06B6D4, 0xFF0284C7),
]

VALID_TIERS = ("BRONZE", "SILVER", "GOLD", "PLATINUM", "DIAMOND")


def safe_id(raw: str) -> str:
    cleaned = re.sub(r"[^a-zA-Z0-9_-]", "_", str(raw or "").strip())
    return cleaned[:128] or "box_item"


def bot_account_doc_id(email: str) -> str:
    digest = hashlib.sha1(email.strip().lower().encode("utf-8")).hexdigest()[:16]
    return f"bot_{digest}"


def make_monogram(name: str) -> str:
    words = [w for w in str(name).split() if w]
    mono = "".join(w[0].upper() for w in words[:2])
    return (mono or "QV")[:6]


def parse_tier(raw_value) -> str:
    text = str(raw_value or "").strip().lower()
    if not text:
        return "SILVER"
    if "diamond" in text or "ماس" in text:
        return "DIAMOND"
    if "platinum" in text or "بلاتين" in text:
        return "PLATINUM"
    if "gold" in text or "ذهب" in text:
        return "GOLD"
    if "bronze" in text or "برونز" in text:
        return "BRONZE"
    if "silver" in text or "فض" in text:
        return "SILVER"
    upper = text.upper()
    return upper if upper in VALID_TIERS else "SILVER"


def parse_points(raw_value) -> int | None:
    if raw_value is None:
        return None
    if isinstance(raw_value, bool):
        return None
    if isinstance(raw_value, (int, float)):
        return max(0, min(10_000_000, int(raw_value)))
    match = re.search(r"(\d{1,7})", str(raw_value).replace(",", ""))
    if not match:
        return None
    return max(0, min(10_000_000, int(match.group(1))))


def init_clients():
    if not firebase_admin._apps:
        cred = credentials.Certificate(FIREBASE_CREDENTIALS_PATH)
        firebase_admin.initialize_app(cred)
    fs = firestore.client(database_id=FIRESTORE_DATABASE_ID)
    mongo = MongoClient(MONGO_URI)
    return fs, mongo[MONGO_DB_NAME]


def sync_boxes(fs, mdb, previous_ids: set[str]) -> set[str]:
    """Mirrors every game document from MongoDB `games` into Firestore `botBoxes`."""
    games_coll = mdb["games"]
    current_ids: set[str] = set()
    bot_boxes_ref = fs.collection("botBoxes")

    for idx, doc in enumerate(games_coll.find({})):
        box_id = safe_id(doc.get("box_id") or doc.get("name") or f"game_{idx}")
        current_ids.add(box_id)
        name = str(doc.get("name") or box_id)[:100]
        name_ar = str(doc.get("name_ar") or name)[:100]
        pkg = str(doc.get("package") or "")[:150]
        raw_tasks = doc.get("all") or []
        active_task_ids = set(doc.get("active") or [])

        task_titles: list[str] = []
        for task in raw_tasks:
            if isinstance(task, dict):
                if not active_task_ids or task.get("id") in active_task_ids:
                    title = str(task.get("title") or "").strip()
                    if title:
                        task_titles.append(title[:120])
            elif isinstance(task, str) and task.strip():
                task_titles.append(task.strip()[:120])

        # Fallback: if active IDs did not match any dict entry, list all task titles
        if not task_titles and raw_tasks:
            for task in raw_tasks:
                if isinstance(task, dict):
                    title = str(task.get("title") or "").strip()
                    if title:
                        task_titles.append(title[:120])

        palette_idx = int(hashlib.sha1(box_id.encode("utf-8")).hexdigest()[:6], 16) % len(PALETTES)
        c_start, c_end = PALETTES[palette_idx]

        doc_ref = bot_boxes_ref.document(box_id)
        existing = doc_ref.get()
        payload = {
            "boxId": box_id,
            "name": name,
            "nameAr": name_ar,
            "packageName": pkg,
            "category": str(doc.get("category") or "Bot Sync")[:60],
            "originalCost": max(0, min(1000, int(doc.get("original_cost", 3)))),
            "discountedCost": max(0, min(1000, int(doc.get("discounted_cost", 2)))),
            "popular": bool(doc.get("popular", True)),
            "hot": bool(doc.get("hot", False)),
            "colorStartHex": int(doc.get("color_start_hex", c_start)),
            "colorEndHex": int(doc.get("color_end_hex", c_end)),
            "monogram": str(doc.get("monogram") or make_monogram(name))[:6],
            "rewardPointsHint": max(0, min(10_000, int(doc.get("reward_points", 20)))),
            "taskTitles": task_titles[:30],
            "active": bool(doc.get("enabled", True)),
            "updatedAt": SERVER_TIMESTAMP,
        }
        if not existing.exists:
            payload["createdAt"] = SERVER_TIMESTAMP
            doc_ref.set(payload)
            print(f"[SYNC] Added new game box: {box_id} ({name}) [{len(task_titles)} tasks]")
        else:
            doc_ref.update(payload)

    # Mark boxes removed from MongoDB as inactive
    for removed_id in previous_ids - current_ids:
        bot_boxes_ref.document(removed_id).set(
            {"active": False, "updatedAt": SERVER_TIMESTAMP},
            merge=True,
        )
        print(f"[SYNC] Marked removed box inactive: {removed_id}")

    return current_ids


def sync_linked_accounts(fs, mdb, app_doc_ref, uid: str, tg_user_id: int):
    """Mirrors non-sensitive account metadata (email, tier, points) for a linked Telegram user."""
    accounts_coll = mdb["accounts"]
    tracked_col = app_doc_ref.collection("trackedAccounts")
    existing_docs = list(tracked_col.stream())
    existing_by_email = {}
    has_active = False

    for snap in existing_docs:
        d = snap.to_dict() or {}
        em = str(d.get("email") or "").strip().lower()
        if em:
            existing_by_email[em] = snap
        if d.get("active") is True:
            has_active = True

    for mongo_acc in accounts_coll.find({"user_id": tg_user_id}):
        raw_email = str(mongo_acc.get("email") or "").strip()
        if len(raw_email) < 3 or "@" not in raw_email:
            continue
        email_key = raw_email.lower()
        display_name = str(
            mongo_acc.get("display_name") or raw_email.split("@")[0]
        ).strip()[:120]

        raw_tier = mongo_acc.get("tier") or mongo_acc.get("rank")
        parsed_tier = parse_tier(raw_tier) if raw_tier else None
        raw_points = mongo_acc.get("points")
        if raw_points is None:
            raw_points = mongo_acc.get("balance")
        parsed_points = parse_points(raw_points)

        existing_snap = existing_by_email.get(email_key)
        if existing_snap is not None:
            updates = {}
            old_data = existing_snap.to_dict() or {}
            if parsed_tier and parsed_tier != old_data.get("tier"):
                updates["tier"] = parsed_tier
            if parsed_points is not None and parsed_points != old_data.get("points"):
                updates["points"] = parsed_points
            if display_name and not old_data.get("displayName"):
                updates["displayName"] = display_name
            if updates:
                updates["updatedAt"] = SERVER_TIMESTAMP
                existing_snap.reference.update(updates)
                print(f"[SYNC] Updated account summary for uid={uid}: {raw_email}")
        else:
            doc_id = bot_account_doc_id(raw_email)
            make_active = not has_active
            if make_active:
                has_active = True
            payload = {
                "userId": uid,
                "email": raw_email[:200],
                "displayName": display_name,
                "tier": parsed_tier or "SILVER",
                "points": parsed_points if parsed_points is not None else 0,
                "active": make_active,
                "createdAt": SERVER_TIMESTAMP,
                "updatedAt": SERVER_TIMESTAMP,
            }
            tracked_col.document(doc_id).set(payload)
            print(f"[SYNC] Linked saved bot account for uid={uid}: {raw_email}")


def sync_linked_users(fs, mdb):
    """Matches app users who linked their Telegram ID and mirrors safe fields."""
    users_coll = mdb["users"]
    app_users = fs.collection("users").where("telegramLinked", "==", True).stream()

    for app_doc in app_users:
        data = app_doc.to_dict() or {}
        uid = str(data.get("uid") or app_doc.id)
        tg_id_str = str(data.get("telegramId") or "").strip()
        if not tg_id_str.isdigit():
            continue
        tg_user_id = int(tg_id_str)
        tg_user = users_coll.find_one({"user_id": tg_user_id})
        if tg_user:
            updates = {}
            raw_tokens = tg_user.get("tokens")
            if isinstance(raw_tokens, (int, float)) and not isinstance(raw_tokens, bool):
                val = max(0, min(1_000_000, int(raw_tokens)))
                if val != data.get("tokenBalance"):
                    updates["tokenBalance"] = val
            raw_invites = tg_user.get("invites")
            if isinstance(raw_invites, (int, float)) and not isinstance(raw_invites, bool):
                val = max(0, min(100_000, int(raw_invites)))
                if val != data.get("invitesCount"):
                    updates["invitesCount"] = val
            if isinstance(tg_user.get("first_box_free"), bool):
                if tg_user["first_box_free"] != data.get("firstBoxFree"):
                    updates["firstBoxFree"] = tg_user["first_box_free"]
            raw_lang = str(tg_user.get("lang") or "").strip().upper()
            if raw_lang in ("AR", "EN") and raw_lang != data.get("language"):
                updates["language"] = raw_lang
            username = str(tg_user.get("username") or "").strip()
            if username:
                norm_handle = (username if username.startswith("@") else f"@{username}")[:64]
                if norm_handle != data.get("telegramHandle"):
                    updates["telegramHandle"] = norm_handle

            if updates:
                updates["updatedAt"] = SERVER_TIMESTAMP
                app_doc.reference.update(updates)
                print(f"[SYNC] Synced user profile uid={uid} (tg={tg_user_id})")

        sync_linked_accounts(fs, mdb, app_doc.reference, uid, tg_user_id)


def main():
    fs, mdb = init_clients()
    print(f"[SYNC] Started Quest Vault <-> Bot bridge (db={FIRESTORE_DATABASE_ID})")
    known_boxes: set[str] = set()
    while True:
        try:
            known_boxes = sync_boxes(fs, mdb, known_boxes)
            sync_linked_users(fs, mdb)
        except Exception as exc:
            print(f"[SYNC][WARN] {exc}")
        time.sleep(SYNC_INTERVAL)


if __name__ == "__main__":
    main()
