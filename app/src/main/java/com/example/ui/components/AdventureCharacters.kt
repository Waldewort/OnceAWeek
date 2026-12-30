package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class AdventureCharacter(
    val id: String,
    val label: String,
    val bgTop: Color,
    val bgBottom: Color,
    val jacketColor: Color,
    val hatColor: Color,
    val skinColor: Color,
    val hairColor: Color,
    val accentColor: Color
)

val adventureCharacters: List<AdventureCharacter> = listOf(
    AdventureCharacter(
        id = "char_hiker",
        label = "Gipfel",
        bgTop = Color(0xFFFFD8AC),
        bgBottom = Color(0xFFD96B47),
        jacketColor = Color(0xFF3E6E68),
        hatColor = Color(0xFFC95B3C),
        skinColor = Color(0xFFF3C6A5),
        hairColor = Color(0xFF3D2820),
        accentColor = Color(0xFFFFF5D6)
    ),
    AdventureCharacter(
        id = "char_photographer",
        label = "Linse",
        bgTop = Color(0xFFD8E6E3),
        bgBottom = Color(0xFF4B7B75),
        jacketColor = Color(0xFFD48A3B),
        hatColor = Color(0xFF2B2723),
        skinColor = Color(0xFFE3B18D),
        hairColor = Color(0xFF2A1D18),
        accentColor = Color(0xFFFFFDF8)
    ),
    AdventureCharacter(
        id = "char_camper",
        label = "Feuer",
        bgTop = Color(0xFF394D41),
        bgBottom = Color(0xFF1F2B24),
        jacketColor = Color(0xFFB87D5B),
        hatColor = Color(0xFF567E62),
        skinColor = Color(0xFFF5CCA9),
        hairColor = Color(0xFF5E3A24),
        accentColor = Color(0xFFFFC16B)
    ),
    AdventureCharacter(
        id = "char_surfer",
        label = "Welle",
        bgTop = Color(0xFFB8E1E6),
        bgBottom = Color(0xFF3D8696),
        jacketColor = Color(0xFFE07A5F),
        hatColor = Color(0xFFF7E0A3),
        skinColor = Color(0xFFD9A07B),
        hairColor = Color(0xFF2B1C16),
        accentColor = Color(0xFFFFFFFF)
    ),
    AdventureCharacter(
        id = "char_cyclist",
        label = "Tour",
        bgTop = Color(0xFFF9DEC9),
        bgBottom = Color(0xFFCE796B),
        jacketColor = Color(0xFF4F5D75),
        hatColor = Color(0xFFE76F51),
        skinColor = Color(0xFFF2C8AA),
        hairColor = Color(0xFF4A2E1B),
        accentColor = Color(0xFFFFF3E6)
    ),
    AdventureCharacter(
        id = "char_stargazer",
        label = "Nacht",
        bgTop = Color(0xFF2E2640),
        bgBottom = Color(0xFF5D436B),
        jacketColor = Color(0xFF8D4359),
        hatColor = Color(0xFF3D2C4D),
        skinColor = Color(0xFFE9BA96),
        hairColor = Color(0xFF241A2E),
        accentColor = Color(0xFFFFE59E)
    ),
    AdventureCharacter(
        id = "char_skier",
        label = "Piste",
        bgTop = Color(0xFFDCF0FA),
        bgBottom = Color(0xFF5D8AA8),
        jacketColor = Color(0xFF2B5D7C),
        hatColor = Color(0xFFE55934),
        skinColor = Color(0xFFF6D0B4),
        hairColor = Color(0xFF6B4226),
        accentColor = Color(0xFFFFFBF2)
    ),
    AdventureCharacter(
        id = "char_barista",
        label = "Kaffee",
        bgTop = Color(0xFFF0E1D0),
        bgBottom = Color(0xFFA07452),
        jacketColor = Color(0xFF5B3A29),
        hatColor = Color(0xFFD9A679),
        skinColor = Color(0xFFE7B894),
        hairColor = Color(0xFF2E1B12),
        accentColor = Color(0xFFFFF6EA)
    ),
    AdventureCharacter(
        id = "char_pilot",
        label = "Wolken",
        bgTop = Color(0xFFCCE7F5),
        bgBottom = Color(0xFF5A92B8),
        jacketColor = Color(0xFF6B4E37),
        hatColor = Color(0xFF3F2E21),
        skinColor = Color(0xFFF2C9A8),
        hairColor = Color(0xFF3E291C),
        accentColor = Color(0xFFE63946)
    ),
    AdventureCharacter(
        id = "char_painter",
        label = "Atelier",
        bgTop = Color(0xFFFBE6EC),
        bgBottom = Color(0xFFD89AB2),
        jacketColor = Color(0xFF4B6B7A),
        hatColor = Color(0xFF9E3B5C),
        skinColor = Color(0xFFF1C6A9),
        hairColor = Color(0xFF4B2E26),
        accentColor = Color(0xFFFFE184)
    ),
    AdventureCharacter(
        id = "char_musician",
        label = "Klang",
        bgTop = Color(0xFF2A3B4C),
        bgBottom = Color(0xFF5A7185),
        jacketColor = Color(0xFFE09F3E),
        hatColor = Color(0xFF1E2226),
        skinColor = Color(0xFFC98B63),
        hairColor = Color(0xFF1D1614),
        accentColor = Color(0xFF72EFDD)
    ),
    AdventureCharacter(
        id = "char_botanist",
        label = "Garten",
        bgTop = Color(0xFFE4F2DF),
        bgBottom = Color(0xFF6FA072),
        jacketColor = Color(0xFF4F7A4D),
        hatColor = Color(0xFFE8CA8A),
        skinColor = Color(0xFFF4CCA8),
        hairColor = Color(0xFF5C3A21),
        accentColor = Color(0xFFA7D996)
    ),
    AdventureCharacter(
        id = "char_astronaut",
        label = "Orbit",
        bgTop = Color(0xFF111A2B),
        bgBottom = Color(0xFF273C5E),
        jacketColor = Color(0xFFEAEFF5),
        hatColor = Color(0xFF1D293B),
        skinColor = Color(0xFFEBC0A0),
        hairColor = Color(0xFF2E221F),
        accentColor = Color(0xFF64DFDF)
    ),
    AdventureCharacter(
        id = "char_chef",
        label = "Küche",
        bgTop = Color(0xFFFCEFE3),
        bgBottom = Color(0xFFDF9B71),
        jacketColor = Color(0xFFFFFFFF),
        hatColor = Color(0xFFFFFCF7),
        skinColor = Color(0xFFDAA47F),
        hairColor = Color(0xFF2D1D16),
        accentColor = Color(0xFFC84B31)
    ),
    AdventureCharacter(
        id = "char_sailor",
        label = "Anker",
        bgTop = Color(0xFFE6F1F8),
        bgBottom = Color(0xFF28587B),
        jacketColor = Color(0xFF1B3A57),
        hatColor = Color(0xFFFFFFFF),
        skinColor = Color(0xFFF1C5A3),
        hairColor = Color(0xFF4E3320),
        accentColor = Color(0xFFE05A47)
    ),
    AdventureCharacter(
        id = "char_bookworm",
        label = "Lesezeit",
        bgTop = Color(0xFFF2E8CF),
        bgBottom = Color(0xFFBC9E72),
        jacketColor = Color(0xFF6A4C3C),
        hatColor = Color(0xFF3E5641),
        skinColor = Color(0xFFF5CEAF),
        hairColor = Color(0xFF5A3525),
        accentColor = Color(0xFFF4D58D)
    )
)

fun findAdventureCharacter(id: String?): AdventureCharacter? =
    adventureCharacters.firstOrNull { it.id == id }

fun isAdventureCharacterId(raw: String?): Boolean =
    raw != null && adventureCharacters.any { it.id == raw }

@Composable
fun AnimatedCharacterAvatar(
    character: AdventureCharacter,
    size: Dp = 44.dp,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    borderWidth: Dp = 1.dp,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    val phaseOffset = remember(character.id) { (character.id.hashCode() and 0xFF) / 255f }
    val bgBrush = remember(character.bgTop, character.bgBottom) {
        Brush.verticalGradient(listOf(character.bgTop, character.bgBottom))
    }
    val reusablePath = remember { Path() }
    val smilePath = remember { Path() }

    val cycle = if (animated) {
        val transition = rememberInfiniteTransition(label = "avatar_${character.id}")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cycle"
        )
        value
    } else {
        0.18f
    }

    val shifted = (cycle + phaseOffset) % 1f
    val bobFraction = if (animated) sin(shifted * 2.0 * PI).toFloat() * 0.024f else 0f
    val twinkle = if (animated) (0.5f + 0.5f * sin(shifted * 4.0 * PI).toFloat()) else 0.7f
    val eyeOpen = if (animated && shifted in 0.87f..0.95f) {
        val blinkT = (shifted - 0.87f) / 0.08f
        (1f - sin(blinkT * PI).toFloat() * 0.88f).coerceIn(0.12f, 1f)
    } else {
        1f
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(borderWidth, borderColor, CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val bobY = bobFraction * h

            drawRect(brush = bgBrush)
            drawCharacterBackdrop(character, w, h, twinkle, reusablePath)

            // Shoulders & outfit
            drawRoundRect(
                color = character.jacketColor,
                topLeft = Offset(w * 0.14f, h * 0.67f + bobY),
                size = Size(w * 0.72f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
            )
            drawCharacterOutfitAccent(character, w, h, bobY, twinkle)

            // Neck
            drawRoundRect(
                color = character.skinColor,
                topLeft = Offset(w * 0.43f, h * 0.58f + bobY),
                size = Size(w * 0.14f, h * 0.13f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )

            // Hair & face
            drawCircle(
                color = character.hairColor,
                radius = w * 0.22f,
                center = Offset(w * 0.50f, h * 0.44f + bobY)
            )
            drawCircle(
                color = character.skinColor,
                radius = w * 0.185f,
                center = Offset(w * 0.50f, h * 0.46f + bobY)
            )

            // Ears & rosy cheeks
            drawCircle(character.skinColor, radius = w * 0.042f, center = Offset(w * 0.315f, h * 0.47f + bobY))
            drawCircle(character.skinColor, radius = w * 0.042f, center = Offset(w * 0.685f, h * 0.47f + bobY))
            drawCircle(Color(0xFFE88D72).copy(alpha = 0.34f), radius = w * 0.040f, center = Offset(w * 0.39f, h * 0.51f + bobY))
            drawCircle(Color(0xFFE88D72).copy(alpha = 0.34f), radius = w * 0.040f, center = Offset(w * 0.61f, h * 0.51f + bobY))

            // Blinking eyes
            val eyeH = (h * 0.044f * eyeOpen).coerceAtLeast(h * 0.009f)
            drawRoundRect(
                color = Color(0xFF241E19),
                topLeft = Offset(w * 0.405f, h * 0.455f - eyeH / 2f + bobY),
                size = Size(w * 0.046f, eyeH),
                cornerRadius = CornerRadius(w * 0.023f, w * 0.023f)
            )
            drawRoundRect(
                color = Color(0xFF241E19),
                topLeft = Offset(w * 0.549f, h * 0.455f - eyeH / 2f + bobY),
                size = Size(w * 0.046f, eyeH),
                cornerRadius = CornerRadius(w * 0.023f, w * 0.023f)
            )

            // Friendly smile (reused Path)
            smilePath.reset()
            smilePath.moveTo(w * 0.44f, h * 0.535f + bobY)
            smilePath.quadraticTo(w * 0.50f, h * 0.585f + bobY, w * 0.56f, h * 0.535f + bobY)
            drawPath(
                path = smilePath,
                color = Color(0xFF3A241A),
                style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
            )

            drawCharacterFaceAccessory(character, w, h, bobY)
            drawCharacterHeadwear(character, w, h, bobY, reusablePath)
        }
    }
}

private fun DrawScope.drawCharacterOutfitAccent(
    character: AdventureCharacter,
    w: Float,
    h: Float,
    bobY: Float,
    twinkle: Float
) {
    when (character.id) {
        "char_hiker", "char_skier" -> {
            drawRoundRect(
                color = character.hatColor,
                topLeft = Offset(w * 0.30f, h * 0.66f + bobY),
                size = Size(w * 0.40f, h * 0.11f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawLine(
                color = Color(0xFF2B1E19).copy(alpha = 0.32f),
                start = Offset(w * 0.27f, h * 0.70f + bobY),
                end = Offset(w * 0.25f, h * 1.0f),
                strokeWidth = w * 0.055f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF2B1E19).copy(alpha = 0.32f),
                start = Offset(w * 0.73f, h * 0.70f + bobY),
                end = Offset(w * 0.75f, h * 1.0f),
                strokeWidth = w * 0.055f,
                cap = StrokeCap.Round
            )
        }
        "char_photographer" -> {
            drawRoundRect(
                color = Color(0xFF2B2723),
                topLeft = Offset(w * 0.36f, h * 0.77f + bobY),
                size = Size(w * 0.28f, h * 0.19f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawCircle(Color(0xFFDCE4E2), radius = w * 0.068f, center = Offset(w * 0.50f, h * 0.865f + bobY))
            drawCircle(Color(0xFF3E6E68), radius = w * 0.042f, center = Offset(w * 0.50f, h * 0.865f + bobY))
            drawCircle(
                color = Color.White.copy(alpha = 0.35f + 0.55f * twinkle),
                radius = w * 0.020f,
                center = Offset(w * 0.485f, h * 0.85f + bobY)
            )
        }
        "char_camper", "char_chef" -> {
            drawRoundRect(
                color = if (character.id == "char_chef") character.accentColor else Color(0xFFFFF5E6).copy(alpha = 0.85f),
                topLeft = Offset(w * 0.36f, h * 0.67f + bobY),
                size = Size(w * 0.28f, h * 0.09f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
        }
        "char_surfer", "char_sailor" -> {
            drawLine(
                color = Color.White.copy(alpha = 0.80f),
                start = Offset(w * 0.24f, h * 0.82f + bobY),
                end = Offset(w * 0.76f, h * 0.82f + bobY),
                strokeWidth = w * 0.055f,
                cap = StrokeCap.Round
            )
            if (character.id == "char_sailor") {
                drawLine(
                    color = character.accentColor,
                    start = Offset(w * 0.38f, h * 0.69f + bobY),
                    end = Offset(w * 0.62f, h * 0.69f + bobY),
                    strokeWidth = w * 0.045f,
                    cap = StrokeCap.Round
                )
            }
        }
        "char_cyclist" -> {
            drawLine(
                color = character.accentColor,
                start = Offset(w * 0.50f, h * 0.71f + bobY),
                end = Offset(w * 0.50f, h * 1.0f),
                strokeWidth = w * 0.032f
            )
        }
        "char_stargazer", "char_pilot", "char_bookworm" -> {
            drawRoundRect(
                color = character.accentColor.copy(alpha = 0.92f),
                topLeft = Offset(w * 0.29f, h * 0.66f + bobY),
                size = Size(w * 0.42f, h * 0.11f),
                cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
            )
            if (character.id == "char_pilot") {
                drawRoundRect(
                    color = character.accentColor,
                    topLeft = Offset(w * 0.56f, h * 0.73f + bobY),
                    size = Size(w * 0.11f, h * 0.20f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
            }
        }
        "char_barista" -> {
            // Cream apron straps
            drawRoundRect(
                color = character.accentColor.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.34f, h * 0.74f + bobY),
                size = Size(w * 0.32f, h * 0.32f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
        }
        "char_painter" -> {
            // Pastel paint blotches on collar
            drawCircle(Color(0xFFFFE184), radius = w * 0.032f, center = Offset(w * 0.38f, h * 0.80f + bobY))
            drawCircle(Color(0xFF9BE7C4), radius = w * 0.028f, center = Offset(w * 0.60f, h * 0.84f + bobY))
            drawCircle(Color(0xFFF69AB5), radius = w * 0.025f, center = Offset(w * 0.48f, h * 0.88f + bobY))
        }
        "char_musician" -> {
            drawCircle(
                color = character.accentColor.copy(alpha = 0.85f),
                radius = w * 0.06f,
                center = Offset(w * 0.50f, h * 0.82f + bobY),
                style = Stroke(width = w * 0.025f)
            )
        }
        "char_botanist" -> {
            drawRoundRect(
                color = character.accentColor.copy(alpha = 0.82f),
                topLeft = Offset(w * 0.35f, h * 0.74f + bobY),
                size = Size(w * 0.30f, h * 0.30f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
        }
        "char_astronaut" -> {
            // Chest control unit
            drawRoundRect(
                color = Color(0xFFCBD5E1),
                topLeft = Offset(w * 0.38f, h * 0.76f + bobY),
                size = Size(w * 0.24f, h * 0.16f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawCircle(character.accentColor, radius = w * 0.026f, center = Offset(w * 0.44f, h * 0.84f + bobY))
            drawCircle(Color(0xFFFF8FAB), radius = w * 0.022f, center = Offset(w * 0.55f, h * 0.84f + bobY))
        }
    }
}

private fun DrawScope.drawCharacterFaceAccessory(
    character: AdventureCharacter,
    w: Float,
    h: Float,
    bobY: Float
) {
    when (character.id) {
        "char_photographer", "char_bookworm" -> {
            val frameColor = if (character.id == "char_bookworm") Color(0xFF5C3A21) else Color(0xFF2B2723)
            drawCircle(frameColor, radius = w * 0.068f, center = Offset(w * 0.425f, h * 0.458f + bobY), style = Stroke(width = w * 0.02f))
            drawCircle(frameColor, radius = w * 0.068f, center = Offset(w * 0.575f, h * 0.458f + bobY), style = Stroke(width = w * 0.02f))
            drawLine(frameColor, Offset(w * 0.493f, h * 0.458f + bobY), Offset(w * 0.507f, h * 0.458f + bobY), strokeWidth = w * 0.02f)
        }
        "char_musician" -> {
            // Headphones band & ear cups
            drawArc(
                color = character.hatColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.27f, h * 0.20f + bobY),
                size = Size(w * 0.46f, h * 0.46f),
                style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = character.accentColor,
                topLeft = Offset(w * 0.24f, h * 0.40f + bobY),
                size = Size(w * 0.08f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = character.accentColor,
                topLeft = Offset(w * 0.68f, h * 0.40f + bobY),
                size = Size(w * 0.08f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
        }
        "char_astronaut" -> {
            // Translucent glass helmet ring around head
            drawCircle(
                color = Color.White.copy(alpha = 0.78f),
                radius = w * 0.27f,
                center = Offset(w * 0.50f, h * 0.455f + bobY),
                style = Stroke(width = w * 0.032f)
            )
            drawCircle(
                color = character.accentColor.copy(alpha = 0.10f),
                radius = w * 0.255f,
                center = Offset(w * 0.50f, h * 0.455f + bobY)
            )
        }
    }
}

private fun DrawScope.drawCharacterBackdrop(
    character: AdventureCharacter,
    w: Float,
    h: Float,
    twinkle: Float,
    path: Path
) {
    when (character.id) {
        "char_hiker", "char_skier" -> {
            drawCircle(
                color = character.accentColor.copy(alpha = 0.5f + 0.3f * twinkle),
                radius = w * 0.13f,
                center = Offset(w * 0.78f, h * 0.24f)
            )
            path.reset()
            path.moveTo(0f, h * 0.78f)
            path.lineTo(w * 0.24f, h * 0.50f)
            path.lineTo(w * 0.46f, h * 0.72f)
            path.lineTo(w * 0.76f, h * 0.45f)
            path.lineTo(w, h * 0.75f)
            path.lineTo(w, h)
            path.lineTo(0f, h)
            path.close()
            drawPath(
                path,
                color = if (character.id == "char_skier") Color.White.copy(alpha = 0.52f)
                else Color(0xFF7A3B31).copy(alpha = 0.28f)
            )
        }
        "char_photographer", "char_bookworm" -> {
            drawCircle(
                color = Color.White.copy(alpha = 0.24f + 0.14f * twinkle),
                radius = w * 0.30f,
                center = Offset(w * 0.22f, h * 0.22f)
            )
        }
        "char_camper" -> {
            drawCircle(character.accentColor.copy(alpha = 0.45f + 0.45f * twinkle), w * 0.026f, Offset(w * 0.22f, h * (0.34f - 0.10f * twinkle)))
            drawCircle(character.accentColor.copy(alpha = 0.35f + 0.45f * (1f - twinkle)), w * 0.020f, Offset(w * 0.80f, h * (0.28f - 0.08f * (1f - twinkle))))
        }
        "char_surfer", "char_sailor" -> {
            drawCircle(Color(0xFFFFF6D6).copy(alpha = 0.72f), w * 0.11f, Offset(w * 0.20f, h * 0.22f))
            val waveY = h * 0.64f + sin(twinkle * PI).toFloat() * h * 0.024f
            path.reset()
            path.moveTo(0f, waveY)
            path.quadraticTo(w * 0.25f, waveY - h * 0.05f, w * 0.50f, waveY)
            path.quadraticTo(w * 0.75f, waveY + h * 0.05f, w, waveY)
            path.lineTo(w, h)
            path.lineTo(0f, h)
            path.close()
            drawPath(path, color = Color.White.copy(alpha = 0.22f))
        }
        "char_cyclist", "char_pilot" -> {
            val shift = (twinkle - 0.5f) * w * 0.09f
            drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.08f + shift, h * 0.28f), Offset(w * 0.28f + shift, h * 0.28f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.42f), Offset(w * 0.72f - shift, h * 0.22f), Offset(w * 0.90f - shift, h * 0.22f), strokeWidth = w * 0.026f, cap = StrokeCap.Round)
        }
        "char_stargazer" -> {
            drawCircle(character.accentColor.copy(alpha = 0.35f + 0.65f * twinkle), w * 0.026f, Offset(w * 0.20f, h * 0.22f))
            drawCircle(character.accentColor.copy(alpha = 0.35f + 0.65f * (1f - twinkle)), w * 0.022f, Offset(w * 0.80f, h * 0.18f))
            drawCircle(Color.White.copy(alpha = 0.55f + 0.4f * twinkle), w * 0.016f, Offset(w * 0.72f, h * 0.36f))
        }
        "char_barista", "char_chef" -> {
            // Soft rising steam curls
            val rise = twinkle * h * 0.06f
            drawCircle(Color.White.copy(alpha = 0.35f * (1f - twinkle)), w * 0.055f, Offset(w * 0.22f, h * 0.34f - rise))
            drawCircle(Color.White.copy(alpha = 0.32f * twinkle), w * 0.045f, Offset(w * 0.78f, h * 0.30f - rise * 0.6f))
        }
        "char_painter" -> {
            drawCircle(Color(0xFFFFE184).copy(alpha = 0.65f), w * 0.07f, Offset(w * 0.18f, h * 0.26f))
            drawCircle(Color(0xFF9BE7C4).copy(alpha = 0.55f), w * 0.05f, Offset(w * 0.82f, h * 0.24f))
        }
        "char_musician" -> {
            drawCircle(
                color = character.accentColor.copy(alpha = 0.16f + 0.18f * twinkle),
                radius = w * (0.36f + 0.05f * twinkle),
                center = Offset(w * 0.50f, h * 0.46f),
                style = Stroke(width = w * 0.018f)
            )
        }
        "char_botanist" -> {
            drawCircle(Color.White.copy(alpha = 0.45f), w * 0.045f, Offset(w * 0.20f, h * 0.26f))
            drawCircle(character.accentColor.copy(alpha = 0.58f), w * 0.055f, Offset(w * 0.80f, h * 0.28f))
        }
        "char_astronaut" -> {
            val angle = twinkle * 2.0 * PI
            val ox = w * 0.50f + cos(angle).toFloat() * w * 0.36f
            val oy = h * 0.28f + sin(angle).toFloat() * h * 0.10f
            drawCircle(Color.White.copy(alpha = 0.65f), w * 0.018f, Offset(w * 0.22f, h * 0.20f))
            drawCircle(character.accentColor.copy(alpha = 0.90f), w * 0.030f, Offset(ox, oy))
        }
    }
}

private fun DrawScope.drawCharacterHeadwear(
    character: AdventureCharacter,
    w: Float,
    h: Float,
    bobY: Float,
    path: Path
) {
    when (character.id) {
        "char_hiker" -> {
            drawCircle(character.hatColor, w * 0.20f, Offset(w * 0.50f, h * 0.33f + bobY))
            drawRoundRect(
                color = character.hatColor.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.295f, h * 0.31f + bobY),
                size = Size(w * 0.41f, h * 0.085f),
                cornerRadius = CornerRadius(w * 0.042f, w * 0.042f)
            )
            drawCircle(character.accentColor, w * 0.055f, Offset(w * 0.50f, h * 0.13f + bobY))
        }
        "char_skier" -> {
            drawCircle(character.hatColor, w * 0.20f, Offset(w * 0.50f, h * 0.33f + bobY))
            drawCircle(Color.White, w * 0.055f, Offset(w * 0.50f, h * 0.13f + bobY))
            // Sleek ski goggles resting on brow
            drawRoundRect(
                color = Color(0xFF1F2A33),
                topLeft = Offset(w * 0.32f, h * 0.315f + bobY),
                size = Size(w * 0.36f, h * 0.085f),
                cornerRadius = CornerRadius(w * 0.042f, w * 0.042f)
            )
            drawRoundRect(
                color = Color(0xFF6AD5F2).copy(alpha = 0.85f),
                topLeft = Offset(w * 0.34f, h * 0.33f + bobY),
                size = Size(w * 0.32f, h * 0.055f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
        }
        "char_camper", "char_botanist" -> {
            drawRoundRect(
                color = character.hatColor,
                topLeft = Offset(w * 0.32f, h * 0.21f + bobY),
                size = Size(w * 0.36f, h * 0.16f),
                cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
            )
            drawRoundRect(
                color = character.hatColor.copy(alpha = 0.88f),
                topLeft = Offset(w * 0.22f, h * 0.32f + bobY),
                size = Size(w * 0.56f, h * 0.065f),
                cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
            )
        }
        "char_surfer" -> {
            drawRoundRect(
                color = character.hatColor,
                topLeft = Offset(w * 0.29f, h * 0.29f + bobY),
                size = Size(w * 0.42f, h * 0.075f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
        }
        "char_cyclist" -> {
            path.reset()
            path.moveTo(w * 0.29f, h * 0.37f + bobY)
            path.quadraticTo(w * 0.50f, h * 0.10f + bobY, w * 0.72f, h * 0.37f + bobY)
            path.close()
            drawPath(path, color = character.hatColor)
            drawLine(character.accentColor.copy(alpha = 0.7f), Offset(w * 0.42f, h * 0.26f + bobY), Offset(w * 0.52f, h * 0.22f + bobY), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
        }
        "char_stargazer" -> {
            drawCircle(character.hatColor, w * 0.195f, Offset(w * 0.50f, h * 0.34f + bobY))
            drawCircle(character.accentColor, w * 0.032f, Offset(w * 0.59f, h * 0.26f + bobY))
        }
        "char_barista" -> {
            drawRoundRect(
                color = character.hatColor,
                topLeft = Offset(w * 0.31f, h * 0.26f + bobY),
                size = Size(w * 0.38f, h * 0.11f),
                cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
            )
        }
        "char_pilot" -> {
            // Aviator cap + brass goggles
            drawCircle(character.hatColor, w * 0.205f, Offset(w * 0.50f, h * 0.34f + bobY))
            drawCircle(Color(0xFFD9A648), w * 0.055f, Offset(w * 0.42f, h * 0.31f + bobY))
            drawCircle(Color(0xFFD9A648), w * 0.055f, Offset(w * 0.58f, h * 0.31f + bobY))
            drawCircle(Color(0xFF9CDDF2), w * 0.035f, Offset(w * 0.42f, h * 0.31f + bobY))
            drawCircle(Color(0xFF9CDDF2), w * 0.035f, Offset(w * 0.58f, h * 0.31f + bobY))
        }
        "char_painter" -> {
            // Tilted beret
            drawOval(
                color = character.hatColor,
                topLeft = Offset(w * 0.27f, h * 0.20f + bobY),
                size = Size(w * 0.46f, h * 0.19f)
            )
            drawCircle(character.hatColor, w * 0.03f, Offset(w * 0.52f, h * 0.19f + bobY))
        }
        "char_chef" -> {
            drawCircle(character.hatColor, w * 0.11f, Offset(w * 0.39f, h * 0.22f + bobY))
            drawCircle(character.hatColor, w * 0.125f, Offset(w * 0.50f, h * 0.19f + bobY))
            drawCircle(character.hatColor, w * 0.11f, Offset(w * 0.61f, h * 0.22f + bobY))
            drawRoundRect(
                color = character.hatColor,
                topLeft = Offset(w * 0.32f, h * 0.26f + bobY),
                size = Size(w * 0.36f, h * 0.11f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
        }
        "char_sailor" -> {
            drawRoundRect(
                color = character.hatColor,
                topLeft = Offset(w * 0.31f, h * 0.24f + bobY),
                size = Size(w * 0.38f, h * 0.11f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                color = character.jacketColor,
                topLeft = Offset(w * 0.30f, h * 0.315f + bobY),
                size = Size(w * 0.40f, h * 0.045f),
                cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
            )
        }
    }
}
