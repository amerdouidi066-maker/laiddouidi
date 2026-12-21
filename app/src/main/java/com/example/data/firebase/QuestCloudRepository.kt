package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.AppLanguage
import com.example.data.PlayTier
import com.example.data.QuestBoxEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class QuestCloudRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        return cleaned.take(32)
    }

    // --- Real-Time Observers (Two-Tier CancellationException Unwrapping) ---

    fun observeProfile(): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDocRef(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTrackedAccounts(): Flow<List<TrackedAccountDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/trackedAccounts"
        emitAll(
            userDocRef(uid).collection("trackedAccounts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TrackedAccountDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(uid, path, OperationType.LIST, error)
                    throw error
                }
        )
    }

    fun observeBoxStates(): Flow<List<BoxStateDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/boxStates"
        emitAll(
            userDocRef(uid).collection("boxStates")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BoxStateDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(uid, path, OperationType.LIST, error)
                    throw error
                }
        )
    }

    fun observeWeeklyLogs(): Flow<List<WeeklyLogDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/weeklyLogs"
        emitAll(
            userDocRef(uid).collection("weeklyLogs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WeeklyLogDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowError(uid, path, OperationType.LIST, error)
                    throw error
                }
        )
    }

    fun observeRedeemedPromos(): Flow<List<PromoDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/redeemedPromos"
        emitAll(
            userDocRef(uid).collection("redeemedPromos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PromoDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(uid, path, OperationType.LIST, error)
                    throw error
                }
        )
    }

    fun observeCustomPromos(): Flow<List<PromoDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/customPromos"
        emitAll(
            userDocRef(uid).collection("customPromos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PromoDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(uid, path, OperationType.LIST, error)
                    throw error
                }
        )
    }

    fun observeBotBoxes(): Flow<List<BotBoxDoc>> = flow {
        val uid = requireUserId()
        val path = "botBoxes"
        emitAll(
            db.collection("botBoxes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BotBoxDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(uid, path, OperationType.LIST, error)
                    throw error
                }
        )
    }

    private fun handleFlowError(
        uid: String,
        path: String,
        operationType: OperationType,
        error: Throwable
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    // --- Profile Mutations ---

    suspend fun ensureUserProfile(
        email: String?,
        displayName: String?,
        defaultLanguage: AppLanguage,
        defaultDarkMode: Boolean,
        referralCode: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "uid" to uid,
                    "email" to email?.take(200),
                    "displayName" to displayName?.take(120),
                    "tokenBalance" to 6L,
                    "firstBoxFree" to true,
                    "telegramHandle" to "",
                    "telegramId" to "",
                    "telegramLinked" to false,
                    "referralCode" to referralCode.ifBlank { "QV-${(1000..9999).random()}" }.take(32),
                    "invitesCount" to 0L,
                    "lastDailyClaimMs" to 0L,
                    "lastWeeklyClaimedWeekId" to "",
                    "darkMode" to defaultDarkMode,
                    "language" to defaultLanguage.name,
                    "completedBonusTaskIds" to emptyList<String>(),
                    "onboardingCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!email.isNullOrBlank()) updates["email"] = email.take(200)
                if (!displayName.isNullOrBlank()) updates["displayName"] = displayName.take(120)
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        darkMode: Boolean? = null,
        language: AppLanguage? = null,
        onboardingCompleted: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid)
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "darkMode" to darkMode,
                "language" to language?.name,
                "onboardingCompleted" to onboardingCompleted,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTelegramProfile(
        handle: String,
        tgId: String,
        linked: Boolean,
        onboardingCompleted: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid)
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "telegramHandle" to handle.take(64),
                "telegramId" to tgId.take(32),
                "telegramLinked" to linked,
                "onboardingCompleted" to onboardingCompleted,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWalletState(
        tokenBalance: Int? = null,
        firstBoxFree: Boolean? = null,
        invitesCount: Int? = null,
        lastDailyClaimMs: Long? = null,
        lastWeeklyClaimedWeekId: String? = null,
        completedBonusTaskIds: List<String>? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid)
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "tokenBalance" to tokenBalance?.coerceIn(0, 1_000_000)?.toLong(),
                "firstBoxFree" to firstBoxFree,
                "invitesCount" to invitesCount?.coerceIn(0, 100_000)?.toLong(),
                "lastDailyClaimMs" to lastDailyClaimMs?.coerceAtLeast(0L),
                "lastWeeklyClaimedWeekId" to lastWeeklyClaimedWeekId?.take(32),
                "completedBonusTaskIds" to completedBonusTaskIds?.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Tracked Accounts Mutations ---

    suspend fun addTrackedAccount(
        email: String,
        displayName: String,
        tier: PlayTier,
        points: Int,
        existingAccountIds: List<String>
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trackedAccounts"
        return try {
            val uid = requireUserId()
            val cleanEmail = email.trim().take(200)
            require(cleanEmail.length >= 3 && cleanEmail.contains("@")) {
                "Invalid email address"
            }
            val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }.take(120)
            val col = userDocRef(uid).collection("trackedAccounts")
            val newDocRef = col.document()
            docPath = newDocRef.path

            val batch = db.batch()
            existingAccountIds.forEach { oldId ->
                if (oldId.isNotBlank()) {
                    batch.update(
                        col.document(oldId),
                        mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            val payload = mapOf(
                "userId" to uid,
                "email" to cleanEmail,
                "displayName" to cleanName,
                "tier" to tier.key,
                "points" to points.coerceIn(0, 10_000_000).toLong(),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(newDocRef, payload)
            batch.commit().await()
            Result.success(newDocRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun activateTrackedAccount(
        targetAccountId: String,
        allAccountIds: List<String>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trackedAccounts/$targetAccountId"
        return try {
            val uid = requireUserId()
            require(targetAccountId.isNotBlank()) { "Account ID must not be blank" }
            val col = userDocRef(uid).collection("trackedAccounts")
            docPath = col.document(targetAccountId).path
            val batch = db.batch()
            allAccountIds.forEach { id ->
                if (id.isNotBlank()) {
                    batch.update(
                        col.document(id),
                        mapOf(
                            "active" to (id == targetAccountId),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPointsToTrackedAccount(accountId: String, newTotalPoints: Int): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trackedAccounts/$accountId"
        return try {
            val uid = requireUserId()
            require(accountId.isNotBlank()) { "Account ID must not be blank" }
            val ref = userDocRef(uid).collection("trackedAccounts").document(accountId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "points" to newTotalPoints.coerceIn(0, 10_000_000).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTrackedAccount(
        accountId: String,
        displayName: String,
        tier: PlayTier,
        points: Int,
        active: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trackedAccounts/$accountId"
        return try {
            val uid = requireUserId()
            require(accountId.isNotBlank()) { "Account ID must not be blank" }
            val ref = userDocRef(uid).collection("trackedAccounts").document(accountId)
            docPath = ref.path
            val safeName = displayName.trim().take(120)
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "tier" to tier.key,
                    "points" to points.coerceIn(0, 10_000_000).toLong(),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTrackedAccount(accountId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trackedAccounts/$accountId"
        return try {
            val uid = requireUserId()
            require(accountId.isNotBlank()) { "Account ID must not be blank" }
            val ref = userDocRef(uid).collection("trackedAccounts").document(accountId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllTrackedAccounts(accountIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trackedAccounts"
        return try {
            val uid = requireUserId()
            val col = userDocRef(uid).collection("trackedAccounts")
            docPath = col.path
            val batch = db.batch()
            accountIds.forEach { id ->
                if (id.isNotBlank()) batch.delete(col.document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Box States & Custom Boxes ---

    suspend fun upsertUnlockBox(box: QuestBoxEntity, existsInCloud: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/boxStates/${box.boxId}"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid).collection("boxStates").document(box.boxId)
            docPath = ref.path
            if (existsInCloud) {
                ref.update(
                    mapOf("unlocked" to true, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                ref.set(buildBoxCreatePayload(uid, box, unlocked = true, customBox = false, customTasks = emptyList())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBoxCompletedTasks(
        box: QuestBoxEntity,
        completedTaskIds: List<String>,
        existsInCloud: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/boxStates/${box.boxId}"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid).collection("boxStates").document(box.boxId)
            docPath = ref.path
            val safeIds = completedTaskIds.distinct().take(100)
            if (existsInCloud) {
                ref.update(
                    mapOf("completedTaskIds" to safeIds, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                val payload = buildBoxCreatePayload(uid, box, unlocked = box.isUnlocked, customBox = false, customTasks = emptyList())
                    .toMutableMap().apply { put("completedTaskIds", safeIds) }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markBoxRewardClaimed(boxId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/boxStates/$boxId"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid).collection("boxStates").document(boxId)
            docPath = ref.path
            ref.update(
                mapOf("rewardClaimed" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCustomBox(
        box: QuestBoxEntity,
        taskTitles: List<String>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/boxStates/${box.boxId}"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid).collection("boxStates").document(box.boxId)
            docPath = ref.path
            val payload = buildBoxCreatePayload(
                uid = uid,
                box = box,
                unlocked = true,
                customBox = true,
                customTasks = taskTitles.take(30).map { it.take(120) }
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun buildBoxCreatePayload(
        uid: String,
        box: QuestBoxEntity,
        unlocked: Boolean,
        customBox: Boolean,
        customTasks: List<String>
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "boxId" to box.boxId,
        "name" to box.name.ifBlank { "Quest Box" }.take(100),
        "nameAr" to box.nameAr.ifBlank { box.name }.ifBlank { "Quest Box" }.take(100),
        "packageName" to box.packageName.take(150),
        "category" to box.category.ifBlank { "Custom" }.take(60),
        "originalCost" to box.originalCost.coerceIn(0, 1000).toLong(),
        "discountedCost" to box.discountedCost.coerceIn(0, 1000).toLong(),
        "popular" to box.isPopular,
        "hot" to box.isHot,
        "colorStartHex" to box.colorStartHex,
        "colorEndHex" to box.colorEndHex,
        "monogram" to box.monogram.ifBlank { "QH" }.take(6),
        "rewardPointsHint" to box.rewardPointsHint.coerceIn(0, 10_000).toLong(),
        "unlocked" to unlocked,
        "rewardClaimed" to false,
        "customBox" to customBox,
        "completedTaskIds" to emptyList<String>(),
        "customTaskTitles" to customTasks,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // --- Weekly Logs ---

    suspend fun addWeeklyLog(
        accountEmail: String,
        tier: String,
        pointsWon: Int,
        weekId: String,
        note: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/weeklyLogs"
        return try {
            val uid = requireUserId()
            val ref = userDocRef(uid).collection("weeklyLogs").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "accountEmail" to accountEmail.trim().take(200),
                "tier" to PlayTier.fromKey(tier).key,
                "pointsWon" to pointsWon.coerceIn(1, 100_000).toLong(),
                "weekId" to weekId.take(20),
                "note" to note.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWeeklyLog(logId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/weeklyLogs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank()) { "Log ID must not be blank" }
            val ref = userDocRef(uid).collection("weeklyLogs").document(logId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Promo Codes ---

    suspend fun recordRedeemedPromo(code: String, tokenReward: Int): Result<Unit> {
        val clean = sanitizeId(code)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/redeemedPromos/$clean"
        return try {
            val uid = requireUserId()
            require(clean.length >= 2) { "Invalid promo code" }
            val ref = userDocRef(uid).collection("redeemedPromos").document(clean)
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "code" to clean,
                    "tokenReward" to tokenReward.coerceIn(1, 1000).toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCustomPromo(code: String, tokenReward: Int): Result<Unit> {
        val clean = sanitizeId(code)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/customPromos/$clean"
        return try {
            val uid = requireUserId()
            require(clean.length >= 2) { "Promo code must be at least 2 characters" }
            val ref = userDocRef(uid).collection("customPromos").document(clean)
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "code" to clean,
                    "tokenReward" to tokenReward.coerceIn(1, 1000).toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Telegram Bot One-Time Pairing (@ce_starsbot) ---

    private fun isValidPairingCode(code: String): Boolean =
        code.matches(PAIRING_CODE_REGEX)

    suspend fun createTelegramLinkRequest(code: String): Result<Unit> {
        val cleanCode = code.trim()
        var docPath = "telegramLinkRequests/$cleanCode"
        return try {
            val uid = requireUserId()
            require(isValidPairingCode(cleanCode)) { "Invalid pairing code" }
            val ref = db.collection("telegramLinkRequests").document(cleanCode)
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "code" to cleanCode,
                    "status" to "pending",
                    "telegramId" to "",
                    "telegramHandle" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeTelegramLinkRequest(code: String): Flow<TelegramLinkRequestDoc?> = flow {
        val cleanCode = code.trim()
        val uid = requireUserId()
        require(isValidPairingCode(cleanCode)) { "Invalid pairing code" }
        val path = "telegramLinkRequests/$cleanCode"
        emitAll(
            db.collection("telegramLinkRequests").document(cleanCode)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        TelegramLinkRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(uid, path, OperationType.GET, error)
                    throw error
                }
        )
    }

    suspend fun deleteTelegramLinkRequest(code: String): Result<Unit> {
        val cleanCode = code.trim()
        var docPath = "telegramLinkRequests/$cleanCode"
        return try {
            requireUserId()
            if (cleanCode.isBlank() || !isValidPairingCode(cleanCode)) return Result.success(Unit)
            val ref = db.collection("telegramLinkRequests").document(cleanCode)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        val PAIRING_CODE_REGEX = Regex("^[a-zA-Z0-9_-]{6,64}$")
    }
}

