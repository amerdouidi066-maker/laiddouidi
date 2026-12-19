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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BoxFilter
import com.example.data.BoxWithTasks
import com.example.data.Localized
import com.example.data.QuestUiState
import com.example.ui.components.ActiveAccountCard
import com.example.ui.components.GameEmblemBadge
import com.example.ui.theme.QuestTheme

@Composable
fun BoxesScreen(
    state: QuestUiState,
    onSwitchAccountClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (BoxFilter) -> Unit,
    onBoxClick: (BoxWithTasks) -> Unit,
    onAddCustomBoxClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    val lang = state.language
    val filtered = state.filteredBoxes

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Active Account Card
        item(span = { GridItemSpan(2) }) {
            ActiveAccountCard(
                account = state.activeAccount,
                language = lang,
                onSwitchOrAdd = onSwitchAccountClick
            )
        }

        // Hero Banner with generated 3D Treasure Chest illustration
        item(span = { GridItemSpan(2) }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = qc.cardSurface,
                border = BorderStroke(1.dp, qc.cardBorder),
                modifier = Modifier.fillMaxWidth().height(126.dp)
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
                                        Color(0xD90B152B),
                                        Color(0x880B152B),
                                        Color(0x220B152B)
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
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = Localized.gameBoxesHeader(lang),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        val freeBanner = if (state.firstBoxFree) {
                            if (lang.isArabic) "صندوقك الأول مجاني بالكامل" else "Your first box unlock is FREE"
                        } else {
                            if (lang.isArabic) "${state.boxes.size} صندوق متاح للمتابعة" else "${state.boxes.size} quest boxes ready to track"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = freeBanner,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (state.botSyncedCount > 0) {
                                Surface(
                                    color = Color(0xFF10B981).copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (lang.isArabic) "${state.botSyncedCount} من البوت" else "${state.botSyncedCount} Bot",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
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

        // Search Bar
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
                shape = RoundedCornerShape(18.dp),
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

        // Filter Chips Row (All with count, Ready with green badge, Popular)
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
                    modifier = Modifier.weight(1.15f).testTag("filter_all")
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

        // Game Quest Box Cards
        items(filtered, key = { it.box.boxId }) { item ->
            QuestBoxCard(
                item = item,
                language = lang,
                isFirstFree = state.firstBoxFree,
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
                            text = if (lang.isArabic) "لا توجد صناديق مطابقة لبحثك" else "No matching game boxes found",
                            style = MaterialTheme.typography.titleSmall,
                            color = qc.textPrimary
                        )
                    }
                }
            }
        }

        // Add Custom Box CTA at bottom of grid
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
        shape = RoundedCornerShape(22.dp),
        color = if (selected) qc.accentBlue else qc.cardSurface,
        border = BorderStroke(1.dp, if (selected) qc.accentBlue else qc.cardBorder),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(22.dp))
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
                    color = if (selected) Color.White.copy(alpha = 0.25f) else badgeColor.copy(alpha = 0.16f)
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
    isFirstFree: Boolean,
    onClick: () -> Unit
) {
    val qc = QuestTheme.colors
    val box = item.box
    val progress = if (item.totalCount > 0) item.completedCount.toFloat() / item.totalCount else 0f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = qc.cardSurface,
        border = BorderStroke(
            width = if (box.isUnlocked) 1.4.dp else 1.dp,
            color = if (box.rewardClaimed) qc.emerald.copy(alpha = 0.5f)
            else if (box.isUnlocked) qc.accentBlue.copy(alpha = 0.45f)
            else qc.cardBorder
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("box_card_${box.boxId}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (language.isArabic) box.nameAr else box.name,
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
                                tint = qc.amber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = box.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = qc.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.isFromBot) {
                            Surface(
                                color = qc.emeraldSoft,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (language.isArabic) "بوت" else "BOT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qc.emerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                GameEmblemBadge(box = box, size = 56.dp)
            }

            Spacer(Modifier.height(10.dp))

            if (box.isUnlocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${item.completedCount}/${item.totalCount}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (item.allTasksDone) qc.emerald else qc.accentBlue
                    )
                    Text(
                        text = "+${box.rewardPointsHint} ${Localized.pointsUnit(language)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = qc.emerald,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (item.allTasksDone) qc.emerald else qc.accentBlue,
                    trackColor = qc.cardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isFirstFree) {
                        Text(
                            text = "${box.originalCost}",
                            style = MaterialTheme.typography.bodySmall,
                            color = qc.textMuted,
                            textDecoration = TextDecoration.LineThrough
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = Localized.freeLabel(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = qc.emerald,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "${box.originalCost}",
                            style = MaterialTheme.typography.bodySmall,
                            color = qc.textMuted,
                            textDecoration = TextDecoration.LineThrough
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.Token,
                            contentDescription = null,
                            tint = qc.textMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("›", color = qc.textMuted)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${box.discountedCost}",
                            style = MaterialTheme.typography.labelLarge,
                            color = qc.emerald,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.Token,
                            contentDescription = null,
                            tint = qc.emerald,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val buttonContainer = when {
                box.rewardClaimed -> qc.emerald
                box.isUnlocked -> qc.accentBlue
                else -> qc.accentBlue
            }
            val buttonLabel = when {
                box.rewardClaimed -> Localized.boxCompleted(language)
                box.isUnlocked -> Localized.continueBox(language)
                else -> Localized.unlockBox(language)
            }
            val buttonIcon = when {
                box.rewardClaimed -> Icons.Rounded.CheckCircle
                box.isUnlocked -> Icons.Rounded.LockOpen
                else -> Icons.Rounded.Lock
            }

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(14.dp),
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
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
