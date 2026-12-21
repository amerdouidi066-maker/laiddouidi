package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.RewardedAdManager
import com.example.ads.findActivity
import com.example.data.AdUnlockRequest
import com.example.data.AppLanguage
import com.example.data.MainTab
import com.example.data.PreferenceStore
import com.example.data.firebase.QuestCloudRepository
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.pickGoogleAccountForTracking
import com.example.ui.auth.signOut
import com.example.ui.components.AccountPickerDialog
import com.example.ui.components.AdUnlockDialog
import com.example.ui.components.AddAccountDialog
import com.example.ui.components.AddCustomBoxDialog
import com.example.ui.components.BoxDetailDialog
import com.example.ui.components.ConfirmDeleteAllDialog
import com.example.ui.components.CreatePromoDialog
import com.example.ui.components.EditAccountDialog
import com.example.ui.components.GoogleLinkingSessionDialog
import com.example.ui.components.QuestBottomNavBar
import com.example.ui.components.TelegramVaultLinkDialog
import com.example.ui.components.TopHeaderBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BoxesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeeklyScreen
import com.example.security.SecurityGuard
import com.example.security.SecurityReport
import com.example.ui.theme.QuestHelperTheme
import com.example.ui.theme.QuestTheme
import com.example.ui.viewmodel.QuestViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuestHelperRoot()
        }
    }
}

@Composable
fun QuestHelperRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferenceStore(context.applicationContext) }
    var authLanguage by remember { mutableStateOf(prefs.language) }
    var authDarkMode by remember { mutableStateOf(prefs.isDarkMode) }
    var securityReport by remember { mutableStateOf<SecurityReport?>(null) }
    var tamperWarningDismissed by remember { mutableStateOf(false) }

    val firebaseReady = remember(context) {
        runCatching {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty() ||
                FirebaseApp.initializeApp(context.applicationContext) != null
        }.getOrDefault(false)
    }

    LaunchedEffect(context) {
        withContext(Dispatchers.IO) {
            RewardedAdManager.initialize(context.applicationContext)
            securityReport = SecurityGuard.inspect(context)
        }
    }

    if (!firebaseReady) {
        val isAr = authLanguage.isArabic
        QuestHelperTheme(darkTheme = authDarkMode, isArabic = isAr) {
            Scaffold(
                containerColor = QuestTheme.colors.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = QuestTheme.colors.danger
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (isAr) {
                            "تعذّر تهيئة Firebase في هذا البناء"
                        } else {
                            "Firebase failed to initialize in this build"
                        },
                        color = QuestTheme.colors.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isAr) {
                            "تأكد من وجود ملف app/google-services.json الصحيح في مستودع GitHub ثم أعد البناء."
                        } else {
                            "Make sure a valid app/google-services.json file exists in the repository and rebuild."
                        },
                        color = QuestTheme.colors.textSecondary
                    )
                }
            }
        }
        return
    }

    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(runCatching { Firebase.auth.currentUser }.getOrNull())
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null && credentialManager != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val activeUser = currentUser
    if (activeUser == null) {
        val layoutDirection = if (authLanguage.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            QuestHelperTheme(
                darkTheme = authDarkMode,
                isArabic = authLanguage.isArabic
            ) {
                Scaffold(
                    containerColor = QuestTheme.colors.background,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    AuthScreen(
                        language = authLanguage,
                        isDarkMode = authDarkMode,
                        onToggleLanguage = {
                            val next = if (authLanguage == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                            prefs.language = next
                            authLanguage = next
                        },
                        onToggleTheme = {
                            val next = !authDarkMode
                            prefs.isDarkMode = next
                            authDarkMode = next
                        },
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    } else {
        val uid = activeUser.uid
        key(uid) {
            val viewModel: QuestViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        QuestViewModel(
                            uid = uid,
                            userEmail = activeUser.email,
                            userDisplayName = activeUser.displayName,
                            cloudRepo = QuestCloudRepository(context.applicationContext),
                            prefs = prefs
                        )
                    }
                }
            )
            QuestHelperApp(
                viewModel = viewModel,
                onSignOut = {
                    val cm = credentialManager
                    if (cm != null) {
                        signOut(
                            credentialManager = cm,
                            scope = scope,
                            onSignOutComplete = {
                                currentUser = null
                                authLanguage = prefs.language
                                authDarkMode = prefs.isDarkMode
                            }
                        )
                    } else {
                        Firebase.auth.signOut()
                        currentUser = null
                    }
                }
            )
        }
    }

    if (securityReport?.isTampered == true && !tamperWarningDismissed) {
        val isAr = authLanguage.isArabic
        val dialogDir = if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides dialogDir) {
            QuestHelperTheme(darkTheme = authDarkMode, isArabic = isAr) {
                AlertDialog(
                    onDismissRequest = {},
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null
                        )
                    },
                    title = {
                        Text(
                            if (isAr) "تنبيه أمني: تم رصد تلاعب" else "Security Alert: Tampering Detected"
                        )
                    },
                    text = {
                        Text(
                            if (isAr) {
                                "تم اكتشاف أداة تعديل أو باتشر أو إطار حقن على هذا الجهاز. لحماية حسابك، يُرجى استخدام النسخة الرسمية من التطبيق وإزالة أدوات التعديل."
                            } else {
                                "A patching, hooking, or repackaging tool was detected on this device. For your account safety, please use the official unmodified app build."
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { tamperWarningDismissed = true }) {
                            Text(if (isAr) "فهمت" else "Understood")
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun QuestHelperApp(
    viewModel: QuestViewModel,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val adState by RewardedAdManager.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val layoutDirection = if (state.language.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        QuestHelperTheme(
            darkTheme = state.isDarkMode,
            isArabic = state.language.isArabic
        ) {
            val qc = QuestTheme.colors

            if (!state.onboardingCompleted) {
                Scaffold(
                    containerColor = qc.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    OnboardingScreen(
                        state = state,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onToggleTheme = viewModel::toggleDarkMode,
                        onStartBotPairing = {
                            viewModel.skipOnboarding()
                            viewModel.setShowLinkTelegramDialog(true)
                        },
                        onLinkTelegram = { handle, id ->
                            viewModel.linkTelegram(handle, id, finishOnboarding = true)
                        },
                        onSkip = viewModel::skipOnboarding,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            } else {
                BackHandler(enabled = state.currentTab != MainTab.BOXES) {
                    viewModel.selectTab(MainTab.BOXES)
                }

                Scaffold(
                    containerColor = qc.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopHeaderBar(
                            language = state.language,
                            tokenBalance = state.tokenBalance,
                            isDarkMode = state.isDarkMode,
                            showBalance = true,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onToggleTheme = viewModel::toggleDarkMode,
                            modifier = Modifier.statusBarsPadding()
                        )
                    },
                    bottomBar = {
                        QuestBottomNavBar(
                            currentTab = state.currentTab,
                            language = state.language,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Crossfade(targetState = state.currentTab, label = "tab_switch") { tab ->
                            when (tab) {
                                MainTab.BOXES -> BoxesScreen(
                                    state = state,
                                    onSwitchAccountClick = {
                                        if (state.accounts.isEmpty()) {
                                            pickGoogleAccountForTracking(
                                                context = context,
                                                scope = scope,
                                                onAccountPicked = viewModel::addOrActivateOfficialGoogleAccount,
                                                onError = viewModel::notifyMessage
                                            )
                                        } else {
                                            viewModel.showAccountPicker(true)
                                        }
                                    },
                                    onLinkBotClick = { viewModel.setShowLinkTelegramDialog(true) },
                                    onSearchChange = viewModel::onSearchQueryChange,
                                    onFilterChange = viewModel::setFilter,
                                    onBoxClick = { boxItem -> viewModel.onBoxActionClicked(boxItem.box) },
                                    onAddCustomBoxClick = { viewModel.showAddCustomBoxDialog(true) }
                                )

                                MainTab.WEEKLY -> WeeklyScreen(
                                    state = state,
                                    onSwitchAccountClick = {
                                        if (state.accounts.isEmpty()) {
                                            pickGoogleAccountForTracking(
                                                context = context,
                                                scope = scope,
                                                onAccountPicked = viewModel::addOrActivateOfficialGoogleAccount,
                                                onError = viewModel::notifyMessage
                                            )
                                        } else {
                                            viewModel.showAccountPicker(true)
                                        }
                                    },
                                    onLogWeeklyPrize = viewModel::requestWeeklyPrizeWithAd,
                                    onDeleteLog = viewModel::deleteWeeklyLog
                                )

                                MainTab.REWARDS -> RewardsScreen(
                                    state = state,
                                    onClaimDaily = viewModel::claimDailyReward,
                                    onRedeemPromo = viewModel::redeemPromo,
                                    onOpenCreatePromo = { viewModel.showCreatePromoDialog(true) },
                                    onShareReferral = viewModel::recordReferralShared,
                                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onActivateAccount = viewModel::activateAccount,
                                    onEditAccount = viewModel::startEditingAccount,
                                    onDeleteAccount = viewModel::deleteAccount,
                                    onDeleteAllAccounts = { viewModel.showDeleteAllConfirm(true) },
                                    onAddAccount = {
                                        pickGoogleAccountForTracking(
                                            context = context,
                                            scope = scope,
                                            onAccountPicked = viewModel::addOrActivateOfficialGoogleAccount,
                                            onError = viewModel::notifyMessage
                                        )
                                    },
                                    onLinkTelegramClick = { viewModel.setShowLinkTelegramDialog(true) },
                                    onUnlinkTelegram = viewModel::unlinkTelegram,
                                    onSetDarkMode = viewModel::setDarkMode,
                                    onSetLanguage = viewModel::setLanguage,
                                    onReplayOnboarding = viewModel::openOnboarding,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }

            if (state.showAccountPicker) {
                AccountPickerDialog(
                    accounts = state.accounts,
                    pendingBox = state.pendingBoxAfterPick,
                    language = state.language,
                    isFirstFree = state.firstBoxFree,
                    onSelectAccount = viewModel::activateAccount,
                    onAddAccount = {
                        viewModel.showAccountPicker(false, pendingBox = state.pendingBoxAfterPick)
                        pickGoogleAccountForTracking(
                            context = context,
                            scope = scope,
                            onAccountPicked = viewModel::addOrActivateOfficialGoogleAccount,
                            onError = viewModel::notifyMessage
                        )
                    },
                    onDismiss = { viewModel.showAccountPicker(false) }
                )
            }

            if (state.showAddAccountDialog) {
                AddAccountDialog(
                    language = state.language,
                    onSave = viewModel::addAccount,
                    onDismiss = { viewModel.showAddAccountDialog(false) }
                )
            }

            state.editingAccount?.let { editing ->
                EditAccountDialog(
                    account = editing,
                    language = state.language,
                    onSave = { name, tier, pts -> viewModel.updateAccount(editing, name, tier, pts) },
                    onDismiss = viewModel::dismissEditingAccount
                )
            }

            state.selectedBoxDetail?.let { detail ->
                BoxDetailDialog(
                    boxWithTasks = detail,
                    language = state.language,
                    onToggleTask = viewModel::toggleTask,
                    onClaimReward = { viewModel.claimBoxReward(detail) },
                    onDismiss = viewModel::closeBoxDetail
                )
            }

            if (state.showAddCustomBoxDialog) {
                AddCustomBoxDialog(
                    language = state.language,
                    onSave = viewModel::addCustomBox,
                    onDismiss = { viewModel.showAddCustomBoxDialog(false) }
                )
            }

            if (state.showLinkTelegramDialog) {
                TelegramVaultLinkDialog(
                    pairingState = state.telegramPairingState,
                    currentHandle = state.telegramHandle,
                    currentId = state.telegramId,
                    language = state.language,
                    onStartPairing = viewModel::startTelegramBotPairing,
                    onCancelPairing = viewModel::cancelTelegramBotPairing,
                    onSaveManual = { handle, id -> viewModel.linkTelegram(handle, id, finishOnboarding = false) },
                    onNotify = viewModel::notifyMessage,
                    onDismiss = { viewModel.setShowLinkTelegramDialog(false) }
                )
            }

            if (state.showCreatePromoDialog) {
                CreatePromoDialog(
                    language = state.language,
                    onSave = viewModel::createCustomPromo,
                    onDismiss = { viewModel.showCreatePromoDialog(false) }
                )
            }

            if (state.showDeleteAllConfirm) {
                ConfirmDeleteAllDialog(
                    language = state.language,
                    onConfirm = viewModel::deleteAllAccounts,
                    onDismiss = { viewModel.showDeleteAllConfirm(false) }
                )
            }

            if (state.isLinkingAccount) {
                GoogleLinkingSessionDialog(language = state.language)
            }

            state.pendingAdRequest?.let { adRequest ->
                val watchedCount = when (adRequest) {
                    is AdUnlockRequest.BoxUnlock -> state.boxAdProgress[adRequest.box.boxId] ?: 0
                    is AdUnlockRequest.WeeklyPrize -> 0
                }
                val (applovinUnitRes, admobUnitRes) = when (adRequest) {
                    is AdUnlockRequest.BoxUnlock ->
                        R.string.applovin_rewarded_box_unit_id to R.string.admob_rewarded_box_unit_id
                    is AdUnlockRequest.WeeklyPrize ->
                        R.string.applovin_rewarded_weekly_unit_id to R.string.admob_rewarded_weekly_unit_id
                }
                AdUnlockDialog(
                    request = adRequest,
                    watchedCount = watchedCount,
                    tokenBalance = state.tokenBalance,
                    adState = adState,
                    language = state.language,
                    onWatchAd = {
                        val activity = context.findActivity()
                        if (activity != null) {
                            RewardedAdManager.loadAndShow(
                                activity = activity,
                                applovinUnitId = context.getString(applovinUnitRes),
                                fallbackAdmobUnitId = context.getString(admobUnitRes),
                                onEarnedReward = viewModel::onAdRewardEarned,
                                onDismissedWithoutReward = viewModel::onAdDismissedWithoutReward
                            )
                        }
                    },
                    onUnlockWithPoints = if (adRequest is AdUnlockRequest.BoxUnlock) {
                        { viewModel.unlockBoxWithPoints(adRequest.box) }
                    } else null,
                    onDismiss = viewModel::dismissAdUnlockDialog
                )
            }
        }
    }
}
