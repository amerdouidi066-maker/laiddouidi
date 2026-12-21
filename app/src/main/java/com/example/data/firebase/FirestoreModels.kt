package com.example.data.firebase

import androidx.annotation.Keep
import com.example.data.AppLanguage
import com.example.data.PlayTier
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    val uid: String = "",
    val email: String? = null,
    val displayName: String? = null,
    val tokenBalance: Long = 6L,
    val firstBoxFree: Boolean = true,
    val telegramHandle: String = "",
    val telegramId: String = "",
    val telegramLinked: Boolean = false,
    val referralCode: String = "QH-7492",
    val invitesCount: Long = 0L,
    val lastDailyClaimMs: Long = 0L,
    val lastWeeklyClaimedWeekId: String = "",
    val darkMode: Boolean = true,
    val language: String = AppLanguage.AR.name,
    val completedBonusTaskIds: List<String> = emptyList(),
    val onboardingCompleted: Boolean = true,
    val vipActive: Boolean = false,
    val playTier: String? = null,
    val playPoints: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrackedAccountDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val tier: String = PlayTier.SILVER.key,
    val points: Long = 0L,
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BoxStateDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val boxId: String = "",
    val name: String = "",
    val nameAr: String = "",
    val packageName: String = "",
    val category: String = "",
    val originalCost: Long = 3L,
    val discountedCost: Long = 2L,
    val popular: Boolean = false,
    val hot: Boolean = false,
    val colorStartHex: Long = 0xFF2563EB,
    val colorEndHex: Long = 0xFF0EA5E9,
    val monogram: String = "QH",
    val rewardPointsHint: Long = 15L,
    val unlocked: Boolean = false,
    val rewardClaimed: Boolean = false,
    val customBox: Boolean = false,
    val completedTaskIds: List<String> = emptyList(),
    val customTaskTitles: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeeklyLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountEmail: String = "",
    val tier: String = PlayTier.SILVER.key,
    val pointsWon: Long = 0L,
    val weekId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val tokenReward: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BotBoxDoc(
    @DocumentId val id: String = "",
    val boxId: String = "",
    val name: String = "",
    val nameAr: String = "",
    val packageName: String = "",
    val category: String = "",
    val originalCost: Long = 3L,
    val discountedCost: Long = 2L,
    val popular: Boolean = true,
    val hot: Boolean = false,
    val colorStartHex: Long = 0xFF2563EB,
    val colorEndHex: Long = 0xFF0EA5E9,
    val monogram: String = "QV",
    val rewardPointsHint: Long = 20L,
    val taskTitles: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TelegramLinkRequestDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val status: String = "pending",
    val telegramId: String = "",
    val telegramHandle: String = "",
    val tokenBalance: Long? = null,
    val playTier: String? = null,
    val playPoints: Long? = null,
    val vipActive: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

