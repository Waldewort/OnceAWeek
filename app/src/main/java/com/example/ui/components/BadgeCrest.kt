package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BadgeMetric
import com.example.data.BadgeRarity
import com.example.data.MemoryBadgeDefinition
import com.example.ui.i18n.BadgeLocalization
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalBadgeUiStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom geometric badge emblem crafted in OnceAWeek's Polaroid, travel & mountain-peak aesthetic.
 * Each rarity has its own silhouette:
 * - COMMON: matte circular Polaroid seal
 * - RARE: alpine hexagon crest
 * - EPIC: faceted shield / diamond emblem
 * - LEGENDARY: double-ring sunlit gold star-laurel seal
 */
@Composable
fun BadgeCrestIcon(
    badge: MemoryBadgeDefinition,
    unlocked: Boolean = true,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val badgeUi = LocalBadgeUiStrings.current
    val rarity = badge.rarity
    val rimBrush = if (unlocked) {
        Brush.linearGradient(listOf(rarity.rimStart, rarity.rimEnd))
    } else {
        Brush.linearGradient(
            listOf(Color(0xFFB5BDC5).copy(alpha = 0.7f), Color(0xFF8C96A0).copy(alpha = 0.7f))
        )
    }
    val innerBg = if (unlocked) rarity.containerColor else Color(0xFFECEFF2)
    val iconTint = if (unlocked) rarity.accentColor else Color(0xFF8B95A1)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.46f

            when (rarity) {
                BadgeRarity.COMMON -> {
                    drawCircle(brush = rimBrush, radius = r, center = Offset(cx, cy))
                    drawCircle(color = innerBg, radius = r * 0.80f, center = Offset(cx, cy))
                    drawCircle(
                        color = Color.White.copy(alpha = if (unlocked) 0.65f else 0.3f),
                        radius = r * 0.78f,
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.025f)
                    )
                }
                BadgeRarity.RARE -> {
                    val outer = polygonPath(cx, cy, r, sides = 6, rotationDeg = -90f)
                    val inner = polygonPath(cx, cy, r * 0.80f, sides = 6, rotationDeg = -90f)
                    drawPath(outer, brush = rimBrush)
                    drawPath(inner, color = innerBg)
                    drawPath(
                        inner,
                        color = Color.White.copy(alpha = if (unlocked) 0.65f else 0.3f),
                        style = Stroke(width = w * 0.025f, join = StrokeJoin.Round)
                    )
                }
                BadgeRarity.EPIC -> {
                    val outer = polygonPath(cx, cy, r * 1.03f, sides = 8, rotationDeg = -22.5f)
                    val inner = polygonPath(cx, cy, r * 0.81f, sides = 8, rotationDeg = -22.5f)
                    drawPath(outer, brush = rimBrush)
                    drawPath(inner, color = innerBg)
                    drawPath(
                        inner,
                        color = Color.White.copy(alpha = if (unlocked) 0.72f else 0.3f),
                        style = Stroke(width = w * 0.03f, join = StrokeJoin.Round)
                    )
                    if (unlocked) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = w * 0.045f,
                            center = Offset(cx, cy - r * 0.89f)
                        )
                    }
                }
                BadgeRarity.LEGENDARY -> {
                    // Sunburst medal silhouette with double inner gold ring
                    val star = starburstPath(cx, cy, outerR = r * 1.06f, innerR = r * 0.90f, points = 12)
                    drawPath(star, brush = rimBrush)
                    drawCircle(color = innerBg, radius = r * 0.80f, center = Offset(cx, cy))
                    drawCircle(
                        brush = rimBrush,
                        radius = r * 0.74f,
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
                    )
                    if (unlocked) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.7f),
                            radius = r * 0.64f,
                            center = Offset(cx - r * 0.14f, cy - r * 0.14f),
                            style = Stroke(width = w * 0.018f)
                        )
                    }
                }
            }
        }

        if (!unlocked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = badgeUi.lockedLabel,
                tint = iconTint,
                modifier = Modifier.size(size * 0.38f)
            )
        } else if (badge.metric == BadgeMetric.BEST_STREAK || badge.metric == BadgeMetric.MEMORY_POINTS) {
            MountainPeakIcon(
                tint = iconTint,
                size = size * 0.44f
            )
        } else {
            Icon(
                imageVector = iconForBadge(badge.metric),
                contentDescription = BadgeLocalization.title(badge, appLanguage),
                tint = iconTint,
                modifier = Modifier.size(size * 0.42f)
            )
        }
    }
}

private fun iconForBadge(metric: BadgeMetric): ImageVector = when (metric) {
    BadgeMetric.MOMENTS -> Icons.Rounded.PhotoCamera
    BadgeMetric.PHOTOS -> Icons.Rounded.Collections
    BadgeMetric.VIDEOS -> Icons.Rounded.Videocam
    BadgeMetric.BEST_STREAK, BadgeMetric.MEMORY_POINTS -> Icons.Rounded.Explore
    BadgeMetric.DAYS_ACTIVE -> Icons.Rounded.Cake
    BadgeMetric.GROUP_COUNT -> Icons.Rounded.Groups
    BadgeMetric.PLACES_TAGGED -> Icons.Rounded.LocationOn
    BadgeMetric.COUNTRIES_VISITED -> Icons.Rounded.Flag
    BadgeMetric.CONTINENTS_VISITED -> Icons.Rounded.Public
    BadgeMetric.HEMISPHERES -> Icons.Rounded.Explore
    BadgeMetric.FAR_MERIDIAN -> Icons.Rounded.Map
    BadgeMetric.MAX_DISTANCE_KM -> Icons.Rounded.Flight
    BadgeMetric.EARLY_BIRD -> Icons.Rounded.WbTwilight
    BadgeMetric.GOLDEN_HOUR -> Icons.Rounded.WbSunny
    BadgeMetric.NIGHT_OWL -> Icons.Rounded.NightsStay
    BadgeMetric.WEEKEND_POSTS -> Icons.Rounded.Weekend
    BadgeMetric.SUNDAY_POSTS -> Icons.Rounded.LightMode
    BadgeMetric.SEASON_SPRING -> Icons.Rounded.Spa
    BadgeMetric.SEASON_SUMMER -> Icons.Rounded.WbSunny
    BadgeMetric.SEASON_AUTUMN -> Icons.Rounded.Park
    BadgeMetric.SEASON_WINTER -> Icons.Rounded.AcUnit
    BadgeMetric.ALL_SEASONS -> Icons.Rounded.AllInclusive
    BadgeMetric.CAPTIONS_WRITTEN -> Icons.Rounded.EditNote
    BadgeMetric.ALBUMS_CREATED -> Icons.Rounded.PhotoAlbum
    BadgeMetric.COMMENTS_WRITTEN -> Icons.Rounded.ChatBubble
    BadgeMetric.REACTIONS_GIVEN -> Icons.Rounded.Favorite
}

private fun polygonPath(cx: Float, cy: Float, radius: Float, sides: Int, rotationDeg: Float): Path {
    return Path().apply {
        val radOffset = rotationDeg * PI / 180.0
        for (i in 0 until sides) {
            val angle = radOffset + 2.0 * PI * i / sides
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private fun starburstPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): Path {
    return Path().apply {
        val total = points * 2
        val start = -PI / 2.0
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = start + PI * i / points
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
