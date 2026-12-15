package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.JournalEntity
import com.example.ui.components.NanaCard
import com.example.ui.components.NanaDatePickerDialog
import com.example.ui.components.NanaFieldLabel
import com.example.ui.components.NanaIconAction
import com.example.ui.components.NanaPaperNoteField
import com.example.ui.components.NanaSectionLabel
import com.example.ui.components.NanaSingleTimePickerDialog
import com.example.ui.components.NanaTopBar
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import java.io.File

@Composable
fun JournalEditorScreen(
    existingJournal: JournalEntity?,
    lang: String,
    onPickAndCopyPhoto: (Uri, (String) -> Unit) -> Unit,
    onSave: (JournalEntity, Boolean) -> Unit, // entity, isDraft
    onDelete: ((JournalEntity) -> Unit)? = null,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current

    var dateEpoch by remember(existingJournal) { mutableStateOf(existingJournal?.dateEpochDay ?: DateUtils.todayEpochDay()) }
    var timeHour by remember(existingJournal) { mutableIntStateOf(existingJournal?.timeHour ?: DateUtils.currentHour()) }
    var timeMinute by remember(existingJournal) { mutableIntStateOf(existingJournal?.timeMinute ?: DateUtils.currentMinute()) }
    var moodEmoji by remember(existingJournal) { mutableStateOf(existingJournal?.moodEmoji ?: "😊") }
    var moodLabel by remember(existingJournal) { mutableStateOf(existingJournal?.moodLabel ?: "Happy") }
    var title by remember(existingJournal) { mutableStateOf(existingJournal?.title ?: "") }
    var content by remember(existingJournal) { mutableStateOf(existingJournal?.content ?: "") }
    var gratitude by remember(existingJournal) { mutableStateOf(existingJournal?.gratitude ?: "") }
    var highlights by remember(existingJournal) { mutableStateOf(existingJournal?.highlights ?: "") }
    var reflection by remember(existingJournal) { mutableStateOf(existingJournal?.reflection ?: "") }
    var photoPath by remember(existingJournal) { mutableStateOf(existingJournal?.photoPath) }
    var tags by remember(existingJournal) {
        mutableStateOf(
            existingJournal?.tags?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        )
    }
    var tagInput by remember { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf(false) }

    // Peringatan "belum disimpan": aktif kalau teks sudah diubah dari versi tersimpan.
    var showDiscardConfirm by remember { mutableStateOf(false) }
    val hasUnsavedChanges = title != (existingJournal?.title ?: "") ||
        content != (existingJournal?.content ?: "") ||
        gratitude != (existingJournal?.gratitude ?: "") ||
        highlights != (existingJournal?.highlights ?: "") ||
        reflection != (existingJournal?.reflection ?: "")
    BackHandler(enabled = hasUnsavedChanges) { showDiscardConfirm = true }

    val moods = listOf(
        "😊" to "Happy",
        "🌸" to "Grateful",
        "😌" to "Calm",
        "✨" to "Inspired",
        "🔥" to "Motivated",
        "😴" to "Tired",
        "🥺" to "Reflective",
        "🌧️" to "Blue"
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickAndCopyPhoto(uri) { saved -> photoPath = saved }
        }
    }

    fun buildEntity(isDraft: Boolean): JournalEntity {
        val now = System.currentTimeMillis()
        return JournalEntity(
            id = existingJournal?.id ?: 0L,
            dateEpochDay = dateEpoch,
            title = title.trim().ifEmpty { strings.t("Diary Entry", "Catatan Harian") },
            content = content.trim(),
            moodEmoji = moodEmoji,
            moodLabel = moodLabel,
            photoPath = photoPath,
            createdAt = existingJournal?.createdAt ?: now,
            updatedAt = now,
            timeHour = timeHour,
            timeMinute = timeMinute,
            gratitude = gratitude.trim(),
            highlights = highlights.trim(),
            reflection = reflection.trim(),
            tags = tags.joinToString(", "),
            isDraft = isDraft
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.surfaceVariant.copy(alpha = 0.65f),
                        palette.background
                    )
                )
            )
    ) {
        NanaTopBar(
            title = strings.t("Personal Diary", "Jurnal Pribadi"),
            subtitle = if (existingJournal?.isDraft == true) {
                strings.t("Draft recovered", "Draf tersimpan")
            } else {
                strings.t("A page for today", "Halaman hari ini")
            },
            onBack = { if (hasUnsavedChanges) showDiscardConfirm = true else onBack() },
            actions = {
                if (existingJournal != null && onDelete != null) {
                    NanaIconAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Delete",
                        onClick = { showDeleteConfirm = true },
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Date & Time Editorial Stamp
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.outline),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { showDatePicker = true }
                            .testTag("journal_date_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(DateUtils.formatFullDate(dateEpoch, lang), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showTimePicker = true }
                            .testTag("journal_time_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(DateUtils.formatTime(timeHour, timeMinute), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Expressive Mood Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NanaSectionLabel(strings.t("Mood Check-In", "Suasana Hati"))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        moods.forEach { (emoji, label) ->
                            val selected = moodEmoji == emoji
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) palette.primaryContainer else palette.surface,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.primary else palette.outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { moodEmoji = emoji; moodLabel = label }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(emoji, style = MaterialTheme.typography.headlineSmall)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        strings.moodLabel(label),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Editorial Writing Canvas — one wide ruled paper page
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (palette.isDarkByDefault) palette.surfaceVariant.copy(alpha = 0.55f) else Color(0xFFFFFCF5),
                    border = BorderStroke(1.dp, palette.outline),
                    shadowElevation = palette.cardElevation
                ) {
                    Column {
                        TextField(
                            value = title,
                            onValueChange = { title = it; validationError = false },
                            placeholder = {
                                Text(
                                    strings.t("Give today's page a title...", "Beri judul halaman hari ini..."),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FrauncesFontFamily),
                                    color = palette.onSurfaceMuted
                                )
                            },
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FrauncesFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onBackground
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = palette.outline,
                                unfocusedIndicatorColor = palette.outline.copy(alpha = 0.6f)
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("journal_title_input")
                        )

                        NanaPaperNoteField(
                            value = content,
                            onValueChange = { content = it; validationError = false },
                            placeholder = strings.t("Dear Diary, today felt...", "Catatan harianmu, hari ini terasa..."),
                            minLines = 10,
                            maxLines = 60,
                            accent = palette.secondary,
                            bare = true,
                            testTag = "journal_content_input"
                        )

                        if (validationError) {
                            Text(
                                strings.t("Write a title or some diary thoughts first.", "Isi judul atau isi jurnal terlebih dahulu."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Gratitude, Highlights, Reflections Sections — pastel slip notes
            item {
                NanaCard(containerColor = palette.tagPink.copy(alpha = 0.16f), accentStripeColor = palette.tagPink) {
                    NanaSectionLabel(strings.t("Gratitude", "Rasa Syukur"))
                    Spacer(modifier = Modifier.height(6.dp))
                    NanaPaperNoteField(
                        value = gratitude,
                        onValueChange = { gratitude = it },
                        placeholder = strings.t("Three gentle things you're grateful for...", "Hal-hal kecil yang disyukuri hari ini..."),
                        minLines = 2,
                        maxLines = 12,
                        accent = palette.tagPink,
                        bare = true
                    )
                }
            }

            item {
                NanaCard(containerColor = palette.tagPeach.copy(alpha = 0.16f), accentStripeColor = palette.tagPeach) {
                    NanaSectionLabel(strings.t("Highlights of the Day", "Momen Terbaik Hari Ini"))
                    Spacer(modifier = Modifier.height(6.dp))
                    NanaPaperNoteField(
                        value = highlights,
                        onValueChange = { highlights = it },
                        placeholder = strings.t("A smile, a win, or a cozy moment...", "Senyum, pencapaian, atau momen manis..."),
                        minLines = 2,
                        maxLines = 12,
                        accent = palette.tagPeach,
                        bare = true
                    )
                }
            }

            item {
                NanaCard(containerColor = palette.tagLavender.copy(alpha = 0.16f), accentStripeColor = palette.tagLavender) {
                    NanaSectionLabel(strings.t("Personal Reflections", "Refleksi Pribadi"))
                    Spacer(modifier = Modifier.height(6.dp))
                    NanaPaperNoteField(
                        value = reflection,
                        onValueChange = { reflection = it },
                        placeholder = strings.t("What did today teach you?", "Apa pelajaran atau renungan hari ini?"),
                        minLines = 2,
                        maxLines = 12,
                        accent = palette.tagLavender,
                        bare = true
                    )
                }
            }

            // Polaroid Photo & Tags
            item {
                NanaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        NanaSectionLabel(
                            strings.t("Memory Snapshot", "Foto Kenangan"),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (photoPath == null) strings.t("Add Photo", "Tambah Foto") else strings.t("Change", "Ganti"))
                        }
                    }
                    if (photoPath != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box {
                            AsyncImage(
                                model = File(photoPath!!),
                                contentDescription = "Diary photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(30.dp)
                                    .clickable { photoPath = null }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    NanaFieldLabel(strings.t("Tags", "Tag"))
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = tagInput,
                            onValueChange = { tagInput = it },
                            placeholder = { Text(strings.t("e.g. gratitude, weekend", "mis. bersyukur, akhir pekan")) },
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
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Add tag") }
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
                                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        // Bottom Editorial Action Bar: Save Draft vs Publish Entry
        Surface(
            color = palette.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, palette.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (title.isBlank() && content.isBlank() && gratitude.isBlank()) {
                            validationError = true
                        } else {
                            onSave(buildEntity(isDraft = true), true)
                            onBack()
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("save_journal_draft_btn")
                ) {
                    Icon(Icons.Rounded.SaveAs, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.t("Save Draft", "Simpan Draf"))
                }
                Button(
                    onClick = {
                        if (title.isBlank() && content.isBlank() && gratitude.isBlank()) {
                            validationError = true
                        } else {
                            onSave(buildEntity(isDraft = false), false)
                            onBack()
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("save_journal_button")
                ) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.t("Publish Entry", "Terbitkan"))
                }
            }
        }
    }

    if (showDatePicker) {
        NanaDatePickerDialog(
            title = strings.t("Journal Date", "Tanggal Jurnal"),
            initialEpochDay = dateEpoch,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked -> if (picked != null) dateEpoch = picked }
        )
    }

    if (showTimePicker) {
        NanaSingleTimePickerDialog(
            title = strings.t("Entry Time", "Waktu Menulis"),
            initialHour = timeHour,
            initialMinute = timeMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m -> timeHour = h; timeMinute = m }
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(strings.t("Unsaved changes", "Perubahan belum disimpan")) },
            text = {
                Text(
                    strings.t(
                        "Save what you wrote as a draft, or discard it?",
                        "Simpan tulisanmu sebagai draf, atau buang saja?"
                    )
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onBack()
                    }
                ) { Text(strings.t("Discard", "Buang"), color = MaterialTheme.colorScheme.error) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirm = false
                        if (title.isNotBlank() || content.isNotBlank() || gratitude.isNotBlank()) {
                            onSave(buildEntity(isDraft = true), true)
                        }
                        onBack()
                    }
                ) { Text(strings.t("Save Draft", "Simpan Draf")) }
            }
        )
    }

    if (showDeleteConfirm && existingJournal != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.t("Delete Diary Entry?", "Hapus Jurnal?")) },
            text = { Text(strings.t("This journal memory will be permanently removed.", "Catatan jurnal ini akan dihapus permanen.")) },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.t("Cancel", "Batal")) } },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDelete(existingJournal)
                        showDeleteConfirm = false
                        onBack()
                    }
                ) { Text(strings.t("Delete", "Hapus")) }
            }
        )
    }
}
