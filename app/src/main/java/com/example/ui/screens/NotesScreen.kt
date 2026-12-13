package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.JsonListHelper
import com.example.data.local.NoteEntity
import com.example.ui.components.*
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ShareExportPayload
import com.example.util.ShareSection

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    lang: String,
    onCreateNote: () -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onToggleFavorite: (NoteEntity) -> Unit,
    onToggleArchive: (NoteEntity) -> Unit,
    onDuplicateNote: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    var search by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Semua, 1 = Favorit, 2 = Arsip
    var selectedFolder by remember { mutableStateOf("ALL") }
    var selectedSubfolder by remember { mutableStateOf("ALL") }
    var isGridMode by remember { mutableStateOf(true) }
    var showShareDialog by remember { mutableStateOf(false) }

    val folders = remember(notes) {
        listOf("ALL") + notes.map { it.folder }.distinct()
    }
    val subfolders = remember(notes, selectedFolder) {
        val base = if (selectedFolder == "ALL") notes else notes.filter { it.folder == selectedFolder }
        val subs = base.mapNotNull { it.subfolder.trim().takeIf(String::isNotEmpty) }.distinct()
        if (subs.isEmpty()) emptyList() else listOf("ALL") + subs
    }

    LaunchedEffect(selectedFolder) {
        selectedSubfolder = "ALL"
    }

    val filtered = remember(notes, search, activeTab, selectedFolder, selectedSubfolder) {
        notes.filter { n ->
            val tabMatch = when (activeTab) {
                1 -> n.isFavorite && !n.isArchived
                2 -> n.isArchived
                else -> !n.isArchived
            }
            val folderMatch = selectedFolder == "ALL" || n.folder == selectedFolder
            val subfolderMatch = selectedSubfolder == "ALL" || n.subfolder.equals(selectedSubfolder, ignoreCase = true)
            val qMatch = search.isBlank() ||
                n.title.contains(search, ignoreCase = true) ||
                n.content.contains(search, ignoreCase = true) ||
                n.tags.contains(search, ignoreCase = true) ||
                n.subfolder.contains(search, ignoreCase = true)
            tabMatch && folderMatch && subfolderMatch && qMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Kembali")
                }
                Column {
                    Text(
                        strings.t("Notes", "Catatan"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FrauncesFontFamily
                    )
                    Text(
                        strings.t("${notes.count { !it.isArchived }} active notes", "${notes.count { !it.isArchived }} catatan aktif"),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurfaceMuted
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { isGridMode = !isGridMode },
                    modifier = Modifier.testTag("notes_layout_toggle")
                ) {
                    Icon(
                        if (isGridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = if (isGridMode) "Tampilan Daftar" else "Tampilan Grid"
                    )
                }
                IconButton(onClick = { showShareDialog = true }, modifier = Modifier.testTag("notes_share_btn")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan Catatan")
                }
                IconButton(onClick = onCreateNote, modifier = Modifier.testTag("notes_add_btn")) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = "Catatan Baru", tint = palette.primary)
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.t("Search notes, subfolder or tags...", "Cari judul, isi, subfolder, atau tag...")) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Tabs: Semua / Favorit / Arsip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to strings.t("All (${notes.count { !it.isArchived }})", "Semua (${notes.count { !it.isArchived }})"),
                    1 to strings.t("Favorites (${notes.count { it.isFavorite && !it.isArchived }})", "Favorit (${notes.count { it.isFavorite && !it.isArchived }})"),
                    2 to strings.t("Archive (${notes.count { it.isArchived }})", "Arsip (${notes.count { it.isArchived }})")
                ).forEach { (idx, label) ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Folder filter
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                folders.forEach { f ->
                    FilterChip(
                        selected = selectedFolder == f,
                        onClick = { selectedFolder = f },
                        label = {
                            Text(if (f == "ALL") strings.t("All Folders", "Semua Folder") else "📁 ${strings.categoryLabel(f)}")
                        }
                    )
                }
            }

            if (subfolders.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subfolders.forEach { sf ->
                        FilterChip(
                            selected = selectedSubfolder == sf,
                            onClick = { selectedSubfolder = sf },
                            label = { Text(if (sf == "ALL") "Semua Subfolder" else "↳ $sf") }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                CuteEmptyState(
                    title = when (activeTab) {
                        1 -> strings.t("No favorite notes yet", "Belum ada catatan favorit")
                        2 -> strings.t("Archive is empty", "Arsip masih kosong")
                        else -> strings.t("No notes yet", "Belum ada catatan")
                    },
                    subtitle = strings.t(
                        "Open the creative note studio with formatting, subfolders & autosave.",
                        "Buka studio catatan kreatif dengan sampul estetik, subfolder & simpan otomatis."
                    ),
                    actionLabel = if (activeTab == 2) null else strings.t("New Note", "Catatan Baru"),
                    onAction = if (activeTab == 2) null else onCreateNote
                )
            }
        } else if (isGridMode) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { note ->
                    NoteItemCard(
                        note = note,
                        lang = lang,
                        compact = true,
                        onOpen = { onOpenNote(note) },
                        onTogglePin = { onTogglePin(note) },
                        onToggleFavorite = { onToggleFavorite(note) },
                        onToggleArchive = { onToggleArchive(note) },
                        onDuplicate = { onDuplicateNote(note) },
                        onDelete = { onDeleteNote(note) }
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { note ->
                    NoteItemCard(
                        note = note,
                        lang = lang,
                        compact = false,
                        onOpen = { onOpenNote(note) },
                        onTogglePin = { onTogglePin(note) },
                        onToggleFavorite = { onToggleFavorite(note) },
                        onToggleArchive = { onToggleArchive(note) },
                        onDuplicate = { onDuplicateNote(note) },
                        onDelete = { onDeleteNote(note) }
                    )
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (showShareDialog) {
        ShareExportDialog(
            payload = ShareExportPayload(
                title = strings.t("My Notes", "Catatanku"),
                subtitle = DateUtils.formatFullDate(DateUtils.todayEpochDay(), lang),
                sections = listOf(
                    ShareSection(
                        strings.t("Notes", "Catatan"),
                        filtered.map { "${it.title}: ${it.content.take(80)}" }
                    )
                )
            ),
            onDismiss = { showShareDialog = false },
            onFeedback = onFeedback
        )
    }
}

@Composable
private fun NoteItemCard(
    note: NoteEntity,
    lang: String,
    compact: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val tagColor = colorForTagKey(note.colorKey)
    val checklist = remember(note.checklistJson) { JsonListHelper.parseSubtasks(note.checklistJson) }
    val wordCount = remember(note.content) {
        note.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Surface(
        shape = palette.cardShape(),
        color = palette.surface,
        border = BorderStroke(1.2.dp, tagColor.copy(alpha = 0.55f)),
        shadowElevation = palette.cardElevation,
        modifier = Modifier
            .fillMaxWidth()
            .clip(palette.cardShape())
            .clickable(onClick = onOpen)
    ) {
        Column {
            // Cover Style header band
            when (note.coverStyle) {
                "PASTEL_BAND" -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .background(tagColor.copy(alpha = 0.72f))
                )
                "KAWAII_HEADER" -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tagColor.copy(alpha = 0.24f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        NanaSvgIcon(kind = NanaIconKind.NOTES, size = 14.dp)
                        Text("Nunu Note", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    NanaSvgIcon(kind = NanaIconKind.SPARKLE, size = 14.dp)
                }
                "DOT_GRID" -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tagColor.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                ) {
                    Text("• • • • • • • •", style = MaterialTheme.typography.labelSmall, color = tagColor)
                }
            }

            Column(modifier = Modifier.padding(if (compact) 12.dp else 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (note.isPinned) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Disematkan",
                                tint = palette.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            note.title,
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = if (compact) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            if (note.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Favorit",
                            tint = if (note.isFavorite) palette.tagCream else palette.onSurfaceMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (note.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        cleanNotePreviewSnippet(note.content),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        maxLines = if (compact) 4 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (checklist.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "☑ ${checklist.count { it.done }}/${checklist.size} ${strings.t("items", "checklist")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryPill(text = strings.categoryLabel(note.folder), color = tagColor)
                    if (note.subfolder.isNotBlank()) {
                        CategoryPill(text = note.subfolder, color = palette.tagBlue)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (compact) "$wordCount kata"
                        else "$wordCount kata • ${DateUtils.formatTimestamp(note.updatedAt, lang)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = palette.onSurfaceMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                            Icon(
                                if (note.isPinned) Icons.Rounded.PushPin else Icons.Rounded.OutlinedFlag,
                                contentDescription = "Sematkan",
                                tint = if (note.isPinned) palette.primary else palette.onSurfaceMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(onClick = onToggleArchive, modifier = Modifier.size(28.dp)) {
                            Icon(
                                if (note.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Inventory2,
                                contentDescription = if (note.isArchived) "Pulihkan" else "Arsipkan",
                                tint = palette.onSurfaceMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (!compact) {
                            IconButton(onClick = onDuplicate, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplikasi", modifier = Modifier.size(15.dp))
                            }
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun cleanNotePreviewSnippet(raw: String): String {
    return raw.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != "---" }
        .joinToString("\n") { line ->
            line.removePrefix("## ")
                .removePrefix("# ")
                .removePrefix("> ")
        }
        .replace("**", "")
        .replace("__", "")
        .replace("~~", "")
        .replace("==", "")
        .replace(Regex("(?<!\\w)_([^\\n_]+)_(?!\\w)"), "$1")
}
