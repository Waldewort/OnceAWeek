package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BadgeCatalog
import com.example.data.BadgeCategory
import com.example.data.BadgeRarity
import com.example.data.DateScheduleUtils
import com.example.data.DueDayStatus
import com.example.data.GlobalMemberStats
import com.example.data.MemberRhythmStats
import com.example.data.MemoryBadgeDefinition
import com.example.ui.i18n.BadgeLocalization
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalBadgeUiStrings
import java.io.File

/**
 * Minimal geometric double-mountain peak icon representing Memory Points.
 */
@Composable
fun MountainPeakIcon(
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Secondary rear peak (slightly softer)
        val backPeak = Path().apply {
            moveTo(w * 0.42f, h * 0.88f)
            lineTo(w * 0.72f, h * 0.30f)
            lineTo(w * 0.98f, h * 0.88f)
            close()
        }
        drawPath(backPeak, color = tint.copy(alpha = 0.55f))

        // Main foreground peak
        val mainPeak = Path().apply {
            moveTo(w * 0.04f, h * 0.88f)
            lineTo(w * 0.40f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.88f)
            close()
        }
        drawPath(mainPeak, color = tint)

        // Subtle snow cap highlight
        val snowCap = Path().apply {
            moveTo(w * 0.29f, h * 0.37f)
            lineTo(w * 0.40f, h * 0.14f)
            lineTo(w * 0.51f, h * 0.37f)
            lineTo(w * 0.44f, h * 0.33f)
            lineTo(w * 0.40f, h * 0.39f)
            lineTo(w * 0.36f, h * 0.33f)
            close()
        }
        drawPath(snowCap, color = Color.White.copy(alpha = 0.82f))
    }
}

/**
 * Mountain-peak Memory Points badge showing a user's highest active streak across all groups.
 */
@Composable
fun MemoryPointsBadge(
    points: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) {
    if (points <= 0) return
    val isSummit = points >= 12
    val container = if (isSummit) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.tertiaryContainer
    val content = if (isSummit) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onTertiaryContainer

    Surface(
        shape = RoundedCornerShape(50),
        color = container,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 12.dp,
                vertical = if (compact) 2.dp else 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            MountainPeakIcon(
                tint = content,
                size = if (compact) 12.dp else 16.dp
            )
            Text(
                text = if (compact) "$points" else "$points Memory Points",
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = content
            )
        }
    }
}

@Composable
fun TaktSiegelBadge(
    streak: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) = MemoryPointsBadge(points = streak, modifier = modifier, compact = compact)

@Composable
fun ShowcaseBadgePill(
    badge: MemoryBadgeDefinition,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = badge.rarity.containerColor,
        modifier = modifier
            .border(1.dp, badge.rarity.accentColor.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BadgeCrestIcon(
                badge = badge,
                unlocked = true,
                size = 24.dp
            )
            Text(
                text = BadgeLocalization.title(badge, LocalAppLanguage.current),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = badge.rarity.accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemberProfileSheet(
    displayName: String,
    avatarEmoji: String,
    avatarFile: File?,
    bio: String,
    isSelf: Boolean,
    joinedAtMillis: Long?,
    totalMomentsInGroup: Int,
    rhythmStats: MemberRhythmStats,
    globalStats: GlobalMemberStats = GlobalMemberStats(
        currentBestStreak = rhythmStats.currentStreak,
        longestBestStreak = rhythmStats.longestStreak,
        memoryPoints = rhythmStats.totalDueDaysHit,
        totalMoments = totalMomentsInGroup,
        groupCount = 1,
        joinedAtMillis = joinedAtMillis ?: 0L
    ),
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inspectedBadge by remember { mutableStateOf<MemoryBadgeDefinition?>(null) }
    val appLanguage = LocalAppLanguage.current
    val badgeUi = LocalBadgeUiStrings.current

    val showcaseBadges = remember(globalStats) {
        BadgeCatalog.computeShowcaseBadges(globalStats)
    }
    val bestDisplayedStreak = maxOf(globalStats.currentBestStreak, rhythmStats.currentStreak)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                EmojiAvatar(
                    emoji = avatarEmoji,
                    avatarFile = avatarFile,
                    size = 76.dp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isSelf) "$displayName ${badgeUi.youSuffix}" else displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (bestDisplayedStreak > 0) {
                        MemoryPointsBadge(points = bestDisplayedStreak, compact = false)
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                MountainPeakIcon(tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 14.dp)
                                Text(
                                    text = badgeUi.startingClimb,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (bio.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            } else {
                Text(
                    text = badgeUi.noBioYet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Showcased badges (up to 5)
            if (showcaseBadges.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${badgeUi.badgesTitle} (${showcaseBadges.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        showcaseBadges.forEach { badge ->
                            ShowcaseBadgePill(
                                badge = badge,
                                onClick = { inspectedBadge = badge }
                            )
                        }
                    }
                    inspectedBadge?.let { badge ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = badge.rarity.containerColor.copy(alpha = 0.78f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BadgeCrestIcon(badge = badge, unlocked = true, size = 30.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${BadgeLocalization.title(badge, appLanguage)} · ${BadgeLocalization.rarityLabel(badge.rarity, appLanguage)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = badge.rarity.accentColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = BadgeLocalization.condition(badge, appLanguage),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badge.rarity.accentColor.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Cross-group stats (2x2 grid so every label stays completely legible)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RhythmStatCard(
                    value = "$bestDisplayedStreak",
                    label = badgeUi.highestStreak,
                    showPeak = true,
                    modifier = Modifier.weight(1f)
                )
                RhythmStatCard(
                    value = "${globalStats.memoryPoints}",
                    label = "Memory Points",
                    showPeak = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RhythmStatCard(
                    value = "${globalStats.totalMoments}",
                    label = badgeUi.totalMomentsLabel,
                    showPeak = false,
                    modifier = Modifier.weight(1f)
                )
                RhythmStatCard(
                    value = "${globalStats.groupCount.coerceAtLeast(1)}",
                    label = if (globalStats.groupCount == 1) badgeUi.groupSingular else badgeUi.groupPlural,
                    showPeak = false,
                    modifier = Modifier.weight(1f)
                )
            }

            if (rhythmStats.last8DueDays.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = badgeUi.recentDueDays,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val sinceTs = globalStats.joinedAtMillis.takeIf { it > 0L } ?: joinedAtMillis
                        if (sinceTs != null && sinceTs > 0L) {
                            Text(
                                text = badgeUi.sinceDate(DateScheduleUtils.formatShortDate(sinceTs, language = appLanguage)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val dotSize = if (maxWidth < 300.dp) 26.dp else 30.dp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            rhythmStats.last8DueDays.forEach { entry ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val bg = when (entry.status) {
                                        DueDayStatus.HIT -> MaterialTheme.colorScheme.primary
                                        DueDayStatus.PENDING_TODAY -> MaterialTheme.colorScheme.tertiaryContainer
                                        DueDayStatus.MISSED -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                    val fg = when (entry.status) {
                                        DueDayStatus.HIT -> MaterialTheme.colorScheme.onPrimary
                                        DueDayStatus.PENDING_TODAY -> MaterialTheme.colorScheme.onTertiaryContainer
                                        DueDayStatus.MISSED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(dotSize)
                                            .clip(CircleShape)
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (entry.status) {
                                            DueDayStatus.HIT -> Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = badgeUi.sharedMomentDesc,
                                                tint = fg,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            DueDayStatus.PENDING_TODAY -> Text(
                                                text = "●",
                                                fontSize = 10.sp,
                                                color = fg
                                            )
                                            DueDayStatus.MISSED -> Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = badgeUi.missedDayDesc,
                                                tint = fg,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = entry.shortLabel.removeSuffix("."),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = badgeUi.badgesGlobalNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RhythmStatCard(
    value: String,
    label: String,
    showPeak: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (showPeak) {
                    MountainPeakIcon(tint = MaterialTheme.colorScheme.primary, size = 16.dp)
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BadgeSelectionDialog(
    globalStats: GlobalMemberStats,
    initialSelectedIds: List<String>,
    recentUnlockedIds: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    BadgeOverviewDialog(
        globalStats = globalStats,
        initialSelectedIds = initialSelectedIds,
        recentUnlockedIds = recentUnlockedIds,
        onDismiss = onDismiss,
        onSave = onSave
    )
}
