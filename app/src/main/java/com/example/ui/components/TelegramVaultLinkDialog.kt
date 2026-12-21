package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLanguage
import com.example.data.PlayTier
import com.example.data.TelegramBotConfig
import com.example.data.TelegramPairingState
import com.example.ui.theme.QuestTheme

/**
 * Original Quest Vault × @ce_starsbot pairing experience.
 * Uses a dark-gold/emerald vault visual language distinct from third-party Quest Helper UIs.
 */
@Composable
fun TelegramVaultLinkDialog(
    pairingState: TelegramPairingState,
    currentHandle: String,
    currentId: String,
    language: AppLanguage,
    onStartPairing: () -> Unit,
    onCancelPairing: () -> Unit,
    onSaveManual: (String, String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    val isAr = language.isArabic
    val context = LocalContext.current

    var showManual by remember { mutableStateOf(false) }
    var handle by remember { mutableStateOf(currentHandle) }
    var tgId by remember { mutableStateOf(currentId) }

    Dialog(
        onDismissRequest = {
            onCancelPairing()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = qc.cardSurface,
            border = BorderStroke(1.2.dp, qc.emerald.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("telegram_vault_link_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header row with Vault close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = qc.emeraldSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, qc.emerald.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = qc.emerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = TelegramBotConfig.BOT_HANDLE,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = qc.emerald
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onCancelPairing()
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = qc.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Original Quest Vault glowing emblem showcase
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(qc.emerald, qc.amber, qc.accentBlue)
                            )
                        )
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    QuestDiamondLogo(size = 72.dp)
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = if (isAr) "توثيق حسابك عبر البوت" else "Verify with Bot Vault",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = qc.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = if (isAr) {
                        "ربط آمن برمز لمرة واحدة مع \u2066${TelegramBotConfig.BOT_HANDLE}\u2069 — بدون أي كلمة مرور."
                    } else {
                        "Secure one-time token pairing with ${TelegramBotConfig.BOT_HANDLE} — no password required."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = qc.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(14.dp))

                // Distinct Vault feature pills (reflects real Quest Vault rules)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VaultRuleBadge(
                        title = if (isAr) "صندوق المهام" else "Quest Box",
                        value = if (isAr) "2 إعلانات" else "2 Ads",
                        accent = qc.accentBlue,
                        modifier = Modifier.weight(1f)
                    )
                    VaultRuleBadge(
                        title = if (isAr) "الجائزة الأسبوعية" else "Weekly Prize",
                        value = if (isAr) "1 إعلان" else "1 Ad",
                        accent = qc.amber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Dynamic Pairing Stepper Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = qc.cardElevated,
                    border = BorderStroke(1.dp, qc.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val step1Done = pairingState is TelegramPairingState.Waiting ||
                            pairingState is TelegramPairingState.Approved
                        val step2Done = pairingState is TelegramPairingState.Approved

                        PairingStepRow(
                            stepNumber = "1",
                            label = if (isAr) "إنشاء رمز ربط مشفّر لمرة واحدة" else "Generate encrypted one-time code",
                            isDone = step1Done,
                            isActive = pairingState is TelegramPairingState.Creating
                        )
                        PairingStepRow(
                            stepNumber = "2",
                            label = if (isAr) "اضغط «تأكيد الربط» داخل \u2066${TelegramBotConfig.BOT_HANDLE}\u2069" else "Tap Confirm inside ${TelegramBotConfig.BOT_HANDLE}",
                            isDone = step2Done,
                            isActive = pairingState is TelegramPairingState.Waiting
                        )
                        PairingStepRow(
                            stepNumber = "3",
                            label = if (isAr) "مزامنة فورية تلقائية داخل التطبيق" else "Automatic real-time sync in app",
                            isDone = step2Done,
                            isActive = false
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                when (pairingState) {
                    TelegramPairingState.Idle -> {
                        Button(
                            onClick = onStartPairing,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = qc.emerald,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_bot_pairing_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAr) "ابدأ الربط مع \u2066${TelegramBotConfig.BOT_HANDLE}\u2069" else "Pair with ${TelegramBotConfig.BOT_HANDLE}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    TelegramPairingState.Creating -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isAr) "جاري إنشاء رمز الربط..." else "Generating secure code...",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    is TelegramPairingState.Waiting -> {
                        // Code pill with copy button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = qc.accentBlueSoft.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, qc.accentBlue.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = qc.accentBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "/start link_${pairingState.code}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = qc.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(
                                            ClipData.newPlainText("Pairing Command", "/start link_${pairingState.code}")
                                        )
                                        onNotify(if (isAr) "تم نسخ أمر الربط" else "Pairing command copied")
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = if (isAr) "نسخ الأمر" else "Copy command",
                                        tint = qc.accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(pairingState.deepLink))
                                    )
                                }.onFailure {
                                    onNotify(
                                        if (isAr) "تعذّر فتح تيليجرام — انسخ الأمر وأرسله لـ \u2066${TelegramBotConfig.BOT_HANDLE}\u2069"
                                        else "Could not open Telegram — copy command and send to ${TelegramBotConfig.BOT_HANDLE}"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = qc.emerald,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_telegram_bot_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAr) "فتح \u2066${TelegramBotConfig.BOT_HANDLE}\u2069 والموافقة" else "Open ${TelegramBotConfig.BOT_HANDLE} & Confirm",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = qc.emerald,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isAr) "في انتظار موافقتك داخل البوت..." else "Waiting for approval in Telegram...",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.textSecondary
                            )
                        }
                    }

                    is TelegramPairingState.Approved -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = qc.emeraldSoft,
                            border = BorderStroke(1.dp, qc.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = qc.emerald,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (isAr) "تم التوثيق بنجاح!" else "Verified & Connected!",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.emerald
                                )
                                Text(
                                    text = "\u2066${pairingState.handle}\u2069 (${pairingState.telegramId})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qc.textPrimary
                                )
                                val syncedTierLabel = pairingState.syncedTier?.let {
                                    PlayTier.fromKey(it).label(language)
                                }
                                if (pairingState.syncedTokens != null ||
                                    syncedTierLabel != null ||
                                    pairingState.syncedPoints != null ||
                                    pairingState.vipActive
                                ) {
                                    Spacer(Modifier.height(8.dp))
                                    val parts = buildList {
                                        pairingState.syncedTokens?.let {
                                            add(if (isAr) "$it توكن" else "$it tokens")
                                        }
                                        syncedTierLabel?.let { add(it) }
                                        pairingState.syncedPoints?.let {
                                            add(if (isAr) "$it نقطة" else "$it pts")
                                        }
                                        if (pairingState.vipActive) {
                                            add("VIP ⭐")
                                        }
                                    }
                                    Surface(
                                        color = qc.cardSurface,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, qc.emerald.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = parts.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = qc.emerald,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = qc.emerald),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(if (isAr) "تم" else "Done", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    TelegramPairingState.Rejected -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = qc.dangerSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = qc.danger)
                                Text(
                                    text = if (isAr) "تم إلغاء الطلب من داخل البوت." else "Pairing request was cancelled in Telegram.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = qc.danger
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onStartPairing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "إعادة المحاولة" else "Try Again")
                        }
                    }

                    is TelegramPairingState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = qc.dangerSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isAr) pairingState.messageAr else pairingState.messageEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.danger,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onStartPairing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "إعادة المحاولة" else "Retry")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Subtle secondary collapsible manual entry fallback
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showManual = !showManual }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "أو أدخل المعرّف يدوياً" else "Or enter handle manually",
                        style = MaterialTheme.typography.labelMedium,
                        color = qc.textMuted
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showManual) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = qc.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showManual) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = handle,
                            onValueChange = { handle = it },
                            label = { Text(if (isAr) "معرّف تيليجرام" else "Telegram handle") },
                            placeholder = { Text("@username") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = tgId,
                            onValueChange = { tgId = it.filter(Char::isDigit) },
                            label = { Text("Telegram ID") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(
                            onClick = { onSaveManual(handle, tgId) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = if (isAr) "حفظ يدوياً" else "Save Manually",
                                fontWeight = FontWeight.Bold,
                                color = qc.accentBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultRuleBadge(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = qc.cardElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = qc.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PairingStepRow(
    stepNumber: String,
    label: String,
    isDone: Boolean,
    isActive: Boolean
) {
    val qc = QuestTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isDone -> qc.emeraldSoft
                        isActive -> qc.accentBlueSoft
                        else -> qc.cardSurface
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                isDone -> Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = qc.emerald,
                    modifier = Modifier.size(18.dp)
                )
                isActive -> CircularProgressIndicator(
                    color = qc.accentBlue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                else -> Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = qc.textMuted
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (isDone) qc.emerald else if (isActive) qc.textPrimary else qc.textSecondary,
            fontWeight = if (isActive || isDone) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
