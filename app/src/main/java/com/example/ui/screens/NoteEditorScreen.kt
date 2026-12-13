package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.JsonListHelper
import com.example.data.local.NoteEntity
import com.example.data.local.SubtaskItem
import com.example.ui.components.AnimatedCuteCheckbox
import com.example.ui.components.ColorTagSelector
import com.example.ui.components.NanaCard
import com.example.ui.components.NanaIconKind
import com.example.ui.components.NanaSvgIcon
import com.example.ui.components.colorForTagKey
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun NoteEditorScreen(
    existingNote: NoteEntity?,
    template: NoteTemplate? = null,
    lang: String,
    onAutosaveNote: suspend (NoteEntity) -> Long,
    onDeleteNote: ((NoteEntity) -> Unit)? = null,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current

    var currentNoteId by remember(existingNote) { mutableLongStateOf(existingNote?.id ?: 0L) }
    var title by remember(existingNote) { mutableStateOf(existingNote?.title ?: template?.title(strings.isIndonesian) ?: "") }
    var contentField by remember(existingNote?.id) {
        val initial = existingNote?.content ?: template?.content(strings.isIndonesian) ?: ""
        mutableStateOf(TextFieldValue(text = initial, selection = TextRange(initial.length)))
    }
    var category by remember(existingNote) { mutableStateOf(existingNote?.category ?: template?.category ?: "Ideas") }
    var folder by remember(existingNote) { mutableStateOf(existingNote?.folder ?: template?.folder ?: "General") }
    var subfolder by remember(existingNote) { mutableStateOf(existingNote?.subfolder ?: "") }
    var coverStyle by remember(existingNote) { mutableStateOf(existingNote?.coverStyle ?: template?.coverStyle ?: "PASTEL_BAND") }
    var colorKey by remember(existingNote) { mutableStateOf(existingNote?.colorKey ?: template?.colorKey ?: "cream") }
    var isPinned by remember(existingNote) { mutableStateOf(existingNote?.isPinned ?: false) }
    var isFavorite by remember(existingNote) { mutableStateOf(existingNote?.isFavorite ?: false) }
    var isArchived by remember(existingNote) { mutableStateOf(existingNote?.isArchived ?: false) }
    var layoutMode by remember(existingNote) { mutableStateOf(existingNote?.layoutMode ?: template?.layoutMode ?: "STANDARD") }
    var isPreviewMode by remember { mutableStateOf(false) }
    var tags by remember(existingNote) {
        mutableStateOf(
            existingNote?.tags?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: template?.tags ?: emptyList()
        )
    }
    var tagInput by remember { mutableStateOf("") }
    var checklist by remember(existingNote) {
        mutableStateOf(existingNote?.let { JsonListHelper.parseSubtasks(it.checklistJson) } ?: template?.buildChecklist(strings.isIndonesian) ?: emptyList())
    }
    var newCheckText by remember { mutableStateOf("") }
    var lastEditedMillis by remember(existingNote) { mutableLongStateOf(existingNote?.updatedAt ?: System.currentTimeMillis()) }
    var saveStatus by remember { mutableStateOf("READY") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val noteColor = colorForTagKey(colorKey)
    val folders = listOf("General", "Personal", "Study", "Work", "Creative", "Wishlist")
    val suggestedSubfolders = listOf("Kuliah", "Ide Konten", "Proyek", "Belanja", "Rangkuman")
    val categories = listOf("Ideas", "Study", "Work", "Wishlist", "Personal", "Reference")

    val contentText = contentField.text
    val wordCount = remember(contentText) {
        contentText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val charCount = contentText.length

    val richVisualTransformation = remember(palette.primary, palette.onBackground, palette.onSurfaceMuted, palette.tagCream) {
        RichMarkdownVisualTransformation(
            primaryColor = palette.primary,
            onBgColor = palette.onBackground,
            mutedColor = palette.onSurfaceMuted,
            highlightBg = palette.tagCream.copy(alpha = 0.72f)
        )
    }

    // Debounced autosave
    LaunchedEffect(
        title, contentText, category, folder, subfolder, coverStyle, colorKey,
        isPinned, isFavorite, isArchived, layoutMode, tags, checklist
    ) {
        val hasSomething = title.isNotBlank() || contentText.isNotBlank() || checklist.isNotEmpty()
        if (!hasSomething) return@LaunchedEffect
        saveStatus = "SAVING"
        delay(550)
        val now = System.currentTimeMillis()
        val entity = NoteEntity(
            id = currentNoteId,
            title = title.trim().ifEmpty { strings.t("Untitled Note", "Catatan Tanpa Judul") },
            content = contentText,
            category = category,
            colorKey = colorKey,
            isPinned = isPinned,
            updatedAt = now,
            tags = tags.joinToString(", "),
            folder = folder,
            layoutMode = layoutMode,
            checklistJson = JsonListHelper.serializeSubtasks(checklist),
            subfolder = subfolder.trim(),
            coverStyle = coverStyle,
            isFavorite = isFavorite,
            isArchived = isArchived
        )
        val savedId = onAutosaveNote(entity)
        if (currentNoteId == 0L && savedId > 0L) {
            currentNoteId = savedId
        }
        lastEditedMillis = now
        saveStatus = "SAVED"
    }

    fun toggleInlineStyle(marker: String, sampleLabel: String) {
        contentField = toggleInlineFormatting(contentField, marker, sampleLabel)
    }

    fun toggleLinePrefix(prefix: String) {
        contentField = toggleCurrentLinePrefix(contentField, prefix)
    }

    fun insertNumberedItem() {
        val text = contentField.text
        val cursor = contentField.selection.min.coerceIn(0, text.length)
        val beforeCursor = text.substring(0, cursor)
        val nextNum = beforeCursor.lines().count { it.trim().matches(Regex("^\\d+\\..*")) } + 1
        contentField = toggleCurrentLinePrefix(contentField, "$nextNum. ")
    }

    fun insertDivider() {
        val text = contentField.text
        val cursor = contentField.selection.max.coerceIn(0, text.length)
        val before = text.substring(0, cursor)
        val after = text.substring(cursor)
        val prefixNl = if (before.isEmpty() || before.endsWith("\n")) "" else "\n"
        val suffixNl = if (after.startsWith("\n")) "" else "\n"
        val inserted = "${prefixNl}---${suffixNl}"
        val nextText = before + inserted + after
        val nextCursor = before.length + inserted.length
        contentField = TextFieldValue(nextText, TextRange(nextCursor))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(noteColor.copy(alpha = 0.14f))
            .background(palette.background.copy(alpha = 0.72f))
    ) {
        // Top Studio Header
        Surface(
            color = palette.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Kembali")
                    }
                    Column {
                        Text(
                            text = when (saveStatus) {
                                "SAVING" -> strings.t("Autosaving...", "Menyimpan...")
                                "SAVED" -> strings.t("Saved automatically", "Tersimpan otomatis ✓")
                                else -> strings.t("Creative Note Studio", "Studio Catatan")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (saveStatus == "SAVED") palette.primary else palette.onBackground
                        )
                        Text(
                            strings.t("Last edited ", "Diedit ") + DateUtils.formatTimestamp(lastEditedMillis, lang) + " • $wordCount ${strings.t("words", "kata")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isPreviewMode = !isPreviewMode }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            if (isPreviewMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                            contentDescription = if (isPreviewMode) "Mode Edit" else "Mode Baca",
                            tint = if (isPreviewMode) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { isFavorite = !isFavorite }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Favorit",
                            tint = if (isFavorite) palette.tagCream else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { isPinned = !isPinned }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            if (isPinned) Icons.Rounded.PushPin else Icons.Rounded.OutlinedFlag,
                            contentDescription = "Sematkan",
                            tint = if (isPinned) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { isArchived = !isArchived }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Inventory2,
                            contentDescription = "Arsipkan",
                            tint = if (isArchived) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (currentNoteId != 0L && onDeleteNote != null) {
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Layout Mode + Reader Switch Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "STANDARD" to strings.t("Standard", "Standar"),
                "CHECKLIST" to strings.t("Checklist", "Checklist"),
                "CORNELL" to "Cornell"
            ).forEach { (mode, lbl) ->
                FilterChip(
                    selected = layoutMode == mode,
                    onClick = { layoutMode = mode },
                    label = { Text(lbl) }
                )
            }
            AssistChip(
                onClick = { isPreviewMode = !isPreviewMode },
                leadingIcon = {
                    NanaSvgIcon(
                        kind = if (isPreviewMode) NanaIconKind.NOTES else NanaIconKind.JOURNAL,
                        size = 16.dp
                    )
                },
                label = {
                    Text(if (isPreviewMode) strings.t("Edit", "Mode Edit") else strings.t("Reader", "Mode Baca"))
                }
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Main Writing / Reading Stationery Sheet
            item {
                Surface(
                    shape = palette.cardShape(),
                    color = palette.surface,
                    border = BorderStroke(1.5.dp, noteColor.copy(alpha = 0.55f))
                ) {
                    Column {
                        when (coverStyle) {
                            "PASTEL_BAND" -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .background(noteColor.copy(alpha = 0.72f))
                            )
                            "KAWAII_HEADER" -> Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(noteColor.copy(alpha = 0.25f))
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NanaSvgIcon(NanaIconKind.SPARKLE, size = 16.dp)
                                    Text("Catatan Estetik NanaDay", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                NanaSvgIcon(NanaIconKind.NOTES, size = 16.dp)
                            }
                            "DOT_GRID" -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(noteColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text("•  •  •  •  •  •  •  •  •  •  •  •", style = MaterialTheme.typography.labelSmall, color = noteColor)
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextField(
                                value = title,
                                onValueChange = { title = it },
                                placeholder = {
                                    Text(
                                        strings.t("Note title...", "Judul catatan..."),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontFamily = FrauncesFontFamily
                                    )
                                },
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FrauncesFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = noteColor,
                                    unfocusedIndicatorColor = palette.outline
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("note_title_input")
                            )

                            if (layoutMode == "CORNELL") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = noteColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        "Tata Letak Cornell: Gunakan Judul (H1) & Subjudul (H2) untuk poin kunci, lalu rangkuman di bagian bawah.",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (!isPreviewMode) {
                                // Cute Stationery Rich Formatting Dock (selection-aware & live styled)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.surfaceVariant.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val selSlice = contentField.text.substring(
                                            contentField.selection.min.coerceIn(0, contentField.text.length),
                                            contentField.selection.max.coerceIn(0, contentField.text.length)
                                        )
                                        FormatStationeryBtn(
                                            label = "B",
                                            tooltip = "Tebal",
                                            bold = true,
                                            active = selSlice.startsWith("**") && selSlice.endsWith("**")
                                        ) { toggleInlineStyle("**", "teks tebal") }

                                        FormatStationeryBtn(
                                            label = "I",
                                            tooltip = "Miring",
                                            italic = true,
                                            active = selSlice.startsWith("_") && selSlice.endsWith("_") && !selSlice.startsWith("__")
                                        ) { toggleInlineStyle("_", "teks miring") }

                                        FormatStationeryBtn(
                                            label = "U",
                                            tooltip = "Garis Bawah",
                                            underline = true,
                                            active = selSlice.startsWith("__") && selSlice.endsWith("__")
                                        ) { toggleInlineStyle("__", "garis bawah") }

                                        FormatStationeryBtn(
                                            label = "S",
                                            tooltip = "Coret",
                                            strike = true,
                                            active = selSlice.startsWith("~~") && selSlice.endsWith("~~")
                                        ) { toggleInlineStyle("~~", "coret") }

                                        FormatStationeryBtn(
                                            label = "Stabilo",
                                            highlightColor = palette.tagCream,
                                            active = selSlice.startsWith("== ") || (selSlice.startsWith("==") && selSlice.endsWith("=="))
                                        ) { toggleInlineStyle("==", "sorot") }

                                        VerticalDivider(modifier = Modifier.height(20.dp), color = palette.outline)

                                        FormatStationeryBtn(label = "H1", bold = true) { toggleLinePrefix("# ") }
                                        FormatStationeryBtn(label = "H2", bold = true) { toggleLinePrefix("## ") }
                                        FormatStationeryBtn(label = "• Poin") { toggleLinePrefix("• ") }
                                        FormatStationeryBtn(label = "1. List") { insertNumberedItem() }
                                        FormatStationeryBtn(label = "❝ Kutip") { toggleLinePrefix("> ") }
                                        FormatStationeryBtn(label = "― Garis") { insertDivider() }
                                    }
                                }

                                OutlinedTextField(
                                    value = contentField,
                                    onValueChange = { contentField = it },
                                    visualTransformation = richVisualTransformation,
                                    placeholder = {
                                        Text(
                                            strings.t(
                                                "Select text then tap B / I / U / Stabilo, or start writing...",
                                                "Pilih teks lalu ketuk B / I / U / Stabilo untuk memformat langsung..."
                                            )
                                        )
                                    },
                                    minLines = if (layoutMode == "CHECKLIST") 5 else 10,
                                    maxLines = 24,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("note_content_input")
                                )

                                Text(
                                    "Tips: Blok/pilih kata lalu tekan B, I, U, S, atau Stabilo — format tampil langsung & rapi di Mode Baca.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onSurfaceMuted
                                )
                            } else {
                                // Clean Reader View — zero raw markdown characters, cute kawaii stationery look
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (contentText.isBlank()) {
                                        Text(
                                            strings.t("Nothing written yet...", "Belum ada isi catatan..."),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontStyle = FontStyle.Italic
                                        )
                                    } else {
                                        contentText.lines().forEach { rawLine ->
                                            val line = rawLine.trim()
                                            when {
                                                line == "---" -> HorizontalDivider(
                                                    modifier = Modifier.padding(vertical = 4.dp),
                                                    thickness = 1.5.dp,
                                                    color = noteColor.copy(alpha = 0.5f)
                                                )
                                                line.startsWith("# ") -> Text(
                                                    text = formatInlineRichText(line.removePrefix("# "), palette.tagCream.copy(alpha = 0.8f)),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontFamily = FrauncesFontFamily,
                                                    color = palette.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                line.startsWith("## ") -> Text(
                                                    text = formatInlineRichText(line.removePrefix("## "), palette.tagCream.copy(alpha = 0.8f)),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.onBackground
                                                )
                                                line.startsWith("> ") -> Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = noteColor.copy(alpha = 0.22f),
                                                    border = BorderStroke(1.dp, noteColor.copy(alpha = 0.45f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(4.dp)
                                                                .height(24.dp)
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(palette.primary)
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Text(
                                                            text = formatInlineRichText(line.removePrefix("> "), palette.tagCream.copy(alpha = 0.8f)),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontStyle = FontStyle.Italic
                                                        )
                                                    }
                                                }
                                                line.startsWith("• ") || line.startsWith("- ") -> Row(
                                                    modifier = Modifier.padding(start = 6.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .padding(top = 7.dp, end = 8.dp)
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.primary)
                                                    )
                                                    Text(
                                                        text = formatInlineRichText(line.drop(2), palette.tagCream.copy(alpha = 0.8f)),
                                                        style = MaterialTheme.typography.bodyLarge
                                                    )
                                                }
                                                line.matches(Regex("^\\d+\\.\\s+.*")) -> {
                                                    val idx = line.indexOf('.')
                                                    val numPart = line.substring(0, idx)
                                                    val rest = line.substring(idx + 1).trimStart()
                                                    Row(
                                                        modifier = Modifier.padding(start = 4.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = palette.primaryContainer,
                                                            modifier = Modifier.padding(top = 2.dp, end = 8.dp)
                                                        ) {
                                                            Text(
                                                                numPart,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = palette.primary,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = formatInlineRichText(rest, palette.tagCream.copy(alpha = 0.8f)),
                                                            style = MaterialTheme.typography.bodyLarge
                                                        )
                                                    }
                                                }
                                                else -> Text(
                                                    text = formatInlineRichText(rawLine, palette.tagCream.copy(alpha = 0.8f)),
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    "$wordCount ${strings.t("words", "kata")} • $charCount ${strings.t("chars", "karakter")}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Dedicated Checklist Block
            item {
                NanaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.t("Checklist Block", "Blok Checklist"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${checklist.count { it.done }}/${checklist.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = palette.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newCheckText,
                            onValueChange = { newCheckText = it },
                            placeholder = { Text(strings.t("Add checklist item...", "Tambah item checklist...")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("note_checklist_input")
                        )
                        FilledTonalButton(
                            enabled = newCheckText.isNotBlank(),
                            onClick = {
                                checklist = checklist + SubtaskItem(UUID.randomUUID().toString(), newCheckText.trim(), false)
                                newCheckText = ""
                            }
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Tambah checklist") }
                    }
                    checklist.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCuteCheckbox(
                                checked = item.done,
                                accentColor = noteColor,
                                onToggle = {
                                    checklist = checklist.map { if (it.id == item.id) it.copy(done = !it.done) else it }
                                }
                            )
                            Text(item.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { checklist = checklist.filterNot { it.id == item.id } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Folder, Subfolder, Cover Style, Category, Color & Tags
            item {
                NanaCard {
                    Text(strings.t("Folder & Subfolder", "Folder & Subfolder"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        folders.forEach { f ->
                            FilterChip(
                                selected = folder == f,
                                onClick = { folder = f },
                                label = { Text(strings.categoryLabel(f)) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = subfolder,
                        onValueChange = { subfolder = it },
                        label = { Text(strings.t("Subfolder (optional)", "Subfolder (opsional)")) },
                        placeholder = { Text("Mis. Kuliah / Ide Konten") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedSubfolders.forEach { sf ->
                            AssistChip(onClick = { subfolder = sf }, label = { Text("↳ $sf") })
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.t("Cover Style", "Gaya Sampul Catatan"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "NONE" to "Polos",
                            "PASTEL_BAND" to "Pita Pastel",
                            "DOT_GRID" to "Titik Estetik",
                            "KAWAII_HEADER" to "Header Nunu"
                        ).forEach { (key, lbl) ->
                            FilterChip(
                                selected = coverStyle == key,
                                onClick = { coverStyle = key },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.t("Category", "Kategori"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(strings.categoryLabel(cat)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.t("Note Color", "Warna Catatan"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorTagSelector(selectedKey = colorKey, onSelect = { colorKey = it })

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.t("Tags", "Tag"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = tagInput,
                            onValueChange = { tagInput = it },
                            placeholder = { Text(strings.t("Add tag...", "Tambah tag...")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            enabled = tagInput.isNotBlank(),
                            onClick = {
                                val t = tagInput.trim().removePrefix("#")
                                if (t.isNotEmpty() && t !in tags) tags = tags + t
                                tagInput = ""
                            }
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Tambah tag") }
                    }
                    if (tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tags.forEach { t ->
                                InputChip(
                                    selected = true,
                                    onClick = { tags = tags - t },
                                    label = { Text("#$t") },
                                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Hapus", modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(30.dp)) }
        }
    }

    if (showDeleteConfirm && onDeleteNote != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.t("Delete Note?", "Hapus Catatan?")) },
            text = { Text(strings.t("Remove this note permanently?", "Hapus catatan ini secara permanen?")) },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.t("Cancel", "Batal")) } },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val toDelete = existingNote?.copy(id = currentNoteId)
                            ?: NoteEntity(id = currentNoteId, title = title, content = contentText)
                        onDeleteNote(toDelete)
                        showDeleteConfirm = false
                        onBack()
                    }
                ) { Text(strings.t("Delete", "Hapus")) }
            }
        )
    }
}

/**
 * Toggle or wrap selected text (or current word / auto-selected placeholder) cleanly with markdown markers.
 */
private fun toggleInlineFormatting(
    tfv: TextFieldValue,
    marker: String,
    sampleLabel: String
): TextFieldValue {
    val text = tfv.text
    val start = tfv.selection.min.coerceIn(0, text.length)
    val end = tfv.selection.max.coerceIn(0, text.length)
    val mLen = marker.length

    if (start != end) {
        val selected = text.substring(start, end)
        // Case 1: User selected text WITH surrounding markers already included
        if (selected.startsWith(marker) && selected.endsWith(marker) && selected.length > mLen * 2) {
            val unwrapped = selected.substring(mLen, selected.length - mLen)
            val newText = text.substring(0, start) + unwrapped + text.substring(end)
            return TextFieldValue(newText, TextRange(start, start + unwrapped.length))
        }
        // Case 2: Markers sit immediately outside the user's selection
        if (start >= mLen && end + mLen <= text.length &&
            text.substring(start - mLen, start) == marker &&
            text.substring(end, end + mLen) == marker
        ) {
            val newText = text.substring(0, start - mLen) + selected + text.substring(end + mLen)
            return TextFieldValue(newText, TextRange(start - mLen, end - mLen))
        }
        // Case 3: Wrap selected text cleanly
        val wrapped = "$marker$selected$marker"
        val newText = text.substring(0, start) + wrapped + text.substring(end)
        return TextFieldValue(newText, TextRange(start + mLen, end + mLen))
    }

    // No selection: find word at cursor if any, otherwise insert sample selected so typing replaces it cleanly
    var wStart = start
    var wEnd = start
    while (wStart > 0 && !text[wStart - 1].isWhitespace()) wStart--
    while (wEnd < text.length && !text[wEnd].isWhitespace()) wEnd++

    if (wStart < wEnd) {
        val word = text.substring(wStart, wEnd)
        if (word.startsWith(marker) && word.endsWith(marker) && word.length > mLen * 2) {
            val unwrapped = word.substring(mLen, word.length - mLen)
            val newText = text.substring(0, wStart) + unwrapped + text.substring(wEnd)
            return TextFieldValue(newText, TextRange(wStart + unwrapped.length))
        }
        val wrapped = "$marker$word$marker"
        val newText = text.substring(0, wStart) + wrapped + text.substring(wEnd)
        return TextFieldValue(newText, TextRange(wStart + mLen, wStart + mLen + word.length))
    }

    val inserted = "$marker$sampleLabel$marker"
    val newText = text.substring(0, start) + inserted + text.substring(end)
    return TextFieldValue(
        text = newText,
        selection = TextRange(start + mLen, start + mLen + sampleLabel.length)
    )
}

/**
 * Toggles a line-level prefix (# , ## , • , > , 1. ) on the line where the cursor currently is.
 */
private fun toggleCurrentLinePrefix(tfv: TextFieldValue, prefix: String): TextFieldValue {
    val text = tfv.text
    val cursor = tfv.selection.min.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1 || cursor == 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
    val currentLine = text.substring(lineStart, lineEnd)

    return if (currentLine.startsWith(prefix)) {
        val updatedLine = currentLine.removePrefix(prefix)
        val newText = text.substring(0, lineStart) + updatedLine + text.substring(lineEnd)
        val newCursor = (cursor - prefix.length).coerceAtLeast(lineStart)
        TextFieldValue(newText, TextRange(newCursor))
    } else {
        // Strip competing heading/bullet prefix before applying new one
        val stripped = currentLine
            .removePrefix("## ")
            .removePrefix("# ")
            .removePrefix("• ")
            .removePrefix("> ")
        val newLine = prefix + stripped
        val newText = text.substring(0, lineStart) + newLine + text.substring(lineEnd)
        val delta = newLine.length - currentLine.length
        TextFieldValue(newText, TextRange((cursor + delta).coerceIn(lineStart, newText.length)))
    }
}

/**
 * Live 1:1 VisualTransformation that renders bold, italic, underline, strikethrough, highlight,
 * headings, and quotes right while editing without ever shifting character offsets.
 */
private class RichMarkdownVisualTransformation(
    private val primaryColor: Color,
    private val onBgColor: Color,
    private val mutedColor: Color,
    private val highlightBg: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val styled = buildAnnotatedString {
            append(raw)
            val markerStyle = SpanStyle(color = mutedColor.copy(alpha = 0.28f), fontSize = 11.sp)

            // Line-level styles
            var lineOffset = 0
            raw.split('\n').forEach { line ->
                val len = line.length
                when {
                    line.startsWith("# ") && len > 2 -> {
                        addStyle(markerStyle, lineOffset, lineOffset + 2)
                        addStyle(
                            SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, color = primaryColor),
                            lineOffset + 2,
                            lineOffset + len
                        )
                    }
                    line.startsWith("## ") && len > 3 -> {
                        addStyle(markerStyle, lineOffset, lineOffset + 3)
                        addStyle(
                            SpanStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp, color = onBgColor),
                            lineOffset + 3,
                            lineOffset + len
                        )
                    }
                    line.startsWith("> ") && len > 2 -> {
                        addStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold), lineOffset, lineOffset + 2)
                        addStyle(
                            SpanStyle(fontStyle = FontStyle.Italic, color = mutedColor),
                            lineOffset + 2,
                            lineOffset + len
                        )
                    }
                    (line.startsWith("• ") || line.startsWith("- ")) && len > 2 -> {
                        addStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold), lineOffset, lineOffset + 2)
                    }
                }
                lineOffset += len + 1
            }

            // Inline spans (same character positions => 1:1 OffsetMapping.Identity)
            Regex("\\*\\*([^\\n*]+)\\*\\*").findAll(raw).forEach { m ->
                addStyle(markerStyle, m.range.first, m.range.first + 2)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), m.range.first + 2, m.range.last - 1)
                addStyle(markerStyle, m.range.last - 1, m.range.last + 1)
            }
            Regex("__([^\\n_]+)__").findAll(raw).forEach { m ->
                addStyle(markerStyle, m.range.first, m.range.first + 2)
                addStyle(SpanStyle(textDecoration = TextDecoration.Underline), m.range.first + 2, m.range.last - 1)
                addStyle(markerStyle, m.range.last - 1, m.range.last + 1)
            }
            Regex("(?<!_)_([^\\n_]+)_(?!_)").findAll(raw).forEach { m ->
                addStyle(markerStyle, m.range.first, m.range.first + 1)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), m.range.first + 1, m.range.last)
                addStyle(markerStyle, m.range.last, m.range.last + 1)
            }
            Regex("~~([^\\n~]+)~~").findAll(raw).forEach { m ->
                addStyle(markerStyle, m.range.first, m.range.first + 2)
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = mutedColor), m.range.first + 2, m.range.last - 1)
                addStyle(markerStyle, m.range.last - 1, m.range.last + 1)
            }
            Regex("==([^\\n=]+)==").findAll(raw).forEach { m ->
                addStyle(markerStyle, m.range.first, m.range.first + 2)
                addStyle(SpanStyle(background = highlightBg, fontWeight = FontWeight.Medium), m.range.first + 2, m.range.last - 1)
                addStyle(markerStyle, m.range.last - 1, m.range.last + 1)
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

private fun formatInlineRichText(raw: String, highlightColor: Color): AnnotatedString {
    val tokenRegex = Regex("(\\*\\*[^\\n*]+\\*\\*|__[^\\n_]+__|~~[^\\n~]+~~|==[^\\n=]+==|(?<!_)_[^\\n_]+_(?!_))")
    return buildAnnotatedString {
        var cursor = 0
        tokenRegex.findAll(raw).forEach { match ->
            if (match.range.first > cursor) {
                append(raw.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(token.substring(2, token.length - 2))
                    }
                }
                token.startsWith("__") && token.endsWith("__") && token.length > 4 -> {
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        append(token.substring(2, token.length - 2))
                    }
                }
                token.startsWith("~~") && token.endsWith("~~") && token.length > 4 -> {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(token.substring(2, token.length - 2))
                    }
                }
                token.startsWith("==") && token.endsWith("==") && token.length > 4 -> {
                    withStyle(SpanStyle(background = highlightColor, fontWeight = FontWeight.Medium)) {
                        append(token.substring(2, token.length - 2))
                    }
                }
                token.startsWith("_") && token.endsWith("_") && token.length > 2 -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(token.substring(1, token.length - 1))
                    }
                }
                else -> append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < raw.length) {
            append(raw.substring(cursor))
        }
    }
}

@Composable
private fun FormatStationeryBtn(
    label: String,
    tooltip: String = label,
    bold: Boolean = false,
    italic: Boolean = false,
    underline: Boolean = false,
    strike: Boolean = false,
    highlightColor: Color? = null,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalNanaPalette.current
    val bg = when {
        active -> palette.primary
        highlightColor != null -> highlightColor.copy(alpha = 0.72f)
        else -> palette.surface
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, if (active) palette.primary else palette.outline.copy(alpha = 0.7f)),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (bold || active) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = when {
                    underline -> TextDecoration.Underline
                    strike -> TextDecoration.LineThrough
                    else -> TextDecoration.None
                }
            ),
            color = if (active) Color.White else palette.onBackground,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}
