package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BoxFilter
import com.example.data.BoxWithTasks
import com.example.data.Localized
import com.example.data.QuestUiState
import com.example.data.TelegramBotConfig
import com.example.ui.components.ActiveAccountCard
import com.example.ui.components.GameEmblemBadge
import com.example.ui.theme.QuestTheme

@Composable
fun BoxesScreen(
    state: QuestUiState,
    onSwitchAccountClick: () -> Unit,
    onLinkBotClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (BoxFilter) -> Unit,
    onBoxClick: (BoxWithTasks) -> Unit,
    onAddCustomBoxClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    val lang = state.language
    val isAr = lang.isArabic
    val filtered = state.filteredBoxes

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // 1. Account Status Card
        item(span = { GridItemSpan(2) }) {
            ActiveAccountCard(
                account = state.activeAccount,
                language = lang,
                onSwitchOrAdd = onSwitchAccountClick
            )
        }

        // 2. Gold Crown @ce_starsbot Sync Banner (Original Quest Vault style)
        item(span = { GridItemSpan(2) }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (qc.isDark) Color(0xFF141822) else qc.cardSurface,
                border = BorderStroke(
                    1.2.dp,
                    if (state.isTelegramLinked) qc.emerald.copy(alpha = 0.65f) else Color(0xFFF59E0B).copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onLinkBotClick() }
                    .testTag("home_bot_perks_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = if (state.isTelegramLinked) {
                                    listOf(
                                        qc.emerald.copy(alpha = if (qc.isDark) 0.14f else 0.08f),
                                        Color.Transparent
                                    )
                                } else {
                                    listOf(
                                        Color(0xFFF59E0B).copy(alpha = if (qc.isDark) 0.16f else 0.10f),
                                        Color.Transparent
                                    )
                                }
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.isTelegramLinked) qc.emeraldSoft
                                else Color(0xFFF59E0B).copy(alpha = 0.2f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isTelegramLinked) Icons.Rounded.CloudDone else Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = if (state.isTelegramLinked) qc.emerald else Color(0xFFFBBF24),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isTelegramLinked) {
                                if (isAr) "متصل بـ \u2066${TelegramBotConfig.BOT_HANDLE}\u2069" else "Linked with ${TelegramBotConfig.BOT_HANDLE}"
                            } else {
                                if (isAr) "مزايا البوت • \u2066${TelegramBotConfig.BOT_HANDLE}\u2069" else "Bot Sync • ${TelegramBotConfig.BOT_HANDLE}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isTelegramLinked) qc.emerald else Color(0xFFFBBF24),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isAr) {
                                "صندوق بـ 4 نقط (إعلانان) • جائزة بإعلان"
                            } else {
                                "4-pt chests (2 ads) • 1-ad weekly prize"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = qc.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (state.isTelegramLinked) qc.emerald else Color(0xFFFBBF24)
                    ) {
                        Text(
                            text = if (state.isTelegramLinked) {
                                if (isAr) "متصل ✓" else "Linked ✓"
                            } else {
                                if (isAr) "ربط البوت" else "Link Bot"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isTelegramLinked) Color.White else Color(0xFF0B1120),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // 3. Sleek Dark-Blue Gradient Hero Banner with Treasure Chest
        item(span = { GridItemSpan(2) }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0D2148),
                border = BorderStroke(1.dp, qc.accentBlue.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_quest_chest),
                        contentDescription = stringResource(R.string.cd_quest_chest),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEB0B1B3E),
                                        Color(0xB80E2554),
                                        Color(0x330E2554)
                                    )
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
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = Localized.gameBoxesHeader(lang),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        val subtitleText = if (isAr) {
                            "اضغط لفتح أي صندوق • ${state.boxes.size} لعبة"
                        } else {
                            "Tap any chest to unlock • ${state.boxes.size} games"
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCE7FF),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 4. Pill Search Bar
        item(span = { GridItemSpan(2) }) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = Localized.searchPlaceholder(lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = qc.textMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = qc.textSecondary
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = qc.textSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = qc.cardSurface,
                    unfocusedContainerColor = qc.cardSurface,
                    focusedBorderColor = qc.accentBlue,
                    unfocusedBorderColor = qc.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boxes_search_input")
            )
        }

        // 5. Filter Pills Row (All chests • Ready • Popular)
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChipPill(
                    label = Localized.filterAll(lang),
                    count = state.boxes.size,
                    selected = state.activeFilter == BoxFilter.ALL,
                    badgeColor = if (state.activeFilter == BoxFilter.ALL) Color.White else qc.accentBlue,
                    onClick = { onFilterChange(BoxFilter.ALL) },
                    modifier = Modifier.weight(1.18f).testTag("filter_all")
                )
                FilterChipPill(
                    label = Localized.filterReady(lang),
                    count = state.readyCount,
                    selected = state.activeFilter == BoxFilter.READY,
                    badgeColor = qc.emerald,
                    leadingCheck = true,
                    onClick = { onFilterChange(BoxFilter.READY) },
                    modifier = Modifier.weight(1f).testTag("filter_ready")
                )
                FilterChipPill(
                    label = Localized.filterPopular(lang),
                    count = null,
                    selected = state.activeFilter == BoxFilter.POPULAR,
                    badgeColor = qc.accentBlue,
                    leadingFilterIcon = true,
                    onClick = { onFilterChange(BoxFilter.POPULAR) },
                    modifier = Modifier.weight(0.95f).testTag("filter_popular")
                )
            }
        }

        // 6. 2-Column Game Chest Grid (matches desired layout)
        items(filtered, key = { it.box.boxId }) { item ->
            QuestBoxCard(
                item = item,
                language = lang,
                adWatchedCount = state.boxAdProgress[item.box.boxId] ?: 0,
                onClick = { onBoxClick(item) }
            )
        }

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = qc.cardSurface,
                    border = BorderStroke(1.dp, qc.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = qc.textMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isAr) "لا توجد صناديق مطابقة لبحثك" else "No matching game boxes found",
                            style = MaterialTheme.typography.titleSmall,
                            color = qc.textPrimary
                        )
                    }
                }
            }
        }

        // 7. Add Custom Box Button
        item(span = { GridItemSpan(2) }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = qc.cardElevated,
                border = BorderStroke(1.dp, qc.accentBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onAddCustomBoxClick() }
                    .testTag("add_custom_box_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = null,
                        tint = qc.accentBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Localized.addCustomBox(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = qc.accentBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    count: Int?,
    selected: Boolean,
    badgeColor: Color,
    leadingCheck: Boolean = false,
    leadingFilterIcon: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (selected) Color(0xFF2563EB) else qc.cardSurface,
        border = BorderStroke(1.dp, if (selected) Color(0xFF3B82F6) else qc.cardBorder),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingCheck) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (selected) Color.White else qc.emerald,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
            } else if (leadingFilterIcon) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = if (selected) Color.White else qc.accentBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else qc.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count != null) {
                Spacer(Modifier.width(5.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color.White.copy(alpha = 0.25f) else badgeColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestBoxCard(
    item: BoxWithTasks,
    language: AppLanguage,
    adWatchedCount: Int,
    onClick: () -> Unit
) {
    val qc = QuestTheme.colors
    val isAr = language.isArabic
    val box = item.box
    val progress = if (item.totalCount > 0) item.completedCount.toFloat() / item.totalCount else 0f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = qc.cardSurface,
        border = BorderStroke(
            width = if (box.isUnlocked) 1.4.dp else 1.dp,
            color = when {
                box.rewardClaimed -> qc.emerald.copy(alpha = 0.55f)
                box.isUnlocked -> qc.accentBlue.copy(alpha = 0.5f)
                else -> qc.cardBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("box_card_${box.boxId}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Top horizontal row: leading game icon + title + compact pill badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GameEmblemBadge(box = box, size = 54.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isAr) box.nameAr else box.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = qc.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (box.isHot) {
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Compact Ad / Progress Badge Pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (box.isUnlocked || adWatchedCount > 0) qc.emeraldSoft else qc.cardElevated,
                        border = BorderStroke(
                            0.8.dp,
                            if (box.isUnlocked || adWatchedCount > 0) qc.emerald.copy(alpha = 0.45f) else qc.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (box.isUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                tint = if (box.isUnlocked || adWatchedCount > 0) qc.emerald else qc.accentBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = when {
                                    box.isUnlocked -> "${item.completedCount}/${item.totalCount}"
                                    adWatchedCount > 0 -> "${adWatchedCount * 2}/4"
                                    else -> if (isAr) "4 نقط" else "4 pts"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (box.isUnlocked || adWatchedCount > 0) qc.emerald else qc.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (box.isUnlocked) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (item.allTasksDone) qc.emerald else qc.accentBlue,
                    trackColor = qc.cardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            } else {
                Spacer(Modifier.height(12.dp))
            }

            val buttonContainer = when {
                box.rewardClaimed -> qc.emerald
                box.isUnlocked -> Color(0xFF2563EB)
                else -> Color(0xFF3B82F6)
            }
            val buttonLabel = when {
                box.rewardClaimed -> Localized.boxCompleted(language)
                box.isUnlocked -> Localized.continueBox(language)
                adWatchedCount > 0 -> if (isAr) "إعلان 2 (+2)" else "Ad 2 (+2)"
                else -> if (isAr) "فتح • 4" else "Unlock • 4"
            }
            val buttonIcon = when {
                box.rewardClaimed -> Icons.Rounded.CheckCircle
                box.isUnlocked -> Icons.Rounded.LockOpen
                else -> Icons.Rounded.Lock
            }

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonContainer,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = buttonIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
