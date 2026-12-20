package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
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
 * Wraps the official Google Mobile Ads (AdMob) RewardedAd SDK.
 * Uses Google's official test Ad Unit IDs from strings.xml until real IDs are set.
 */
object RewardedAdManager {
    const val BOX_REQUIRED_ADS = 2
    const val WEEKLY_REQUIRED_ADS = 1

    private val _state = MutableStateFlow<RewardedAdState>(RewardedAdState.Idle)
    val state: StateFlow<RewardedAdState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        runCatching {
            MobileAds.initialize(context.applicationContext) {}
        }
    }

    fun resetState() {
        _state.value = RewardedAdState.Idle
    }

    fun loadAndShow(
        activity: Activity,
        adUnitId: String,
        onEarnedReward: () -> Unit,
        onDismissedWithoutReward: () -> Unit
    ) {
        if (_state.value is RewardedAdState.Loading || _state.value is RewardedAdState.Showing) return
        initialize(activity)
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
