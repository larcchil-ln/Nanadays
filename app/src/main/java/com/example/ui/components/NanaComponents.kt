package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import com.example.util.LocalNanaStrings
import com.example.util.ShareExportPayload
import com.example.util.ShareExportUtils
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

fun Modifier.nanaBounceClick(onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bounceClick"
    )
    this
        .scale(scale)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick
        )
}

@Composable
fun ThemeMotifBackdrop(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    if (!enabled) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (palette.designStyle) {
            ThemeDesignStyle.PASTEL_GLASS -> {
                // Full atmospheric pastel aurora backdrop for frosted glass cards
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            CottonPink.copy(alpha = 0.42f),
                            SoftLavender.copy(alpha = 0.45f),
                            BabyBlue.copy(alpha = 0.40f),
                            MintGreen.copy(alpha = 0.28f)
                        )
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(w * 0.2f, h * 0.14f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(w * 0.2f, h * 0.14f)
                )
            }
            ThemeDesignStyle.COZY_JOURNAL -> {
                // Subtle warm notebook dot-grid background across entire canvas
                val step = 22.dp.toPx()
                val dotColor = palette.outline.copy(alpha = 0.55f)
                var x = step
                while (x < w) {
                    var y = step
                    while (y < h) {
                        drawCircle(color = dotColor, radius = 1.1.dp.toPx(), center = Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }
            ThemeDesignStyle.SOFT_MINIMALIST -> {
                // Clean subtle architectural arch glow
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.primaryContainer.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(w * 0.9f, h * 0.06f),
                        radius = w * 0.5f
                    ),
                    radius = w * 0.5f,
                    center = Offset(w * 0.9f, h * 0.06f)
                )
            }
            ThemeDesignStyle.MIDNIGHT_FOCUS -> {
                // Starlit night nebula + tiny golden/lavender stars
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.primary.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(w * 0.84f, h * 0.12f),
                        radius = w * 0.58f
                    ),
                    radius = w * 0.58f,
                    center = Offset(w * 0.84f, h * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.secondary.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.65f),
                        radius = w * 0.50f
                    ),
                    radius = w * 0.50f,
                    center = Offset(w * 0.14f, h * 0.65f)
                )
                val starPts = listOf(
                    Offset(w * 0.14f, h * 0.10f),
                    Offset(w * 0.72f, h * 0.18f),
                    Offset(w * 0.88f, h * 0.42f),
                    Offset(w * 0.22f, h * 0.55f),
                    Offset(w * 0.78f, h * 0.78f)
                )
                starPts.forEachIndexed { i, pt ->
                    drawCircle(
                        color = if (i % 2 == 0) ButterCream.copy(alpha = 0.45f) else palette.primary.copy(alpha = 0.45f),
                        radius = (2.5f + (i % 3)).dp.toPx() * 0.4f,
                        center = pt
                    )
                }
            }
            ThemeDesignStyle.KAWAII_DREAM -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CottonPink.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.08f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.88f, h * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SoftLavender.copy(alpha = 0.40f), Color.Transparent),
                        center = Offset(w * 0.10f, h * 0.38f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(w * 0.10f, h * 0.38f)
                )
                drawCircle(
                    color = ButterCream.copy(alpha = 0.55f),
                    radius = 12.dp.toPx(),
                    center = Offset(w * 0.16f, h * 0.12f)
                )
                drawCircle(
                    color = BabyBlue.copy(alpha = 0.65f),
                    radius = 9.dp.toPx(),
                    center = Offset(w * 0.89f, h * 0.32f)
                )
            }
        }
    }
}

@Composable
fun NanaCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    accentStripeColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalNanaPalette.current
    val shape = palette.cardShape()
    val effectiveColor = containerColor ?: when (palette.designStyle) {
        ThemeDesignStyle.PASTEL_GLASS -> palette.surface.copy(alpha = 0.72f)
        else -> palette.surface
    }
    val effectiveBorder = when (palette.designStyle) {
        ThemeDesignStyle.PASTEL_GLASS -> BorderStroke(1.5.dp, Color.White.copy(alpha = 0.88f))
        ThemeDesignStyle.SOFT_MINIMALIST -> BorderStroke(1.dp, palette.outline)
        ThemeDesignStyle.MIDNIGHT_FOCUS -> BorderStroke(1.1.dp, palette.outline)
        else -> BorderStroke(palette.cardBorderWidth, palette.outline.copy(alpha = 0.85f))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(shape).nanaBounceClick(onClick) else Modifier),
        shape = shape,
        color = effectiveColor,
        tonalElevation = if (palette.useGlassSurface) 0.dp else 1.dp,
        shadowElevation = palette.cardElevation,
        border = effectiveBorder
    ) {
        Box {
            if (palette.showDotGridByDefault) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val step = 18.dp.toPx()
                    val dotColor = palette.outline.copy(alpha = 0.42f)
                    var x = step
                    while (x < size.width - step / 2f) {
                        var y = step
                        while (y < size.height - step / 2f) {
                            drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                            y += step
                        }
                        x += step
                    }
                }
            }
            if (accentStripeColor != null && palette.designStyle != ThemeDesignStyle.SOFT_MINIMALIST) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(accentStripeColor.copy(alpha = 0.88f))
                )
            }
            Column(
                modifier = Modifier.padding(
                    if (palette.designStyle == ThemeDesignStyle.SOFT_MINIMALIST) 18.dp else 16.dp
                ),
                content = content
            )
        }
    }
}

@Composable
fun StationeryWashiCard(
    modifier: Modifier = Modifier,
    tapeColor: Color = LocalNanaPalette.current.tagPeach,
    containerColor: Color? = null,
    showDotGrid: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalNanaPalette.current
    val shape = palette.cardShape()
    val effectiveColor = containerColor ?: palette.surface
    val showWashiStrip = palette.designStyle == ThemeDesignStyle.COZY_JOURNAL ||
        palette.designStyle == ThemeDesignStyle.KAWAII_DREAM

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (showWashiStrip) 6.dp else 0.dp)
                .then(if (onClick != null) Modifier.clip(shape).nanaBounceClick(onClick) else Modifier),
            shape = shape,
            color = if (palette.useGlassSurface && containerColor == null) effectiveColor.copy(alpha = 0.74f) else effectiveColor,
            tonalElevation = if (palette.useGlassSurface) 0.dp else 2.dp,
            shadowElevation = palette.cardElevation,
            border = if (palette.useGlassSurface) {
                BorderStroke(1.5.dp, Color.White.copy(alpha = 0.90f))
            } else {
                BorderStroke(palette.cardBorderWidth, palette.outline.copy(alpha = 0.85f))
            }
        ) {
            Box {
                if (showDotGrid && (palette.designStyle == ThemeDesignStyle.COZY_JOURNAL || palette.designStyle == ThemeDesignStyle.KAWAII_DREAM)) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val step = 18.dp.toPx()
                        val dotColor = palette.outline.copy(alpha = 0.34f)
                        var x = step
                        while (x < size.width - step / 2f) {
                            var y = step
                            while (y < size.height - step / 2f) {
                                drawCircle(color = dotColor, radius = 1.1.dp.toPx(), center = Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                    }
                }
                Column(
                    modifier = Modifier.padding(16.dp),
                    content = content
                )
            }
        }

        if (showWashiStrip) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = tapeColor.copy(alpha = 0.78f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 26.dp)
                    .width(54.dp)
                    .height(14.dp)
            ) {}
        }
    }
}

@Composable
fun AnimatedCuteCheckbox(
    checked: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.10f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "checkScale"
    )
    val boxShape = if (palette.designStyle == ThemeDesignStyle.SOFT_MINIMALIST) {
        RoundedCornerShape(7.dp)
    } else {
        CircleShape
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(25.dp)
                .scale(scale)
                .clip(boxShape)
                .background(if (checked) accentColor else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (checked) accentColor else MaterialTheme.colorScheme.outline,
                    shape = boxShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selesai",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun CategoryPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    val pillShape = if (palette.designStyle == ThemeDesignStyle.SOFT_MINIMALIST) {
        RoundedCornerShape(8.dp)
    } else {
        RoundedCornerShape(50)
    }
    Surface(
        modifier = modifier,
        shape = pillShape,
        color = color.copy(alpha = if (palette.isDarkByDefault) 0.28f else 0.42f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun colorForTagKey(key: String): Color {
    val p = LocalNanaPalette.current
    return when (key.lowercase()) {
        "peach" -> p.tagPeach
        "pink" -> p.tagPink
        "sage" -> p.tagSage
        "lavender" -> p.tagLavender
        "blue" -> p.tagBlue
        "cream" -> p.tagCream
        else -> p.primary
    }
}

@Composable
fun ColorTagSelector(
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val keys = listOf("peach", "pink", "sage", "lavender", "blue", "cream")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        keys.forEach { key ->
            val color = colorForTagKey(key)
            val isSelected = selectedKey == key
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = key,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
fun CuteEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    NanaCard(modifier = modifier.padding(vertical = 8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NunuMascot(
                mood = NunuMood.EMPTY,
                size = 96.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    shape = palette.buttonShape()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

private data class ConfettiParticle(
    val angle: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

@Composable
fun ConfettiOverlay(
    triggerCount: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current
    var active by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    val particles = remember(triggerCount) {
        val colors = listOf(
            palette.tagPeach,
            palette.tagPink,
            palette.tagSage,
            palette.tagLavender,
            palette.tagBlue,
            palette.primary
        )
        List(48) {
            ConfettiParticle(
                angle = Random.nextFloat() * 360f,
                speed = 200f + Random.nextFloat() * 540f,
                radius = 7f + Random.nextFloat() * 10f,
                color = colors[it % colors.size]
            )
        }
    }

    LaunchedEffect(triggerCount) {
        if (triggerCount > 0) {
            active = true
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1450, easing = FastOutSlowInEasing)
            )
            active = false
        }
    }

    AnimatedVisibility(
        visible = active,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = progress.value
                val cx = size.width / 2f
                val cy = size.height * 0.38f
                particles.forEach { p ->
                    val rad = Math.toRadians(p.angle.toDouble())
                    val x = cx + (cos(rad) * p.speed * t).toFloat()
                    val y = cy + (sin(rad) * p.speed * t).toFloat() + (400f * t * t)
                    drawCircle(
                        color = p.color.copy(alpha = (1f - t).coerceIn(0f, 1f)),
                        radius = p.radius * (1f - t * 0.3f),
                        center = Offset(x, y)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.45f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NunuMascot(mood = NunuMood.CHEER, size = 56.dp, animateFloat = false)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.t("Yay! Great job ✨", "Yeay! Keren banget ✨"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary
                    )
                }
            }
        }
    }
}

@Composable
fun ShareExportDialog(
    payload: ShareExportPayload,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val theme = LocalNanaPalette.current
    val strings = LocalNanaStrings.current

    var selectedIndices by remember(payload) {
        mutableStateOf(
            payload.sections.mapIndexedNotNull { idx, sec -> if (!sec.isPrivate) idx else null }.toSet()
        )
    }

    val filteredPayload = remember(payload, selectedIndices) {
        payload.copy(
            sections = payload.sections.filterIndexed { index, _ -> index in selectedIndices }
        )
    }
    val previewBmp = remember(filteredPayload, theme) {
        ShareExportUtils.renderPreviewBitmap(filteredPayload, theme)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.t("Share & Export", "Bagikan & Ekspor"))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.t("Choose what to include:", "Pilih data yang ingin dibagikan:"),
                    style = MaterialTheme.typography.titleSmall
                )
                payload.sections.forEachIndexed { idx, sec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedIndices = if (idx in selectedIndices) selectedIndices - idx else selectedIndices + idx
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = idx in selectedIndices,
                            onCheckedChange = { checked ->
                                selectedIndices = if (checked) selectedIndices + idx else selectedIndices - idx
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sec.heading, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (sec.isPrivate) {
                                Text(
                                    strings.t("Private info (opt-in only)", "Info pribadi (opsional)"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Text(
                    text = strings.t("Preview", "Pratinjau"),
                    style = MaterialTheme.typography.titleSmall
                )
                Image(
                    bitmap = previewBmp.asImageBitmap(),
                    contentDescription = "Pratinjau bagikan",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            ShareExportUtils.shareBitmapAsPng(
                                context,
                                previewBmp,
                                "nanaday_${System.currentTimeMillis()}",
                                strings.t("Share as Image", "Bagikan Gambar")
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PNG")
                    }
                    FilledTonalButton(
                        onClick = {
                            val pdf = ShareExportUtils.createPdfFile(
                                context,
                                filteredPayload,
                                theme,
                                "nanaday_${System.currentTimeMillis()}"
                            )
                            ShareExportUtils.sharePdf(context, pdf, strings.t("Share PDF", "Bagikan PDF"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val txt = ShareExportUtils.formatPayloadAsText(filteredPayload)
                            ShareExportUtils.shareText(context, filteredPayload.title, txt)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.TextSnippet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.t("Text", "Teks"))
                    }
                    OutlinedButton(
                        onClick = {
                            val pdf = ShareExportUtils.createPdfFile(
                                context,
                                filteredPayload,
                                theme,
                                "nanaday_print_${System.currentTimeMillis()}"
                            )
                            ShareExportUtils.printPdfFile(context, pdf, filteredPayload.title)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.t("Print", "Cetak"))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val ok = ShareExportUtils.saveBitmapToDownloads(
                                context,
                                previewBmp,
                                "NanaDay_${System.currentTimeMillis()}"
                            )
                            onFeedback(
                                if (ok) strings.t("Saved PNG to Pictures/NanaDay", "PNG tersimpan ke Pictures/NanaDay")
                                else strings.t("Could not save PNG", "Gagal menyimpan PNG")
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.t("Save PNG", "Simpan"))
                    }
                    OutlinedButton(
                        onClick = {
                            ShareExportUtils.copyToClipboard(
                                context,
                                filteredPayload.title,
                                ShareExportUtils.formatPayloadAsText(filteredPayload)
                            )
                            onFeedback(strings.t("Copied to clipboard!", "Disalin ke clipboard!"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.t("Copy", "Salin"))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.t("Done", "Selesai"))
            }
        }
    )
}
