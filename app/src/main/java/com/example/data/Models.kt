package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.TierBronze
import com.example.ui.theme.TierDiamond
import com.example.ui.theme.TierGold
import com.example.ui.theme.TierPlatinum
import com.example.ui.theme.TierSilver

enum class AppLanguage(val code: String, val label: String, val nativeName: String) {
    AR("ar", "AR", "العربية"),
    EN("en", "EN", "English");

    val isArabic: Boolean get() = this == AR
}

enum class PlayTier(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val color: Color,
    val weeklyEligible: Boolean
) {
    BRONZE("BRONZE", "Bronze", "برونزي", TierBronze, false),
    SILVER("SILVER", "Silver", "فضي", TierSilver, true),
    GOLD("GOLD", "Gold", "ذهبي", TierGold, true),
    PLATINUM("PLATINUM", "Platinum", "بلاتيني", TierPlatinum, true),
    DIAMOND("DIAMOND", "Diamond", "ماسي", TierDiamond, true);

    fun label(lang: AppLanguage): String = if (lang.isArabic) labelAr else labelEn

    companion object {
        fun fromKey(key: String): PlayTier = entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SILVER
    }
}

enum class BoxFilter { ALL, POPULAR, READY }

enum class MainTab { BOXES, WEEKLY, REWARDS, SETTINGS }

sealed class AdUnlockRequest(val requiredAds: Int) {
    data class BoxUnlock(val box: QuestBoxEntity) : AdUnlockRequest(requiredAds = 2)
    data class WeeklyPrize(val pointsWon: Int, val note: String) : AdUnlockRequest(requiredAds = 1)

    companion object {
        const val BOX_UNLOCK_COST_POINTS = 4
        const val POINTS_PER_AD = 2
    }
}

object AppDownloadConfig {
    const val DOWNLOAD_URL = "https://github.com/amerdouidi066-maker/laiddouidi/releases/latest"

    fun buildReferralDownloadLink(referralCode: String): String {
        val clean = referralCode.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
        return if (clean.isNotBlank()) "$DOWNLOAD_URL?ref=$clean" else DOWNLOAD_URL
    }
}

object TelegramBotConfig {
    const val BOT_USERNAME = "ce_starsbot"
    const val BOT_HANDLE = "@ce_starsbot"

    fun buildDeepLink(pairingCode: String): String =
        "https://t.me/$BOT_USERNAME?start=link_$pairingCode"
}

sealed class TelegramPairingState {
    data object Idle : TelegramPairingState()
    data object Creating : TelegramPairingState()
    data class Waiting(val code: String, val deepLink: String) : TelegramPairingState()
    data class Approved(
        val handle: String,
        val telegramId: String,
        val syncedTokens: Int? = null,
        val syncedTier: String? = null,
        val syncedPoints: Int? = null,
        val vipActive: Boolean = false
    ) : TelegramPairingState()
    data object Rejected : TelegramPairingState()
    data class Error(val messageAr: String, val messageEn: String) : TelegramPairingState()
}

data class BonusTaskItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val rewardTokens: Int,
    val isCompleted: Boolean
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val invites: Int,
    val isCurrentUser: Boolean = false
)

data class BoxWithTasks(
    val box: QuestBoxEntity,
    val tasks: List<QuestTaskEntity>,
    val isFromBot: Boolean = false
) {
    val completedCount: Int get() = tasks.count { it.isCompleted }
    val totalCount: Int get() = tasks.size
    val allTasksDone: Boolean get() = tasks.isNotEmpty() && completedCount == totalCount
}

data class WeeklyCountdown(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long
)

data class QuestUiState(
    val isLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val isLinkingAccount: Boolean = false,
    val isDarkMode: Boolean = true,
    val language: AppLanguage = AppLanguage.AR,
    val currentTab: MainTab = MainTab.BOXES,
    val tokenBalance: Int = 6,
    val firstBoxFree: Boolean = true,
    val telegramHandle: String = "",
    val telegramId: String = "",
    val isTelegramLinked: Boolean = false,
    val isVip: Boolean = false,
    val referralCode: String = "QV-7492",
    val invitesCount: Int = 0,
    val lastDailyClaimMs: Long = 0L,
    val searchQuery: String = "",
    val activeFilter: BoxFilter = BoxFilter.ALL,
    val accounts: List<TrackedAccountEntity> = emptyList(),
    val boxes: List<BoxWithTasks> = emptyList(),
    val weeklyLogs: List<WeeklyLogEntity> = emptyList(),
    val weeklyCountdown: WeeklyCountdown = WeeklyCountdown(0, 0, 0, 0),
    val bonusTasks: List<BonusTaskItem> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val showAccountPicker: Boolean = false,
    val pendingBoxAfterPick: QuestBoxEntity? = null,
    val selectedBoxForDetailId: String? = null,
    val showAddAccountDialog: Boolean = false,
    val editingAccount: TrackedAccountEntity? = null,
    val showAddCustomBoxDialog: Boolean = false,
    val showLinkTelegramDialog: Boolean = false,
    val showDeleteAllConfirm: Boolean = false,
    val showCreatePromoDialog: Boolean = false,
    val lastWeeklyClaimedWeekId: String = "",
    val googleEmail: String = "",
    val googleDisplayName: String = "",
    val syncError: String? = null,
    val botSyncedCount: Int = 0,
    val pendingAdRequest: AdUnlockRequest? = null,
    val boxAdProgress: Map<String, Int> = emptyMap(),
    val telegramPairingState: TelegramPairingState = TelegramPairingState.Idle
) {
    val activeAccount: TrackedAccountEntity?
        get() = accounts.firstOrNull { it.isActive } ?: accounts.firstOrNull()

    val selectedBoxDetail: BoxWithTasks?
        get() = selectedBoxForDetailId?.let { id -> boxes.firstOrNull { it.box.boxId == id } }

    val filteredBoxes: List<BoxWithTasks>
        get() = boxes.filter { item ->
            val matchesQuery = if (searchQuery.isBlank()) true else {
                item.box.name.contains(searchQuery, ignoreCase = true) ||
                    item.box.nameAr.contains(searchQuery, ignoreCase = true) ||
                    item.box.category.contains(searchQuery, ignoreCase = true)
            }
            val matchesFilter = when (activeFilter) {
                BoxFilter.ALL -> true
                BoxFilter.POPULAR -> item.box.isPopular
                BoxFilter.READY -> item.box.isUnlocked || item.completedCount > 0
            }
            matchesQuery && matchesFilter
        }

    val readyCount: Int
        get() = boxes.count { it.box.isUnlocked || it.completedCount > 0 }

    val canClaimDaily: Boolean
        get() = (System.currentTimeMillis() - lastDailyClaimMs) >= 86_400_000L

    val dailyRemainingMs: Long
        get() = (86_400_000L - (System.currentTimeMillis() - lastDailyClaimMs)).coerceAtLeast(0L)
}
