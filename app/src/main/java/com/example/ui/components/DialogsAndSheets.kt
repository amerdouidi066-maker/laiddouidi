package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLanguage
import com.example.data.BoxWithTasks
import com.example.data.Localized
import com.example.data.PlayTier
import com.example.data.QuestBoxEntity
import com.example.data.TrackedAccountEntity
import com.example.ui.theme.QuestTheme

@Composable
fun AccountPickerDialog(
    accounts: List<TrackedAccountEntity>,
    pendingBox: QuestBoxEntity?,
    language: AppLanguage,
    isFirstFree: Boolean,
    onSelectAccount: (String) -> Unit,
    onAddAccount: () -> Unit,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = qc.cardSurface,
            border = BorderStroke(1.dp, qc.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                if (pendingBox != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = qc.amberSoft,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = Localized.limitedOffer(language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qc.amber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (isFirstFree) {
                                Text(
                                    text = Localized.freeLabel(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = qc.emerald,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${pendingBox.originalCost}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = qc.textMuted,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                    Text(" › ", color = qc.textMuted)
                                    Text(
                                        text = "${pendingBox.discountedCost}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = qc.emerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Token,
                                        contentDescription = null,
                                        tint = qc.emerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Localized.selectedBoxLabel(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.textMuted
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (pendingBox.isHot) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = qc.amber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = pendingBox.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.textPrimary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = Localized.chooseAccountHint(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = qc.textSecondary
                    )
                } else {
                    Text(
                        text = if (language.isArabic) "تبديل الحساب النشط" else "Switch Active Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = qc.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = Localized.chooseAccountHint(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = qc.textSecondary
                    )
                }

                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 260.dp)
                ) {
                    items(accounts, key = { it.cloudId.ifBlank { it.id.toString() } }) { acc ->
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
                                .clickable { onSelectAccount(accountKey) }
                                .testTag("pick_account_$accountKey")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = qc.accentBlueSoft
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = Localized.chooseBtn(language),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = qc.accentBlue
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = qc.accentBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = acc.email,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = qc.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (pendingBox != null) {
                                            Localized.tapToUnlockWith(language)
                                        } else {
                                            "${acc.points} ${Localized.pointsUnit(language)} • ${tier.label(language)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = qc.emerald
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, qc.cardBorder),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(
                            text = Localized.cancelBtn(language),
                            color = qc.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onAddAccount,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = qc.accentBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = Localized.addAccountBtn(language),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddAccountDialog(
    language: AppLanguage,
    onSave: (email: String, displayName: String, tier: PlayTier, points: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var pointsText by remember { mutableStateOf("0") }
    var selectedTier by remember { mutableStateOf(PlayTier.SILVER) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = qc.cardSurface,
            border = BorderStroke(1.dp, qc.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = Localized.addAccountBtn(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = qc.textPrimary
                )
                Text(
                    text = if (language.isArabic)
                        "أضف ملف تتبع متزامن على السحابة بدون الحاجة لكلمة المرور."
                    else
                        "Add a cloud-synced tracking profile — no password required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = qc.textSecondary
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(if (language.isArabic) "البريد الإلكتروني" else "Email label") },
                    placeholder = { Text("player@gmail.com") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_account_email_input")
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(if (language.isArabic) "الاسم (اختياري)" else "Display name (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pointsText,
                    onValueChange = { pointsText = it.filter(Char::isDigit) },
                    label = { Text(if (language.isArabic) "النقاط الحالية" else "Current points") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (language.isArabic) "الرتبة:" else "Tier:",
                    style = MaterialTheme.typography.labelLarge,
                    color = qc.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PlayTier.BRONZE, PlayTier.SILVER, PlayTier.GOLD).forEach { tier ->
                        TierSelectChip(
                            tier = tier,
                            language = language,
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PlayTier.PLATINUM, PlayTier.DIAMOND).forEach { tier ->
                        TierSelectChip(
                            tier = tier,
                            language = language,
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(Localized.cancelBtn(language))
                    }
                    Button(
                        onClick = {
                            onSave(email, displayName, selectedTier, pointsText.toIntOrNull() ?: 0)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = qc.accentBlue),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_account_button")
                    ) {
                        Text(Localized.saveBtn(language), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditAccountDialog(
    account: TrackedAccountEntity,
    language: AppLanguage,
    onSave: (displayName: String, tier: PlayTier, points: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    val context = LocalContext.current
    var displayName by remember(account.cloudId) { mutableStateOf(account.displayName) }
    var pointsText by remember(account.cloudId) { mutableStateOf(account.points.toString()) }
    var selectedTier by remember(account.cloudId) { mutableStateOf(PlayTier.fromKey(account.tier)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = qc.cardSurface,
            border = BorderStroke(1.dp, qc.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (language.isArabic) "تحديث معلومات الحساب" else "Update Account Info",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = qc.textPrimary
                )
                Text(
                    text = "\u2066${account.email}\u2069",
                    style = MaterialTheme.typography.bodySmall,
                    color = qc.accentBlue,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = qc.accentBlueSoft.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, qc.accentBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (language.isArabic) {
                                "لا تتيح Google قراءة رصيد أو مستوى Play Points الخاص تلقائياً لتطبيقات الطرف الثالث. يمكنك التحقق منها بنقرة واحدة ثم تحديثها هنا أو مزامنتها عبر \u2066@ce_starsbot\u2069."
                            } else {
                                "Google does not offer a public API to read private Play Points balances. Open Play Points below to check your real balance, or sync it from @ce_starsbot."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = qc.textSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/points"))
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, qc.accentBlue.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = qc.accentBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (language.isArabic) "فتح Google Play Points" else "Open Google Play Points",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = qc.accentBlue
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(if (language.isArabic) "الاسم المعروض" else "Display name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_account_name_input")
                )
                OutlinedTextField(
                    value = pointsText,
                    onValueChange = { pointsText = it.filter(Char::isDigit) },
                    label = { Text(if (language.isArabic) "النقاط الحالية" else "Current points") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_account_points_input")
                )
                Text(
                    text = if (language.isArabic) "المستوى / الرتبة:" else "Level / Tier:",
                    style = MaterialTheme.typography.labelLarge,
                    color = qc.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PlayTier.BRONZE, PlayTier.SILVER, PlayTier.GOLD).forEach { tier ->
                        TierSelectChip(
                            tier = tier,
                            language = language,
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PlayTier.PLATINUM, PlayTier.DIAMOND).forEach { tier ->
                        TierSelectChip(
                            tier = tier,
                            language = language,
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(Localized.cancelBtn(language))
                    }
                    Button(
                        onClick = {
                            onSave(displayName, selectedTier, pointsText.toIntOrNull() ?: 0)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = qc.accentBlue),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_edit_account_button")
                    ) {
                        Text(Localized.saveBtn(language), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TierSelectChip(
    tier: PlayTier,
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    Surface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) tier.color.copy(alpha = 0.22f) else qc.cardElevated,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) tier.color else qc.cardBorder),
        onClick = onClick
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = tier.label(language),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) tier.color else qc.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BoxDetailDialog(
    boxWithTasks: BoxWithTasks,
    language: AppLanguage,
    onToggleTask: (taskId: String, currentCompleted: Boolean) -> Unit,
    onClaimReward: () -> Unit,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    val context = LocalContext.current
    val box = boxWithTasks.box
    val progress = if (boxWithTasks.totalCount > 0) {
        boxWithTasks.completedCount.toFloat() / boxWithTasks.totalCount
    } else 0f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = qc.cardSurface,
            border = BorderStroke(1.dp, qc.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        GameEmblemBadge(box = box, size = 50.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (language.isArabic) box.nameAr else box.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = qc.textPrimary
                            )
                            Text(
                                text = "${box.category} • +${box.rewardPointsHint} ${Localized.pointsUnit(language)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = qc.emerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = Localized.closeBtn(language), tint = qc.textSecondary)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (language.isArabic) "تقدم المهام" else "Quest Progress",
                        style = MaterialTheme.typography.labelMedium,
                        color = qc.textSecondary
                    )
                    Text(
                        text = "${boxWithTasks.completedCount}/${boxWithTasks.totalCount}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (boxWithTasks.allTasksDone) qc.emerald else qc.accentBlue
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (boxWithTasks.allTasksDone) qc.emerald else qc.accentBlue,
                    trackColor = qc.cardElevated,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = qc.cardBorder)
                Spacer(Modifier.height(10.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    boxWithTasks.tasks.forEach { task ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (task.isCompleted) qc.emeraldSoft.copy(alpha = 0.65f) else qc.cardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (task.isCompleted) qc.emerald.copy(alpha = 0.45f) else qc.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleTask(task.taskId, task.isCompleted) }
                                .testTag("task_row_${task.taskId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (task.isCompleted) qc.emerald else qc.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (language.isArabic) task.titleAr else task.titleEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = qc.textPrimary,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "+${task.rewardPoints}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.emerald
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (box.packageName.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://play.google.com/store/apps/details?id=${box.packageName}")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (language.isArabic) "Play" else "Play")
                        }
                    }
                    Button(
                        onClick = onClaimReward,
                        enabled = boxWithTasks.allTasksDone && !box.rewardClaimed,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = qc.emerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("claim_box_reward_button")
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                box.rewardClaimed -> if (language.isArabic) "تم تسجيل المكافأة ✓" else "Reward Logged ✓"
                                boxWithTasks.allTasksDone -> if (language.isArabic) "تسجيل المكافأة" else "Log Reward"
                                else -> if (language.isArabic) "أكمل جميع المهام" else "Finish all quests"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddCustomBoxDialog(
    language: AppLanguage,
    onSave: (name: String, packageName: String, category: String, rewardPoints: Int, tasks: String) -> Unit,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    var name by remember { mutableStateOf("") }
    var pkg by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("15") }
    var tasks by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = qc.cardSurface,
            border = BorderStroke(1.dp, qc.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = Localized.addCustomBox(language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = qc.textPrimary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (language.isArabic) "اسم اللعبة" else "Game Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(if (language.isArabic) "التصنيف" else "Category") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pkg,
                    onValueChange = { pkg = it },
                    label = { Text(if (language.isArabic) "اسم الحزمة (اختياري)" else "Package Name (optional)") },
                    placeholder = { Text("com.example.game") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = points,
                    onValueChange = { points = it.filter(Char::isDigit) },
                    label = { Text(if (language.isArabic) "نقاط المكافأة المتوقعة" else "Expected Points") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tasks,
                    onValueChange = { tasks = it },
                    label = { Text(if (language.isArabic) "المهام (مهمة في كل سطر)" else "Tasks (one per line)") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(Localized.cancelBtn(language))
                    }
                    Button(
                        onClick = { onSave(name, pkg, category, points.toIntOrNull() ?: 15, tasks) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = qc.accentBlue),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(Localized.saveBtn(language), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun LinkTelegramDialog(
    currentHandle: String,
    currentId: String,
    language: AppLanguage,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var handle by remember { mutableStateOf(currentHandle) }
    var id by remember { mutableStateOf(currentId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Localized.linkTelegramTitle(language), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text(if (language.isArabic) "معرّف تيليجرام" else "Telegram handle") },
                    placeholder = { Text("@username") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it.filter(Char::isDigit) },
                    label = { Text("Telegram ID") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(handle, id) }) {
                Text(Localized.saveBtn(language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Localized.cancelBtn(language))
            }
        }
    )
}

@Composable
fun CreatePromoDialog(
    language: AppLanguage,
    onSave: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var reward by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (language.isArabic) "إنشاء كود هدية محلي" else "Create Local Promo Code", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text(if (language.isArabic) "الكود" else "Code") },
                    placeholder = { Text("GIFT5") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = reward,
                    onValueChange = { reward = it.filter(Char::isDigit) },
                    label = { Text(if (language.isArabic) "عدد التوكنات" else "Token Reward") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(code, reward.toIntOrNull() ?: 5) }) {
                Text(Localized.saveBtn(language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Localized.cancelBtn(language))
            }
        }
    )
}

@Composable
fun ConfirmDeleteAllDialog(
    language: AppLanguage,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val qc = QuestTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Localized.deleteAllBtn(language), fontWeight = FontWeight.Bold) },
        text = {
            Text(
                if (language.isArabic) "هل أنت متأكد من حذف جميع حسابات التتبع المحفوظة على السحابة؟"
                else "Are you sure you want to delete all saved tracking profiles from the cloud?"
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = qc.danger)
            ) {
                Text(Localized.confirmBtn(language), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Localized.cancelBtn(language))
            }
        }
    )
}
