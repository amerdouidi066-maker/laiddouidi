package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdBlockCheckResult
import com.example.ads.AdBlockDetector
import com.example.data.AppLanguage
import com.example.data.Localized
import com.example.data.PlayTier
import com.example.data.QuestUiState
import com.example.data.TrackedAccountEntity
import com.example.security.SecurityGuard
import com.example.security.SecurityReport
import com.example.ui.components.QuestDiamondLogo
import com.example.ui.theme.QuestTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    state: QuestUiState,
    onActivateAccount: (String) -> Unit,
    onEditAccount: (TrackedAccountEntity) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onDeleteAllAccounts: () -> Unit,
    onAddAccount: () -> Unit,
    onLinkTelegramClick: () -> Unit,
    onUnlinkTelegram: () -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    val lang = state.language
    val context = LocalContext.current
    var securityReport by remember { mutableStateOf<SecurityReport?>(null) }
    var adBlockReport by remember { mutableStateOf<AdBlockCheckResult?>(null) }

    LaunchedEffect(context) {
        securityReport = withContext(Dispatchers.IO) {
            SecurityGuard.inspect(context)
        }
        adBlockReport = AdBlockDetector.check(context)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Signed-in Google Account & Cloud Sync
        item {
            SectionTitle(if (lang.isArabic) "حساب Google والمزامنة السحابية" else "Google Account & Cloud Sync")
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.emerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(qc.emeraldSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = qc.emerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = state.googleDisplayName.ifBlank {
                                        if (lang.isArabic) "حساب Google" else "Google Account"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.googleEmail.ifBlank {
                                        if (lang.isArabic) "متصل بالسحابة" else "Connected to Cloud"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = qc.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            color = qc.emeraldSoft,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (lang.isArabic) "متزامن" else "Synced",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.emerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = qc.cardElevated,
                        border = BorderStroke(1.dp, qc.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (lang.isArabic) "مزامنة صناديق البوت المباشرة" else "Live Bot Box Catalog Sync",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = qc.textSecondary
                                )
                                Text(
                                    text = if (state.botSyncedCount > 0) {
                                        if (lang.isArabic) "${state.botSyncedCount} صندوق مضاف" else "${state.botSyncedCount} synced"
                                    } else {
                                        if (lang.isArabic) "جاهز للربط" else "Listening"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qc.emerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (lang.isArabic) {
                                    "يزامن الألعاب والرصيد والحسابات المسجلة عند تشغيل جسر البوت وربط Telegram ID."
                                } else {
                                    "Syncs bot games, token balance, and registered emails when the bot bridge is running and Telegram ID is linked."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.textMuted
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, qc.danger.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = qc.danger
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (lang.isArabic) "تسجيل الخروج / تبديل حساب Google" else "Sign Out / Switch Google Account",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Saved Tracked Accounts (mirrors screenshot 8!)
        item {
            SectionTitle("${Localized.savedAccountsTitle(lang)} (${state.accounts.size})")
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.accounts.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = qc.textMuted,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = Localized.noAccountYet(lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = qc.textPrimary
                            )
                            Text(
                                text = Localized.addFirstAccountHint(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.textSecondary
                            )
                        }
                    } else {
                        state.accounts.forEach { acc ->
                            val tier = PlayTier.fromKey(acc.tier)
                            val accountKey = acc.cloudId.ifBlank { acc.id.toString() }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = qc.cardElevated,
                                border = BorderStroke(
                                    width = if (acc.isActive) 1.5.dp else 1.dp,
                                    color = if (acc.isActive) qc.accentBlue else qc.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onActivateAccount(accountKey) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acc.email,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = qc.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = if (acc.isActive) {
                                                "${Localized.activeAccountBadge(lang)} • ${acc.points} ${Localized.pointsUnit(lang)} • ${tier.label(lang)}"
                                            } else {
                                                "${Localized.tapToSelect(lang)} • ${acc.points} ${Localized.pointsUnit(lang)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (acc.isActive) qc.emerald else qc.textSecondary
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onEditAccount(acc) },
                                            modifier = Modifier.testTag("edit_account_$accountKey")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(qc.accentBlueSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = stringResource(R.string.cd_edit_account),
                                                    tint = qc.accentBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteAccount(accountKey) },
                                            modifier = Modifier.testTag("delete_account_$accountKey")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(qc.dangerSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.cd_delete_account),
                                                    tint = qc.danger,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onAddAccount,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = qc.accentBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_add_account_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = Localized.addAccountBtn(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (state.accounts.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onDeleteAllAccounts,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, qc.danger.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = qc.dangerSoft.copy(alpha = 0.5f),
                                    contentColor = qc.danger
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_delete_all_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = Localized.deleteAllBtn(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Linked Telegram Card (mirrors screenshot 8)
        item {
            SectionTitle(Localized.linkedTelegramSection(lang))
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (state.isTelegramLinked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "\u2066${state.telegramHandle}\u2069",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.textPrimary
                                )
                                if (state.isVip) {
                                    Surface(
                                        color = qc.amberSoft,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "VIP",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = qc.amber,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (state.telegramId.isNotBlank()) "Telegram ID: ${state.telegramId}"
                                else if (lang.isArabic) "مرتبط بحساب تيليجرام" else "Linked to Telegram",
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.textSecondary
                            )
                        } else {
                            Text(
                                text = if (lang.isArabic) "غير مرتبط حالياً" else "Not linked yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = qc.textPrimary
                            )
                            Text(
                                text = if (lang.isArabic) "اربط حسابك عبر \u2066@ce_starsbot\u2069 بخطوة واحدة" else "Pair securely via @ce_starsbot",
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.textSecondary
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = qc.cardElevated,
                            border = BorderStroke(1.dp, qc.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${state.tokenBalance}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.textPrimary
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Token,
                                    contentDescription = null,
                                    tint = qc.accentBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = if (state.isTelegramLinked) onUnlinkTelegram else onLinkTelegramClick
                        ) {
                            Icon(
                                imageVector = if (state.isTelegramLinked) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                                contentDescription = null,
                                tint = if (state.isTelegramLinked) qc.danger else qc.accentBlue
                            )
                        }
                    }
                }
            }
        }

        // Theme Selector Cards (Light / Dark) — mirrors screenshot 8!
        item {
            SectionTitle(Localized.themeSection(lang))
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = Localized.themeSub(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = qc.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeOptionCard(
                            title = Localized.lightMode(lang),
                            status = if (!state.isDarkMode) Localized.enabledLabel(lang) else Localized.enableLabel(lang),
                            selected = !state.isDarkMode,
                            isDarkIcon = false,
                            onClick = { onSetDarkMode(false) },
                            modifier = Modifier.weight(1f).testTag("theme_light_card")
                        )
                        ThemeOptionCard(
                            title = Localized.darkMode(lang),
                            status = if (state.isDarkMode) Localized.enabledLabel(lang) else Localized.enableLabel(lang),
                            selected = state.isDarkMode,
                            isDarkIcon = true,
                            onClick = { onSetDarkMode(true) },
                            modifier = Modifier.weight(1f).testTag("theme_dark_card")
                        )
                    }
                }
            }
        }

        // Language Selector Cards (AR / EN) — mirrors screenshot 8!
        item {
            SectionTitle(Localized.languageSection(lang))
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LanguageOptionCard(
                        title = "العربية",
                        selected = lang == AppLanguage.AR,
                        onClick = { onSetLanguage(AppLanguage.AR) },
                        modifier = Modifier.weight(1f).testTag("lang_ar_card")
                    )
                    LanguageOptionCard(
                        title = "English",
                        selected = lang == AppLanguage.EN,
                        onClick = { onSetLanguage(AppLanguage.EN) },
                        modifier = Modifier.weight(1f).testTag("lang_en_card")
                    )
                }
            }
        }

        // Security & SSL Status Card
        item {
            val report = securityReport
            val isTampered = report?.isTampered == true
            val accentColor = if (isTampered) qc.danger else qc.emerald
            val accentSoft = if (isTampered) qc.dangerSoft else qc.emeraldSoft
            val shortSha = report?.signatureSha256?.take(23)?.ifBlank { null }

            SectionTitle(if (lang.isArabic) "الحماية والتشفير (SSL)" else "Security & SSL Protection")
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_security_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isTampered) Icons.Rounded.Warning else Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isTampered) {
                                        if (lang.isArabic) "تم رصد أداة تعديل أو تلاعب" else "Tampering Detected"
                                    } else {
                                        if (lang.isArabic) "الحماية مفعّلة بالكامل" else "All Shields Active"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.textPrimary
                                )
                                Text(
                                    text = if (lang.isArabic) {
                                        "تشفير HTTPS/TLS وحماية من التلاعب"
                                    } else {
                                        "Strict TLS & anti-tamper checks"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qc.textSecondary
                                )
                            }
                        }
                        Surface(color = accentSoft, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = if (isTampered) {
                                    if (lang.isArabic) "تنبيه" else "ALERT"
                                } else {
                                    if (lang.isArabic) "آمن" else "SAFE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    SecurityStatusRow(
                        icon = Icons.Rounded.Lock,
                        label = if (lang.isArabic) "تشفير SSL/TLS صارم" else "Strict SSL/TLS Only",
                        value = if (lang.isArabic) "نشط • حظر HTTP" else "Active • No HTTP",
                        tint = qc.emerald
                    )
                    SecurityStatusRow(
                        icon = Icons.Rounded.Shield,
                        label = if (lang.isArabic) "حماية ضد الباتشر والتعديل" else "Anti-Patcher & Hook Shield",
                        value = if (isTampered) {
                            if (lang.isArabic) "رُصد تهديد" else "Detected"
                        } else {
                            if (lang.isArabic) "محمي" else "Protected"
                        },
                        tint = accentColor
                    )
                    SecurityStatusRow(
                        icon = Icons.Rounded.VerifiedUser,
                        label = if (lang.isArabic) "حظر النسخ الاحتياطي واستخراج البيانات" else "Backup Extraction Lock",
                        value = if (lang.isArabic) "مغلق" else "Blocked",
                        tint = qc.emerald
                    )
                    val adBlocked = adBlockReport?.isBlocked == true
                    SecurityStatusRow(
                        icon = Icons.Rounded.Shield,
                        label = if (lang.isArabic) "حماية ضد حاجب الإعلانات" else "Ad-Blocker Shield",
                        value = when {
                            adBlockReport == null -> if (lang.isArabic) "جاري الفحص..." else "Checking..."
                            adBlocked -> if (lang.isArabic) "تم رصد حاجب" else "Blocker Detected"
                            else -> if (lang.isArabic) "سليم • مفعّل" else "Clear • Active"
                        },
                        tint = if (adBlocked) qc.danger else qc.emerald
                    )
                    if (shortSha != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = qc.cardElevated,
                            border = BorderStroke(1.dp, qc.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "SHA-256: $shortSha…",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // About & Transparency Card
        item {
            SectionTitle(Localized.aboutSection(lang))
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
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
                            QuestDiamondLogo(size = 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.textPrimary
                                )
                                Text(
                                    text = "v1.4.0 • Cloud & Bot Sync",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qc.textMuted
                                )
                            }
                        }
                        Surface(
                            color = qc.accentBlueSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "BETA",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.accentBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (lang.isArabic)
                            "تطبيق 𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕 لإدارة وتتبع صناديق المهام والجوائز الأسبوعية مع مزامنة سحابية فورية لصناديق البوت ومعلومات المستخدم."
                        else
                            "𝑸𝒖𝒆𝒔𝒕 𝑽𝒂𝒖𝒍𝒕 organizes game quest boxes and weekly reward logs with secure cloud sync and live Telegram bot catalog updates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = qc.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/points"))
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (lang.isArabic) "Play Points" else "Play Points",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = onReplayOnboarding,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (lang.isArabic) "شاشة البداية" else "Welcome",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = QuestTheme.colors.textSecondary
    )
}

@Composable
private fun ThemeOptionCard(
    title: String,
    status: String,
    selected: Boolean,
    isDarkIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) qc.accentBlueSoft.copy(alpha = 0.55f) else qc.cardElevated,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) qc.accentBlue else qc.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isDarkIcon) qc.accentBlueSoft else qc.amberSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDarkIcon) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    contentDescription = null,
                    tint = if (isDarkIcon) qc.accentBlue else qc.amber,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = qc.textPrimary
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) qc.accentBlue else qc.textMuted
                )
            }
        }
    }
}

@Composable
private fun LanguageOptionCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) qc.accentBlueSoft.copy(alpha = 0.55f) else qc.cardElevated,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) qc.accentBlue else qc.cardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) qc.accentBlue else qc.textPrimary
            )
        }
    }
}

@Composable
private fun SecurityStatusRow(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    val qc = QuestTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = qc.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}
