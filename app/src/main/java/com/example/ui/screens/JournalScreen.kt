package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

    val moodCounts = remember(journals) {
        journals.filter { !it.isDraft }
            .groupingBy { it.moodEmoji to it.moodLabel }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
    }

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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Kembali")
                }
                Column {
                    Text(
                        strings.t("Daily Journal", "Jurnal Harian"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FrauncesFontFamily
                    )
                    Text(
                        strings.t("Private diary, gratitude & memories", "Ruang cerita pribadi, rasa syukur & kenangan"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onCreateJournal, modifier = Modifier.testTag("journal_add_btn")) {
                Icon(Icons.Rounded.AddCircle, contentDescription = "Tulis Jurnal", tint = palette.primary)
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.t("Search memories, gratitude or tags...", "Cari kenangan, rasa syukur, atau tag...")) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterMode == "ALL",
                    onClick = { filterMode = "ALL" },
                    label = { Text(strings.t("All (${journals.size})", "Semua (${journals.size})")) }
                )
                FilterChip(
                    selected = filterMode == "PUBLISHED",
                    onClick = { filterMode = "PUBLISHED" },
                    label = { Text(strings.t("Published", "Terbit")) }
                )
                FilterChip(
                    selected = filterMode == "DRAFTS",
                    onClick = { filterMode = "DRAFTS" },
                    label = { Text(strings.t("Drafts (${journals.count { it.isDraft }})", "Draf (${journals.count { it.isDraft }})")) }
                )
            }
        }

        if (moodCounts.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                moodCounts.forEach { (moodPair, count) ->
                    CategoryPill(
                        text = "${moodPair.first} ${strings.moodLabel(moodPair.second)} ×$count",
                        color = palette.tagPink
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                CuteEmptyState(
                    title = strings.t("Your journal awaits", "Halaman jurnalmu masih kosong"),
                    subtitle = strings.t("Write reflections, gratitude, highlights, and attach memories.", "Yuk tulis ceritamu, hal yang disyukuri, momen terbaik, dan simpan foto."),
                    actionLabel = strings.t("Write Entry", "Tulis Jurnal"),
                    onAction = onCreateJournal
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayed, key = { it.id }) { entry ->
                    StationeryWashiCard(
                        tapeColor = if (entry.isDraft) palette.tagPeach else palette.tagPink,
                        onClick = { onOpenJournal(entry) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(entry.moodEmoji, style = MaterialTheme.typography.headlineMedium)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            entry.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontFamily = FrauncesFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (entry.isDraft) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            CategoryPill(text = strings.t("Draft", "Draf"), color = palette.tagPeach)
                                        }
                                    }
                                    Text(
                                        "${DateUtils.formatFullDate(entry.dateEpochDay, lang)} • ${DateUtils.formatTime(entry.timeHour, entry.timeMinute)} • ${strings.moodLabel(entry.moodLabel)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteJournal(entry) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Jurnal")
                            }
                        }
                        if (entry.content.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(entry.content, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                        }
                        if (entry.gratitude.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "🌸 ${entry.gratitude}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        if (entry.highlights.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "✨ ${entry.highlights}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        if (entry.tags.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                entry.tags.split(",").joinToString(" ") { "#${it.trim()}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary
                            )
                        }
                        if (entry.photoPath != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AsyncImage(
                                model = File(entry.photoPath),
                                contentDescription = "Foto kenangan jurnal",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}
