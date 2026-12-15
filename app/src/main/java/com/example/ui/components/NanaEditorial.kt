package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette

/**
 * Shared editorial layout pieces. One quiet header, one quiet search field,
 * one segmented switch — used by every content screen so the app feels consistent.
 */

@Composable
fun NanaTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val palette = LocalNanaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (onBack != null) 4.dp else 20.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = palette.onBackground
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = palette.tertiary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = palette.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = actions
        )
    }
}

@Composable
fun NanaIconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color? = null
) {
    val palette = LocalNanaPalette.current
    IconButton(onClick = onClick) {
        Icon(
            icon,
            contentDescription = label,
            tint = tint ?: palette.onBackground,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun NanaSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(placeholder, style = MaterialTheme.typography.bodyMedium)
        },
        leadingIcon = {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = palette.onSurfaceMuted,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Hapus pencarian",
                        tint = palette.onSurfaceMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(50),
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            disabledContainerColor = palette.surface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            cursorColor = palette.primary,
            focusedTextColor = palette.onBackground,
            unfocusedTextColor = palette.onBackground,
            focusedPlaceholderColor = palette.onSurfaceMuted,
            unfocusedPlaceholderColor = palette.onSurfaceMuted
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .border(1.dp, palette.outline, RoundedCornerShape(50))
    )
}

@Composable
fun NanaSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(palette.surfaceVariant.copy(alpha = 0.7f))
            .border(1.dp, palette.outline.copy(alpha = 0.7f), RoundedCornerShape(50))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) palette.surface else Color.Transparent)
                    .then(if (selected) Modifier.border(1.dp, palette.outline.copy(alpha = 0.8f), RoundedCornerShape(50)) else Modifier)
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) palette.onBackground else palette.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NanaFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val palette = LocalNanaPalette.current
    val shape = RoundedCornerShape(50)
    Surface(
        shape = shape,
        color = if (selected) palette.primary else palette.surface,
        border = if (selected) null else BorderStroke(1.dp, palette.outline),
        shadowElevation = if (selected) 0.dp else 1.dp,
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = if (selected) palette.surface else palette.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) palette.surface else palette.onBackground.copy(alpha = 0.82f),
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NanaSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        NanaFieldLabel(text)
        trailing?.invoke()
    }
}

@Composable
fun NanaFieldLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalNanaPalette.current
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
        color = palette.onSurfaceMuted,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
    )
}

@Composable
fun NanaHairline(modifier: Modifier = Modifier) {
    val palette = LocalNanaPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.outline)
    )
}

@Composable
fun NanaSoftIconBox(
    icon: ImageVector,
    tint: Color,
    size: Int = 38,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = if (palette.isDarkByDefault) 0.22f else 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((size * 0.5f).dp))
    }
}

@Composable
fun NanaAddButton(onClick: () -> Unit, label: String = "Tambah") {
    val palette = LocalNanaPalette.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.primary,
        contentColor = Color.White,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, contentDescription = label, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * Faint ruled paper lines with a clay margin line, drawn behind note content.
 */
@Composable
fun Modifier.nanaRuledPaper(accent: Color? = null, startY: Int = 12): Modifier {
    val palette = LocalNanaPalette.current
    val lineColor = palette.outline.copy(alpha = if (palette.isDarkByDefault) 0.35f else 0.75f)
    val marginColor = (accent ?: palette.secondary).copy(alpha = 0.35f)
    return this.drawBehind {
        val spacing = 28.dp.toPx()
        var y = startY.dp.toPx()
        while (y < size.height) {
            drawLine(color = lineColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx())
            y += spacing
        }
        val marginX = 26.dp.toPx()
        drawLine(color = marginColor, start = Offset(marginX, 0f), end = Offset(marginX, size.height), strokeWidth = 1.dp.toPx())
    }
}

/**
 * Paper sheet with faint ruled lines and a clay margin line, so notes read like real notepad pages.
 */
@Composable
fun NanaPaperNoteField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    minLines: Int = 8,
    maxLines: Int = 40,
    accent: Color? = null,
    flat: Boolean = false,
    bare: Boolean = false,
    testTag: String? = null
) {
    var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (tfv.text != value) {
        tfv = TextFieldValue(value, TextRange(value.length))
    }
    NanaPaperNoteField(
        value = tfv,
        onValueChange = { tfv = it; onValueChange(it.text) },
        modifier = modifier,
        placeholder = placeholder,
        minLines = minLines,
        maxLines = maxLines,
        accent = accent,
        flat = flat,
        bare = bare,
        testTag = testTag
    )
}

/**
 * Ruled paper writing area. When [bare] is true it drops its own card chrome and
 * draws only the rulings, so it can sit edge-to-edge on a paper sheet.
 */
@Composable
fun NanaPaperNoteField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    minLines: Int = 8,
    maxLines: Int = 40,
    accent: Color? = null,
    flat: Boolean = false,
    bare: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    testTag: String? = null
) {
    val palette = LocalNanaPalette.current
    val lineColor = palette.outline.copy(alpha = if (palette.isDarkByDefault) 0.35f else 0.75f)
    val marginColor = (accent ?: palette.secondary).copy(alpha = 0.35f)
    val paper = if (palette.isDarkByDefault) palette.surfaceVariant.copy(alpha = 0.55f) else Color(0xFFFFFCF5)
    val shape = RoundedCornerShape(18.dp)
    val lineHeight = 28.dp

    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val spacing = lineHeight.toPx()
                    val startY = 34.dp.toPx()
                    var y = startY
                    while (y < size.height) {
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        y += spacing
                    }
                    val marginX = 24.dp.toPx()
                    drawLine(
                        color = marginColor,
                        start = Offset(marginX, 0f),
                        end = Offset(marginX, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                visualTransformation = visualTransformation,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = palette.onBackground,
                    lineHeight = 28.sp
                ),
                cursorBrush = SolidColor(accent ?: palette.primary),
                minLines = minLines,
                maxLines = maxLines,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp, end = 10.dp, top = 8.dp, bottom = 12.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.text.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                placeholder,
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                                color = palette.onSurfaceMuted.copy(alpha = 0.8f)
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }

    if (bare) {
        Box(modifier = modifier.fillMaxWidth()) { content() }
    } else {
        Surface(
            shape = shape,
            color = paper,
            border = if (flat) BorderStroke(1.dp, palette.outline.copy(alpha = 0.7f)) else BorderStroke(1.dp, palette.outline),
            shadowElevation = if (flat) 0.dp else palette.cardElevation,
            modifier = modifier.fillMaxWidth()
        ) { content() }
    }
}


