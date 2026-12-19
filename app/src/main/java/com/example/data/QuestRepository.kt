package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class QuestRepository(
    private val dao: QuestDao,
    val prefs: PreferenceStore
) {
    val accountsFlow: Flow<List<TrackedAccountEntity>> = dao.observeAccounts()
    val weeklyLogsFlow: Flow<List<WeeklyLogEntity>> = dao.observeWeeklyLogs()

    val boxesWithTasksFlow: Flow<List<BoxWithTasks>> =
        combine(dao.observeBoxes(), dao.observeAllTasks()) { boxes, tasks ->
            val tasksByBox = tasks.groupBy { it.boxId }
            boxes.map { box ->
                BoxWithTasks(box = box, tasks = tasksByBox[box.boxId].orEmpty())
            }
        }

    suspend fun ensureSeeded() {
        if (dao.countBoxes() == 0) {
            dao.insertBoxes(SeedData.starterBoxes)
            dao.insertTasks(SeedData.starterTasks)
        }
        dao.insertPromoCodes(SeedData.starterPromoCodes)
    }

    suspend fun addAccount(email: String, displayName: String, tier: PlayTier, points: Int): Long {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        val existingCount = dao.countAccounts()
        val newId = dao.insertAccount(
            TrackedAccountEntity(
                email = cleanEmail,
                displayName = cleanName,
                tier = tier.key,
                points = points.coerceAtLeast(0),
                isActive = existingCount == 0
            )
        )
        dao.activateAccount(newId)
        return newId
    }

    suspend fun activateAccount(id: Long) = dao.activateAccount(id)

    suspend fun deleteAccount(id: Long) = dao.deleteAccount(id)

    suspend fun deleteAllAccounts() = dao.deleteAllAccounts()

    suspend fun addPointsToAccount(id: Long, delta: Int) = dao.addPointsToAccount(id, delta)

    suspend fun unlockBox(boxId: String) = dao.markBoxUnlocked(boxId, System.currentTimeMillis())

    suspend fun markBoxRewardClaimed(boxId: String) = dao.markBoxRewardClaimed(boxId)

    suspend fun toggleTask(taskId: String, completed: Boolean) = dao.setTaskCompleted(taskId, completed)

    suspend fun addCustomBox(
        name: String,
        packageName: String,
        category: String,
        rewardPoints: Int,
        taskTitles: List<String>
    ) {
        val slug = "custom_" + System.currentTimeMillis()
        val palette = listOf(
            0xFF2563EB to 0xFF0EA5E9,
            0xFF10B981 to 0xFF059669,
            0xFF8B5CF6 to 0xFF6D28D9,
            0xFFF59E0B to 0xFFD97706,
            0xFFEC4899 to 0xFFBE185D
        ).random()
        val initials = name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "QH" }

        dao.insertBox(
            QuestBoxEntity(
                boxId = slug,
                name = name.trim(),
                nameAr = name.trim(),
                packageName = packageName.trim(),
                category = category.trim().ifBlank { "Custom" },
                originalCost = 3,
                discountedCost = 2,
                isPopular = true,
                isHot = true,
                colorStartHex = palette.first,
                colorEndHex = palette.second,
                monogram = initials,
                rewardPointsHint = rewardPoints.coerceAtLeast(5),
                isUnlocked = true,
                unlockedAt = System.currentTimeMillis()
            )
        )
        val perTask = (rewardPoints.coerceAtLeast(3) / taskTitles.size.coerceAtLeast(1)).coerceAtLeast(1)
        val entities = taskTitles.mapIndexed { idx, title ->
            QuestTaskEntity(
                taskId = "${slug}_t$idx",
                boxId = slug,
                titleEn = title.trim(),
                titleAr = title.trim(),
                rewardPoints = perTask,
                isCompleted = false
            )
        }
        dao.insertTasks(entities)
    }

    suspend fun deleteCustomBox(boxId: String) {
        dao.deleteTasksForBox(boxId)
        dao.deleteBox(boxId)
    }

    suspend fun redeemPromoCode(rawCode: String): PromoRedeemResult {
        val code = rawCode.trim().uppercase()
        if (code.isBlank()) return PromoRedeemResult.Invalid
        val promo = dao.findPromoCode(code) ?: return PromoRedeemResult.Invalid
        if (promo.isRedeemed) return PromoRedeemResult.AlreadyUsed
        dao.markPromoRedeemed(promo.code, System.currentTimeMillis())
        prefs.tokenBalance += promo.tokenReward
        return PromoRedeemResult.Success(promo.tokenReward)
    }

    suspend fun createPromoCode(code: String, reward: Int) {
        val clean = code.trim().uppercase()
        if (clean.isNotBlank() && reward > 0) {
            dao.insertPromoCode(PromoCodeEntity(clean, reward, isRedeemed = false))
        }
    }

    suspend fun logWeeklyPrize(accountEmail: String, tier: String, pointsWon: Int, weekId: String, note: String) {
        dao.insertWeeklyLog(
            WeeklyLogEntity(
                accountEmail = accountEmail,
                tier = tier,
                pointsWon = pointsWon,
                weekId = weekId,
                note = note
            )
        )
    }

    suspend fun deleteWeeklyLog(id: Long) = dao.deleteWeeklyLog(id)
}

sealed interface PromoRedeemResult {
    data class Success(val amount: Int) : PromoRedeemResult
    data object AlreadyUsed : PromoRedeemResult
    data object Invalid : PromoRedeemResult
}
