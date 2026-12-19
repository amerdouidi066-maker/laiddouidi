package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestDao {
    // Accounts
    @Query("SELECT * FROM tracked_accounts ORDER BY isActive DESC, addedAt DESC")
    fun observeAccounts(): Flow<List<TrackedAccountEntity>>

    @Query("SELECT COUNT(*) FROM tracked_accounts")
    suspend fun countAccounts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: TrackedAccountEntity): Long

    @Query("UPDATE tracked_accounts SET isActive = 0")
    suspend fun clearActiveAccount()

    @Query("UPDATE tracked_accounts SET isActive = 1 WHERE id = :id")
    suspend fun setActiveAccount(id: Long)

    @Transaction
    suspend fun activateAccount(id: Long) {
        clearActiveAccount()
        setActiveAccount(id)
    }

    @Query("UPDATE tracked_accounts SET points = points + :delta WHERE id = :id")
    suspend fun addPointsToAccount(id: Long, delta: Int)

    @Query("UPDATE tracked_accounts SET tier = :tier, points = :points, displayName = :displayName WHERE id = :id")
    suspend fun updateAccountInfo(id: Long, displayName: String, tier: String, points: Int)

    @Query("DELETE FROM tracked_accounts WHERE id = :id")
    suspend fun deleteAccount(id: Long)

    @Query("DELETE FROM tracked_accounts")
    suspend fun deleteAllAccounts()

    // Boxes & Tasks
    @Query("SELECT * FROM quest_boxes ORDER BY isPopular DESC, isHot DESC, name ASC")
    fun observeBoxes(): Flow<List<QuestBoxEntity>>

    @Query("SELECT * FROM quest_tasks ORDER BY taskId ASC")
    fun observeAllTasks(): Flow<List<QuestTaskEntity>>

    @Query("SELECT COUNT(*) FROM quest_boxes")
    suspend fun countBoxes(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBoxes(boxes: List<QuestBoxEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBox(box: QuestBoxEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTasks(tasks: List<QuestTaskEntity>)

    @Query("UPDATE quest_boxes SET isUnlocked = 1, unlockedAt = :unlockedAt WHERE boxId = :boxId")
    suspend fun markBoxUnlocked(boxId: String, unlockedAt: Long)

    @Query("UPDATE quest_boxes SET rewardClaimed = 1 WHERE boxId = :boxId")
    suspend fun markBoxRewardClaimed(boxId: String)

    @Query("UPDATE quest_tasks SET isCompleted = :completed WHERE taskId = :taskId")
    suspend fun setTaskCompleted(taskId: String, completed: Boolean)

    @Query("DELETE FROM quest_tasks WHERE boxId = :boxId")
    suspend fun deleteTasksForBox(boxId: String)

    @Query("DELETE FROM quest_boxes WHERE boxId = :boxId")
    suspend fun deleteBox(boxId: String)

    // Promo Codes
    @Query("SELECT * FROM promo_codes WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun findPromoCode(code: String): PromoCodeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPromoCodes(codes: List<PromoCodeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromoCode(code: PromoCodeEntity)

    @Query("UPDATE promo_codes SET isRedeemed = 1, redeemedAt = :redeemedAt WHERE code = :code")
    suspend fun markPromoRedeemed(code: String, redeemedAt: Long)

    // Weekly Logs
    @Query("SELECT * FROM weekly_logs ORDER BY claimedAt DESC")
    fun observeWeeklyLogs(): Flow<List<WeeklyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeeklyLog(log: WeeklyLogEntity)

    @Query("DELETE FROM weekly_logs WHERE id = :id")
    suspend fun deleteWeeklyLog(id: Long)
}
