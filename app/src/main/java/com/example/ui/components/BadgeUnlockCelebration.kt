package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MemoryBadgeDefinition
import com.example.ui.i18n.BadgeLocalization
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalBadgeUiStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SparkleParticle(
    val angleRad: Float,
    val distanceFactor: Float,
    val sizeDp: Float,
    val isGold: Boolean,
    val speedFactor: Float,
    val isSquare: Boolean
)

/**
 * Celebratory full-screen overlay shown whenever the user unlocks a new badge.
 * Includes rotating radial light rays, confetti/sparkle burst, and a bouncy crest reveal.
 */
@Composable
fun BadgeUnlockCelebrationOverlay(
    queue: List<MemoryBadgeDefinition>,
    onEquipAndNext: (String) -> Unit,
    onDismissCurrent: () -> Unit
) {
    val activeBadge = queue.firstOrNull()
    val appLanguage = LocalAppLanguage.current
    val badgeUi = LocalBadgeUiStrings.current

    AnimatedVisibility(
        visible = activeBadge != null,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180))
    ) {
        if (activeBadge != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .safeDrawingPadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activeBadge,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(
                            initialScale = 0.78f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                        )).togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.9f))
                    },
                    label = "badge_unlock_card"
                ) { badge ->
                    val burstProgress = remember(badge.id) { Animatable(0f) }
                    val crestScale = remember(badge.id) { Animatable(0.25f) }
                    val crestTilt = remember(badge.id) { Animatable(-14f) }

                    LaunchedEffect(badge.id) {
                        burstProgress.snapTo(0f)
                        crestScale.snapTo(0.25f)
                        crestTilt.snapTo(-14f)
                        burstProgress.animateTo(1f, animationSpec = tween(1400, easing = FastOutSlowInEasing))
                    }
                    LaunchedEffect(badge.id) {
                        crestScale.animateTo(
                            1f,
                            animationSpec = spring(
                                dampingRatio = 0.48f,
                                stiffness = Spring.StiffnessLow
                            )
                        )
                    }
                    LaunchedEffect(badge.id) {
                        crestTilt.animateTo(
                            0f,
                            animationSpec = spring(
                                dampingRatio = 0.45f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }

                    val infinite = rememberInfiniteTransition(label = "badge_rays")
                    val rayAngle by infinite.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(14000, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "ray_angle"
                    )

                    val particles = remember(badge.id) {
                        List(28) { i ->
                            val angle = (2.0 * PI * i / 28.0).toFloat() + ((i % 3) * 0.14f)
                            SparkleParticle(
                                angleRad = angle,
                                distanceFactor = 0.58f + ((i * 17) % 45) / 100f,
                                sizeDp = 5f + (i % 4) * 2.2f,
                                isGold = i % 3 == 0,
                                speedFactor = 0.85f + (i % 5) * 0.08f,
                                isSquare = i % 2 == 0
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .widthIn(max = 380.dp)
                            .fillMaxWidth()
                            .testTag("badge_unlock_celebration")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = badge.rarity.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (queue.size > 1) badgeUi.newBadgeQueueLeft(queue.size) else badgeUi.newBadgeUnlocked,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = badge.rarity.accentColor
                                )
                            }

                            // Crest + rotating light rays + confetti burst
                            Box(
                                modifier = Modifier.size(196.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val maxR = size.minDimension / 2f

                                    // Rotating soft radial rays
                                    rotate(degrees = rayAngle, pivot = Offset(cx, cy)) {
                                        val rayCount = 10
                                        for (i in 0 until rayCount) {
                                            val startAngle = i * (360f / rayCount)
                                            val sweep = 16f
                                            val path = Path().apply {
                                                moveTo(cx, cy)
                                                val r1 = Math.toRadians(startAngle.toDouble())
                                                val r2 = Math.toRadians((startAngle + sweep).toDouble())
                                                lineTo(
                                                    cx + (maxR * 0.96f * cos(r1)).toFloat(),
                                                    cy + (maxR * 0.96f * sin(r1)).toFloat()
                                                )
                                                lineTo(
                                                    cx + (maxR * 0.96f * cos(r2)).toFloat(),
                                                    cy + (maxR * 0.96f * sin(r2)).toFloat()
                                                )
                                                close()
                                            }
                                            drawPath(
                                                path = path,
                                                color = badge.rarity.rimStart.copy(alpha = 0.22f)
                                            )
                                        }
                                    }

                                    // Glow circle
                                    drawCircle(
                                        color = badge.rarity.containerColor.copy(alpha = 0.85f),
                                        radius = maxR * 0.56f * crestScale.value.coerceAtMost(1.08f),
                                        center = Offset(cx, cy)
                                    )

                                    // Bursting confetti/sparkles
                                    val t = burstProgress.value
                                    val fadeAlpha = (1f - (t - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f)
                                    particles.forEach { p ->
                                        val dist = maxR * p.distanceFactor * (0.28f + 0.72f * t * p.speedFactor).coerceAtMost(1.0f)
                                        val px = cx + cos(p.angleRad) * dist
                                        val py = cy + sin(p.angleRad) * dist + (t * t * 18.dp.toPx())
                                        val pColor = if (p.isGold) Color(0xFFF5C451) else badge.rarity.rimStart
                                        val sz = p.sizeDp.dp.toPx() * (0.85f + 0.25f * (1f - t))
                                        if (p.isSquare) {
                                            rotate(degrees = t * 190f, pivot = Offset(px, py)) {
                                                drawRect(
                                                    color = pColor.copy(alpha = fadeAlpha),
                                                    topLeft = Offset(px - sz / 2f, py - sz / 2f),
                                                    size = Size(sz, sz * 0.65f)
                                                )
                                            }
                                        } else {
                                            drawCircle(
                                                color = pColor.copy(alpha = fadeAlpha),
                                                radius = sz * 0.45f,
                                                center = Offset(px, py)
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = crestScale.value
                                        scaleY = crestScale.value
                                        rotationZ = crestTilt.value
                                    }
                                ) {
                                    BadgeCrestIcon(
                                        badge = badge,
                                        unlocked = true,
                                        size = 114.dp
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badge.rarity.containerColor
                            ) {
                                Text(
                                    text = "${BadgeLocalization.rarityLabel(badge.rarity, appLanguage)} · ${BadgeLocalization.seriesLabel(badge.series, appLanguage)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badge.rarity.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }

                            Text(
                                text = BadgeLocalization.title(badge, appLanguage),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = BadgeLocalization.condition(badge, appLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val stackButtons = maxWidth < 290.dp
                                if (stackButtons) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onDismissCurrent,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("badge_unlock_ok_button")
                                        ) {
                                            Text(
                                                text = if (queue.size > 1) badgeUi.nextBadge else badgeUi.awesome,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onEquipAndNext(badge.id) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("badge_unlock_equip_button")
                                        ) {
                                            Text(
                                                text = badgeUi.showInProfile,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onEquipAndNext(badge.id) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("badge_unlock_equip_button")
                                        ) {
                                            Text(
                                                text = badgeUi.showInProfile,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Button(
                                            onClick = onDismissCurrent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("badge_unlock_ok_button")
                                        ) {
                                            Text(
                                                text = if (queue.size > 1) badgeUi.nextBadge else badgeUi.awesome,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
