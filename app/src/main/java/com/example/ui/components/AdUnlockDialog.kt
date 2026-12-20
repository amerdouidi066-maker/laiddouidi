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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ads.RewardedAdState
import com.example.data.AdUnlockRequest
import com.example.data.AppLanguage
import com.example.ui.theme.QuestTheme

@Composable
fun AdUnlockDialog(
    request: AdUnlockRequest,
    watchedCount: Int,
    adState: RewardedAdState,
    language: AppLanguage,
    onWatchAd: () -> Unit,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    val isAr = language.isArabic
    val required = request.requiredAds
    val clampedWatched = watchedCount.coerceIn(0, required)
    val isBusy = adState is RewardedAdState.Loading || adState is RewardedAdState.Showing
    val errorState = adState as? RewardedAdState.Error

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
                "شاهد إعلانين قصيرين لفتح الصندوق والبدء في المهام."
            } else {
                "Watch 2 short rewarded ads to unlock this quest box."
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
            border = BorderStroke(1.dp, qc.accentBlue.copy(alpha = 0.45f)),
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
                        .background(qc.accentBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = stringResource(R.string.cd_watch_ad),
                        tint = qc.accentBlue,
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

                Spacer(Modifier.height(18.dp))

                // Progress steps row (2 slots for Box, 1 slot for Weekly Prize)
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    tint = if (done) qc.emerald else qc.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isAr) "إعلان $index" else "Ad $index",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (done) qc.emerald else qc.textSecondary
                                )
                            }
                        }
                    }
                }

                if (errorState != null) {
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

                Button(
                    onClick = onWatchAd,
                    enabled = !isBusy,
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
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isAr) "جاري تحميل الإعلان..." else "Loading ad...",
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
                                if (errorState != null) {
                                    "إعادة المحاولة ($nextStep/$required)"
                                } else {
                                    "شاهد إعلان ($nextStep/$required)"
                                }
                            } else {
                                if (errorState != null) {
                                    "Retry Ad ($nextStep/$required)"
                                } else {
                                    "Watch Ad ($nextStep/$required)"
                                }
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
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
