package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.Localized
import com.example.data.QuestUiState
import com.example.ui.components.QuestDiamondLogo
import com.example.ui.components.TopHeaderBar
import com.example.ui.theme.QuestTheme

@Composable
fun OnboardingScreen(
    state: QuestUiState,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onStartBotPairing: () -> Unit,
    onLinkTelegram: (handle: String, id: String) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    val lang = state.language
    var handle by remember { mutableStateOf(state.telegramHandle) }
    var tgId by remember { mutableStateOf(state.telegramId) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        qc.accentBlueSoft.copy(alpha = if (qc.isDark) 0.35f else 0.65f),
                        qc.background,
                        qc.background
                    )
                )
            )
    ) {
        TopHeaderBar(
            language = lang,
            tokenBalance = state.tokenBalance,
            isDarkMode = state.isDarkMode,
            showBalance = false,
            onToggleLanguage = onToggleLanguage,
            onToggleTheme = onToggleTheme
        )

        AnimatedContent(
            targetState = state.isLinkingAccount,
            label = "onboarding_loading",
            modifier = Modifier.fillMaxSize()
        ) { loading ->
            if (loading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        QuestDiamondLogo(size = 76.dp)
                        Spacer(Modifier.height(20.dp))
                        CircularProgressIndicator(
                            color = qc.accentBlue,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = Localized.loadingAccount(lang),
                            style = MaterialTheme.typography.titleSmall,
                            color = qc.textPrimary
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        qc.accentBlue.copy(alpha = 0.85f),
                                        qc.emerald.copy(alpha = 0.65f),
                                        qc.amber.copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .padding(2.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        QuestDiamondLogo(size = 91.dp)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = Localized.appTitle(lang),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = qc.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = Localized.onboardingSubtitle(lang),
                        style = MaterialTheme.typography.bodyLarge,
                        color = qc.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 360.dp)
                    )

                    Spacer(Modifier.height(24.dp))

                    // Limited-Time Offer Banner (mirrors screenshot)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = qc.cardSurface,
                        border = BorderStroke(1.2.dp, qc.emerald.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = qc.emeraldSoft,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = qc.emerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = Localized.limitedOffer(lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = qc.emerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(
                                    color = qc.amberSoft,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = "v1.4.0",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = qc.amber,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OfferMiniCard(
                                    title = Localized.chestUnlock(lang),
                                    oldValue = "3",
                                    newValue = "2",
                                    isFree = false,
                                    modifier = Modifier.weight(1f)
                                )
                                OfferMiniCard(
                                    title = Localized.weeklyPrize(lang),
                                    oldValue = "1",
                                    newValue = Localized.freeLabel(lang),
                                    isFree = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Link Telegram Profile Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = qc.cardSurface,
                        border = BorderStroke(1.dp, qc.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = Localized.linkTelegramTitle(lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = qc.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Localized.linkTelegramDesc(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = qc.textSecondary
                            )
                            Spacer(Modifier.height(14.dp))
                            OutlinedTextField(
                                value = handle,
                                onValueChange = { handle = it },
                                label = {
                                    Text(if (lang.isArabic) "معرّف تيليجرام (اختياري)" else "Telegram handle (optional)")
                                },
                                placeholder = { Text("@username") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = qc.accentBlue,
                                    unfocusedBorderColor = qc.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_tg_handle_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = tgId,
                                onValueChange = { tgId = it.filter(Char::isDigit) },
                                label = {
                                    Text(if (lang.isArabic) "رقم ID (اختياري)" else "Telegram ID (optional)")
                                },
                                placeholder = { Text("123456789") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = qc.accentBlue,
                                    unfocusedBorderColor = qc.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_tg_id_input")
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    if (handle.isNotBlank() || tgId.isNotBlank()) {
                                        onLinkTelegram(handle, tgId)
                                    } else {
                                        onStartBotPairing()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF229ED9),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("onboarding_connect_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = Localized.linkTelegramBtn(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = onSkip,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .testTag("onboarding_skip_button")
                            ) {
                                Text(
                                    text = Localized.skipForNow(lang),
                                    color = qc.textSecondary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = qc.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = if (lang.isArabic) "تطبيق مستقل لتتبع المهام • v1.4.0"
                        else "Independent Quest Tracker • v1.4.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = qc.textMuted
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun OfferMiniCard(
    title: String,
    oldValue: String,
    newValue: String,
    isFree: Boolean,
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
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = qc.textSecondary,
                maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = oldValue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = qc.textMuted,
                    textDecoration = TextDecoration.LineThrough
                )
                Icon(
                    imageVector = Icons.Rounded.Token,
                    contentDescription = null,
                    tint = qc.textMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text("›", color = qc.textMuted)
                Text(
                    text = newValue,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = qc.emerald
                )
                if (!isFree) {
                    Icon(
                        imageVector = Icons.Rounded.Token,
                        contentDescription = null,
                        tint = qc.emerald,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
