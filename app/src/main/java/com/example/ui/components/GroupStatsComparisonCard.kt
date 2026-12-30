package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BadgeCatalog
import com.example.data.DateScheduleUtils
import com.example.data.GlobalMemberStats
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MediaKind
import com.example.data.local.MemberRole
import com.example.data.local.MomentPostEntity
import com.example.ui.i18n.BadgeLocalization
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalUiStrings

private enum class ComparisonMetric {
    POINTS,
    POSTS,
    STREAK,
    COUNTRIES,
    BADGES
}

private data class MemberComparisonRow(
    val member: GroupMemberEntity,
    val localPosts: Int,
    val localPhotos: Int,
    val localVideos: Int,
    val localStreak: Int,
    val memoryPoints: Int,
    val countries: Int,
    val unlockedBadges: Int,
    val nextBadgeTitle: String?,
    val nextBadgeProgress: Float
)

@Composable
fun GroupStatsComparisonCard(
    members: List<GroupMemberEntity>,
    posts: List<MomentPostEntity>,
    scheduleDaysCsv: String,
    globalStatsByDevice: Map<String, GlobalMemberStats>,
    myDeviceId: String?,
    modifier: Modifier = Modifier
) {
    val ui = LocalUiStrings.current
    val appLanguage = LocalAppLanguage.current
    var metric by remember { mutableStateOf(ComparisonMetric.POINTS) }

    val activeMembers = remember(members) { members.filter { it.role == MemberRole.ACTIVE } }
    val rows = remember(activeMembers, posts, scheduleDaysCsv, globalStatsByDevice, appLanguage) {
        activeMembers.map { m ->
            val mPosts = posts.filter { it.authorDeviceId == m.deviceId }
            val localStreak = DateScheduleUtils.calculateMemberRhythm(
                scheduleDaysCsv = scheduleDaysCsv,
                postedEpochDays = mPosts.map { it.cycleDateEpochDay }.toSet()
            ).currentStreak
            val gStats = globalStatsByDevice[m.deviceId] ?: GlobalMemberStats(
                currentBestStreak = maxOf(localStreak, m.globalBestStreak),
                memoryPoints = m.globalMemoryPoints,
                totalMoments = maxOf(mPosts.size, m.globalTotalMoments),
                groupCount = m.globalGroupCount,
                countriesCount = m.globalCountriesCount,
                continentsCount = m.globalContinentsCount,
                placesCount = m.globalPlacesCount
            )
            val eval = BadgeCatalog.evaluateAll(gStats)
            val unlocked = eval.count { it.isUnlocked }
            val nextLocked = eval
                .filter { !it.isUnlocked && it.definition.target > 0 }
                .maxByOrNull { it.progressFraction }

            MemberComparisonRow(
                member = m,
                localPosts = mPosts.size,
                localPhotos = mPosts.count { it.mediaType == MediaKind.IMAGE },
                localVideos = mPosts.count { it.mediaType == MediaKind.VIDEO },
                localStreak = maxOf(localStreak, gStats.currentBestStreak),
                memoryPoints = gStats.memoryPoints,
                countries = gStats.countriesCount,
                unlockedBadges = unlocked,
                nextBadgeTitle = nextLocked?.let { BadgeLocalization.title(it.definition, appLanguage) },
                nextBadgeProgress = nextLocked?.progressFraction ?: 1f
            )
        }
    }

    val sortedRows = remember(rows, metric) {
        rows.sortedByDescending { row ->
            when (metric) {
                ComparisonMetric.POINTS -> row.memoryPoints
                ComparisonMetric.POSTS -> row.localPosts
                ComparisonMetric.STREAK -> row.localStreak
                ComparisonMetric.COUNTRIES -> row.countries
                ComparisonMetric.BADGES -> row.unlockedBadges
            }
        }
    }

    val maxValue = remember(sortedRows, metric) {
        sortedRows.maxOfOrNull { row ->
            when (metric) {
                ComparisonMetric.POINTS -> row.memoryPoints
                ComparisonMetric.POSTS -> row.localPosts
                ComparisonMetric.STREAK -> row.localStreak
                ComparisonMetric.COUNTRIES -> row.countries
                ComparisonMetric.BADGES -> row.unlockedBadges
            }
        }?.coerceAtLeast(1) ?: 1
    }

    val totalPhotos = remember(posts) { posts.count { it.mediaType == MediaKind.IMAGE } }
    val totalVideos = remember(posts) { posts.count { it.mediaType == MediaKind.VIDEO } }
    val groupCountries = remember(posts) { posts.mapNotNull { it.countryCode?.uppercase()?.takeIf { cc -> cc.length == 2 } }.toSet().size }
    val bestGroupStreak = remember(rows) { rows.maxOfOrNull { it.localStreak } ?: 0 }

    PolaroidPaperCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = ui.comparisonTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick group records row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecordChip(
                    label = ui.photosVideosStat,
                    value = "$totalPhotos / $totalVideos",
                    icon = Icons.Rounded.VideoLibrary,
                    modifier = Modifier.weight(1f)
                )
                RecordChip(
                    label = ui.countriesStat,
                    value = "$groupCountries",
                    icon = Icons.Rounded.Public,
                    modifier = Modifier.weight(1f)
                )
                RecordChip(
                    label = ui.topStreakStat,
                    value = "$bestGroupStreak",
                    icon = Icons.Rounded.MilitaryTech,
                    modifier = Modifier.weight(1f)
                )
            }

            // Metric selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ComparisonMetric.entries.forEach { m ->
                    val label = when (m) {
                        ComparisonMetric.POINTS -> ui.metricPoints
                        ComparisonMetric.POSTS -> ui.metricPosts
                        ComparisonMetric.STREAK -> ui.metricStreak
                        ComparisonMetric.COUNTRIES -> ui.metricCountries
                        ComparisonMetric.BADGES -> ui.metricBadges
                    }
                    FilterChip(
                        selected = metric == m,
                        onClick = { metric = m },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("stats_metric_${m.name.lowercase()}")
                    )
                }
            }

            // Member ranking bars
            if (sortedRows.isEmpty()) {
                Text(
                    text = ui.comparisonEmpty,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sortedRows.forEachIndexed { idx, row ->
                        val rawVal = when (metric) {
                            ComparisonMetric.POINTS -> row.memoryPoints
                            ComparisonMetric.POSTS -> row.localPosts
                            ComparisonMetric.STREAK -> row.localStreak
                            ComparisonMetric.COUNTRIES -> row.countries
                            ComparisonMetric.BADGES -> row.unlockedBadges
                        }
                        val targetFraction = (rawVal.toFloat() / maxValue.toFloat()).coerceIn(0.04f, 1f)
                        val animatedFraction by animateFloatAsState(
                            targetValue = targetFraction,
                            animationSpec = tween(durationMillis = 480),
                            label = "cmp_bar_${row.member.deviceId}"
                        )
                        val isMe = row.member.deviceId == myDeviceId
                        val medal = when (idx) {
                            0 -> "🥇"
                            1 -> "🥈"
                            2 -> "🥉"
                            else -> "${idx + 1}."
                        }
                        val valueLabel = when (metric) {
                            ComparisonMetric.BADGES -> "$rawVal / ${BadgeCatalog.allBadges.size}"
                            else -> "$rawVal"
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = medal,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(24.dp)
                                    )
                                    EmojiAvatar(emoji = row.member.avatarEmoji, size = 30.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) "${row.member.displayName}${ui.youSuffix}" else row.member.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (metric == ComparisonMetric.BADGES && row.nextBadgeTitle != null) {
                                            Text(
                                                text = ui.nextGoalFormat(row.nextBadgeTitle, (row.nextBadgeProgress * 100).toInt()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (metric == ComparisonMetric.POINTS) {
                                        MemoryPointsBadge(points = rawVal)
                                    } else {
                                        Text(
                                            text = valueLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { animatedFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
