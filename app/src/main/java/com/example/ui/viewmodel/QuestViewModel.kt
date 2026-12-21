package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.RewardedAdManager
import com.example.data.AdUnlockRequest
import com.example.data.AppLanguage
import com.example.data.BonusTaskItem
import com.example.data.BoxFilter
import com.example.data.BoxWithTasks
import com.example.data.LeaderboardEntry
import com.example.data.MainTab
import com.example.data.PlayTier
import com.example.data.PreferenceStore
import com.example.data.QuestBoxEntity
import com.example.data.QuestTaskEntity
import com.example.data.QuestUiState
import com.example.data.SeedData
import com.example.data.TelegramBotConfig
import com.example.data.TelegramPairingState
import com.example.data.TrackedAccountEntity
import com.example.data.WeeklyCountdown
import com.example.data.WeeklyLogEntity
import com.example.data.firebase.BotBoxDoc
import com.example.data.firebase.BoxStateDoc
import com.example.data.firebase.PromoDoc
import com.example.data.firebase.QuestCloudRepository
import com.example.data.firebase.TrackedAccountDoc
import com.example.data.firebase.UserProfileDoc
import com.example.data.firebase.WeeklyLogDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class QuestViewModel(
    private val uid: String,
    private val userEmail: String?,
    private val userDisplayName: String?,
    private val cloudRepo: QuestCloudRepository,
    private val prefs: PreferenceStore
) : ViewModel() {

    private data class CloudSnapshot(
        val profile: UserProfileDoc?,
        val accounts: List<TrackedAccountDoc>,
        val boxStates: List<BoxStateDoc>,
        val weeklyLogs: List<WeeklyLogDoc>,
        val redeemedPromos: List<PromoDoc>,
        val customPromos: List<PromoDoc>,
        val botBoxes: List<BotBoxDoc>
    )

    private val _uiState = MutableStateFlow(
        QuestUiState(
            onboardingCompleted = true,
            isLinkingAccount = true,
            isDarkMode = prefs.isDarkMode,
            language = prefs.language,
            tokenBalance = prefs.tokenBalance,
            firstBoxFree = prefs.firstBoxFree,
            telegramHandle = prefs.telegramHandle,
            telegramId = prefs.telegramId,
            isTelegramLinked = prefs.isTelegramLinked,
            referralCode = prefs.referralCode,
            invitesCount = prefs.invitesCount,
            lastDailyClaimMs = prefs.lastDailyClaimMs,
            lastWeeklyClaimedWeekId = prefs.lastWeeklyClaimedWeekId,
            googleEmail = userEmail.orEmpty(),
            googleDisplayName = userDisplayName.orEmpty(),
            weeklyCountdown = computeNextFridayCountdown(),
            boxAdProgress = prefs.getAllBoxAdViews()
        )
    )
    val uiState: StateFlow<QuestUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var latestBoxStates: Map<String, BoxStateDoc> = emptyMap()
    private var latestRedeemedCodes: Set<String> = emptySet()
    private var latestCustomPromos: Map<String, Int> = emptyMap()
    private var latestCompletedBonusIds: Set<String> = emptySet()

    private val linkingStartedMs: Long = System.currentTimeMillis()
    private var initialProfileReady: Boolean = false
    private var didCheckInitialAccount: Boolean = false
    private var linkingDismissScheduled: Boolean = false
    private var pairingJob: Job? = null
    private var activePairingCode: String? = null

    init {
        // Safety fallback so a slow/offline network never traps the user on the linking dialog.
        viewModelScope.launch {
            delay(4500L)
            if (_uiState.value.isLinkingAccount) {
                _uiState.update { it.copy(isLinkingAccount = false) }
            }
        }

        viewModelScope.launch {
            cloudRepo.ensureUserProfile(
                email = userEmail,
                displayName = userDisplayName,
                defaultLanguage = prefs.language,
                defaultDarkMode = prefs.isDarkMode,
                referralCode = prefs.referralCode
            ).onSuccess {
                initialProfileReady = true
                maybeAutoCreateInitialAccount(_uiState.value.accounts.isEmpty())
            }.onFailure { error ->
                initialProfileReady = true
                _uiState.update { it.copy(syncError = error.localizedMessage) }
                scheduleDismissLinking()
            }
        }

        viewModelScope.launch {
            val baseStreams = combine(
                cloudRepo.observeProfile(),
                cloudRepo.observeTrackedAccounts(),
                cloudRepo.observeBoxStates(),
                cloudRepo.observeWeeklyLogs()
            ) { profile, accounts, boxStates, logs ->
                CloudBase(profile, accounts, boxStates, logs)
            }
            val promoStreams = combine(
                cloudRepo.observeRedeemedPromos(),
                cloudRepo.observeCustomPromos(),
                cloudRepo.observeBotBoxes()
            ) { redeemed, custom, botBoxes ->
                Triple(redeemed, custom, botBoxes)
            }
            combine(baseStreams, promoStreams) { base, (redeemed, custom, botBoxes) ->
                CloudSnapshot(
                    profile = base.profile,
                    accounts = base.accounts,
                    boxStates = base.boxStates,
                    weeklyLogs = base.logs,
                    redeemedPromos = redeemed,
                    customPromos = custom,
                    botBoxes = botBoxes
                )
            }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    _uiState.update {
                        it.copy(
                            isLoaded = true,
                            isLinkingAccount = false,
                            syncError = rootError.localizedMessage ?: "Cloud sync unavailable"
                        )
                    }
                }
                .collect { snap ->
                    applyCloudSnapshot(snap)
                }
        }

        viewModelScope.launch {
            while (true) {
                _uiState.update {
                    it.copy(weeklyCountdown = computeNextFridayCountdown())
                }
                delay(1000L)
            }
        }
    }

    private data class CloudBase(
        val profile: UserProfileDoc?,
        val accounts: List<TrackedAccountDoc>,
        val boxStates: List<BoxStateDoc>,
        val logs: List<WeeklyLogDoc>
    )

    private fun applyCloudSnapshot(snap: CloudSnapshot) {
        latestBoxStates = snap.boxStates.associateBy { it.boxId.ifBlank { it.id } }
        latestRedeemedCodes = snap.redeemedPromos.map { it.code.uppercase(Locale.US) }.toSet()
        latestCustomPromos = snap.customPromos.associate { it.code.uppercase(Locale.US) to it.tokenReward.toInt() }

        val profile = snap.profile
        val language = profile?.language?.let { raw ->
            enumValues<AppLanguage>().firstOrNull { it.name.equals(raw, ignoreCase = true) }
        } ?: prefs.language
        val darkMode = profile?.darkMode ?: prefs.isDarkMode

        prefs.language = language
        prefs.isDarkMode = darkMode

        latestCompletedBonusIds = profile?.completedBonusTaskIds?.toSet() ?: emptySet()

        val mappedAccounts = snap.accounts.mapIndexed { index, doc ->
            TrackedAccountEntity(
                id = (index + 1).toLong(),
                email = doc.email,
                displayName = doc.displayName,
                tier = PlayTier.fromKey(doc.tier).key,
                points = doc.points.toInt(),
                isActive = doc.active,
                addedAt = doc.createdAt?.toDate()?.time ?: 0L,
                cloudId = doc.id
            )
        }

        val activeBotBoxes = snap.botBoxes.filter { it.active }
        val mappedBoxes = buildMergedBoxes(latestBoxStates, activeBotBoxes)

        val mappedLogs = snap.weeklyLogs.mapIndexed { index, doc ->
            WeeklyLogEntity(
                id = (index + 1).toLong(),
                accountEmail = doc.accountEmail,
                tier = PlayTier.fromKey(doc.tier).key,
                pointsWon = doc.pointsWon.toInt(),
                weekId = doc.weekId,
                note = doc.note,
                claimedAt = doc.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                cloudId = doc.id
            )
        }

        val handle = profile?.telegramHandle.orEmpty()
        val tgId = profile?.telegramId.orEmpty()
        val linked = profile?.telegramLinked ?: false
        val tokens = profile?.tokenBalance?.toInt() ?: _uiState.value.tokenBalance
        val vipActive = profile?.vipActive ?: false
        val invites = profile?.invitesCount?.toInt() ?: 0

        prefs.tokenBalance = tokens
        prefs.telegramHandle = handle
        prefs.telegramId = tgId
        prefs.isTelegramLinked = linked

        _uiState.update { state ->
            state.copy(
                isLoaded = true,
                syncError = null,
                onboardingCompleted = profile?.onboardingCompleted ?: true,
                isDarkMode = darkMode,
                language = language,
                tokenBalance = tokens,
                firstBoxFree = profile?.firstBoxFree ?: state.firstBoxFree,
                telegramHandle = handle,
                telegramId = tgId,
                isTelegramLinked = linked,
                isVip = vipActive,
                referralCode = profile?.referralCode?.ifBlank { state.referralCode } ?: state.referralCode,
                invitesCount = invites,
                lastDailyClaimMs = profile?.lastDailyClaimMs ?: state.lastDailyClaimMs,
                lastWeeklyClaimedWeekId = profile?.lastWeeklyClaimedWeekId.orEmpty(),
                googleEmail = profile?.email ?: userEmail.orEmpty(),
                googleDisplayName = profile?.displayName ?: userDisplayName.orEmpty(),
                accounts = mappedAccounts,
                boxes = mappedBoxes,
                weeklyLogs = mappedLogs,
                bonusTasks = buildBonusTasks(mappedAccounts, mappedBoxes, mappedLogs),
                leaderboard = buildLeaderboard(invites, handle, language),
                botSyncedCount = activeBotBoxes.size
            )
        }

        if (mappedAccounts.isNotEmpty()) {
            didCheckInitialAccount = true
            scheduleDismissLinking()
        } else if (profile != null || initialProfileReady) {
            maybeAutoCreateInitialAccount(isAccountsEmpty = true)
        }
    }

    private fun maybeAutoCreateInitialAccount(isAccountsEmpty: Boolean) {
        if (didCheckInitialAccount) return
        if (!_uiState.value.isLoaded) return
        if (!isAccountsEmpty) {
            didCheckInitialAccount = true
            scheduleDismissLinking()
            return
        }
        val email = userEmail?.trim().orEmpty()
        if (email.length < 3 || !email.contains("@")) {
            didCheckInitialAccount = true
            scheduleDismissLinking()
            return
        }
        if (!initialProfileReady) return
        didCheckInitialAccount = true
        viewModelScope.launch {
            cloudRepo.addTrackedAccount(
                email = email,
                displayName = userDisplayName?.trim().orEmpty(),
                tier = PlayTier.BRONZE,
                points = 0,
                existingAccountIds = emptyList()
            ).onSuccess {
                awardBonusTaskIfNew("task_add_profile", 2)
                scheduleDismissLinking()
            }.onFailure {
                scheduleDismissLinking()
            }
        }
    }

    private fun scheduleDismissLinking() {
        if (linkingDismissScheduled) return
        linkingDismissScheduled = true
        val elapsed = System.currentTimeMillis() - linkingStartedMs
        val remaining = (1150L - elapsed).coerceAtLeast(0L)
        viewModelScope.launch {
            if (remaining > 0L) delay(remaining)
            _uiState.update { it.copy(isLinkingAccount = false) }
        }
    }

    private fun buildMergedBoxes(
        cloudMap: Map<String, BoxStateDoc>,
        botBoxes: List<BotBoxDoc>
    ): List<BoxWithTasks> {
        val starterIds = SeedData.starterBoxes.map { it.boxId }.toSet()
        val botIds = botBoxes.map { it.boxId.ifBlank { it.id } }.filter { it.isNotBlank() }.toSet()
        val starterTasksByBox = SeedData.starterTasks.groupBy { it.boxId }

        val mergedBotBoxes = botBoxes.mapNotNull { doc ->
            val bid = doc.boxId.ifBlank { doc.id }
            if (bid.isBlank()) return@mapNotNull null
            val cloud = cloudMap[bid]
            val doneIds = cloud?.completedTaskIds?.toSet() ?: emptySet()
            val monogram = doc.monogram.ifBlank {
                doc.name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
            }.ifBlank { "QV" }
            val boxEntity = QuestBoxEntity(
                boxId = bid,
                name = doc.name.ifBlank { bid },
                nameAr = doc.nameAr.ifBlank { doc.name }.ifBlank { bid },
                packageName = doc.packageName,
                category = doc.category.ifBlank { "Bot Sync" },
                originalCost = doc.originalCost.toInt(),
                discountedCost = doc.discountedCost.toInt(),
                isPopular = doc.popular,
                isHot = doc.hot,
                colorStartHex = doc.colorStartHex,
                colorEndHex = doc.colorEndHex,
                monogram = monogram,
                rewardPointsHint = doc.rewardPointsHint.toInt(),
                isUnlocked = cloud?.unlocked ?: false,
                rewardClaimed = cloud?.rewardClaimed ?: false,
                unlockedAt = cloud?.updatedAt?.toDate()?.time ?: 0L
            )
            val titles = doc.taskTitles
            val ptsEach = (doc.rewardPointsHint.toInt() / titles.size.coerceAtLeast(1)).coerceAtLeast(1)
            val tasks = titles.mapIndexed { idx, title ->
                val taskId = "${bid}_bt_$idx"
                QuestTaskEntity(
                    taskId = taskId,
                    boxId = bid,
                    titleEn = title,
                    titleAr = title,
                    rewardPoints = ptsEach,
                    isCompleted = taskId in doneIds
                )
            }
            BoxWithTasks(boxEntity, tasks, isFromBot = true)
        }

        val mergedStarter = SeedData.starterBoxes
            .filter { it.boxId !in botIds }
            .map { baseBox ->
                val cloud = cloudMap[baseBox.boxId]
                val doneIds = cloud?.completedTaskIds?.toSet() ?: emptySet()
                val boxEntity = if (cloud != null) {
                    baseBox.copy(
                        isUnlocked = cloud.unlocked,
                        rewardClaimed = cloud.rewardClaimed,
                        unlockedAt = cloud.updatedAt?.toDate()?.time ?: 0L
                    )
                } else {
                    baseBox
                }
                val tasks = starterTasksByBox[baseBox.boxId].orEmpty().map { task ->
                    task.copy(isCompleted = task.taskId in doneIds)
                }
                BoxWithTasks(boxEntity, tasks, isFromBot = false)
            }

        val customBoxes = cloudMap.values
            .filter { it.customBox && it.boxId !in starterIds && it.boxId !in botIds }
            .map { doc ->
                val doneIds = doc.completedTaskIds.toSet()
                val boxEntity = QuestBoxEntity(
                    boxId = doc.boxId,
                    name = doc.name,
                    nameAr = doc.nameAr.ifBlank { doc.name },
                    packageName = doc.packageName,
                    category = doc.category.ifBlank { "Custom" },
                    originalCost = doc.originalCost.toInt(),
                    discountedCost = doc.discountedCost.toInt(),
                    isPopular = doc.popular,
                    isHot = doc.hot,
                    colorStartHex = doc.colorStartHex,
                    colorEndHex = doc.colorEndHex,
                    monogram = doc.monogram.ifBlank { "QV" },
                    rewardPointsHint = doc.rewardPointsHint.toInt(),
                    isUnlocked = doc.unlocked,
                    rewardClaimed = doc.rewardClaimed,
                    unlockedAt = doc.createdAt?.toDate()?.time ?: 0L
                )
                val titles = doc.customTaskTitles
                val ptsEach = (doc.rewardPointsHint.toInt() / titles.size.coerceAtLeast(1)).coerceAtLeast(1)
                val tasks = titles.mapIndexed { idx, title ->
                    val taskId = "${doc.boxId}_t_$idx"
                    QuestTaskEntity(
                        taskId = taskId,
                        boxId = doc.boxId,
                        titleEn = title,
                        titleAr = title,
                        rewardPoints = ptsEach,
                        isCompleted = taskId in doneIds
                    )
                }
                BoxWithTasks(boxEntity, tasks, isFromBot = false)
            }

        return customBoxes + mergedBotBoxes + mergedStarter
    }

    private fun buildBonusTasks(
        accounts: List<TrackedAccountEntity>,
        boxes: List<BoxWithTasks>,
        logs: List<WeeklyLogEntity>
    ): List<BonusTaskItem> {
        val claimed = latestCompletedBonusIds
        return listOf(
            BonusTaskItem(
                id = "task_add_profile",
                titleAr = "أضف حساب تتبع أول",
                titleEn = "Add your first profile",
                subtitleAr = "تابع نقاطك ورتبتك داخل السحابة",
                subtitleEn = "Track your points and tier securely",
                rewardTokens = 2,
                isCompleted = "task_add_profile" in claimed || accounts.isNotEmpty()
            ),
            BonusTaskItem(
                id = "task_unlock_box",
                titleAr = "افتح صندوق لعبة واحد",
                titleEn = "Unlock 1 game box",
                subtitleAr = "ابدأ قائمة مهام أي لعبة",
                subtitleEn = "Start any game quest checklist",
                rewardTokens = 2,
                isCompleted = "task_unlock_box" in claimed || boxes.any { it.box.isUnlocked }
            ),
            BonusTaskItem(
                id = "task_finish_quest",
                titleAr = "أكمل مهمة واحدة",
                titleEn = "Check off 1 quest task",
                subtitleAr = "ضع علامة صح على مهمة منجزة",
                subtitleEn = "Mark a quest item as completed",
                rewardTokens = 1,
                isCompleted = "task_finish_quest" in claimed || boxes.any { it.completedCount > 0 }
            ),
            BonusTaskItem(
                id = "task_log_weekly",
                titleAr = "سجّل جائزة أسبوعية",
                titleEn = "Log a weekly prize",
                subtitleAr = "احفظ نتيجة سحب يوم الجمعة",
                subtitleEn = "Record your Friday prize points",
                rewardTokens = 2,
                isCompleted = "task_log_weekly" in claimed || logs.isNotEmpty()
            )
        )
    }

    private fun buildLeaderboard(invites: Int, handle: String, lang: AppLanguage): List<LeaderboardEntry> {
        val userName = handle
            .ifBlank { userDisplayName.orEmpty() }
            .ifBlank { if (lang.isArabic) "أنت" else "You" }
        val base = mutableListOf(
            LeaderboardEntry(1, "KareemPlay", 18),
            LeaderboardEntry(2, "NoraQuests", 14),
            LeaderboardEntry(3, "YoussefGG", 11),
            LeaderboardEntry(4, "LinaPoints", 8),
            LeaderboardEntry(5, "OmarX", 5),
            LeaderboardEntry(6, userName, invites, isCurrentUser = true)
        )
        return base.sortedByDescending { it.invites }
            .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
    }

    private fun toast(ar: String, en: String) {
        val msg = if (_uiState.value.language.isArabic) ar else en
        _messages.tryEmit(msg)
    }

    private fun toastError(error: Throwable) {
        val fallback = if (_uiState.value.language.isArabic) "تعذر حفظ البيانات على السحابة" else "Failed to sync with cloud"
        _messages.tryEmit(error.localizedMessage ?: fallback)
    }

    // Navigation & Appearance
    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun toggleDarkMode() = setDarkMode(!_uiState.value.isDarkMode)

    fun setDarkMode(dark: Boolean) {
        prefs.isDarkMode = dark
        _uiState.update { it.copy(isDarkMode = dark) }
        viewModelScope.launch {
            cloudRepo.updatePreferences(darkMode = dark).onFailure(::toastError)
        }
    }

    fun setLanguage(language: AppLanguage) {
        prefs.language = language
        _uiState.update { state ->
            state.copy(
                language = language,
                leaderboard = buildLeaderboard(state.invitesCount, state.telegramHandle, language)
            )
        }
        viewModelScope.launch {
            cloudRepo.updatePreferences(language = language).onFailure(::toastError)
        }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        setLanguage(next)
    }

    // Telegram Reference Profile (Synced to Firestore)
    fun linkTelegram(handle: String, tgId: String, finishOnboarding: Boolean) {
        val cleanHandle = handle.trim().let { if (it.isNotBlank() && !it.startsWith("@")) "@$it" else it }
        val cleanId = tgId.trim().filter { it.isDigit() }
        if (cleanHandle.isBlank() && cleanId.isBlank()) {
            toast("أدخل معرّف تيليجرام أو Telegram ID أولاً", "Please enter a Telegram handle or ID")
            return
        }

        viewModelScope.launch {
            cloudRepo.updateTelegramProfile(
                handle = cleanHandle.ifBlank { "tg_$cleanId" },
                tgId = cleanId,
                linked = true,
                onboardingCompleted = if (finishOnboarding) true else null
            ).onSuccess {
                _uiState.update { it.copy(showLinkTelegramDialog = false) }
                toast("تم ربط حساب تيليجرام ومزامنته!", "Telegram profile linked & synced!")
            }.onFailure(::toastError)
        }
    }

    fun skipOnboarding() {
        _uiState.update { it.copy(onboardingCompleted = true) }
        viewModelScope.launch {
            cloudRepo.updatePreferences(onboardingCompleted = true).onFailure(::toastError)
        }
    }

    fun openOnboarding() {
        _uiState.update { it.copy(onboardingCompleted = false) }
        viewModelScope.launch {
            cloudRepo.updatePreferences(onboardingCompleted = false).onFailure(::toastError)
        }
    }

    fun unlinkTelegram() {
        viewModelScope.launch {
            cloudRepo.updateTelegramProfile(
                handle = "",
                tgId = "",
                linked = false
            ).onSuccess {
                toast("تم إلغاء ربط حساب تيليجرام", "Telegram profile unlinked")
            }.onFailure(::toastError)
        }
    }

    fun setShowLinkTelegramDialog(show: Boolean) {
        if (!show) cancelTelegramBotPairing()
        _uiState.update { it.copy(showLinkTelegramDialog = show) }
    }

    fun startTelegramBotPairing() {
        cancelTelegramBotPairing()
        val bytes = ByteArray(6)
        SecureRandom().nextBytes(bytes)
        val code = "qv_" + bytes.joinToString("") { "%02x".format(it) }
        val deepLink = TelegramBotConfig.buildDeepLink(code)
        activePairingCode = code
        _uiState.update { it.copy(telegramPairingState = TelegramPairingState.Creating) }

        pairingJob = viewModelScope.launch {
            cloudRepo.createTelegramLinkRequest(code).onFailure { err ->
                activePairingCode = null
                _uiState.update {
                    it.copy(
                        telegramPairingState = TelegramPairingState.Error(
                            messageAr = "تعذّر إنشاء رمز الربط. تأكد من الاتصال بالإنترنت ونشر قواعد Firestore.",
                            messageEn = "Could not create pairing code. Check connection and Firestore rules."
                        )
                    )
                }
                toastError(err)
                return@launch
            }

            _uiState.update {
                it.copy(telegramPairingState = TelegramPairingState.Waiting(code, deepLink))
            }

            cloudRepo.observeTelegramLinkRequest(code)
                .catch {
                    _uiState.update { state ->
                        if (state.telegramPairingState is TelegramPairingState.Waiting) {
                            state.copy(
                                telegramPairingState = TelegramPairingState.Error(
                                    messageAr = "انقطع الاتصال أثناء انتظار تأكيد البوت.",
                                    messageEn = "Connection lost while waiting for bot confirmation."
                                )
                            )
                        } else state
                    }
                }
                .collect { doc ->
                    when (doc?.status) {
                        "approved" -> {
                            val handle = doc.telegramHandle.ifBlank { "tg_${doc.telegramId}" }
                            val tgId = doc.telegramId
                            val syncedTokens = doc.tokenBalance?.toInt()?.coerceIn(0, 1_000_000)
                            val syncedTierKey = doc.playTier?.trim()?.uppercase(Locale.US)?.takeIf { key ->
                                PlayTier.entries.any { it.key == key }
                            }
                            val syncedPoints = doc.playPoints?.toInt()?.coerceIn(0, 10_000_000)
                            val vipActive = doc.vipActive ?: false

                            activePairingCode = null
                            if (syncedTokens != null) {
                                prefs.tokenBalance = syncedTokens
                            }
                            prefs.telegramHandle = handle
                            prefs.telegramId = tgId
                            prefs.isTelegramLinked = true

                            _uiState.update { state ->
                                state.copy(
                                    telegramHandle = handle,
                                    telegramId = tgId,
                                    isTelegramLinked = true,
                                    tokenBalance = syncedTokens ?: state.tokenBalance,
                                    isVip = vipActive || state.isVip,
                                    telegramPairingState = TelegramPairingState.Approved(
                                        handle = handle,
                                        telegramId = tgId,
                                        syncedTokens = syncedTokens,
                                        syncedTier = syncedTierKey,
                                        syncedPoints = syncedPoints,
                                        vipActive = vipActive
                                    )
                                )
                            }

                            // If the bot sent Play Points tier/balance, reflect it on the active tracked account!
                            val activeAcc = _uiState.value.activeAccount
                            if (activeAcc != null && activeAcc.cloudId.isNotBlank() &&
                                (syncedTierKey != null || syncedPoints != null)
                            ) {
                                val nextTier = syncedTierKey?.let { PlayTier.fromKey(it) } ?: PlayTier.fromKey(activeAcc.tier)
                                val nextPoints = syncedPoints ?: activeAcc.points
                                cloudRepo.updateTrackedAccount(
                                    accountId = activeAcc.cloudId,
                                    displayName = activeAcc.displayName,
                                    tier = nextTier,
                                    points = nextPoints,
                                    active = activeAcc.isActive
                                )
                            }

                            toast(
                                "تم توثيق ومزامنة حسابك مع \u2066${TelegramBotConfig.BOT_HANDLE}\u2069 بنجاح!",
                                "Verified & synced with ${TelegramBotConfig.BOT_HANDLE}!"
                            )
                            cloudRepo.deleteTelegramLinkRequest(code)
                        }
                        "rejected" -> {
                            activePairingCode = null
                            _uiState.update {
                                it.copy(telegramPairingState = TelegramPairingState.Rejected)
                            }
                            cloudRepo.deleteTelegramLinkRequest(code)
                        }
                    }
                }
        }
    }

    fun cancelTelegramBotPairing() {
        pairingJob?.cancel()
        pairingJob = null
        val pendingCode = activePairingCode
        activePairingCode = null
        if (pendingCode != null) {
            viewModelScope.launch {
                cloudRepo.deleteTelegramLinkRequest(pendingCode)
            }
        }
        _uiState.update { it.copy(telegramPairingState = TelegramPairingState.Idle) }
    }

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    // Search & Filters
    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setFilter(filter: BoxFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    // Tracked Accounts Management
    fun showAddAccountDialog(show: Boolean) {
        _uiState.update { it.copy(showAddAccountDialog = show) }
    }

    fun showAccountPicker(show: Boolean, pendingBox: QuestBoxEntity? = null) {
        _uiState.update { it.copy(showAccountPicker = show, pendingBoxAfterPick = pendingBox) }
    }

    fun showDeleteAllConfirm(show: Boolean) {
        _uiState.update { it.copy(showDeleteAllConfirm = show) }
    }

    fun addAccount(email: String, displayName: String, tier: PlayTier, points: Int) {
        val cleanEmail = email.trim()
        if (cleanEmail.length < 3 || !cleanEmail.contains("@")) {
            toast("يرجى إدخال بريد إلكتروني صحيح", "Please enter a valid email")
            return
        }
        viewModelScope.launch {
            val existingIds = _uiState.value.accounts.mapNotNull { it.cloudId.takeIf(String::isNotBlank) }
            val wasFirst = existingIds.isEmpty()
            cloudRepo.addTrackedAccount(cleanEmail, displayName, tier, points, existingIds)
                .onSuccess {
                    if (wasFirst) {
                        awardBonusTaskIfNew("task_add_profile", 2)
                    }
                    val pendingBox = _uiState.value.pendingBoxAfterPick
                    _uiState.update {
                        it.copy(
                            showAddAccountDialog = false,
                            showAccountPicker = false,
                            pendingBoxAfterPick = null
                        )
                    }
                    toast("تم حفظ الحساب ومزامنته على السحابة!", "Profile saved & synced!")
                    if (pendingBox != null) {
                        onBoxActionClicked(pendingBox)
                    }
                }
                .onFailure(::toastError)
        }
    }

    fun addOrActivateOfficialGoogleAccount(email: String, displayName: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.length < 3 || !cleanEmail.contains("@")) {
            toast("يرجى اختيار حساب Google صالح", "Please pick a valid Google account")
            return
        }
        val existing = _uiState.value.accounts.firstOrNull {
            it.email.equals(cleanEmail, ignoreCase = true)
        }
        if (existing != null && existing.cloudId.isNotBlank()) {
            activateAccount(existing.cloudId)
            return
        }
        addAccount(
            email = cleanEmail,
            displayName = displayName.ifBlank { cleanEmail.substringBefore("@") },
            tier = PlayTier.BRONZE,
            points = 0
        )
    }

    fun activateAccount(cloudId: String) {
        if (cloudId.isBlank()) return
        viewModelScope.launch {
            val allIds = _uiState.value.accounts.mapNotNull { it.cloudId.takeIf(String::isNotBlank) }
            cloudRepo.activateTrackedAccount(cloudId, allIds)
                .onSuccess {
                    val pendingBox = _uiState.value.pendingBoxAfterPick
                    _uiState.update {
                        it.copy(
                            showAccountPicker = false,
                            pendingBoxAfterPick = null
                        )
                    }
                    if (pendingBox != null) {
                        requestAdForBox(pendingBox)
                    } else {
                        toast("تم تبديل الحساب النشط", "Switched active profile")
                    }
                }
                .onFailure(::toastError)
        }
    }

    fun startEditingAccount(account: TrackedAccountEntity) {
        _uiState.update { it.copy(editingAccount = account) }
    }

    fun dismissEditingAccount() {
        _uiState.update { it.copy(editingAccount = null) }
    }

    fun updateAccount(
        account: TrackedAccountEntity,
        displayName: String,
        tier: PlayTier,
        points: Int
    ) {
        val cloudId = account.cloudId
        if (cloudId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.updateTrackedAccount(
                accountId = cloudId,
                displayName = displayName.ifBlank { account.displayName.ifBlank { account.email.substringBefore("@") } },
                tier = tier,
                points = points,
                active = account.isActive
            ).onSuccess {
                _uiState.update { it.copy(editingAccount = null) }
                toast("تم تحديث معلومات الحساب والرتبة والنقاط!", "Profile tier & points updated!")
            }.onFailure(::toastError)
        }
    }

    fun deleteAccount(cloudId: String) {
        if (cloudId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.deleteTrackedAccount(cloudId)
                .onSuccess { toast("تم حذف الحساب", "Profile deleted") }
                .onFailure(::toastError)
        }
    }

    fun deleteAllAccounts() {
        viewModelScope.launch {
            val allIds = _uiState.value.accounts.mapNotNull { it.cloudId.takeIf(String::isNotBlank) }
            cloudRepo.deleteAllTrackedAccounts(allIds)
                .onSuccess {
                    _uiState.update { it.copy(showDeleteAllConfirm = false) }
                    toast("تم حذف جميع الحسابات المحفوظة", "All saved profiles deleted")
                }
                .onFailure(::toastError)
        }
    }

    // Quest Boxes & Tasks (2 rewarded ads to unlock a box)
    fun onBoxActionClicked(box: QuestBoxEntity) {
        if (box.isUnlocked) {
            _uiState.update { it.copy(selectedBoxForDetailId = box.boxId) }
            return
        }
        val state = _uiState.value
        if (state.accounts.isEmpty()) {
            _uiState.update { it.copy(showAddAccountDialog = true, pendingBoxAfterPick = box) }
            toast("أضف حساب تتبع أولاً لفتح الصندوق", "Add a tracked profile first")
        } else if (state.accounts.size > 1) {
            _uiState.update { it.copy(showAccountPicker = true, pendingBoxAfterPick = box) }
        } else {
            requestAdForBox(box)
        }
    }

    private fun requestAdForBox(box: QuestBoxEntity) {
        if (box.isUnlocked) {
            _uiState.update { it.copy(selectedBoxForDetailId = box.boxId) }
            return
        }
        RewardedAdManager.resetState()
        val watched = prefs.getBoxAdViews(box.boxId)
        _uiState.update { state ->
            state.copy(
                pendingAdRequest = AdUnlockRequest.BoxUnlock(box),
                boxAdProgress = if (watched > 0) state.boxAdProgress + (box.boxId to watched) else state.boxAdProgress
            )
        }
    }

    fun requestWeeklyPrizeWithAd(pointsWon: Int, note: String) {
        val activeAcc = _uiState.value.activeAccount
        if (activeAcc == null || activeAcc.cloudId.isBlank()) {
            _uiState.update { it.copy(showAddAccountDialog = true) }
            toast("أضف حساباً أولاً لتسجيل الجائزة الأسبوعية", "Add a profile first to log weekly rewards")
            return
        }
        RewardedAdManager.resetState()
        _uiState.update { it.copy(pendingAdRequest = AdUnlockRequest.WeeklyPrize(pointsWon, note)) }
    }

    fun dismissAdUnlockDialog() {
        RewardedAdManager.resetState()
        _uiState.update { it.copy(pendingAdRequest = null) }
    }

    fun onAdDismissedWithoutReward() {
        toast(
            "شاهد الإعلان كاملاً ليُحتسب التقدم",
            "Please watch the full ad to count toward unlocking"
        )
    }

    fun onAdRewardEarned() {
        val request = _uiState.value.pendingAdRequest ?: return
        when (request) {
            is AdUnlockRequest.BoxUnlock -> {
                val boxId = request.box.boxId
                val nextCount = (prefs.getBoxAdViews(boxId) + 1).coerceAtMost(request.requiredAds)
                val earnedPerAd = AdUnlockRequest.POINTS_PER_AD
                if (nextCount >= request.requiredAds) {
                    prefs.clearBoxAdViews(boxId)
                    _uiState.update { state ->
                        state.copy(
                            pendingAdRequest = null,
                            boxAdProgress = state.boxAdProgress - boxId
                        )
                    }
                    // Ad 1 awarded +2 pts; Ad 2 awards +2 pts and pays the 4-pt unlock cost (net -2).
                    openOrUnlockBox(
                        box = request.box,
                        tokenDelta = earnedPerAd - AdUnlockRequest.BOX_UNLOCK_COST_POINTS,
                        usedPointsLabel = false
                    )
                } else {
                    prefs.setBoxAdViews(boxId, nextCount)
                    val nextBalance = _uiState.value.tokenBalance + earnedPerAd
                    prefs.tokenBalance = nextBalance
                    _uiState.update { state ->
                        state.copy(
                            tokenBalance = nextBalance,
                            boxAdProgress = state.boxAdProgress + (boxId to nextCount)
                        )
                    }
                    viewModelScope.launch {
                        cloudRepo.updateWalletState(tokenBalance = nextBalance)
                            .onFailure(::toastError)
                    }
                    toast(
                        "رائع! حصلت على +$earnedPerAd نقطة ($nextCount/${request.requiredAds}) — شاهد الإعلان الثاني (+$earnedPerAd) لفتح الصندوق!",
                        "Earned +$earnedPerAd pts ($nextCount/${request.requiredAds})! Watch ad 2 (+$earnedPerAd) to unlock."
                    )
                }
            }
            is AdUnlockRequest.WeeklyPrize -> {
                _uiState.update { it.copy(pendingAdRequest = null) }
                logWeeklyPrize(request.pointsWon, request.note)
            }
        }
    }

    fun unlockBoxWithPoints(box: QuestBoxEntity) {
        val cost = AdUnlockRequest.BOX_UNLOCK_COST_POINTS
        val state = _uiState.value
        if (box.isUnlocked) {
            _uiState.update { it.copy(pendingAdRequest = null, selectedBoxForDetailId = box.boxId) }
            return
        }
        if (state.tokenBalance < cost) {
            toast(
                "تحتاج إلى $cost نقط لفتح الصندوق (أو شاهد إعلانين • +2 نقطة لكل إعلان).",
                "You need $cost points to unlock (or watch 2 ads • +2 pts each)."
            )
            return
        }
        prefs.clearBoxAdViews(box.boxId)
        _uiState.update { current ->
            current.copy(
                pendingAdRequest = null,
                boxAdProgress = current.boxAdProgress - box.boxId
            )
        }
        openOrUnlockBox(box = box, tokenDelta = -cost, usedPointsLabel = true)
    }

    private fun openOrUnlockBox(
        box: QuestBoxEntity,
        tokenDelta: Int = 0,
        usedPointsLabel: Boolean = false
    ) {
        viewModelScope.launch {
            val state = _uiState.value
            if (box.isUnlocked) {
                _uiState.update { it.copy(selectedBoxForDetailId = box.boxId) }
                return@launch
            }
            val existsInCloud = latestBoxStates.containsKey(box.boxId)
            cloudRepo.upsertUnlockBox(box, existsInCloud).onSuccess {
                val newFirstFree = if (state.firstBoxFree) false else state.firstBoxFree
                val updatedBonusIds = if ("task_unlock_box" in latestCompletedBonusIds) {
                    null
                } else {
                    (latestCompletedBonusIds + "task_unlock_box").toList()
                }
                val bonusAdd = if (updatedBonusIds != null) 2 else 0
                val nextBalance = (state.tokenBalance + tokenDelta + bonusAdd).coerceAtLeast(0)
                prefs.tokenBalance = nextBalance
                cloudRepo.updateWalletState(
                    tokenBalance = nextBalance,
                    firstBoxFree = newFirstFree,
                    completedBonusTaskIds = updatedBonusIds
                ).onFailure(::toastError)
                _uiState.update { it.copy(tokenBalance = nextBalance, selectedBoxForDetailId = box.boxId) }
                if (usedPointsLabel) {
                    toast(
                        "تم فتح صندوق ${box.name} مقابل ${AdUnlockRequest.BOX_UNLOCK_COST_POINTS} نقط!",
                        "${box.name} unlocked for ${AdUnlockRequest.BOX_UNLOCK_COST_POINTS} pts!"
                    )
                } else {
                    toast(
                        "تم فتح صندوق ${box.name} بنجاح (2 إعلان = 4 نقط)!",
                        "${box.name} unlocked (2 ads = 4 pts)!"
                    )
                }
            }.onFailure(::toastError)
        }
    }

    fun closeBoxDetail() {
        _uiState.update { it.copy(selectedBoxForDetailId = null) }
    }

    fun toggleTask(taskId: String, currentCompleted: Boolean) {
        val boxItem = _uiState.value.boxes.firstOrNull { item ->
            item.tasks.any { it.taskId == taskId }
        } ?: return
        val boxId = boxItem.box.boxId
        val existingDone = latestBoxStates[boxId]?.completedTaskIds?.toMutableSet() ?: mutableSetOf()
        val nextCompleted = !currentCompleted
        if (nextCompleted) existingDone.add(taskId) else existingDone.remove(taskId)

        viewModelScope.launch {
            val existsInCloud = latestBoxStates.containsKey(boxId)
            cloudRepo.updateBoxCompletedTasks(boxItem.box, existingDone.toList(), existsInCloud)
                .onSuccess {
                    if (nextCompleted) {
                        awardBonusTaskIfNew("task_finish_quest", 1)
                    }
                }
                .onFailure(::toastError)
        }
    }

    fun claimBoxReward(boxWithTasks: BoxWithTasks) {
        if (boxWithTasks.box.rewardClaimed || !boxWithTasks.allTasksDone) return
        viewModelScope.launch {
            cloudRepo.markBoxRewardClaimed(boxWithTasks.box.boxId)
                .onSuccess {
                    val activeAcc = _uiState.value.activeAccount
                    if (activeAcc != null && activeAcc.cloudId.isNotBlank()) {
                        cloudRepo.addPointsToTrackedAccount(
                            activeAcc.cloudId,
                            activeAcc.points + boxWithTasks.box.rewardPointsHint
                        ).onFailure(::toastError)
                    }
                    cloudRepo.updateWalletState(
                        tokenBalance = _uiState.value.tokenBalance + 1
                    ).onFailure(::toastError)
                    toast(
                        "تم تسجيل +${boxWithTasks.box.rewardPointsHint} نقطة و +1 توكن!",
                        "Logged +${boxWithTasks.box.rewardPointsHint} pts and +1 token!"
                    )
                }
                .onFailure(::toastError)
        }
    }

    fun showAddCustomBoxDialog(show: Boolean) {
        _uiState.update { it.copy(showAddCustomBoxDialog = show) }
    }

    fun addCustomBox(name: String, packageName: String, category: String, rewardPoints: Int, taskLine: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            toast("يرجى كتابة اسم اللعبة", "Please enter a game name")
            return
        }
        val tasks = taskLine.lines().map { it.trim() }.filter { it.isNotBlank() }
            .ifEmpty {
                listOf(
                    if (_uiState.value.language.isArabic) "إكمال المهمة الأولى في اللعبة" else "Complete first quest task",
                    if (_uiState.value.language.isArabic) "تحقيق الإنجاز الرئيسي" else "Reach main milestone"
                )
            }
        val monogram = cleanName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "QH" }
        val customBoxId = "custom_${System.currentTimeMillis()}"
        val box = QuestBoxEntity(
            boxId = customBoxId,
            name = cleanName,
            nameAr = cleanName,
            packageName = packageName.trim(),
            category = category.trim().ifBlank { "Custom" },
            originalCost = 2,
            discountedCost = 0,
            isPopular = false,
            isHot = false,
            colorStartHex = 0xFF6366F1,
            colorEndHex = 0xFF2563EB,
            monogram = monogram,
            rewardPointsHint = rewardPoints.coerceIn(5, 1000),
            isUnlocked = true,
            rewardClaimed = false
        )
        viewModelScope.launch {
            cloudRepo.addCustomBox(box, tasks)
                .onSuccess {
                    _uiState.update { it.copy(showAddCustomBoxDialog = false) }
                    toast("تمت إضافة الصندوق المخصص ومزامنته!", "Custom quest box added & synced!")
                }
                .onFailure(::toastError)
        }
    }

    // Weekly Prize
    fun logWeeklyPrize(pointsWon: Int, note: String) {
        val activeAcc = _uiState.value.activeAccount
        if (activeAcc == null || activeAcc.cloudId.isBlank()) {
            _uiState.update { it.copy(showAddAccountDialog = true) }
            toast("أضف حساباً أولاً لتسجيل الجائزة الأسبوعية", "Add a profile first to log weekly rewards")
            return
        }
        val weekId = currentWeekId()
        viewModelScope.launch {
            cloudRepo.addWeeklyLog(
                accountEmail = activeAcc.email,
                tier = activeAcc.tier,
                pointsWon = pointsWon,
                weekId = weekId,
                note = note
            ).onSuccess {
                cloudRepo.addPointsToTrackedAccount(
                    activeAcc.cloudId,
                    activeAcc.points + pointsWon
                ).onFailure(::toastError)
                val updatedBonusIds = if ("task_log_weekly" in latestCompletedBonusIds) {
                    null
                } else {
                    (latestCompletedBonusIds + "task_log_weekly").toList()
                }
                val bonusAdd = if (updatedBonusIds != null) 2 else 0
                cloudRepo.updateWalletState(
                    tokenBalance = _uiState.value.tokenBalance + bonusAdd,
                    lastWeeklyClaimedWeekId = weekId,
                    completedBonusTaskIds = updatedBonusIds
                ).onFailure(::toastError)
                toast(
                    "تم تسجيل +$pointsWon نقطة لجائزتك الأسبوعية!",
                    "Logged +$pointsWon weekly reward pts!"
                )
            }.onFailure(::toastError)
        }
    }

    fun deleteWeeklyLog(cloudId: String) {
        if (cloudId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.deleteWeeklyLog(cloudId).onFailure(::toastError)
        }
    }

    // Rewards, Daily Check-in, Promo Codes & Referrals
    fun claimDailyReward() {
        val state = _uiState.value
        if (!state.canClaimDaily) {
            toast("لقد استلمت مكافأة اليوم بالفعل، عد لاحقاً!", "Daily reward already claimed. Come back later!")
            return
        }
        viewModelScope.launch {
            cloudRepo.updateWalletState(
                tokenBalance = state.tokenBalance + 1,
                lastDailyClaimMs = System.currentTimeMillis()
            ).onSuccess {
                toast("مبروك! حصلت على +1 توكن يومي", "Claimed +1 daily token!")
            }.onFailure(::toastError)
        }
    }

    fun redeemPromo(rawCode: String) {
        val clean = rawCode.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "")
        if (clean.length < 2) {
            toast("كود غير صحيح. جرّب WELCOME5 أو QUEST10", "Invalid code. Try WELCOME5 or QUEST10")
            return
        }
        if (clean in latestRedeemedCodes) {
            toast("تم استخدام هذا الكود مسبقاً!", "This promo code was already redeemed!")
            return
        }
        val starterMap = SeedData.starterPromoCodes.associate { it.code.uppercase(Locale.US) to it.tokenReward }
        val reward = latestCustomPromos[clean] ?: starterMap[clean]
        if (reward == null) {
            toast("كود غير صحيح. جرّب WELCOME5 أو QUEST10", "Invalid code. Try WELCOME5 or QUEST10")
            return
        }
        viewModelScope.launch {
            cloudRepo.recordRedeemedPromo(clean, reward)
                .onSuccess {
                    cloudRepo.updateWalletState(
                        tokenBalance = _uiState.value.tokenBalance + reward
                    ).onFailure(::toastError)
                    toast("تم تفعيل الكود وإضافة +$reward توكن!", "Promo redeemed! +$reward tokens added!")
                }
                .onFailure(::toastError)
        }
    }

    fun showCreatePromoDialog(show: Boolean) {
        _uiState.update { it.copy(showCreatePromoDialog = show) }
    }

    fun createCustomPromo(code: String, reward: Int) {
        val clean = code.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "")
        if (clean.length < 2 || reward <= 0) {
            toast("بيانات الكود غير مكتملة", "Please enter valid code & reward")
            return
        }
        viewModelScope.launch {
            cloudRepo.createCustomPromo(clean, reward)
                .onSuccess {
                    _uiState.update { it.copy(showCreatePromoDialog = false) }
                    toast("تم إنشاء الكود $clean", "Created code $clean")
                }
                .onFailure(::toastError)
        }
    }

    fun recordReferralShared() {
        // Sharing a download link must not grant free tokens or inflate invite counters client-side.
        toast(
            "تمت مشاركة رابط تحميل التطبيق بنجاح!",
            "App download link shared!"
        )
    }

    private fun awardBonusTaskIfNew(taskId: String, tokens: Int) {
        if (taskId in latestCompletedBonusIds) return
        val nextIds = (latestCompletedBonusIds + taskId).toList()
        latestCompletedBonusIds = nextIds.toSet()
        viewModelScope.launch {
            cloudRepo.updateWalletState(
                tokenBalance = _uiState.value.tokenBalance + tokens,
                completedBonusTaskIds = nextIds
            ).onFailure(::toastError)
        }
    }

    private fun currentWeekId(): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%d-W%02d", year, week)
    }

    private fun computeNextFridayCountdown(): WeeklyCountdown {
        val utc = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(utc)
        val nextFriday = Calendar.getInstance(utc).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val currentDay = get(Calendar.DAY_OF_WEEK)
            var daysAhead = Calendar.FRIDAY - currentDay
            if (daysAhead <= 0) daysAhead += 7
            add(Calendar.DAY_OF_MONTH, daysAhead)
        }
        val diffSec = ((nextFriday.timeInMillis - now.timeInMillis) / 1000L).coerceAtLeast(0L)
        val days = diffSec / 86400L
        val hours = (diffSec % 86400L) / 3600L
        val minutes = (diffSec % 3600L) / 60L
        val seconds = diffSec % 60L
        return WeeklyCountdown(days, hours, minutes, seconds)
    }
}
