package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ads.AdBlockCheckResult
import com.example.ads.AdBlockDetector
import com.example.ads.RewardedAdState
import com.example.data.AdUnlockRequest
import com.example.data.AppLanguage
import com.example.ui.theme.QuestTheme
import kotlinx.coroutines.launch

@Composable
fun AdUnlockDialog(
    request: AdUnlockRequest,
    watchedCount: Int,
    tokenBalance: Int,
    adState: RewardedAdState,
    language: AppLanguage,
    onWatchAd: () -> Unit,
    onUnlockWithPoints: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = language.isArabic
    val required = request.requiredAds
    val clampedWatched = watchedCount.coerceIn(0, required)
    val isBusy = adState is RewardedAdState.Loading || adState is RewardedAdState.Showing
    val errorState = adState as? RewardedAdState.Error
    val unlockCost = AdUnlockRequest.BOX_UNLOCK_COST_POINTS
    val ptsPerAd = AdUnlockRequest.POINTS_PER_AD
    val isBoxUnlock = request is AdUnlockRequest.BoxUnlock

    var adBlockResult by remember { mutableStateOf(AdBlockCheckResult.CLEAR) }
    var isCheckingAdBlock by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isCheckingAdBlock = true
        adBlockResult = AdBlockDetector.check(context)
        isCheckingAdBlock = false
    }

    val title = when (request) {
        is AdUnlockRequest.BoxUnlock -> {
            val name = if (isAr) request.box.nameAr else request.box.name
            if (isAr) "فتح صندوق $name" else "Unlock $name"
        }
        is AdUnlockRequest.WeeklyPrize -> {
            if (isAr) "فتح الجائزة الأسبوعية" else "Unlock Weekly Prize"
        }
    }

    val subtitle = when (request) {
        is AdUnlockRequest.BoxUnlock -> {
            if (isAr) {
                "تكلفة الفتح: $unlockCost نقط • كل إعلان يمنحك +$ptsPerAd نقطة (إعلانان = فتح فوري)."
            } else {
                "Unlock cost: $unlockCost pts • Each ad grants +$ptsPerAd pts (2 ads = instant unlock)."
            }
        }
        is AdUnlockRequest.WeeklyPrize -> {
            if (isAr) {
                "شاهد إعلاناً واحداً قصيراً لتسجيل جائزة +${request.pointsWon} نقطة."
            } else {
                "Watch 1 short rewarded ad to log +${request.pointsWon} weekly points."
            }
        }
    }

    val nextStep = (clampedWatched + 1).coerceAtMost(required)

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !isBusy, dismissOnClickOutside = !isBusy)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = qc.cardSurface,
            border = BorderStroke(
                1.dp,
                if (adBlockResult.isBlocked) qc.danger.copy(alpha = 0.6f)
                else qc.accentBlue.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ad_unlock_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(if (adBlockResult.isBlocked) qc.dangerSoft else qc.accentBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (adBlockResult.isBlocked) Icons.Rounded.Block else Icons.Rounded.PlayCircle,
                        contentDescription = stringResource(R.string.cd_watch_ad),
                        tint = if (adBlockResult.isBlocked) qc.danger else qc.accentBlue,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = qc.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = qc.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                // Progress steps row (2 slots of +2 pts for Box, 1 slot for Weekly Prize)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (index in 1..required) {
                        val done = index <= clampedWatched
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = if (done) qc.emeraldSoft else qc.cardElevated,
                            border = BorderStroke(
                                width = 1.2.dp,
                                color = if (done) qc.emerald else qc.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    tint = if (done) qc.emerald else qc.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isBoxUnlock) {
                                        if (isAr) "إعلان $index (+$ptsPerAd)" else "Ad $index (+$ptsPerAd)"
                                    } else {
                                        if (isAr) "إعلان $index" else "Ad $index"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (done) qc.emerald else qc.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Ad-blocker warning card
                if (adBlockResult.isBlocked) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = qc.dangerSoft,
                        border = BorderStroke(1.dp, qc.danger.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = qc.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isAr) "تم اكتشاف حاجب إعلانات" else "Ad-Blocker Detected",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.danger
                                )
                            }
                            Text(
                                text = if (isAr) adBlockResult.reasonAr else adBlockResult.reasonEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.danger
                            )
                        }
                    }
                } else if (errorState != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = qc.dangerSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = qc.danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isAr) errorState.messageAr else errorState.messageEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.danger
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                if (adBlockResult.isBlocked) {
                    Button(
                        onClick = {
                            scope.launch {
                                isCheckingAdBlock = true
                                adBlockResult = AdBlockDetector.check(context)
                                isCheckingAdBlock = false
                            }
                        },
                        enabled = !isCheckingAdBlock,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = qc.danger,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("recheck_adblock_button")
                    ) {
                        if (isCheckingAdBlock) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAr) "إعادة الفحص بعد إيقاف الحاجب" else "Recheck After Disabling Blocker",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            scope.launch {
                                isCheckingAdBlock = true
                                val check = AdBlockDetector.check(context)
                                adBlockResult = check
                                isCheckingAdBlock = false
                                if (!check.isBlocked) {
                                    onWatchAd()
                                }
                            }
                        },
                        enabled = !isBusy && !isCheckingAdBlock,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = qc.accentBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("watch_rewarded_ad_button")
                    ) {
                        if (isBusy || isCheckingAdBlock) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isCheckingAdBlock) {
                                    if (isAr) "جاري فحص الإعلانات..." else "Checking ads..."
                                } else {
                                    if (isAr) "جاري تحميل الإعلان..." else "Loading ad..."
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = if (errorState != null) Icons.Rounded.Refresh else Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAr) {
                                    when {
                                        errorState != null -> "إعادة المحاولة ($nextStep/$required)"
                                        isBoxUnlock -> "شاهد إعلان (+$ptsPerAd نقطة) • $nextStep/$required"
                                        else -> "شاهد إعلان ($nextStep/$required)"
                                    }
                                } else {
                                    when {
                                        errorState != null -> "Retry Ad ($nextStep/$required)"
                                        isBoxUnlock -> "Watch Ad (+$ptsPerAd pts) • $nextStep/$required"
                                        else -> "Watch Ad ($nextStep/$required)"
                                    }
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Direct 4-point unlock option if the user already holds >= 4 points
                if (isBoxUnlock && onUnlockWithPoints != null && tokenBalance >= unlockCost) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onUnlockWithPoints,
                        enabled = !isBusy && !isCheckingAdBlock,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, qc.emerald.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unlock_box_with_points_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Token,
                            contentDescription = null,
                            tint = qc.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isAr) "فتح فوري مقابل $unlockCost نقط" else "Unlock Now for $unlockCost pts",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = qc.emerald
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                TextButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = if (isAr) "إلغاء" else "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = qc.textSecondary
                    )
                }
            }
        }
    }
}
