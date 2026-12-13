package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNanaPalette

enum class NanaIconKind {
    HOME,
    PLANNER,
    HABITS,
    PROFILE,
    BELL,
    JOURNAL,
    NOTES,
    GOALS,
    EXPLORE,
    TASK,
    SCHEDULE,
    SPARKLE,
    THEME,
    INSIGHTS,
    FOCUS,
    ADD,
    THEME_DREAM,
    THEME_MINIMAL,
    THEME_JOURNAL,
    THEME_GLASS,
    THEME_MIDNIGHT
}

@Composable
fun NanaSvgIcon(
    kind: NanaIconKind,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color? = null,
    accentFill: Color? = null,
    filled: Boolean = true
) {
    val palette = LocalNanaPalette.current
    val strokeColor = tint ?: palette.onBackground
    val fillColor = accentFill ?: when (kind) {
        NanaIconKind.HOME, NanaIconKind.JOURNAL, NanaIconKind.TASK -> palette.tagPink
        NanaIconKind.PLANNER, NanaIconKind.SCHEDULE -> palette.tagPeach
        NanaIconKind.HABITS, NanaIconKind.GOALS -> palette.tagSage
        NanaIconKind.NOTES, NanaIconKind.THEME_JOURNAL -> palette.tagCream
        NanaIconKind.PROFILE, NanaIconKind.EXPLORE, NanaIconKind.THEME, NanaIconKind.THEME_GLASS -> palette.tagLavender
        NanaIconKind.INSIGHTS, NanaIconKind.FOCUS, NanaIconKind.THEME_MINIMAL -> palette.tagBlue
        NanaIconKind.BELL, NanaIconKind.SPARKLE, NanaIconKind.ADD, NanaIconKind.THEME_DREAM -> palette.primaryContainer
        NanaIconKind.THEME_MIDNIGHT -> palette.primaryContainer
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.082f).coerceAtLeast(1.6f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val softFill = if (filled) fillColor.copy(alpha = 0.78f) else fillColor.copy(alpha = 0.25f)

        when (kind) {
            NanaIconKind.HOME -> drawHomeSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.PLANNER -> drawPlannerSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.HABITS -> drawHabitsSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.PROFILE -> drawProfileSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.BELL -> drawBellSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.JOURNAL -> drawJournalSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.NOTES -> drawNotesSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.GOALS -> drawGoalsSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.EXPLORE -> drawExploreSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.TASK -> drawTaskSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.SCHEDULE -> drawScheduleSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.SPARKLE -> drawSparkleSvg(w, h, fillColor, strokeColor, stroke)
            NanaIconKind.THEME -> drawThemeSvg(w, h, softFill, strokeColor, stroke, palette.tagPink, palette.tagBlue, palette.tagCream)
            NanaIconKind.INSIGHTS -> drawInsightsSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.FOCUS -> drawFocusSvg(w, h, softFill, strokeColor, stroke, palette.primary)
            NanaIconKind.ADD -> drawAddSparkleSvg(w, h, strokeColor, stroke)
            NanaIconKind.THEME_DREAM -> drawSparkleSvg(w, h, palette.tagPink, strokeColor, stroke)
            NanaIconKind.THEME_MINIMAL -> drawMinimalLeafSvg(w, h, palette.tagSage, strokeColor, stroke)
            NanaIconKind.THEME_JOURNAL -> drawJournalSvg(w, h, palette.tagCream, strokeColor, stroke, palette.primary)
            NanaIconKind.THEME_GLASS -> drawGlassBubbleSvg(w, h, palette.tagBlue, palette.tagPink, strokeColor, stroke)
            NanaIconKind.THEME_MIDNIGHT -> drawMoonStarSvg(w, h, palette.tagLavender, strokeColor, stroke)
        }
    }
}

private fun DrawScope.drawHomeSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    val body = Path().apply {
        moveTo(w * 0.16f, h * 0.48f)
        lineTo(w * 0.50f, h * 0.16f)
        lineTo(w * 0.84f, h * 0.48f)
        lineTo(w * 0.80f, h * 0.84f)
        lineTo(w * 0.20f, h * 0.84f)
        close()
    }
    drawPath(body, color = fill, style = Fill)
    val roof = Path().apply {
        moveTo(w * 0.11f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.15f)
        lineTo(w * 0.89f, h * 0.50f)
    }
    drawPath(roof, color = strokeColor, style = stroke)
    drawRoundRect(
        color = strokeColor,
        topLeft = Offset(w * 0.21f, h * 0.46f),
        size = Size(w * 0.58f, h * 0.38f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        style = stroke
    )
    // Cute rounded door with heart dot
    drawRoundRect(
        color = accent.copy(alpha = 0.85f),
        topLeft = Offset(w * 0.40f, h * 0.58f),
        size = Size(w * 0.20f, h * 0.26f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )
    drawCircle(color = Color.White, radius = w * 0.03f, center = Offset(w * 0.50f, h * 0.68f))
}

private fun DrawScope.drawPlannerSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.15f, h * 0.22f),
        size = Size(w * 0.70f, h * 0.64f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.45f),
        topLeft = Offset(w * 0.15f, h * 0.22f),
        size = Size(w * 0.70f, h * 0.20f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
    )
    drawRoundRect(
        color = strokeColor,
        topLeft = Offset(w * 0.15f, h * 0.22f),
        size = Size(w * 0.70f, h * 0.64f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = stroke
    )
    // Binding rings
    drawLine(strokeColor, Offset(w * 0.34f, h * 0.13f), Offset(w * 0.34f, h * 0.27f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(strokeColor, Offset(w * 0.66f, h * 0.13f), Offset(w * 0.66f, h * 0.27f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(strokeColor, Offset(w * 0.18f, h * 0.42f), Offset(w * 0.82f, h * 0.42f), strokeWidth = stroke.width * 0.85f)
    // Cute dots inside calendar
    drawCircle(accent, w * 0.055f, Offset(w * 0.35f, h * 0.58f))
    drawCircle(strokeColor.copy(alpha = 0.45f), w * 0.045f, Offset(w * 0.52f, h * 0.58f))
    drawCircle(strokeColor.copy(alpha = 0.45f), w * 0.045f, Offset(w * 0.67f, h * 0.58f))
    drawCircle(strokeColor.copy(alpha = 0.45f), w * 0.045f, Offset(w * 0.35f, h * 0.73f))
    drawCircle(accent, w * 0.055f, Offset(w * 0.52f, h * 0.73f))
}

private fun DrawScope.drawHabitsSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    // Stem
    drawLine(strokeColor, Offset(w * 0.50f, h * 0.86f), Offset(w * 0.50f, h * 0.42f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    // Left leaf
    val leftLeaf = Path().apply {
        moveTo(w * 0.50f, h * 0.62f)
        cubicTo(w * 0.20f, h * 0.62f, w * 0.16f, h * 0.32f, w * 0.48f, h * 0.42f)
        close()
    }
    drawPath(leftLeaf, fill, style = Fill)
    drawPath(leftLeaf, strokeColor, style = stroke)
    // Right leaf
    val rightLeaf = Path().apply {
        moveTo(w * 0.50f, h * 0.54f)
        cubicTo(w * 0.80f, h * 0.54f, w * 0.84f, h * 0.24f, w * 0.52f, h * 0.34f)
        close()
    }
    drawPath(rightLeaf, fill, style = Fill)
    drawPath(rightLeaf, strokeColor, style = stroke)
    // Sparkle blossom top
    drawCircle(accent, w * 0.07f, Offset(w * 0.50f, h * 0.21f))
}

private fun DrawScope.drawProfileSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawCircle(fill, w * 0.19f, Offset(w * 0.50f, h * 0.33f))
    drawCircle(strokeColor, w * 0.19f, Offset(w * 0.50f, h * 0.33f), style = stroke)
    val shoulders = Path().apply {
        moveTo(w * 0.20f, h * 0.82f)
        cubicTo(w * 0.20f, h * 0.58f, w * 0.80f, h * 0.58f, w * 0.80f, h * 0.82f)
        close()
    }
    drawPath(shoulders, fill, style = Fill)
    drawPath(shoulders, strokeColor, style = stroke)
    drawCircle(accent, w * 0.055f, Offset(w * 0.78f, h * 0.24f))
}

private fun DrawScope.drawBellSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    val bell = Path().apply {
        moveTo(w * 0.22f, h * 0.70f)
        cubicTo(w * 0.24f, h * 0.32f, w * 0.34f, h * 0.22f, w * 0.50f, h * 0.22f)
        cubicTo(w * 0.66f, h * 0.22f, w * 0.76f, h * 0.32f, w * 0.78f, h * 0.70f)
        lineTo(w * 0.85f, h * 0.76f)
        lineTo(w * 0.15f, h * 0.76f)
        close()
    }
    drawPath(bell, fill, style = Fill)
    drawPath(bell, strokeColor, style = stroke)
    drawCircle(accent, w * 0.075f, Offset(w * 0.50f, h * 0.82f))
    drawCircle(accent, w * 0.045f, Offset(w * 0.50f, h * 0.15f))
    // Cute chime arcs
    drawArc(accent, -40f, 55f, false, Offset(w * 0.68f, h * 0.18f), Size(w * 0.18f, h * 0.18f), style = stroke)
}

private fun DrawScope.drawJournalSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.22f, h * 0.16f),
        size = Size(w * 0.60f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
    )
    drawRoundRect(
        color = strokeColor,
        topLeft = Offset(w * 0.22f, h * 0.16f),
        size = Size(w * 0.60f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
        style = stroke
    )
    // Spine line + bookmark ribbon
    drawLine(strokeColor, Offset(w * 0.34f, h * 0.17f), Offset(w * 0.34f, h * 0.83f), strokeWidth = stroke.width * 0.9f)
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.54f, h * 0.16f),
        size = Size(w * 0.12f, h * 0.22f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    // Heart emblem on cover
    drawCircle(accent.copy(alpha = 0.9f), w * 0.06f, Offset(w * 0.55f, h * 0.57f))
    drawCircle(accent.copy(alpha = 0.9f), w * 0.06f, Offset(w * 0.63f, h * 0.57f))
}

private fun DrawScope.drawNotesSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    val pad = Path().apply {
        moveTo(w * 0.20f, h * 0.16f)
        lineTo(w * 0.80f, h * 0.16f)
        lineTo(w * 0.80f, h * 0.66f)
        lineTo(w * 0.62f, h * 0.84f)
        lineTo(w * 0.20f, h * 0.84f)
        close()
    }
    drawPath(pad, fill, style = Fill)
    drawPath(pad, strokeColor, style = stroke)
    // Folded corner
    drawLine(strokeColor, Offset(w * 0.62f, h * 0.84f), Offset(w * 0.62f, h * 0.66f), strokeWidth = stroke.width * 0.85f)
    drawLine(strokeColor, Offset(w * 0.62f, h * 0.66f), Offset(w * 0.80f, h * 0.66f), strokeWidth = stroke.width * 0.85f)
    // Cute ruled lines
    drawLine(accent, Offset(w * 0.32f, h * 0.36f), Offset(w * 0.66f, h * 0.36f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(strokeColor.copy(alpha = 0.6f), Offset(w * 0.32f, h * 0.50f), Offset(w * 0.66f, h * 0.50f), strokeWidth = stroke.width * 0.85f, cap = StrokeCap.Round)
    drawLine(strokeColor.copy(alpha = 0.6f), Offset(w * 0.32f, h * 0.63f), Offset(w * 0.52f, h * 0.63f), strokeWidth = stroke.width * 0.85f, cap = StrokeCap.Round)
}

private fun DrawScope.drawGoalsSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawCircle(fill, w * 0.33f, Offset(w * 0.50f, h * 0.52f))
    drawCircle(strokeColor, w * 0.33f, Offset(w * 0.50f, h * 0.52f), style = stroke)
    drawCircle(Color.White.copy(alpha = 0.8f), w * 0.19f, Offset(w * 0.50f, h * 0.52f))
    drawCircle(accent, w * 0.10f, Offset(w * 0.50f, h * 0.52f))
    // Cute arrow dart
    drawLine(strokeColor, Offset(w * 0.52f, h * 0.50f), Offset(w * 0.84f, h * 0.18f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawCircle(accent, w * 0.055f, Offset(w * 0.84f, h * 0.18f))
}

private fun DrawScope.drawExploreSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawCircle(fill, w * 0.34f, Offset(w * 0.50f, h * 0.50f))
    drawCircle(strokeColor, w * 0.34f, Offset(w * 0.50f, h * 0.50f), style = stroke)
    val diamond = Path().apply {
        moveTo(w * 0.64f, h * 0.34f)
        lineTo(w * 0.54f, h * 0.56f)
        lineTo(w * 0.36f, h * 0.66f)
        lineTo(w * 0.46f, h * 0.44f)
        close()
    }
    drawPath(diamond, accent, style = Fill)
    drawCircle(Color.White, w * 0.04f, Offset(w * 0.50f, h * 0.50f))
}

private fun DrawScope.drawTaskSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawRoundRect(
        color = fill,
        topLeft = Offset(w * 0.16f, h * 0.16f),
        size = Size(w * 0.68f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
    )
    drawRoundRect(
        color = strokeColor,
        topLeft = Offset(w * 0.16f, h * 0.16f),
        size = Size(w * 0.68f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
        style = stroke
    )
    val check = Path().apply {
        moveTo(w * 0.33f, h * 0.51f)
        lineTo(w * 0.46f, h * 0.64f)
        lineTo(w * 0.68f, h * 0.37f)
    }
    drawPath(check, accent, style = Stroke(width = stroke.width * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawScheduleSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawCircle(fill, w * 0.34f, Offset(w * 0.50f, h * 0.52f))
    drawCircle(strokeColor, w * 0.34f, Offset(w * 0.50f, h * 0.52f), style = stroke)
    // Cute alarm ears
    drawLine(strokeColor, Offset(w * 0.22f, h * 0.24f), Offset(w * 0.32f, h * 0.16f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(strokeColor, Offset(w * 0.78f, h * 0.24f), Offset(w * 0.68f, h * 0.16f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    // Hands
    drawLine(strokeColor, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.50f, h * 0.34f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(accent, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.64f, h * 0.58f), strokeWidth = stroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawSparkleSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke) {
    val star = Path().apply {
        moveTo(w * 0.48f, h * 0.12f)
        quadraticTo(w * 0.52f, h * 0.46f, w * 0.86f, h * 0.50f)
        quadraticTo(w * 0.52f, h * 0.54f, w * 0.48f, h * 0.88f)
        quadraticTo(w * 0.44f, h * 0.54f, w * 0.10f, h * 0.50f)
        quadraticTo(w * 0.44f, h * 0.46f, w * 0.48f, h * 0.12f)
        close()
    }
    drawPath(star, fill, style = Fill)
    drawPath(star, strokeColor, style = stroke)
    drawCircle(fill, w * 0.06f, Offset(w * 0.80f, h * 0.22f))
}

private fun DrawScope.drawThemeSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, d1: Color, d2: Color, d3: Color) {
    drawCircle(fill, w * 0.35f, Offset(w * 0.50f, h * 0.50f))
    drawCircle(strokeColor, w * 0.35f, Offset(w * 0.50f, h * 0.50f), style = stroke)
    drawCircle(d1, w * 0.08f, Offset(w * 0.37f, h * 0.42f))
    drawCircle(d2, w * 0.08f, Offset(w * 0.56f, h * 0.35f))
    drawCircle(d3, w * 0.08f, Offset(w * 0.64f, h * 0.55f))
    drawCircle(Color.White, w * 0.065f, Offset(w * 0.44f, h * 0.64f))
}

private fun DrawScope.drawInsightsSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawRoundRect(fill, Offset(w * 0.18f, h * 0.52f), Size(w * 0.16f, h * 0.30f), CornerRadius(w * 0.06f, w * 0.06f))
    drawRoundRect(accent.copy(alpha = 0.7f), Offset(w * 0.42f, h * 0.34f), Size(w * 0.16f, h * 0.48f), CornerRadius(w * 0.06f, w * 0.06f))
    drawRoundRect(fill, Offset(w * 0.66f, h * 0.22f), Size(w * 0.16f, h * 0.60f), CornerRadius(w * 0.06f, w * 0.06f))
    drawRoundRect(strokeColor, Offset(w * 0.18f, h * 0.52f), Size(w * 0.16f, h * 0.30f), CornerRadius(w * 0.06f, w * 0.06f), style = stroke)
    drawRoundRect(strokeColor, Offset(w * 0.42f, h * 0.34f), Size(w * 0.16f, h * 0.48f), CornerRadius(w * 0.06f, w * 0.06f), style = stroke)
    drawRoundRect(strokeColor, Offset(w * 0.66f, h * 0.22f), Size(w * 0.16f, h * 0.60f), CornerRadius(w * 0.06f, w * 0.06f), style = stroke)
}

private fun DrawScope.drawFocusSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke, accent: Color) {
    drawCircle(fill, w * 0.32f, Offset(w * 0.50f, h * 0.54f))
    drawCircle(strokeColor, w * 0.32f, Offset(w * 0.50f, h * 0.54f), style = stroke)
    drawLine(strokeColor, Offset(w * 0.40f, h * 0.14f), Offset(w * 0.60f, h * 0.14f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(accent, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.50f, h * 0.35f), strokeWidth = stroke.width * 1.1f, cap = StrokeCap.Round)
    drawCircle(accent, w * 0.055f, Offset(w * 0.50f, h * 0.54f))
}

private fun DrawScope.drawAddSparkleSvg(w: Float, h: Float, strokeColor: Color, stroke: Stroke) {
    drawLine(strokeColor, Offset(w * 0.50f, h * 0.24f), Offset(w * 0.50f, h * 0.76f), strokeWidth = stroke.width * 1.2f, cap = StrokeCap.Round)
    drawLine(strokeColor, Offset(w * 0.24f, h * 0.50f), Offset(w * 0.76f, h * 0.50f), strokeWidth = stroke.width * 1.2f, cap = StrokeCap.Round)
    drawCircle(strokeColor.copy(alpha = 0.85f), w * 0.05f, Offset(w * 0.78f, h * 0.22f))
}

private fun DrawScope.drawMinimalLeafSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke) {
    val leaf = Path().apply {
        moveTo(w * 0.24f, h * 0.76f)
        cubicTo(w * 0.22f, h * 0.26f, w * 0.60f, h * 0.18f, w * 0.78f, h * 0.22f)
        cubicTo(w * 0.80f, h * 0.56f, w * 0.64f, h * 0.78f, w * 0.24f, h * 0.76f)
        close()
    }
    drawPath(leaf, fill, style = Fill)
    drawPath(leaf, strokeColor, style = stroke)
    drawLine(strokeColor, Offset(w * 0.24f, h * 0.76f), Offset(w * 0.66f, h * 0.34f), strokeWidth = stroke.width * 0.85f, cap = StrokeCap.Round)
}

private fun DrawScope.drawGlassBubbleSvg(w: Float, h: Float, fill1: Color, fill2: Color, strokeColor: Color, stroke: Stroke) {
    drawCircle(fill1.copy(alpha = 0.72f), w * 0.28f, Offset(w * 0.44f, h * 0.54f))
    drawCircle(strokeColor, w * 0.28f, Offset(w * 0.44f, h * 0.54f), style = stroke)
    drawCircle(fill2.copy(alpha = 0.82f), w * 0.15f, Offset(w * 0.72f, h * 0.30f))
    drawCircle(strokeColor, w * 0.15f, Offset(w * 0.72f, h * 0.30f), style = stroke)
}

private fun DrawScope.drawMoonStarSvg(w: Float, h: Float, fill: Color, strokeColor: Color, stroke: Stroke) {
    drawCircle(fill, w * 0.30f, Offset(w * 0.46f, h * 0.52f))
    drawCircle(strokeColor, w * 0.30f, Offset(w * 0.46f, h * 0.52f), style = stroke)
    drawCircle(fill.copy(alpha = 0.9f), w * 0.08f, Offset(w * 0.76f, h * 0.26f))
    drawCircle(strokeColor, w * 0.08f, Offset(w * 0.76f, h * 0.26f), style = stroke)
}
