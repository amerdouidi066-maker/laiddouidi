package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.Localized
import com.example.data.TelegramBotConfig
import com.example.ui.auth.AuthErrorInfo
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.components.QuestDiamondLogo
import com.example.ui.components.TopHeaderBar
import com.example.ui.theme.QuestTheme

@Composable
fun AuthScreen(
    language: AppLanguage,
    isDarkMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val qc = QuestTheme.colors
    val isAr = language.isArabic
    var authError by remember { mutableStateOf<AuthErrorInfo?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (qc.isDark) Color(0xFF0B1530) else qc.accentBlueSoft.copy(alpha = 0.65f),
                        qc.background,
                        qc.background
                    )
                )
            )
    ) {
        TopHeaderBar(
            language = language,
            tokenBalance = 0,
            isDarkMode = isDarkMode,
            showBalance = false,
            onToggleLanguage = onToggleLanguage,
            onToggleTheme = onToggleTheme
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(6.dp))

            // Rounded HD Brand Emblem with glowing gold/blue ring
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFF59E0B),
                                qc.accentBlue,
                                qc.emerald
                            )
                        )
                    )
                    .padding(2.5.dp),
                contentAlignment = Alignment.Center
            ) {
                QuestDiamondLogo(size = 91.dp)
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = Localized.appTitle(language),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = qc.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (isAr)
                    "اربط حساب تيليجرام ثم سجّل دخول Google لفتح صناديق المهام والمكافآت."
                else
                    "Connect your Telegram bot first, then sign in with Google to unlock chests & rewards.",
                style = MaterialTheme.typography.bodyMedium,
                color = qc.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp)
            )

            Spacer(Modifier.height(18.dp))

            // Perks Summary Banner (Matches Quest Vault x @ce_starsbot)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.2.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isAr) "مزايا التطبيق × البوت" else "App × Bot Perks",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF59E0B)
                            )
                        }
                        Surface(
                            color = qc.emeraldSoft,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "\u2066${TelegramBotConfig.BOT_HANDLE}\u2069",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.emerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PerkMiniTile(
                            label = if (isAr) "فتح الصندوق" else "Chest Unlock",
                            value = if (isAr) "4 نقط (إعلانان)" else "4 pts (2 Ads)",
                            accent = qc.accentBlue,
                            modifier = Modifier.weight(1f)
                        )
                        PerkMiniTile(
                            label = if (isAr) "الجائزة الأسبوعية" else "Weekly Prize",
                            value = if (isAr) "إعلان واحد (1)" else "1 Ad",
                            accent = qc.emerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // STEP 1: Connect Telegram Bot FIRST
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.2.dp, qc.accentBlue.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF59E0B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "1",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF090D16)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "اربط حساب تيليجرام أولاً" else "Link Telegram Account First",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = qc.textPrimary
                            )
                            Text(
                                text = if (isAr)
                                    "افتح البوت \u2066${TelegramBotConfig.BOT_HANDLE}\u2069 لتفعيل المزامنة"
                                else
                                    "Open ${TelegramBotConfig.BOT_HANDLE} to activate bot sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.textSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val url = "https://t.me/${TelegramBotConfig.BOT_USERNAME}"
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    if (isAr) "تعذّر فتح تيليجرام" else "Unable to open Telegram",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF229ED9),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_connect_telegram_bot_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isAr) "الربط عبر بوت تيليجرام" else "Connect via Telegram Bot",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // STEP 2: Official Google Sign-In
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(qc.accentBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "2",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "الدخول عبر حساب Google" else "Sign In with Google",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = qc.textPrimary
                            )
                            Text(
                                text = if (isAr) "لحفظ التقدم والموافقة المباشرة من البوت" else "Saves progress & enables live bot approval",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.emerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    GoogleSignInButton(
                        language = language,
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { info ->
                            authError = info
                        }
                    )

                    authError?.let { info ->
                        Spacer(Modifier.height(12.dp))
                        val isSoftCancel = info.isUserCancel
                        val borderColor = if (isSoftCancel) qc.cardBorder else qc.danger.copy(alpha = 0.45f)
                        val bgColor = if (isSoftCancel) qc.cardElevated else qc.dangerSoft
                        val textColor = if (isSoftCancel) qc.textSecondary else qc.danger

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = info.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor
                                )

                                info.technicalDetail?.let { detail ->
                                    Text(
                                        text = "\u2066$detail\u2069",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = 0.85f),
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                info.diagnosticSha1?.let { sha1 ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = qc.cardSurface.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, qc.danger.copy(alpha = 0.25f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "SHA-1:\n\u2066$sha1\u2069",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = qc.textPrimary,
                                            textAlign = TextAlign.Start,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("SHA-1", sha1))
                                            Toast.makeText(
                                                context,
                                                if (isAr) "تم نسخ بصمة SHA-1" else "SHA-1 copied",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, qc.danger.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("copy_sha1_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = if (isAr) "نسخ بصمة SHA-1" else "Copy SHA-1",
                                            tint = qc.danger,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isAr) "نسخ بصمة SHA-1" else "Copy SHA-1",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = qc.danger,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = qc.emerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isAr)
                                "مصادقة رسمية آمنة • لا يطلب التطبيق كلمة مرور Google"
                            else
                                "Official Android Auth • Never asks for your password",
                            style = MaterialTheme.typography.labelSmall,
                            color = qc.textMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun PerkMiniTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = qc.cardElevated,
        border = BorderStroke(1.dp, qc.cardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = qc.textSecondary,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    }
}
