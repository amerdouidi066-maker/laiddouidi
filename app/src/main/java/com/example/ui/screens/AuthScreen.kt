package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.Localized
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
    val qc = QuestTheme.colors
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(28.dp))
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
                QuestDiamondLogo(size = 99.dp)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = Localized.appTitle(language),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = qc.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = Localized.onboardingSubtitle(language),
                style = MaterialTheme.typography.bodyLarge,
                color = qc.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp)
            )

            Spacer(Modifier.height(22.dp))

            // Limited-Time Offer Banner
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
                                    text = Localized.limitedOffer(language),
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
                        AuthOfferMiniCard(
                            title = Localized.chestUnlock(language),
                            oldValue = "3",
                            newValue = "2",
                            isFree = false,
                            modifier = Modifier.weight(1f)
                        )
                        AuthOfferMiniCard(
                            title = Localized.weeklyPrize(language),
                            oldValue = "1",
                            newValue = Localized.freeLabel(language),
                            isFree = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Official Google Sign-In Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(qc.accentBlueSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = qc.accentBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (language.isArabic) "تسجيل الدخول والمزامنة السحابية" else "Sign In & Cloud Sync",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = qc.textPrimary
                            )
                            Text(
                                text = if (language.isArabic) "عبر Google الرسمي" else "Powered by Google Sign-In",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.emerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (language.isArabic)
                            "سجّل الدخول بحساب Google عبر نافذة أندرويد الرسمية لحفظ ومزامنة حسابات التتبع وصناديق المهام والسجل الأسبوعي بأمان على السحابة."
                        else
                            "Sign in with Google using Android's official dialog to securely back up and sync your tracked profiles, quest boxes, and weekly logs in the cloud.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = qc.textSecondary
                    )

                    Spacer(Modifier.height(16.dp))

                    GoogleSignInButton(
                        language = language,
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            errorMessage = msg
                        }
                    )

                    errorMessage?.let { msg ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = qc.dangerSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = qc.danger,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = qc.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (language.isArabic)
                                "لا يطلب التطبيق كلمة مرور Google أبداً • مصادقة رسمية آمنة"
                            else
                                "Never asks for your Google password • Official Android auth",
                            style = MaterialTheme.typography.labelSmall,
                            color = qc.textMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = if (language.isArabic) "تطبيق مستقل لتتبع المهام • مزامنة سحابية آمنة"
                else "Independent Quest Tracker • Secure Cloud Sync",
                style = MaterialTheme.typography.bodySmall,
                color = qc.textMuted
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AuthOfferMiniCard(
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
