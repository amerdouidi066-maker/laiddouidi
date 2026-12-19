package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppLanguage
import com.example.data.Localized
import com.example.data.MainTab
import com.example.data.PlayTier
import com.example.data.QuestBoxEntity
import com.example.data.TrackedAccountEntity
import com.example.ui.theme.QuestTheme
import com.example.ui.theme.RibbonBlue
import com.example.ui.theme.RibbonGreen
import com.example.ui.theme.RibbonRed
import com.example.ui.theme.RibbonYellow
import java.util.Locale

@Composable
fun FourColorTopRibbon(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().height(3.5.dp)) {
        Box(Modifier.weight(1f).height(3.5.dp).background(RibbonRed))
        Box(Modifier.weight(1f).height(3.5.dp).background(RibbonYellow))
        Box(Modifier.weight(1f).height(3.5.dp).background(RibbonGreen))
        Box(Modifier.weight(1f).height(3.5.dp).background(RibbonBlue))
    }
}

@Composable
fun QuestDiamondLogo(size: Dp = 32.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val petal = w * 0.25f
        val offset = w * 0.16f

        rotate(degrees = 45f, pivot = Offset(cx, cy)) {
            drawRoundRect(
                color = RibbonBlue,
                topLeft = Offset(cx - petal - offset * 0.2f, cy - petal - offset * 0.2f),
                size = Size(petal * 1.15f, petal * 1.15f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            drawRoundRect(
                color = RibbonGreen,
                topLeft = Offset(cx + offset * 0.2f, cy - petal - offset * 0.2f),
                size = Size(petal * 1.15f, petal * 1.15f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            drawRoundRect(
                color = RibbonRed,
                topLeft = Offset(cx - petal - offset * 0.2f, cy + offset * 0.2f),
                size = Size(petal * 1.15f, petal * 1.15f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            drawRoundRect(
                color = RibbonYellow,
                topLeft = Offset(cx + offset * 0.2f, cy + offset * 0.2f),
                size = Size(petal * 1.15f, petal * 1.15f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
        }
    }
}

@Composable
fun TopHeaderBar(
    language: AppLanguage,
    tokenBalance: Int,
    isDarkMode: Boolean,
    showBalance: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand Cluster
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuestDiamondLogo(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = Localized.appTitle(language),
                        style = MaterialTheme.typography.titleMedium.copy(
                            shadow = if (isDarkMode) {
                                Shadow(
                                    color = Color.White.copy(alpha = 0.45f),
                                    offset = Offset.Zero,
                                    blurRadius = 6f
                                )
                            } else null
                        ),
                        fontWeight = FontWeight.Bold,
                        color = qc.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = qc.accentBlueSoft,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.beta_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = qc.accentBlue,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Action Controls Cluster
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Theme toggle with safe 48dp touch target
                Surface(
                    shape = CircleShape,
                    color = qc.cardSurface,
                    border = BorderStroke(1.dp, qc.cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onToggleTheme() }
                        .testTag("toggle_theme_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme),
                            tint = if (isDarkMode) qc.amber else qc.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Language + Balance Pill
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = qc.cardSurface,
                    border = BorderStroke(1.dp, qc.cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onToggleLanguage() }
                        .testTag("toggle_language_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showBalance) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(qc.cardElevated)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "$tokenBalance",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = qc.textPrimary
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Token,
                                    contentDescription = null,
                                    tint = qc.accentBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = qc.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = language.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = qc.textPrimary
                        )
                    }
                }
            }
        }
        FourColorTopRibbon()
    }
}

@Composable
fun ActiveAccountCard(
    account: TrackedAccountEntity?,
    language: AppLanguage,
    onSwitchOrAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qc = QuestTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onSwitchOrAdd() }
            .testTag("active_account_card"),
        shape = RoundedCornerShape(18.dp),
        color = qc.cardSurface,
        border = BorderStroke(1.dp, qc.cardBorder),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (account != null) {
                val tier = PlayTier.fromKey(account.tier)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Colorful geometric badge representing tracked Google-style profile
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(tier.color.copy(alpha = 0.2f), qc.accentBlueSoft))
                            )
                            .border(1.5.dp, tier.color.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = account.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = qc.accentBlue
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.email,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = qc.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = qc.emerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "${account.points} ${Localized.pointsUnit(language)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = qc.emerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text("•", color = qc.textMuted)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = tier.color,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = tier.label(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tier.color,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = qc.accentBlueSoft,
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.cd_switch_account),
                            tint = qc.accentBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = Localized.switchBtn(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = qc.accentBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(qc.accentBlueSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = qc.accentBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = Localized.noAccountYet(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = qc.textPrimary
                        )
                        Text(
                            text = Localized.addFirstAccountHint(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = qc.textSecondary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = qc.accentBlue
                ) {
                    Text(
                        text = Localized.addAccountBtn(language),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

private fun resolveGameImageRes(box: QuestBoxEntity): Int? {
    val key = box.boxId.lowercase(Locale.US).replace("-", "_").trim()
    val direct = when (key) {
        "gossip_harbor" -> R.drawable.img_game_gossip_harbor
        "pokemon_tcgp" -> R.drawable.img_game_pokemon_tcgp
        "yalla_ludo" -> R.drawable.img_game_yalla_ludo
        "arknights_endfield" -> R.drawable.img_game_arknights_endfield
        "ea_sports_fc", "ea_sports_27", "fc_mobile" -> R.drawable.img_game_ea_sports_fc
        "farm_heroes", "farm_heroes_saga" -> R.drawable.img_game_farm_heroes
        "rise_of_castles" -> R.drawable.img_game_rise_of_castles
        "pokemon_masters", "pokemon_masters_ex" -> R.drawable.img_game_pokemon_masters
        "whiteout_survival" -> R.drawable.img_game_whiteout_survival
        "fruit_ninja" -> R.drawable.img_game_fruit_ninja
        "clash_royale" -> R.drawable.img_game_clash_royale
        "brawl_stars" -> R.drawable.img_game_brawl_stars
        "candy_crush", "candy_crush_saga" -> R.drawable.img_game_candy_crush
        "genshin_impact" -> R.drawable.img_game_genshin_impact
        else -> null
    }
    if (direct != null) return direct

    val n = box.name.lowercase(Locale.US)
    val pkg = box.packageName.lowercase(Locale.US)
    return when {
        "gossip harbor" in n || "gossip" in pkg -> R.drawable.img_game_gossip_harbor
        "tcgp" in n || "tcg pocket" in n || "pokemontcgp" in pkg -> R.drawable.img_game_pokemon_tcgp
        "yalla ludo" in n || "yallaludo" in pkg -> R.drawable.img_game_yalla_ludo
        "endfield" in n || "arknights" in n -> R.drawable.img_game_arknights_endfield
        "ea sports" in n || "fc mobile" in n || "fifa" in pkg -> R.drawable.img_game_ea_sports_fc
        "farm heroes" in n || "farmheroes" in pkg -> R.drawable.img_game_farm_heroes
        "rise of castles" in n || "castles" in n -> R.drawable.img_game_rise_of_castles
        "pokemon masters" in n || "pokémon masters" in n || "pokemonmasters" in pkg -> R.drawable.img_game_pokemon_masters
        "whiteout" in n -> R.drawable.img_game_whiteout_survival
        "fruit ninja" in n || "fruitninja" in pkg -> R.drawable.img_game_fruit_ninja
        "clash royale" in n || "clashroyale" in pkg -> R.drawable.img_game_clash_royale
        "brawl stars" in n || "brawlstars" in pkg -> R.drawable.img_game_brawl_stars
        "candy crush" in n || "candycrush" in pkg -> R.drawable.img_game_candy_crush
        "genshin" in n -> R.drawable.img_game_genshin_impact
        else -> null
    }
}

@Composable
fun GameEmblemBadge(box: QuestBoxEntity, size: Dp = 56.dp) {
    val qc = QuestTheme.colors
    val imageRes = resolveGameImageRes(box)
    if (imageRes != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, qc.cardBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
        ) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = box.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val startColor = Color(box.colorStartHex)
        val endColor = Color(box.colorEndHex)
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(this@Canvas.size.width * 0.72f, 0f)
                    lineTo(0f, this@Canvas.size.height * 0.72f)
                    close()
                }
                drawPath(path = path, color = Color.White.copy(alpha = 0.14f))
            }
            Text(
                text = box.monogram,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun GoogleLinkingSessionDialog(language: AppLanguage) {
    val qc = QuestTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "google_link_spin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_rotation"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = qc.cardSurface,
            border = if (qc.isDark) BorderStroke(1.dp, qc.cardBorder) else null,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .testTag("google_linking_session_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = if (language.isArabic) "جاري المزامنة" else "Syncing",
                    tint = qc.accentBlue,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (language.isArabic) "جاري ربط حساب Google" else "Linking Google Account",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = qc.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (language.isArabic) "جاري حفظ الجلسة الدائمة..." else "Saving persistent session...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = qc.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun QuestBottomNavBar(
    currentTab: MainTab,
    language: AppLanguage,
    onSelectTab: (MainTab) -> Unit
) {
    val qc = QuestTheme.colors
    Surface(
        color = qc.navBarBg,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp
    ) {
        NavigationBar(
            containerColor = qc.navBarBg,
            tonalElevation = 0.dp
        ) {
            val items = listOf(
                Triple(MainTab.BOXES, Localized.tabBoxes(language), Icons.Rounded.Inventory2),
                Triple(MainTab.WEEKLY, Localized.tabWeekly(language), Icons.Rounded.EmojiEvents),
                Triple(MainTab.REWARDS, Localized.tabRewards(language), Icons.Rounded.CardGiftcard),
                Triple(MainTab.SETTINGS, Localized.tabSettings(language), Icons.Rounded.Settings)
            )
            items.forEach { (tab, label, icon) ->
                val selected = currentTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = label
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = qc.accentBlue,
                        selectedTextColor = qc.accentBlue,
                        indicatorColor = qc.accentBlueSoft,
                        unselectedIconColor = qc.textMuted,
                        unselectedTextColor = qc.textMuted
                    )
                )
            }
        }
    }
}

@Composable
fun DirectionalChevron(isArabic: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = if (isArabic) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}
