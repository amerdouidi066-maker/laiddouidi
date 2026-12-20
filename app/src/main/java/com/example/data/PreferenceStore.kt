package com.example.data

import android.content.Context
import android.content.SharedPreferences

class PreferenceStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("quest_helper_prefs", Context.MODE_PRIVATE)

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    var isDarkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var language: AppLanguage
        get() = if (prefs.getString(KEY_LANG, "ar") == "en") AppLanguage.EN else AppLanguage.AR
        set(value) = prefs.edit().putString(KEY_LANG, value.code).apply()

    var tokenBalance: Int
        get() = prefs.getInt(KEY_TOKENS, 4)
        set(value) = prefs.edit().putInt(KEY_TOKENS, value.coerceAtLeast(0)).apply()

    var firstBoxFree: Boolean
        get() = prefs.getBoolean(KEY_FIRST_BOX_FREE, true)
        set(value) = prefs.edit().putBoolean(KEY_FIRST_BOX_FREE, value).apply()

    var telegramHandle: String
        get() = prefs.getString(KEY_TG_HANDLE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TG_HANDLE, value).apply()

    var telegramId: String
        get() = prefs.getString(KEY_TG_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TG_ID, value).apply()

    var isTelegramLinked: Boolean
        get() = prefs.getBoolean(KEY_TG_LINKED, false)
        set(value) = prefs.edit().putBoolean(KEY_TG_LINKED, value).apply()

    var lastDailyClaimMs: Long
        get() = prefs.getLong(KEY_DAILY_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_DAILY_MS, value).apply()

    var invitesCount: Int
        get() = prefs.getInt(KEY_INVITES, 0)
        set(value) = prefs.edit().putInt(KEY_INVITES, value.coerceAtLeast(0)).apply()

    var referralCode: String
        get() {
            val existing = prefs.getString(KEY_REFERRAL_CODE, null)
            if (existing != null) return existing
            val generated = "QH-" + (1000..9999).random()
            prefs.edit().putString(KEY_REFERRAL_CODE, generated).apply()
            return generated
        }
        set(value) = prefs.edit().putString(KEY_REFERRAL_CODE, value).apply()

    var lastWeeklyClaimedWeekId: String
        get() = prefs.getString(KEY_WEEKLY_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_WEEKLY_ID, value).apply()

    var completedBonusTaskIds: Set<String>
        get() = prefs.getStringSet(KEY_BONUS_TASKS, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_BONUS_TASKS, value).apply()

    fun getBoxAdViews(boxId: String): Int =
        prefs.getInt(KEY_BOX_AD_PREFIX + boxId, 0).coerceAtLeast(0)

    fun setBoxAdViews(boxId: String, count: Int) {
        prefs.edit().putInt(KEY_BOX_AD_PREFIX + boxId, count.coerceAtLeast(0)).apply()
    }

    fun clearBoxAdViews(boxId: String) {
        prefs.edit().remove(KEY_BOX_AD_PREFIX + boxId).apply()
    }

    fun getAllBoxAdViews(): Map<String, Int> =
        prefs.all.entries
            .filter { it.key.startsWith(KEY_BOX_AD_PREFIX) }
            .mapNotNull { (k, v) ->
                val count = (v as? Int)?.takeIf { it > 0 } ?: return@mapNotNull null
                k.removePrefix(KEY_BOX_AD_PREFIX) to count
            }
            .toMap()

    companion object {
        private const val KEY_ONBOARDING = "onboarding_completed"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_LANG = "language"
        private const val KEY_TOKENS = "tokens"
        private const val KEY_FIRST_BOX_FREE = "first_box_free"
        private const val KEY_TG_HANDLE = "tg_handle"
        private const val KEY_TG_ID = "tg_id"
        private const val KEY_TG_LINKED = "tg_linked"
        private const val KEY_DAILY_MS = "last_daily_claim_ms"
        private const val KEY_INVITES = "invites_count"
        private const val KEY_REFERRAL_CODE = "referral_code"
        private const val KEY_WEEKLY_ID = "last_weekly_week_id"
        private const val KEY_BONUS_TASKS = "completed_bonus_tasks"
        private const val KEY_BOX_AD_PREFIX = "box_ad_views_"
    }
}
