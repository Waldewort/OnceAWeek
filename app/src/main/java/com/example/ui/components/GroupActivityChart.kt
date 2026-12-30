package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateScheduleUtils
import com.example.data.local.MediaKind
import com.example.data.local.MomentPostEntity
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalUiStrings
import com.example.ui.i18n.resolveEffectiveLanguage
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.roundToInt

private data class MonthlyActivityBucket(
    val year: Int,
    val monthZeroBased: Int,
    val shortLabel: String,
    val fullLabel: String,
    val totalCount: Int,
    val photoCount: Int,
    val videoCount: Int,
    val uniqueContributors: Int
)

/**
 * Interactive native Compose Canvas chart displaying group activity across the last 6 or 12 months.
 * Combines rounded animated bars with a trend line and tap-to-inspect monthly tooltips.
 */
@Composable
fun GroupActivityChartCard(
    posts: List<MomentPostEntity>,
    modifier: Modifier = Modifier
) {
    val ui = LocalUiStrings.current
    val appLanguage = LocalAppLanguage.current
    val effectiveLocale = remember(appLanguage) { resolveEffectiveLanguage(appLanguage).toLocale() }

    var rangeMonths by remember { mutableIntStateOf(6) } // 6 or 12
    var animatedIn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { animatedIn = true }

    val buckets = remember(posts, rangeMonths, ui.monthShortNames, appLanguage) {
        buildMonthlyBuckets(posts, rangeMonths, ui.monthShortNames, appLanguage)
    }

    var selectedIndex by remember(rangeMonths, buckets.size) {
        mutableIntStateOf((buckets.size - 1).coerceAtLeast(0))
    }

    val totalInPeriod = remember(buckets) { buckets.sumOf { it.totalCount } }
    val averagePerMonth = remember(totalInPeriod, rangeMonths) {
        if (rangeMonths > 0) totalInPeriod.toFloat() / rangeMonths else 0f
    }
    val peakBucket = remember(buckets) { buckets.maxByOrNull { it.totalCount } }
    val selectedBucket = buckets.getOrNull(selectedIndex)

    val chartMax = remember(buckets) {
        val rawMax = buckets.maxOfOrNull { it.totalCount } ?: 0
        when {
            rawMax <= 4 -> 4
            else -> ceil(rawMax / 2.0).toInt() * 2
        }
    }

    val barProgress by animateFloatAsState(
        targetValue = if (animatedIn) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "activity_chart_bars"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
    val tertiaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val surfaceDot = MaterialTheme.colorScheme.surface

    PolaroidPaperCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("group_activity_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ui.groupActivityTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ui.lastNMonths(rangeMonths),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 6M / 12M toggle
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(6 to "6M", 12 to "12M").forEach { (months, label) ->
                            val active = rangeMonths == months
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) primaryColor else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { rangeMonths = months }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                    .testTag("chart_range_${months}m"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // KPI strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityKpiTile(
                    value = "$totalInPeriod",
                    label = ui.totalLabel,
                    modifier = Modifier.weight(1f)
                )
                ActivityKpiTile(
                    value = String.format(effectiveLocale, "%.1f", averagePerMonth),
                    label = ui.avgPerMonth,
                    modifier = Modifier.weight(1f)
                )
                ActivityKpiTile(
                    value = if (peakBucket != null && peakBucket.totalCount > 0) peakBucket.shortLabel else "–",
                    label = ui.peakLabel,
                    modifier = Modifier.weight(1f)
                )
            }

            // Native Canvas Composed Bar + Trend Line Chart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Y-axis ticks
                Column(
                    modifier = Modifier
                        .height(152.dp)
                        .padding(end = 6.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "$chartMax",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${chartMax / 2}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .pointerInput(buckets) {
                                detectTapGestures { offset ->
                                    if (buckets.isNotEmpty()) {
                                        val slotW = size.width.toFloat() / buckets.size
                                        val idx = (offset.x / slotW).toInt().coerceIn(0, buckets.lastIndex)
                                        selectedIndex = idx
                                    }
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val padTop = 10f
                        val chartH = (h - padTop - 4f).coerceAtLeast(10f)
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                        // Horizontal dashed gridlines
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = padTop + chartH * frac
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.5f,
                                pathEffect = if (frac < 1f) dashEffect else null
                            )
                        }

                        if (buckets.isEmpty()) return@Canvas
                        val slotW = w / buckets.size
                        val barW = (slotW * if (rangeMonths == 6) 0.54f else 0.48f).coerceIn(10f, 52f)
                        val linePoints = mutableListOf<Offset>()

                        buckets.forEachIndexed { idx, bucket ->
                            val ratio = (bucket.totalCount.toFloat() / chartMax.toFloat()).coerceIn(0f, 1f) * barProgress
                            val barH = (chartH * ratio).coerceAtLeast(if (bucket.totalCount > 0) 6f else 2f)
                            val cx = slotW * idx + slotW / 2f
                            val topY = padTop + chartH - barH

                            val isSelected = idx == selectedIndex
                            drawRoundRect(
                                brush = if (isSelected) {
                                    Brush.verticalGradient(
                                        listOf(primaryColor, primaryColor.copy(alpha = 0.78f))
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        listOf(primarySoft, primarySoft.copy(alpha = 0.22f))
                                    )
                                },
                                topLeft = Offset(cx - barW / 2f, topY),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )

                            linePoints.add(Offset(cx, topY))
                        }

                        // Trend line connecting bar peaks
                        if (linePoints.size >= 2) {
                            val path = Path().apply {
                                moveTo(linePoints.first().x, linePoints.first().y)
                                for (i in 1 until linePoints.size) {
                                    val prev = linePoints[i - 1]
                                    val curr = linePoints[i]
                                    val midX = (prev.x + curr.x) / 2f
                                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = tertiaryColor,
                                style = Stroke(width = 4f, cap = StrokeCap.Round)
                            )
                        }

                        // Vertex dots
                        linePoints.forEachIndexed { idx, pt ->
                            val isSelected = idx == selectedIndex
                            drawCircle(
                                color = surfaceDot,
                                radius = if (isSelected) 9f else 5.5f,
                                center = pt
                            )
                            drawCircle(
                                color = if (isSelected) primaryColor else tertiaryColor,
                                radius = if (isSelected) 6f else 3.5f,
                                center = pt
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // X-axis month labels
                    Row(modifier = Modifier.fillMaxWidth()) {
                        buckets.forEachIndexed { idx, bucket ->
                            val isSelected = idx == selectedIndex
                            Text(
                                text = bucket.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (rangeMonths == 12) 9.sp else 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedIndex = idx }
                            )
                        }
                    }
                }
            }

            // Interactive tooltip for selected month
            if (selectedBucket != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = selectedBucket.fullLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (selectedBucket.totalCount == 0) ui.noPosts
                                else ui.activityTooltipDetail(
                                    selectedBucket.photoCount,
                                    selectedBucket.videoCount,
                                    selectedBucket.uniqueContributors
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor)
                            )
                            Text(
                                text = "${selectedBucket.totalCount}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityKpiTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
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

private fun buildMonthlyBuckets(
    posts: List<MomentPostEntity>,
    monthCount: Int,
    shortNames: List<String>,
    language: AppLanguage
): List<MonthlyActivityBucket> {
    val grouped = posts.groupBy { post ->
        val y = DateScheduleUtils.yearOfEpochDay(post.cycleDateEpochDay)
        val m = DateScheduleUtils.monthZeroBasedOfEpochDay(post.cycleDateEpochDay)
        y to m
    }

    val cal = Calendar.getInstance()
    val result = mutableListOf<MonthlyActivityBucket>()

    for (offset in (monthCount - 1) downTo 0) {
        val c = cal.clone() as Calendar
        c.set(Calendar.DAY_OF_MONTH, 1)
        c.add(Calendar.MONTH, -offset)
        val y = c.get(Calendar.YEAR)
        val m = c.get(Calendar.MONTH)
        val monthPosts = grouped[y to m].orEmpty()
        result.add(
            MonthlyActivityBucket(
                year = y,
                monthZeroBased = m,
                shortLabel = shortNames.getOrElse(m) { "" },
                fullLabel = "${DateScheduleUtils.formatMonthName(m, language = language)} $y",
                totalCount = monthPosts.size,
                photoCount = monthPosts.count { it.mediaType == MediaKind.IMAGE },
                videoCount = monthPosts.count { it.mediaType == MediaKind.VIDEO },
                uniqueContributors = monthPosts.map { it.authorDeviceId }.toSet().size
            )
        )
    }
    return result
}
