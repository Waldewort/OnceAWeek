package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BadgeCatalog
import com.example.data.BadgeCategory
import com.example.data.BadgeRarity
import com.example.data.BadgeSortMode
import com.example.data.EvaluatedBadge
import com.example.data.GlobalMemberStats
import com.example.data.MemoryBadgeDefinition
import com.example.ui.i18n.BadgeLocalization
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalBadgeUiStrings

private enum class BadgeStatusFilter {
    ALL,
    UNLOCKED,
    LOCKED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgeOverviewDialog(
    globalStats: GlobalMemberStats,
    initialSelectedIds: List<String>,
    recentUnlockedIds: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val badgeUi = LocalBadgeUiStrings.current
    val appStrings = LocalAppStrings.current
    val evaluated = remember(globalStats) { BadgeCatalog.evaluateAll(globalStats) }
    val unlockedCount = remember(evaluated) { evaluated.count { it.isUnlocked } }
    val badgeById = remember(evaluated) { evaluated.associate { it.definition.id to it.definition } }

    var selectedIds by remember(initialSelectedIds) {
        mutableStateOf(initialSelectedIds.distinct().take(BadgeCatalog.MAX_SHOWCASE_BADGES))
    }
    var categoryFilter by remember { mutableStateOf<BadgeCategory?>(null) }
    var rarityFilter by remember { mutableStateOf<BadgeRarity?>(null) }
    var statusFilter by remember { mutableStateOf(BadgeStatusFilter.ALL) }
    var sortMode by remember { mutableStateOf(BadgeSortMode.SERIES) }
    var searchQuery by remember { mutableStateOf("") }
    var statusHint by remember { mutableStateOf<String?>(null) }

    val filtered = remember(evaluated, categoryFilter, rarityFilter, statusFilter, searchQuery, appLanguage) {
        evaluated.filter { item ->
            (categoryFilter == null || item.definition.category == categoryFilter) &&
                (rarityFilter == null || item.definition.rarity == rarityFilter) &&
                when (statusFilter) {
                    BadgeStatusFilter.ALL -> true
                    BadgeStatusFilter.UNLOCKED -> item.isUnlocked
                    BadgeStatusFilter.LOCKED -> !item.isUnlocked
                } &&
                BadgeLocalization.matchesSearch(item.definition, searchQuery, appLanguage)
        }
    }

    val groupedSections = remember(filtered) {
        BadgeCatalog.groupedBySeries(filtered).entries.toList()
    }

    val flatSorted = remember(filtered, sortMode) {
        when (sortMode) {
            BadgeSortMode.SERIES -> filtered.sortedWith(BadgeCatalog.naturalBadgeComparator)
            BadgeSortMode.PROGRESS -> filtered.sortedWith(
                compareByDescending<EvaluatedBadge> { it.isUnlocked }
                    .thenByDescending { it.progressFraction }
                    .thenBy { it.definition.series.sortOrder }
                    .thenBy { it.definition.target }
            )
            BadgeSortMode.RARITY -> filtered.sortedWith(
                compareByDescending<EvaluatedBadge> { it.definition.rarity.sortOrder }
                    .thenByDescending { it.isUnlocked }
                    .thenBy { it.definition.series.sortOrder }
                    .thenBy { it.definition.target }
            )
        }
    }

    val rarityCounts = remember(evaluated) {
        BadgeRarity.entries.associateWith { r ->
            evaluated.count { it.definition.rarity == r && it.isUnlocked } to
                evaluated.count { it.definition.rarity == r }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("badge_overview_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = appStrings.close)
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = badgeUi.badgesTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = badgeUi.unlockedOfTotal(unlockedCount, evaluated.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        Button(
                            onClick = { onSave(selectedIds) },
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("save_badges_button")
                        ) {
                            Text(
                                text = appStrings.save,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            }
        ) { padding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                val columns = when {
                    maxWidth >= 900.dp -> 4
                    maxWidth >= 600.dp -> 3
                    else -> 2
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1040.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Summary & 5 Profile Showcase Slots
                    item(key = "hero_summary") {
                        BadgeHeroSummaryCard(
                            unlockedCount = unlockedCount,
                            totalCount = evaluated.size,
                            rarityCounts = rarityCounts,
                            selectedBadges = selectedIds.mapNotNull { badgeById[it] },
                            onRemoveSelected = { id ->
                                selectedIds = selectedIds - id
                                statusHint = null
                            }
                        )
                    }

                    // 2. Search, Sort & Filters
                    item(key = "filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        text = badgeUi.searchPlaceholder,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = appStrings.delete, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("badge_search_input")
                            )

                            // Sort row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = badgeUi.sortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                                BadgeSortMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = sortMode == mode,
                                        onClick = { sortMode = mode },
                                        label = { Text(BadgeLocalization.sortLabel(mode, appLanguage)) }
                                    )
                                }
                            }

                            // Category row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = categoryFilter == null,
                                    onClick = { categoryFilter = null },
                                    label = { Text(badgeUi.allTopics) }
                                )
                                BadgeCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = categoryFilter == cat,
                                        onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                                        label = { Text(BadgeLocalization.categoryLabel(cat, appLanguage)) }
                                    )
                                }
                            }

                            // Status + rarity row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BadgeStatusFilter.entries.forEach { st ->
                                    val stLabel = when (st) {
                                        BadgeStatusFilter.ALL -> badgeUi.statusAll
                                        BadgeStatusFilter.UNLOCKED -> badgeUi.statusUnlocked
                                        BadgeStatusFilter.LOCKED -> badgeUi.statusLocked
                                    }
                                    FilterChip(
                                        selected = statusFilter == st,
                                        onClick = { statusFilter = st },
                                        label = { Text(stLabel) }
                                    )
                                }
                                BadgeRarity.entries.forEach { rarity ->
                                    FilterChip(
                                        selected = rarityFilter == rarity,
                                        onClick = { rarityFilter = if (rarityFilter == rarity) null else rarity },
                                        label = { Text(BadgeLocalization.rarityLabel(rarity, appLanguage)) }
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = statusHint != null,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = statusHint.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Badge Content
                    if (filtered.isEmpty()) {
                        item(key = "empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = badgeUi.emptyFilter,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (sortMode == BadgeSortMode.SERIES) {
                        groupedSections.forEach { (series, badges) ->
                            val unlockedInSeries = badges.count { it.isUnlocked }
                            item(key = "header_${series.name}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = BadgeLocalization.seriesLabel(series, appLanguage),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = BadgeLocalization.categoryLabel(series.category, appLanguage),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (unlockedInSeries > 0) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "$unlockedInSeries/${badges.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (unlockedInSeries > 0) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            items(
                                items = badges.chunked(columns),
                                key = { row -> "row_${series.name}_${row.first().definition.id}" }
                            ) { rowItems ->
                                BadgeGridRow(
                                    items = rowItems,
                                    columns = columns,
                                    selectedIds = selectedIds.toSet(),
                                    recentUnlockedIds = recentUnlockedIds,
                                    onTapBadge = { item ->
                                        val id = item.definition.id
                                        when {
                                            !item.isUnlocked -> {
                                                statusHint = "${BadgeLocalization.title(item.definition, appLanguage)}: ${BadgeLocalization.condition(item.definition, appLanguage)} (${item.currentValue}/${item.definition.target})"
                                            }
                                            id in selectedIds -> {
                                                selectedIds = selectedIds - id
                                                statusHint = null
                                            }
                                            selectedIds.size >= BadgeCatalog.MAX_SHOWCASE_BADGES -> {
                                                statusHint = badgeUi.maxFiveHint
                                            }
                                            else -> {
                                                selectedIds = selectedIds + id
                                                statusHint = null
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        items(
                            items = flatSorted.chunked(columns),
                            key = { row -> "flat_${row.first().definition.id}" }
                        ) { rowItems ->
                            BadgeGridRow(
                                items = rowItems,
                                columns = columns,
                                selectedIds = selectedIds.toSet(),
                                recentUnlockedIds = recentUnlockedIds,
                                onTapBadge = { item ->
                                    val id = item.definition.id
                                    when {
                                        !item.isUnlocked -> {
                                            statusHint = "${BadgeLocalization.title(item.definition, appLanguage)}: ${BadgeLocalization.condition(item.definition, appLanguage)} (${item.currentValue}/${item.definition.target})"
                                        }
                                        id in selectedIds -> {
                                            selectedIds = selectedIds - id
                                            statusHint = null
                                        }
                                        selectedIds.size >= BadgeCatalog.MAX_SHOWCASE_BADGES -> {
                                            statusHint = badgeUi.maxFiveHint
                                        }
                                        else -> {
                                            selectedIds = selectedIds + id
                                            statusHint = null
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeHeroSummaryCard(
    unlockedCount: Int,
    totalCount: Int,
    rarityCounts: Map<BadgeRarity, Pair<Int, Int>>,
    selectedBadges: List<MemoryBadgeDefinition>,
    onRemoveSelected: (String) -> Unit
) {
    val progress = if (totalCount > 0) unlockedCount.toFloat() / totalCount.toFloat() else 0f
    val appLanguage = LocalAppLanguage.current
    val badgeUi = LocalBadgeUiStrings.current

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = badgeUi.yourCollection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = badgeUi.tapUpToFiveHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Rarity overview chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BadgeRarity.entries.forEach { rarity ->
                    val (got, all) = rarityCounts[rarity] ?: (0 to 0)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = rarity.containerColor
                    ) {
                        Text(
                            text = "${BadgeLocalization.rarityLabel(rarity, appLanguage)} $got/$all",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = rarity.accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 5 interactive showcase slots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(BadgeCatalog.MAX_SHOWCASE_BADGES) { index ->
                    val badge = selectedBadges.getOrNull(index)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                badge?.rarity?.containerColor
                                    ?: MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                            )
                            .border(
                                width = if (badge != null) 1.5.dp else 1.dp,
                                color = badge?.rarity?.accentColor?.copy(alpha = 0.65f)
                                    ?: MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .then(
                                if (badge != null) Modifier.clickable { onRemoveSelected(badge.id) }
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (badge != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 2.dp)
                            ) {
                                BadgeCrestIcon(badge = badge, unlocked = true, size = 38.dp)
                                Text(
                                    text = BadgeLocalization.title(badge, appLanguage),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = badge.rarity.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeGridRow(
    items: List<EvaluatedBadge>,
    columns: Int,
    selectedIds: Set<String>,
    recentUnlockedIds: Set<String>,
    onTapBadge: (EvaluatedBadge) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            BadgeGridTile(
                item = item,
                isSelected = item.definition.id in selectedIds,
                isNew = item.definition.id in recentUnlockedIds,
                onClick = { onTapBadge(item) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(columns - items.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun BadgeGridTile(
    item: EvaluatedBadge,
    isSelected: Boolean,
    isNew: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val def = item.definition
    val appLanguage = LocalAppLanguage.current
    val badgeUi = LocalBadgeUiStrings.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "badge_tile_scale"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
            isSelected -> def.rarity.containerColor
            item.isUnlocked -> MaterialTheme.colorScheme.surface
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = modifier
            .scale(scale)
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = when {
                    isSelected -> def.rarity.accentColor
                    item.isUnlocked -> def.rarity.accentColor.copy(alpha = 0.35f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(18.dp)
            )
            .alpha(if (item.isUnlocked) 1f else 0.78f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("badge_option_${def.id}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(def.rarity.accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = badgeUi.inProfileLabel,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else if (isNew && item.isUnlocked) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = def.rarity.accentColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = badgeUi.badgeNew,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgeCrestIcon(
                    badge = def,
                    unlocked = item.isUnlocked,
                    size = 58.dp
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = def.rarity.containerColor
                ) {
                    Text(
                        text = BadgeLocalization.rarityLabel(def.rarity, appLanguage),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.Bold,
                        color = def.rarity.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = BadgeLocalization.title(def, appLanguage),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = BadgeLocalization.condition(def, appLanguage),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.isUnlocked) {
                    Text(
                        text = if (isSelected) badgeUi.activeInProfile else badgeUi.unlockedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = def.rarity.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            color = def.rarity.accentColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Text(
                            text = "${item.currentValue} / ${def.target}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
