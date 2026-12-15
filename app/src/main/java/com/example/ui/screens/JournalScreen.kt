package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.JournalEntity
import com.example.ui.components.*
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import java.io.File

@Composable
fun JournalScreen(
    journals: List<JournalEntity>,
    lang: String,
    onCreateJournal: () -> Unit,
    onOpenJournal: (JournalEntity) -> Unit,
    onDeleteJournal: (JournalEntity) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    var filterMode by remember { mutableStateOf("ALL") } // ALL, PUBLISHED, DRAFTS
    var searchQuery by remember { mutableStateOf("") }

    val publishedCount = journals.count { !it.isDraft }
    val draftCount = journals.count { it.isDraft }

    val displayed = remember(journals, filterMode, searchQuery) {
        journals.filter { entry ->
            val modeMatch = when (filterMode) {
                "PUBLISHED" -> !entry.isDraft
                "DRAFTS" -> entry.isDraft
                else -> true
            }
            val qMatch = searchQuery.isBlank() ||
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.content.contains(searchQuery, ignoreCase = true) ||
                entry.gratitude.contains(searchQuery, ignoreCase = true) ||
                entry.tags.contains(searchQuery, ignoreCase = true)
            modeMatch && qMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NanaTopBar(
            title = strings.t("Journal", "Jurnal"),
            subtitle = if (journals.isEmpty()) strings.t("A quiet place for your days", "Ruang tenang untuk harimu")
            else strings.t("$publishedCount entries", "$publishedCount tulisan"),
            onBack = onBack,
            actions = {
                IconButton(onClick = onCreateJournal, modifier = Modifier.testTag("journal_add_btn")) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = "Tulis Jurnal",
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
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = strings.t("Search entries, gratitude or tags", "Cari tulisan, syukur, atau tag")
            )
            NanaSegmented(
                options = listOf(
                    strings.t("All", "Semua"),
                    strings.t("Published", "Terbit"),
                    if (draftCount > 0) strings.t("Drafts $draftCount", "Draf $draftCount")
                    else strings.t("Drafts", "Draf")
                ),
                selectedIndex = when (filterMode) {
                    "PUBLISHED" -> 1
                    "DRAFTS" -> 2
                    else -> 0
                },
                onSelect = {
                    filterMode = when (it) {
                        1 -> "PUBLISHED"
                        2 -> "DRAFTS"
                        else -> "ALL"
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (displayed.isEmpty()) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                CuteEmptyState(
                    title = strings.t("Your journal awaits", "Halaman jurnalmu masih kosong"),
                    subtitle = strings.t(
                        "Write reflections, gratitude and attach a photo of today.",
                        "Tulis refleksi, rasa syukur, dan lampirkan foto harimu."
                    ),
                    actionLabel = strings.t("Write Entry", "Tulis Jurnal"),
                    onAction = onCreateJournal
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayed, key = { it.id }) { entry ->
                    JournalEntryRow(
                        entry = entry,
                        lang = lang,
                        onClick = { onOpenJournal(entry) },
                        onDelete = { onDeleteJournal(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalEntryRow(
    entry: JournalEntity,
    lang: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current

    Surface(
        onClick = onClick,
        shape = palette.cardShape(),
        color = palette.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Date column, quiet editorial rhythm
            Column(
                modifier = Modifier.width(44.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    DateUtils.dayOfMonth(entry.dateEpochDay).toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onBackground
                )
                Text(
                    DateUtils.dayOfWeekShort(entry.dateEpochDay, lang).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = palette.onSurfaceMuted
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.moodEmoji.ifBlank { "•" }, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        entry.title.ifBlank { strings.t("Untitled", "Tanpa judul") },
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (entry.isDraft) {
                        Spacer(modifier = Modifier.width(8.dp))
                        CategoryPill(
                            text = strings.t("Draft", "Draf"),
                            color = palette.tagPeach
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "${strings.moodLabel(entry.moodLabel)} · ${DateUtils.formatTime(entry.timeHour, entry.timeMinute)} · ${DateUtils.formatCompactDate(entry.dateEpochDay, lang)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onSurfaceMuted
                )

                if (entry.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        entry.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onBackground.copy(alpha = 0.86f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (entry.gratitude.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        Text(
                            strings.t("Grateful", "Syukur").uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = palette.onSurfaceMuted,
                            modifier = Modifier.width(66.dp)
                        )
                        Text(
                            entry.gratitude,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onBackground.copy(alpha = 0.76f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (entry.highlights.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row {
                        Text(
                            strings.t("Highlight", "Momen").uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = palette.onSurfaceMuted,
                            modifier = Modifier.width(66.dp)
                        )
                        Text(
                            entry.highlights,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onBackground.copy(alpha = 0.76f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (entry.photoPath != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AsyncImage(
                        model = File(entry.photoPath),
                        contentDescription = "Foto kenangan jurnal",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                if (entry.tags.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        entry.tags.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .take(3)
                            .forEach { tag ->
                                CategoryPill(text = "#$tag", color = palette.tagSage)
                            }
                    }
                }
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus Jurnal",
                    tint = palette.onSurfaceMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
