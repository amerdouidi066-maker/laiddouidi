"""
Quest Vault — Telegram Bot Ad Reward Verification Bridge (Adsgram / Monetag)

Supports:
  - Quest Box unlock gate: 2 verified ads required (box_unlock)
  - Weekly Prize unlock gate: 1 verified ad required (weekly_prize)

Run alongside your bot backend using environment variables ONLY (never hardcode keys!):
  - AD_WEBHOOK_SECRET   : Shared secret / HMAC token configured in Adsgram or Monetag dashboard
  - MONGO_URI           : Your existing MongoDB connection string
  - MONGO_DB_NAME       : Database name (default: quest_vault)
"""

from __future__ import annotations

import hmac
import os
from datetime import datetime, timezone
from hashlib import sha256
from typing import Literal

from pymongo import MongoClient

REQUIRED_ADS = {
    "box_unlock": 2,
    "weekly_prize": 1,
}

AdAction = Literal["box_unlock", "weekly_prize"]


def _get_db():
    uri = os.environ.get("MONGO_URI", "").strip()
    if not uri:
        raise RuntimeError("MONGO_URI environment variable is missing")
    db_name = os.environ.get("MONGO_DB_NAME", "quest_vault").strip()
    return MongoClient(uri)[db_name]


def verify_webhook_signature(raw_body: bytes, received_signature: str) -> bool:
    """Constant-time HMAC-SHA256 verification against AD_WEBHOOK_SECRET."""
    secret = os.environ.get("AD_WEBHOOK_SECRET", "").strip()
    if not secret or not received_signature:
        return False
    expected = hmac.new(secret.encode("utf-8"), raw_body, sha256).hexdigest()
    return hmac.compare_digest(expected.lower(), received_signature.strip().lower())


def record_verified_ad_view(
    telegram_id: str,
    action: AdAction,
    target_id: str,
    provider: str,
    event_id: str,
) -> dict:
    """
    Idempotently records one completed ad view and returns unlock status.
    - box_unlock   -> unlocked when count >= 2
    - weekly_prize -> unlocked when count >= 1
    """
    if action not in REQUIRED_ADS:
        raise ValueError(f"Unsupported action: {action}")
    if not telegram_id or not target_id or not event_id:
        raise ValueError("telegram_id, target_id, and event_id are required")

    db = _get_db()
    events = db["ad_events"]
    progress = db["ad_progress"]

    # Idempotency guard so duplicate webhook retries cannot double-count
    if events.find_one({"event_id": event_id}):
        current = progress.find_one({"telegram_id": str(telegram_id), "action": action, "target_id": target_id}) or {}
        count = int(current.get("count", 0))
        required = REQUIRED_ADS[action]
        return {"duplicate": True, "count": count, "required": required, "unlocked": count >= required}

    now = datetime.now(timezone.utc)
    events.insert_one(
        {
            "event_id": event_id,
            "telegram_id": str(telegram_id),
            "action": action,
            "target_id": target_id,
            "provider": provider,
            "created_at": now,
        }
    )

    doc = progress.find_one_and_update(
        {"telegram_id": str(telegram_id), "action": action, "target_id": target_id},
        {"$inc": {"count": 1}, "$set": {"updated_at": now}},
        upsert=True,
        return_document=True,
    )
    count = int((doc or {}).get("count", 1))
    required = REQUIRED_ADS[action]
    return {"duplicate": False, "count": count, "required": required, "unlocked": count >= required}


def reset_ad_progress(telegram_id: str, action: AdAction, target_id: str) -> None:
    """Call after granting the unlocked box or weekly prize."""
    db = _get_db()
    db["ad_progress"].delete_one(
        {"telegram_id": str(telegram_id), "action": action, "target_id": target_id}
    )
