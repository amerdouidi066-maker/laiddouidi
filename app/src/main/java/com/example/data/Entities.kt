package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracked_accounts")
data class TrackedAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val displayName: String,
    val tier: String = PlayTier.SILVER.key,
    val points: Int = 0,
    val isActive: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val cloudId: String = ""
)

@Entity(tableName = "quest_boxes")
data class QuestBoxEntity(
    @PrimaryKey val boxId: String,
    val name: String,
    val nameAr: String,
    val packageName: String,
    val category: String,
    val originalCost: Int = 3,
    val discountedCost: Int = 2,
    val isPopular: Boolean = false,
    val isHot: Boolean = false,
    val colorStartHex: Long = 0xFF2563EB,
    val colorEndHex: Long = 0xFF0EA5E9,
    val monogram: String = "QH",
    val rewardPointsHint: Int = 15,
    val isUnlocked: Boolean = false,
    val rewardClaimed: Boolean = false,
    val unlockedAt: Long = 0L
)

@Entity(tableName = "quest_tasks")
data class QuestTaskEntity(
    @PrimaryKey val taskId: String,
    val boxId: String,
    val titleEn: String,
    val titleAr: String,
    val rewardPoints: Int = 5,
    val isCompleted: Boolean = false
)

@Entity(tableName = "promo_codes")
data class PromoCodeEntity(
    @PrimaryKey val code: String,
    val tokenReward: Int,
    val isRedeemed: Boolean = false,
    val redeemedAt: Long = 0L
)

@Entity(tableName = "weekly_logs")
data class WeeklyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountEmail: String,
    val tier: String,
    val pointsWon: Int,
    val weekId: String,
    val note: String = "",
    val claimedAt: Long = System.currentTimeMillis(),
    val cloudId: String = ""
)
