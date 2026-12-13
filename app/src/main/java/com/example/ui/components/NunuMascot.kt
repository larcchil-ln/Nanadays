package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BabyBlue
import com.example.ui.theme.ButterCream
import com.example.ui.theme.CottonPink
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmCocoa

enum class NunuMood {
    HAPPY,
    CHEER,
    COZY,
    FOCUS,
    EMPTY
}

/**
 * Nunu — Maskot awan kawaii khas NanaDay yang digambar tajam secara vektor di atas Canvas
 * dan beradaptasi lembut dengan palet tema aktif.
 */
@Composable
fun NunuMascot(
    mood: NunuMood = NunuMood.HAPPY,
    size: Dp = 88.dp,
    animateFloat: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    val transition = rememberInfiniteTransition(label = "nunuFloat")
    val bobOffset by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nunuBob"
    )

    val outlineColor = if (palette.isDarkByDefault) Color(0xFFCEC2E8) else WarmCocoa
    val cloudTop = if (palette.isDarkByDefault) Color(0xFFF3EEFC) else Color(0xFFFFFFFF)
    val cloudBottom = if (palette.isDarkByDefault) Color(0xFFDCD3F2) else palette.tagBlue.copy(alpha = 0.25f)
    val blushColor = CottonPink.copy(alpha = 0.95f)
    val sparkleColor = if (palette.isDarkByDefault) ButterCream else palette.primary

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                if (animateFloat) translationY = bobOffset
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.55f

        // Soft ambient pastel aura behind Nunu
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primaryContainer.copy(alpha = 0.55f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(cx, cy)
        )

        // Subtle shadow puddle beneath Nunu
        drawOval(
            color = outlineColor.copy(alpha = 0.14f),
            topLeft = Offset(w * 0.24f, h * 0.82f),
            size = Size(w * 0.52f, h * 0.09f)
        )

        // Fluffy cloud body composed of 5 overlapping lobes + rounded base
        val strokeW = (w * 0.032f).coerceAtLeast(2.2f)
        val lobes = listOf(
            Triple(cx - w * 0.21f, cy + h * 0.04f, w * 0.17f),
            Triple(cx + w * 0.21f, cy + h * 0.04f, w * 0.17f),
            Triple(cx - w * 0.12f, cy - h * 0.09f, w * 0.19f),
            Triple(cx + w * 0.11f, cy - h * 0.10f, w * 0.18f),
            Triple(cx, cy - h * 0.15f, w * 0.21f)
        )

        // Outer border pass
        lobes.forEach { (lx, ly, r) ->
            drawCircle(color = outlineColor, radius = r + strokeW, center = Offset(lx, ly))
        }
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(cx - w * 0.30f - strokeW, cy - h * 0.02f),
            size = Size(w * 0.60f + strokeW * 2f, h * 0.25f + strokeW),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        // Inner cloud fill pass
        val cloudBrush = Brush.verticalGradient(
            colors = listOf(cloudTop, cloudBottom.copy(alpha = 0.9f)),
            startY = cy - h * 0.35f,
            endY = cy + h * 0.24f
        )
        lobes.forEach { (lx, ly, r) ->
            drawCircle(brush = cloudBrush, radius = r, center = Offset(lx, ly))
        }
        drawRoundRect(
            brush = cloudBrush,
            topLeft = Offset(cx - w * 0.30f, cy - h * 0.02f),
            size = Size(w * 0.60f, h * 0.25f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f)
        )

        // Cute ribbon / star clip on Nunu's head for Kawaii character
        drawTinyStar(
            center = Offset(cx + w * 0.17f, cy - h * 0.22f),
            outerRadius = w * 0.065f,
            color = ButterCream
        )
        drawCircle(
            color = palette.primary,
            radius = w * 0.024f,
            center = Offset(cx + w * 0.17f, cy - h * 0.22f)
        )

        // Rosy Cotton Pink cheeks
        drawOval(
            color = blushColor,
            topLeft = Offset(cx - w * 0.19f, cy + h * 0.03f),
            size = Size(w * 0.10f, h * 0.06f)
        )
        drawOval(
            color = blushColor,
            topLeft = Offset(cx + w * 0.09f, cy + h * 0.03f),
            size = Size(w * 0.10f, h * 0.06f)
        )

        // Expressive eyes & mouth based on mood
        val eyeY = cy - h * 0.01f
        val leftEyeX = cx - w * 0.09f
        val rightEyeX = cx + w * 0.09f
        when (mood) {
            NunuMood.CHEER -> {
                // Happy upward curved arcs ^ ^
                drawArc(
                    color = outlineColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(leftEyeX - w * 0.04f, eyeY - h * 0.02f),
                    size = Size(w * 0.08f, h * 0.06f),
                    style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = outlineColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(rightEyeX - w * 0.04f, eyeY - h * 0.02f),
                    size = Size(w * 0.08f, h * 0.06f),
                    style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
                )
            }
            NunuMood.COZY -> {
                // Calm resting arcs
                drawArc(
                    color = outlineColor,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(leftEyeX - w * 0.04f, eyeY - h * 0.02f),
                    size = Size(w * 0.08f, h * 0.05f),
                    style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = outlineColor,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(rightEyeX - w * 0.04f, eyeY - h * 0.02f),
                    size = Size(w * 0.08f, h * 0.05f),
                    style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
                )
            }
            else -> {
                // Sparkly dark round eyes with white catchlights
                val eyeR = w * 0.036f
                drawCircle(color = outlineColor, radius = eyeR, center = Offset(leftEyeX, eyeY))
                drawCircle(color = outlineColor, radius = eyeR, center = Offset(rightEyeX, eyeY))
                drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(leftEyeX - eyeR * 0.25f, eyeY - eyeR * 0.25f))
                drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(rightEyeX - eyeR * 0.25f, eyeY - eyeR * 0.25f))
            }
        }

        // Tiny cute "w" or smiling mouth
        val mouthPath = Path().apply {
            val my = cy + h * 0.045f
            if (mood == NunuMood.EMPTY) {
                moveTo(cx - w * 0.03f, my + h * 0.01f)
                quadraticTo(cx, my - h * 0.01f, cx + w * 0.03f, my + h * 0.01f)
            } else {
                moveTo(cx - w * 0.045f, my)
                quadraticTo(cx - w * 0.02f, my + h * 0.035f, cx, my + h * 0.006f)
                quadraticTo(cx + w * 0.02f, my + h * 0.035f, cx + w * 0.045f, my)
            }
        }
        drawPath(
            path = mouthPath,
            color = outlineColor,
            style = Stroke(width = strokeW * 0.82f, cap = StrokeCap.Round)
        )

        // Mood props & floating sparkles
        when (mood) {
            NunuMood.HAPPY -> {
                drawTinyStar(Offset(w * 0.14f, h * 0.22f), w * 0.042f, sparkleColor)
                drawTinyStar(Offset(w * 0.86f, h * 0.34f), w * 0.035f, SoftLavender)
            }
            NunuMood.CHEER -> {
                drawTinyStar(Offset(w * 0.14f, h * 0.18f), w * 0.055f, ButterCream)
                drawTinyStar(Offset(w * 0.86f, h * 0.20f), w * 0.050f, CottonPink)
                drawCircle(color = BabyBlue, radius = w * 0.026f, center = Offset(w * 0.18f, h * 0.72f))
                drawCircle(color = palette.primary, radius = w * 0.024f, center = Offset(w * 0.84f, h * 0.70f))
            }
            NunuMood.FOCUS -> {
                // Cute mini spectacles rim over Nunu's eyes
                drawCircle(
                    color = palette.primary,
                    radius = w * 0.072f,
                    center = Offset(leftEyeX, eyeY),
                    style = Stroke(width = strokeW * 0.65f)
                )
                drawCircle(
                    color = palette.primary,
                    radius = w * 0.072f,
                    center = Offset(rightEyeX, eyeY),
                    style = Stroke(width = strokeW * 0.65f)
                )
                drawLine(
                    color = palette.primary,
                    start = Offset(leftEyeX + w * 0.072f, eyeY),
                    end = Offset(rightEyeX - w * 0.072f, eyeY),
                    strokeWidth = strokeW * 0.65f
                )
            }
            NunuMood.COZY -> {
                drawCircle(color = SoftLavender, radius = w * 0.028f, center = Offset(w * 0.82f, h * 0.25f))
            }
            NunuMood.EMPTY -> {
                drawTinyStar(Offset(w * 0.82f, h * 0.24f), w * 0.038f, palette.primary.copy(alpha = 0.7f))
            }
        }
    }
}

private fun DrawScope.drawTinyStar(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val path = Path().apply {
        val inner = outerRadius * 0.36f
        moveTo(center.x, center.y - outerRadius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + outerRadius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + outerRadius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - outerRadius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
