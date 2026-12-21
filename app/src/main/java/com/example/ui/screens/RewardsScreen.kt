package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppDownloadConfig
import com.example.data.Localized
import com.example.data.QuestUiState
import com.example.ui.theme.QuestTheme

@Composable
fun RewardsScreen(
    state: QuestUiState,
    onClaimDaily: () -> Unit,
    onRedeemPromo: (String) -> Unit,
    onOpenCreatePromo: () -> Unit,
    onShareReferral: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    val lang = state.language
    val context = LocalContext.current
    var promoInput by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Hero Gift Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().height(138.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_rewards_gift),
                        contentDescription = stringResource(R.string.cd_rewards_gift),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xCC0A152E), Color(0x550A152E), Color(0x220A152E))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = Color(0xFFFDE047),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = Localized.rewardsHeader(lang),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Token,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE047),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${state.tokenBalance} ${Localized.tokensUnit(lang)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Check-in Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(qc.amberSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = qc.amber,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = Localized.dailyRewardTitle(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = qc.textPrimary
                            )
                            val remHrs = (state.dailyRemainingMs / 3_600_000L)
                            val remMins = ((state.dailyRemainingMs % 3_600_000L) / 60_000L)
                            Text(
                                text = if (state.canClaimDaily) {
                                    if (lang.isArabic) "مكافأتك اليومية جاهزة الآن!" else "Ready to claim now!"
                                } else {
                                    if (lang.isArabic) "متاح بعد ${remHrs}س ${remMins}د" else "Available in ${remHrs}h ${remMins}m"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.canClaimDaily) qc.emerald else qc.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onClaimDaily,
                        enabled = state.canClaimDaily,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = qc.emerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(48.dp).testTag("claim_daily_button")
                    ) {
                        Text(
                            text = if (state.canClaimDaily) "+1" else "✓",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Promo Code Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ConfirmationNumber,
                                contentDescription = null,
                                tint = qc.accentBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = Localized.promoCodeTitle(lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = qc.textPrimary
                            )
                        }
                        TextButton(onClick = onOpenCreatePromo) {
                            Text(
                                text = if (lang.isArabic) "+ إنشاء كود" else "+ New",
                                style = MaterialTheme.typography.labelMedium,
                                color = qc.accentBlue
                            )
                        }
                    }
                    Text(
                        text = if (lang.isArabic) "أكواد متاحة للتجربة: WELCOME5 • QUEST10 • BONUS3"
                        else "Starter codes: WELCOME5 • QUEST10 • BONUS3",
                        style = MaterialTheme.typography.labelSmall,
                        color = qc.textMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = promoInput,
                            onValueChange = { promoInput = it.uppercase() },
                            placeholder = { Text(Localized.promoPlaceholder(lang)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = qc.accentBlue,
                                unfocusedBorderColor = qc.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("promo_code_input")
                        )
                        Button(
                            onClick = {
                                onRedeemPromo(promoInput)
                                promoInput = ""
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = qc.accentBlue),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("redeem_promo_button")
                        ) {
                            Text(
                                text = Localized.redeemBtn(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Referral & Share Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = null,
                            tint = qc.emerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = Localized.inviteTitle(lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = qc.textPrimary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = Localized.inviteDesc(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = qc.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = qc.cardElevated,
                        border = BorderStroke(1.dp, qc.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val downloadLink = AppDownloadConfig.buildReferralDownloadLink(state.referralCode)
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "\u2066$downloadLink\u2069",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.accentBlue,
                                    maxLines = 2
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (lang.isArabic) "كود الدعوة: ${state.referralCode} • عدد الدعوات: ${state.invitesCount}"
                                    else "Code: ${state.referralCode} • Invites: ${state.invitesCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qc.textMuted
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Quest Vault Download", downloadLink))
                                        onNotify(if (lang.isArabic) "تم نسخ رابط تحميل التطبيق" else "App download link copied")
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_code),
                                        tint = qc.accentBlue
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shareText = if (lang.isArabic) {
                                            "حمّل تطبيق 𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕 من الرابط التالي:\n$downloadLink\nكود الدعوة: ${state.referralCode}"
                                        } else {
                                            "Download 𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕 here:\n$downloadLink\nReferral code: ${state.referralCode}"
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(intent, null)) }
                                        onShareReferral()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, qc.emerald),
                                    modifier = Modifier.height(48.dp).testTag("share_referral_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.cd_share_code),
                                        tint = qc.emerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (lang.isArabic) "مشاركة" else "Share",
                                        color = qc.emerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Bonus Tasks
        item {
            Text(
                text = Localized.bonusTasksTitle(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = qc.textPrimary
            )
        }

        items(state.bonusTasks, key = { it.id }) { task ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = qc.cardSurface,
                border = BorderStroke(
                    1.dp,
                    if (task.isCompleted) qc.emerald.copy(alpha = 0.45f) else qc.cardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (task.isCompleted) qc.emerald else qc.textMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (lang.isArabic) task.titleAr else task.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = qc.textPrimary
                            )
                            Text(
                                text = if (lang.isArabic) task.subtitleAr else task.subtitleEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.textSecondary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (task.isCompleted) qc.emeraldSoft else qc.accentBlueSoft
                    ) {
                        Text(
                            text = "+${task.rewardTokens}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (task.isCompleted) qc.emerald else qc.accentBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Leaderboard Preview
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Leaderboard,
                    contentDescription = null,
                    tint = qc.amber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = Localized.leaderboardTitle(lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = qc.textPrimary
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    state.leaderboard.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (entry.isCurrentUser) qc.accentBlueSoft else Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (entry.rank) {
                                                    1 -> qc.amberSoft
                                                    2 -> qc.cardElevated
                                                    3 -> qc.amberSoft.copy(alpha = 0.6f)
                                                    else -> qc.cardElevated
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${entry.rank}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (entry.rank == 1) qc.amber else qc.textPrimary
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (entry.isCurrentUser) FontWeight.Bold else FontWeight.Medium,
                                        color = qc.textPrimary
                                    )
                                }
                                Text(
                                    text = "${entry.invites} ${if (lang.isArabic) "دعوة" else "invites"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (entry.isCurrentUser) qc.accentBlue else qc.textSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
