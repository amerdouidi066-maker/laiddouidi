package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxError
import com.applovin.mediation.MaxReward
import com.applovin.mediation.MaxRewardedAdListener
import com.applovin.mediation.ads.MaxRewardedAd
import com.applovin.sdk.AppLovinMediationProvider
import com.applovin.sdk.AppLovinSdk
import com.applovin.sdk.AppLovinSdkInitializationConfiguration
import com.example.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.startapp.sdk.adsbase.adlisteners.VideoListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class RewardedAdState {
    data object Idle : RewardedAdState()
    data object Loading : RewardedAdState()
    data object Showing : RewardedAdState()
    data class Error(val messageAr: String, val messageEn: String) : RewardedAdState()
}

/**
 * Smart Rewarded Ad Waterfall for Quest Vault:
 *  1. Start.io (Primary — $50 min PayPal payout so the first withdrawal comes faster).
 *  2. AppLovin MAX (Fallback #1 — higher eCPM, $100 min, NET 15 PayPal/Payoneer;
 *     steps in automatically whenever Start.io has no fill or fails to load).
 *  3. Google AdMob (Test Fallback — used only while both Start.io & AppLovin keys are empty).
 */
object RewardedAdManager {
    const val BOX_REQUIRED_ADS = 2
    const val WEEKLY_REQUIRED_ADS = 1

    private val _state = MutableStateFlow<RewardedAdState>(RewardedAdState.Idle)
    val state: StateFlow<RewardedAdState> = _state.asStateFlow()

    @Volatile
    private var startIoInitialized = false

    @Volatile
    private var appLovinInitialized = false

    @Volatile
    private var appLovinInitializing = false

    @Volatile
    private var admobInitialized = false

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        val startIoAppId = readStringSafe(appContext, R.string.startio_app_id)
        val appLovinKey = readStringSafe(appContext, R.string.applovin_sdk_key)

        if (startIoAppId.isNotEmpty()) {
            initStartIo(appContext, startIoAppId)
        }
        if (appLovinKey.isNotEmpty()) {
            initAppLovin(appContext, appLovinKey) {}
        }
        if (startIoAppId.isEmpty() && appLovinKey.isEmpty()) {
            initAdMob(appContext)
        }
    }

    private fun readStringSafe(context: Context, resId: Int): String =
        runCatching { context.getString(resId).trim() }.getOrDefault("")

    private fun initStartIo(appContext: Context, appId: String) {
        if (startIoInitialized) return
        runCatching {
            StartAppSDK.initParams(appContext, appId)
                .setReturnAdsEnabled(false)
                .init()
            startIoInitialized = true
        }
    }

    private fun initAppLovin(appContext: Context, sdkKey: String, onReady: () -> Unit) {
        if (appLovinInitialized) {
            onReady()
            return
        }
        if (appLovinInitializing) return
        appLovinInitializing = true
        runCatching {
            val initConfig = AppLovinSdkInitializationConfiguration.builder(sdkKey, appContext)
                .setMediationProvider(AppLovinMediationProvider.MAX)
                .build()
            AppLovinSdk.getInstance(appContext).initialize(initConfig) {
                appLovinInitialized = true
                appLovinInitializing = false
                onReady()
            }
        }.onFailure {
            appLovinInitializing = false
        }
    }

    private fun initAdMob(appContext: Context) {
        if (admobInitialized) return
        admobInitialized = true
        runCatching {
            MobileAds.initialize(appContext) {}
        }
    }

    fun resetState() {
        _state.value = RewardedAdState.Idle
    }

    fun loadAndShow(
        activity: Activity,
        applovinUnitId: String,
        fallbackAdmobUnitId: String,
        onEarnedReward: () -> Unit,
        onDismissedWithoutReward: () -> Unit
    ) {
        if (_state.value is RewardedAdState.Loading || _state.value is RewardedAdState.Showing) return

        val startIoAppId = readStringSafe(activity.applicationContext, R.string.startio_app_id)
        val appLovinKey = readStringSafe(activity.applicationContext, R.string.applovin_sdk_key)
        val cleanAppLovinUnit = applovinUnitId.trim()
        val hasAppLovin = appLovinKey.isNotEmpty() && cleanAppLovinUnit.isNotEmpty()

        when {
            startIoAppId.isNotEmpty() -> {
                loadAndShowStartIo(
                    activity = activity,
                    startIoAppId = startIoAppId,
                    onEarnedReward = onEarnedReward,
                    onDismissedWithoutReward = onDismissedWithoutReward,
                    onUnavailable = {
                        if (hasAppLovin) {
                            startAppLovinFlow(
                                activity = activity,
                                sdkKey = appLovinKey,
                                adUnitId = cleanAppLovinUnit,
                                onEarnedReward = onEarnedReward,
                                onDismissedWithoutReward = onDismissedWithoutReward
                            )
                        } else {
                            _state.value = RewardedAdState.Error(
                                messageAr = "لا يوجد إعلان متاح حالياً. تأكد من الاتصال بالإنترنت ثم حاول مجدداً.",
                                messageEn = "No ad available right now. Check your connection and retry."
                            )
                        }
                    }
                )
            }

            hasAppLovin -> {
                startAppLovinFlow(
                    activity = activity,
                    sdkKey = appLovinKey,
                    adUnitId = cleanAppLovinUnit,
                    onEarnedReward = onEarnedReward,
                    onDismissedWithoutReward = onDismissedWithoutReward
                )
            }

            else -> {
                loadAndShowAdMob(
                    activity = activity,
                    adUnitId = fallbackAdmobUnitId,
                    onEarnedReward = onEarnedReward,
                    onDismissedWithoutReward = onDismissedWithoutReward
                )
            }
        }
    }

    private fun loadAndShowStartIo(
        activity: Activity,
        startIoAppId: String,
        onEarnedReward: () -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        _state.value = RewardedAdState.Loading
        initStartIo(activity.applicationContext, startIoAppId)

        runCatching {
            val startAppAd = StartAppAd(activity)
            var earned = false
            var settled = false

            startAppAd.setVideoListener(object : VideoListener {
                override fun onVideoCompleted() {
                    earned = true
                }
            })

            startAppAd.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, object : AdEventListener {
                override fun onReceiveAd(ad: Ad) {
                    if (activity.isFinishing || activity.isDestroyed) {
                        _state.value = RewardedAdState.Idle
                        return
                    }
                    val shown = startAppAd.showAd(object : AdDisplayListener {
                        override fun adHidden(hiddenAd: Ad?) {
                            if (settled) return
                            settled = true
                            _state.value = RewardedAdState.Idle
                            activity.runOnUiThread {
                                if (earned) {
                                    onEarnedReward()
                                } else {
                                    onDismissedWithoutReward()
                                }
                            }
                        }

                        override fun adDisplayed(displayedAd: Ad?) {
                            _state.value = RewardedAdState.Showing
                        }

                        override fun adClicked(clickedAd: Ad?) {}

                        override fun adNotDisplayed(notDisplayedAd: Ad?) {
                            if (settled) return
                            settled = true
                            activity.runOnUiThread { onUnavailable() }
                        }
                    })
                    if (!shown && !settled) {
                        settled = true
                        activity.runOnUiThread { onUnavailable() }
                    }
                }

                override fun onFailedToReceiveAd(ad: Ad?) {
                    if (settled) return
                    settled = true
                    activity.runOnUiThread { onUnavailable() }
                }
            })
        }.onFailure {
            onUnavailable()
        }
    }

    private fun startAppLovinFlow(
        activity: Activity,
        sdkKey: String,
        adUnitId: String,
        onEarnedReward: () -> Unit,
        onDismissedWithoutReward: () -> Unit
    ) {
        _state.value = RewardedAdState.Loading
        initAppLovin(activity.applicationContext, sdkKey) {
            activity.runOnUiThread {
                loadAndShowAppLovin(
                    activity = activity,
                    adUnitId = adUnitId,
                    onEarnedReward = onEarnedReward,
                    onDismissedWithoutReward = onDismissedWithoutReward
                )
            }
        }
    }

    private fun loadAndShowAppLovin(
        activity: Activity,
        adUnitId: String,
        onEarnedReward: () -> Unit,
        onDismissedWithoutReward: () -> Unit
    ) {
        runCatching {
            val rewardedAd = MaxRewardedAd.getInstance(adUnitId, activity)
            var earned = false
            rewardedAd.setListener(object : MaxRewardedAdListener {
                override fun onAdLoaded(ad: MaxAd) {
                    if (!activity.isFinishing && !activity.isDestroyed && rewardedAd.isReady) {
                        rewardedAd.showAd(activity)
                    } else {
                        _state.value = RewardedAdState.Idle
                    }
                }

                override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
                    _state.value = RewardedAdState.Error(
                        messageAr = "تعذّر تحميل الإعلان (${error.message}). تأكد من الاتصال وحاول مجدداً.",
                        messageEn = "Ad failed to load (${error.message}). Please check your connection and retry."
                    )
                }

                override fun onAdDisplayed(ad: MaxAd) {
                    _state.value = RewardedAdState.Showing
                }

                override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
                    _state.value = RewardedAdState.Error(
                        messageAr = "تعذّر عرض الإعلان (${error.message}). حاول مجدداً.",
                        messageEn = "Could not display ad (${error.message}). Please retry."
                    )
                }

                override fun onAdClicked(ad: MaxAd) {}

                override fun onAdHidden(ad: MaxAd) {
                    _state.value = RewardedAdState.Idle
                    if (earned) {
                        onEarnedReward()
                    } else {
                        onDismissedWithoutReward()
                    }
                }

                override fun onUserRewarded(ad: MaxAd, reward: MaxReward) {
                    earned = true
                }
            })
            rewardedAd.loadAd()
        }.onFailure { err ->
            _state.value = RewardedAdState.Error(
                messageAr = "تعذّر تهيئة إعلان AppLovin (${err.localizedMessage ?: "خطأ"}). حاول مجدداً.",
                messageEn = "Could not initialize AppLovin ad (${err.localizedMessage ?: "error"})."
            )
        }
    }

    private fun loadAndShowAdMob(
        activity: Activity,
        adUnitId: String,
        onEarnedReward: () -> Unit,
        onDismissedWithoutReward: () -> Unit
    ) {
        initAdMob(activity.applicationContext)
        _state.value = RewardedAdState.Loading

        val request = AdRequest.Builder().build()
        RewardedAd.load(
            activity,
            adUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    var earned = false
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdShowedFullScreenContent() {
                            _state.value = RewardedAdState.Showing
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            _state.value = RewardedAdState.Error(
                                messageAr = "تعذّر عرض الإعلان (${adError.message}). حاول مجدداً.",
                                messageEn = "Could not display ad (${adError.message}). Please retry."
                            )
                        }

                        override fun onAdDismissedFullScreenContent() {
                            _state.value = RewardedAdState.Idle
                            if (earned) {
                                onEarnedReward()
                            } else {
                                onDismissedWithoutReward()
                            }
                        }
                    }
                    ad.show(activity) {
                        earned = true
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    _state.value = RewardedAdState.Error(
                        messageAr = "تعذّر تحميل الإعلان. تأكد من اتصالك بالإنترنت ثم حاول مرة أخرى.",
                        messageEn = "Ad failed to load. Check your internet connection and retry."
                    )
                }
            }
        )
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
