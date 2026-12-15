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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.JsonListHelper
import com.example.data.local.NoteEntity
import com.example.ui.components.*
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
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

    val activeCount = notes.count { !it.isArchived }

    Column(modifier = Modifier.fillMaxSize()) {
        NanaTopBar(
            title = strings.t("Notes", "Catatan"),
            subtitle = strings.t("$activeCount active", "$activeCount aktif"),
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { isGridMode = !isGridMode },
                    modifier = Modifier.testTag("notes_layout_toggle")
                ) {
                    Icon(
                        if (isGridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = if (isGridMode) "Tampilan Daftar" else "Tampilan Grid",
                        tint = palette.onBackground,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = { showShareDialog = true },
                    modifier = Modifier.testTag("notes_share_btn")
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Bagikan Catatan",
                        tint = palette.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onCreateNote,
                    modifier = Modifier.testTag("notes_add_btn")
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Catatan Baru",
                        tint = palette.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NanaSearchField(
                value = search,
                onValueChange = { search = it },
                placeholder = strings.t("Search notes or tags", "Cari catatan atau tag")
            )
            NanaSegmented(
                options = listOf(
                    strings.t("All", "Semua"),
                    strings.t("Favorites", "Favorit"),
                    strings.t("Archive", "Arsip")
                ),
                selectedIndex = activeTab,
                onSelect = { activeTab = it }
            )

            if (folders.size > 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    folders.forEach { f ->
                        QuietFilterPill(
                            label = if (f == "ALL") strings.t("All folders", "Semua folder")
                            else strings.categoryLabel(f),
                            selected = selectedFolder == f,
                            onClick = { selectedFolder = f }
                        )
                    }
                }
            }

            if (subfolders.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subfolders.forEach { sf ->
                        QuietFilterPill(
                            label = if (sf == "ALL") strings.t("All subfolders", "Semua subfolder") else sf,
                            selected = selectedSubfolder == sf,
                            small = true,
                            onClick = { selectedSubfolder = sf }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                CuteEmptyState(
                    title = when (activeTab) {
                        1 -> strings.t("No favorite notes yet", "Belum ada catatan favorit")
                        2 -> strings.t("Archive is empty", "Arsip masih kosong")
                        else -> strings.t("No notes yet", "Belum ada catatan")
                    },
                    subtitle = strings.t(
                        "Notes with headings, checklists and folders. Saved automatically.",
                        "Catatan dengan judul, checklist, dan folder. Tersimpan otomatis."
                    ),
                    actionLabel = if (activeTab == 2) null else strings.t("New Note", "Catatan Baru"),
                    onAction = if (activeTab == 2) null else onCreateNote
                )
            }
        } else if (isGridMode) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { note ->
                    NoteGridCard(
                        note = note,
                        lang = lang,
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
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { note ->
                    NoteListRow(
                        note = note,
                        lang = lang,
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
private fun QuietFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    small: Boolean = false
) {
    val palette = LocalNanaPalette.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) palette.onBackground else palette.surface,
        border = if (selected) null else BorderStroke(1.dp, palette.outline),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            label,
            style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            color = if (selected) palette.surface else palette.onSurfaceMuted,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun NoteActionsMenu(
    note: NoteEntity,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalNanaStrings.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(28.dp)) {
            Icon(
                Icons.Outlined.MoreHoriz,
                contentDescription = "Menu catatan",
                modifier = Modifier.size(18.dp),
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        if (note.isPinned) strings.t("Unpin", "Lepas sematan")
                        else strings.t("Pin", "Sematkan")
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                onClick = { expanded = false; onTogglePin() }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (note.isFavorite) strings.t("Remove favorite", "Hapus favorit")
                        else strings.t("Add favorite", "Jadikan favorit")
                    )
                },
                leadingIcon = {
                    Icon(
                        if (note.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = null
                    )
                },
                onClick = { expanded = false; onToggleFavorite() }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (note.isArchived) strings.t("Restore", "Pulihkan")
                        else strings.t("Archive", "Arsipkan")
                    )
                },
                leadingIcon = {
                    Icon(
                        if (note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                        contentDescription = null
                    )
                },
                onClick = { expanded = false; onToggleArchive() }
            )
            DropdownMenuItem(
                text = { Text(strings.t("Duplicate", "Duplikasi")) },
                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                onClick = { expanded = false; onDuplicate() }
            )
            DropdownMenuItem(
                text = { Text(strings.t("Delete", "Hapus")) },
                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                onClick = { expanded = false; onDelete() }
            )
        }
    }
}

@Composable
private fun NoteMetaRow(note: NoteEntity, lang: String, compact: Boolean) {
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current
    val checklist = remember(note.checklistJson) { JsonListHelper.parseSubtasks(note.checklistJson) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryPill(text = strings.categoryLabel(note.folder), color = colorForTagKey(note.colorKey))
        if (note.subfolder.isNotBlank() && !compact) {
            Spacer(modifier = Modifier.width(6.dp))
            CategoryPill(text = note.subfolder, color = palette.tagBlue)
        }
        if (checklist.isNotEmpty()) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                "${checklist.count { it.done }}/${checklist.size}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onSurfaceMuted
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            if (compact) strings.t("Edited", "Diubah") + " " + DateUtils.formatTimestamp(note.updatedAt, lang).substringAfter(", ")
            else DateUtils.formatTimestamp(note.updatedAt, lang),
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun NoteGridCard(
    note: NoteEntity,
    lang: String,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalNanaPalette.current
    val accent = colorForTagKey(note.colorKey)
    val checklist = remember(note.checklistJson) { JsonListHelper.parseSubtasks(note.checklistJson) }

    Surface(
        onClick = onOpen,
        shape = palette.cardShape(),
        color = if (palette.isDarkByDefault) palette.surface else Color(0xFFFFFCF5),
        border = BorderStroke(1.dp, palette.outline),
        shadowElevation = palette.cardElevation,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accent.copy(alpha = 0.75f))
            )
            Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    if (note.isPinned) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = palette.onSurfaceMuted,
                            modifier = Modifier.padding(top = 4.dp).size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        note.title.ifBlank { stringPlaceholder() },
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(top = 1.dp)
                    )
                    if (note.isFavorite) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = palette.tertiary,
                            modifier = Modifier.padding(top = 4.dp).size(14.dp)
                        )
                    }
                    NoteActionsMenu(
                        note = note,
                        onTogglePin = onTogglePin,
                        onToggleFavorite = onToggleFavorite,
                        onToggleArchive = onToggleArchive,
                        onDuplicate = onDuplicate,
                        onDelete = onDelete
                    )
                }
                if (note.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        cleanNotePreviewSnippet(note.content),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (checklist.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "${checklist.count { it.done }} / ${checklist.size} " + LocalNanaStrings.current.t("done", "selesai"),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                NoteMetaRow(note = note, lang = lang, compact = true)
            }
        }
    }
}

@Composable
private fun NoteListRow(
    note: NoteEntity,
    lang: String,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalNanaPalette.current
    val accent = colorForTagKey(note.colorKey)

    Surface(
        onClick = onOpen,
        shape = palette.cardShape(),
        color = if (palette.isDarkByDefault) palette.surface else Color(0xFFFFFCF5),
        border = BorderStroke(1.dp, palette.outline),
        shadowElevation = palette.cardElevation,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .heightIn(min = 56.dp)
                    .fillMaxHeight()
                    .background(accent.copy(alpha = 0.75f))
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        note.title.ifBlank { stringPlaceholder() },
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (note.isPinned) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = palette.onSurfaceMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    if (note.isFavorite) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = palette.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    NoteActionsMenu(
                        note = note,
                        onTogglePin = onTogglePin,
                        onToggleFavorite = onToggleFavorite,
                        onToggleArchive = onToggleArchive,
                        onDuplicate = onDuplicate,
                        onDelete = onDelete
                    )
                }
                if (note.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        cleanNotePreviewSnippet(note.content),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                NoteMetaRow(note = note, lang = lang, compact = false)
            }
        }
    }
}

@Composable
private fun stringPlaceholder(): String =
    LocalNanaStrings.current.t("Untitled", "Tanpa judul")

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
