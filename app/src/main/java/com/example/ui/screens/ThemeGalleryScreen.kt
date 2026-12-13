package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.ui.components.NanaCard
import com.example.ui.components.NanaIconKind
import com.example.ui.components.NanaSvgIcon
import com.example.ui.components.ShareExportDialog
import com.example.ui.theme.*
import com.example.util.LocalNanaStrings
import com.example.util.ShareExportPayload
import com.example.util.ShareExportUtils
import com.example.util.ShareSection
import kotlinx.coroutines.launch

@Composable
fun ThemeGalleryScreen(
    preferences: UserPreferences,
    onSelectTheme: (String) -> Unit,
    onSelectCustomAccent: (String?) -> Unit,
    onUpdateDarkMode: (String) -> Unit,
    onUpdateShowDecorations: (Boolean) -> Unit,
    onExportTemplateJson: suspend () -> String,
    onImportTemplateJson: (String) -> Unit,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showShareCardDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Back")
                }
                Column {
                    Text(strings.t("Theme Gallery", "Galeri Tema"), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        strings.t("5 distinct theme architectures • Instant switch", "5 arsitektur tema estetik • Ganti kapan saja"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row {
                IconButton(onClick = { showImportDialog = true }, modifier = Modifier.testTag("theme_import_btn")) {
                    Icon(Icons.Rounded.Download, contentDescription = "Import Template")
                }
                IconButton(onClick = { showShareCardDialog = true }, modifier = Modifier.testTag("theme_share_btn")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Theme")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Custom Accent & Display Options Card
            item {
                NanaCard {
                    Text(strings.t("Customize Display", "Pengaturan Tampilan"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.t("Custom Accent Color", "Warna Aksen Kustom"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = preferences.customAccentHex == null,
                            onClick = { onSelectCustomAccent(null) },
                            label = { Text(strings.t("Theme Default", "Default Tema")) }
                        )
                        AccentSwatches.forEach { (hex, label) ->
                            val swatchColor = parseHexColorOrNull(hex) ?: palette.primary
                            val isSelected = preferences.customAccentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else palette.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectCustomAccent(hex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.t("Appearance Mode", "Mode Tampilan"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "THEME_DEFAULT" to strings.t("Template", "Template"),
                            "LIGHT" to strings.t("Light", "Terang"),
                            "DARK" to strings.t("Dark", "Gelap")
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = preferences.darkModeSetting == mode,
                                onClick = { onUpdateDarkMode(mode) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.t("Background motifs & glow", "Dekorasi motif latar"), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = preferences.showDecorations, onCheckedChange = onUpdateShowDecorations)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val json = onExportTemplateJson()
                                    ShareExportUtils.shareJsonFile(
                                        context,
                                        json,
                                        "nanaday_theme_${preferences.selectedThemeId}",
                                        strings.t("Share Theme Template", "Bagikan Template Tema")
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.t("Share Template", "Bagikan JSON"))
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.t("Import", "Impor"))
                        }
                    }
                }
            }

            // 5 Distinct Theme Architectures
            items(NanaThemeTemplates, key = { it.id }) { tpl ->
                val isActive = findThemeTemplate(preferences.selectedThemeId).id == tpl.id
                Surface(
                    shape = tpl.cardShape(),
                    color = tpl.surface,
                    border = BorderStroke(
                        width = if (isActive) 2.5.dp else tpl.cardBorderWidth,
                        color = if (isActive) tpl.primary else tpl.outline
                    ),
                    shadowElevation = if (isActive) 5.dp else tpl.cardElevation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_card_${tpl.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Architectural Live Miniature Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                                .clip(tpl.cardShape())
                                .background(tpl.background)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                when (tpl.designStyle) {
                                    ThemeDesignStyle.KAWAII_DREAM -> {
                                        drawCircle(tpl.primaryContainer.copy(alpha = 0.7f), h * 0.55f, Offset(w * 0.88f, h * 0.16f))
                                        drawCircle(tpl.secondary.copy(alpha = 0.5f), h * 0.35f, Offset(w * 0.12f, h * 0.85f))
                                        // Soft rounded hero card + ring + floating dock
                                        drawRoundRect(tpl.surface, Offset(24f, 18f), Size(w * 0.56f, h - 54f), CornerRadius(36f, 36f))
                                        drawCircle(tpl.primary, 18f, Offset(w * 0.12f, h * 0.42f))
                                        drawRoundRect(tpl.tagPink, Offset(w * 0.22f, 40f), Size(w * 0.26f, 14f), CornerRadius(14f, 14f))
                                        drawRoundRect(tpl.tagBlue, Offset(w * 0.22f, 66f), Size(w * 0.32f, 12f), CornerRadius(12f, 12f))
                                        // Mini rounded dock with circle FAB
                                        drawRoundRect(tpl.surface, Offset(24f, h - 26f), Size(w - 48f, 18f), CornerRadius(20f, 20f))
                                        drawCircle(tpl.primary, 14f, Offset(w / 2f, h - 20f))
                                    }
                                    ThemeDesignStyle.SOFT_MINIMALIST -> {
                                        // Clean crisp architectural grid + hairline cards + flat bar
                                        drawRoundRect(tpl.surfaceVariant, Offset(20f, 16f), Size(w * 0.42f, h - 52f), CornerRadius(14f, 14f))
                                        drawRoundRect(tpl.surface, Offset(w * 0.48f, 16f), Size(w * 0.46f, h - 52f), CornerRadius(14f, 14f))
                                        drawRoundRect(tpl.primary, Offset(36f, 32f), Size(w * 0.22f, 10f), CornerRadius(6f, 6f))
                                        drawRoundRect(tpl.outline, Offset(w * 0.52f, 36f), Size(w * 0.32f, 8f), CornerRadius(4f, 4f))
                                        drawRoundRect(tpl.outline, Offset(w * 0.52f, 56f), Size(w * 0.26f, 8f), CornerRadius(4f, 4f))
                                        drawRect(tpl.surface, Offset(0f, h - 22f), Size(w, 22f))
                                        drawRoundRect(tpl.primary, Offset(w / 2f - 18f, h - 18f), Size(36f, 12f), CornerRadius(6f, 6f))
                                    }
                                    ThemeDesignStyle.COZY_JOURNAL -> {
                                        // Dot grid + slanted washi tape + diary card
                                        for (dx in 20..w.toInt() step 24) {
                                            for (dy in 16..h.toInt() step 24) {
                                                drawCircle(tpl.outline.copy(alpha = 0.7f), 2f, Offset(dx.toFloat(), dy.toFloat()))
                                            }
                                        }
                                        drawRoundRect(tpl.surface, Offset(28f, 24f), Size(w * 0.62f, h - 56f), CornerRadius(24f, 24f))
                                        drawRoundRect(tpl.tagPeach, Offset(w * 0.24f, 12f), Size(54f, 14f), CornerRadius(6f, 6f))
                                        drawRoundRect(tpl.primary, Offset(46f, 44f), Size(w * 0.30f, 14f), CornerRadius(8f, 8f))
                                        drawRoundRect(tpl.tagSage, Offset(46f, 70f), Size(w * 0.44f, 12f), CornerRadius(8f, 8f))
                                        drawRoundRect(tpl.surfaceVariant, Offset(20f, h - 24f), Size(w - 40f, 16f), CornerRadius(12f, 12f))
                                    }
                                    ThemeDesignStyle.PASTEL_GLASS -> {
                                        // Luminous aurora + translucent frosted cards + floating capsule
                                        drawCircle(tpl.tertiary.copy(alpha = 0.45f), h * 0.65f, Offset(w * 0.16f, h * 0.20f))
                                        drawCircle(tpl.secondary.copy(alpha = 0.50f), h * 0.65f, Offset(w * 0.85f, h * 0.72f))
                                        drawRoundRect(Color.White.copy(alpha = 0.72f), Offset(28f, 18f), Size(w * 0.58f, h - 54f), CornerRadius(30f, 30f))
                                        drawRoundRect(tpl.primary.copy(alpha = 0.85f), Offset(46f, 38f), Size(w * 0.28f, 14f), CornerRadius(12f, 12f))
                                        drawRoundRect(tpl.primaryContainer.copy(alpha = 0.75f), Offset(46f, 66f), Size(w * 0.40f, 12f), CornerRadius(12f, 12f))
                                        drawRoundRect(Color.White.copy(alpha = 0.82f), Offset(36f, h - 26f), Size(w - 72f, 18f), CornerRadius(24f, 24f))
                                        drawCircle(tpl.primary, 11f, Offset(w / 2f, h - 17f))
                                    }
                                    ThemeDesignStyle.MIDNIGHT_FOCUS -> {
                                        // Starlight + glowing moon + deep cards
                                        drawCircle(tpl.primary.copy(alpha = 0.22f), h * 0.48f, Offset(w * 0.84f, h * 0.28f))
                                        drawCircle(tpl.primary, 16f, Offset(w * 0.84f, h * 0.28f))
                                        drawCircle(tpl.background, 13f, Offset(w * 0.86f, h * 0.25f))
                                        drawCircle(tpl.secondary, 3f, Offset(w * 0.65f, 26f))
                                        drawCircle(tpl.tertiary, 2.5f, Offset(w * 0.74f, 52f))
                                        drawRoundRect(tpl.surface, Offset(24f, 18f), Size(w * 0.54f, h - 54f), CornerRadius(22f, 22f))
                                        drawRoundRect(tpl.primary, Offset(44f, 38f), Size(w * 0.26f, 13f), CornerRadius(10f, 10f))
                                        drawRoundRect(tpl.surfaceVariant, Offset(44f, 64f), Size(w * 0.36f, 12f), CornerRadius(10f, 10f))
                                        drawRoundRect(tpl.surface, Offset(18f, h - 25f), Size(w - 36f, 18f), CornerRadius(14f, 14f))
                                        drawRoundRect(tpl.primary, Offset(w / 2f - 14f, h - 22f), Size(28f, 12f), CornerRadius(8f, 8f))
                                    }
                                }
                            }
                            val themeIcon = when (tpl.designStyle) {
                                ThemeDesignStyle.KAWAII_DREAM -> NanaIconKind.THEME_DREAM
                                ThemeDesignStyle.SOFT_MINIMALIST -> NanaIconKind.THEME_MINIMAL
                                ThemeDesignStyle.COZY_JOURNAL -> NanaIconKind.THEME_JOURNAL
                                ThemeDesignStyle.PASTEL_GLASS -> NanaIconKind.THEME_GLASS
                                ThemeDesignStyle.MIDNIGHT_FOCUS -> NanaIconKind.THEME_MIDNIGHT
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = tpl.primaryContainer,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    NanaSvgIcon(
                                        kind = themeIcon,
                                        size = 18.dp,
                                        tint = tpl.onBackground,
                                        accentFill = tpl.primary.copy(alpha = 0.45f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = tpl.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tpl.onBackground
                                    )
                                    if (isActive) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = tpl.primary.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = strings.t("Active", "Aktif"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tpl.primary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (strings.isIndonesian) tpl.subtitleId else tpl.subtitleEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tpl.onSurfaceMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onSelectTheme(tpl.id)
                                    onFeedback(
                                        strings.t(
                                            "${tpl.badgeEmoji} ${tpl.name} applied!",
                                            "${tpl.badgeEmoji} Tema ${tpl.name} diterapkan!"
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isActive) tpl.surfaceVariant else tpl.primary,
                                    contentColor = if (isActive) tpl.onBackground else Color.White
                                ),
                                shape = tpl.buttonShape()
                            ) {
                                Text(
                                    if (isActive) strings.t("Applied", "Aktif")
                                    else strings.t("Apply Theme", "Terapkan")
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(strings.t("Import Theme Template", "Impor Template Tema")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        strings.t(
                            "Paste a shared NanaDay Theme JSON template below:",
                            "Tempel JSON template tema NanaDay di bawah ini:"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text(strings.t("Cancel", "Batal")) }
            },
            confirmButton = {
                Button(
                    enabled = importText.isNotBlank(),
                    onClick = {
                        onImportTemplateJson(importText)
                        importText = ""
                        showImportDialog = false
                    }
                ) {
                    Text(strings.t("Import", "Impor"))
                }
            }
        )
    }

    if (showShareCardDialog) {
        val currentTpl = findThemeTemplate(preferences.selectedThemeId)
        ShareExportDialog(
            payload = ShareExportPayload(
                title = strings.t("NanaDay Theme: ${currentTpl.name}", "Tema NanaDay: ${currentTpl.name}"),
                subtitle = if (strings.isIndonesian) currentTpl.subtitleId else currentTpl.subtitleEn,
                sections = listOf(
                    ShareSection(
                        strings.t("Theme Configuration", "Konfigurasi Tema"),
                        listOf(
                            "Template: ${currentTpl.name} (${currentTpl.badgeEmoji})",
                            "Mode: ${preferences.darkModeSetting}",
                            "${strings.t("Custom Accent", "Aksen Kustom")}: ${preferences.customAccentHex ?: "Default"}"
                        )
                    )
                )
            ),
            onDismiss = { showShareCardDialog = false },
            onFeedback = onFeedback
        )
    }
}
