package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import java.io.File
import java.util.UUID

@Composable
fun TaskEditorScreen(
    existingTask: TaskEntity?,
    defaultDueEpoch: Long?,
    lang: String,
    onPickAndCopyPhoto: (Uri, (String) -> Unit) -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: ((TaskEntity) -> Unit)? = null,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current

    var title by remember(existingTask) { mutableStateOf(existingTask?.title ?: "") }
    var description by remember(existingTask) { mutableStateOf(existingTask?.notes ?: "") }
    var priority by remember(existingTask) {
        mutableStateOf(normalizePriority(existingTask?.priority ?: "MEDIUM"))
    }
    var category by remember(existingTask) { mutableStateOf(existingTask?.category ?: "Personal") }
    var colorKey by remember(existingTask) { mutableStateOf(existingTask?.colorKey ?: "peach") }
    var tags by remember(existingTask) {
        mutableStateOf(
            existingTask?.tags?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        )
    }
    var tagInput by remember { mutableStateOf("") }

    var startEpoch by remember(existingTask) { mutableStateOf(existingTask?.startEpochDay) }
    var dueEpoch by remember(existingTask) { mutableStateOf(existingTask?.dueEpochDay ?: defaultDueEpoch) }
    var startHour by remember(existingTask) { mutableStateOf(existingTask?.startHour) }
    var startMinute by remember(existingTask) { mutableStateOf(existingTask?.startMinute) }
    var endHour by remember(existingTask) { mutableStateOf(existingTask?.endHour) }
    var endMinute by remember(existingTask) { mutableStateOf(existingTask?.endMinute) }
    var estimatedMinutes by remember(existingTask) { mutableIntStateOf(existingTask?.estimatedMinutes ?: 30) }

    var hasReminder by remember(existingTask) { mutableStateOf(existingTask?.hasReminder ?: false) }
    var reminderHour by remember(existingTask) { mutableIntStateOf(existingTask?.reminderHour ?: 9) }
    var reminderMinute by remember(existingTask) { mutableIntStateOf(existingTask?.reminderMinute ?: 0) }
    var reminderMinutesBefore by remember(existingTask) { mutableIntStateOf(existingTask?.reminderMinutesBefore ?: 15) }
    var soundEnabled by remember(existingTask) { mutableStateOf(existingTask?.soundEnabled ?: true) }
    var soundKey by remember(existingTask) { mutableStateOf(existingTask?.soundKey ?: "CHIME") }
    var status by remember(existingTask) { mutableStateOf(existingTask?.status ?: if (existingTask?.isCompleted == true) "DONE" else "TODO") }
    var recurrence by remember(existingTask) { mutableStateOf(existingTask?.recurrence ?: "NONE") }

    var subtasks by remember(existingTask) {
        mutableStateOf(existingTask?.let { JsonListHelper.parseSubtasks(it.subtasksJson) } ?: emptyList())
    }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var editingSubtaskId by remember { mutableStateOf<String?>(null) }

    var attachments by remember(existingTask) {
        mutableStateOf(existingTask?.let { JsonListHelper.parseStringList(it.attachmentPathsJson) } ?: emptyList())
    }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showTimeRangePicker by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickAndCopyPhoto(uri) { savedPath ->
                attachments = attachments + savedPath
            }
        }
    }

    val categories = listOf("Personal", "Work", "Study", "Health", "Home", "Creative", "Errands")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Full-Screen Header
        Surface(
            color = palette.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                    Column {
                        Text(
                            if (existingTask == null) strings.t("Create Task", "Buat Tugas")
                            else strings.t("Edit Task", "Detail & Edit Tugas"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            strings.t("Detailed task planner", "Perencana tugas terperinci"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (existingTask != null && onDelete != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = true
                            } else {
                                val effectiveStart = startEpoch
                                val effectiveDue = if (effectiveStart != null && dueEpoch != null && dueEpoch!! < effectiveStart) {
                                    effectiveStart
                                } else dueEpoch

                                val nextCompleted = status == "DONE"
                                onSave(
                                    TaskEntity(
                                        id = existingTask?.id ?: 0L,
                                        title = title.trim(),
                                        notes = description.trim(),
                                        dueEpochDay = effectiveDue,
                                        priority = priority,
                                        category = category,
                                        hasReminder = hasReminder,
                                        reminderHour = startHour ?: reminderHour,
                                        reminderMinute = startMinute ?: reminderMinute,
                                        isCompleted = nextCompleted,
                                        completedAt = if (nextCompleted) (existingTask?.completedAt ?: System.currentTimeMillis()) else null,
                                        createdAt = existingTask?.createdAt ?: System.currentTimeMillis(),
                                        tags = tags.joinToString(", "),
                                        startEpochDay = effectiveStart,
                                        startHour = startHour,
                                        startMinute = startMinute,
                                        endHour = endHour,
                                        endMinute = endMinute,
                                        estimatedMinutes = estimatedMinutes,
                                        reminderMinutesBefore = reminderMinutesBefore,
                                        recurrence = recurrence,
                                        subtasksJson = JsonListHelper.serializeSubtasks(subtasks),
                                        attachmentPathsJson = JsonListHelper.serializeStringList(attachments),
                                        colorKey = colorKey,
                                        status = status,
                                        soundEnabled = soundEnabled && soundKey != "SILENT",
                                        soundKey = soundKey
                                    )
                                )
                                onBack()
                            }
                        },
                        shape = palette.buttonShape(),
                        modifier = Modifier.testTag("save_task_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.t("Save", "Simpan"))
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Title, Description & Color Label
            item {
                NanaCard {
                    Text(strings.t("Task Essentials", "Informasi Tugas"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; titleError = false },
                        label = { Text(strings.t("Task title *", "Judul tugas *")) },
                        isError = titleError,
                        supportingText = if (titleError) {
                            { Text(strings.t("Please enter a task title", "Judul tugas wajib diisi")) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.t("Detailed description", "Deskripsi terperinci")) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.t("Color Label", "Label Warna"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    ColorTagSelector(selectedKey = colorKey, onSelect = { colorKey = it })
                }
            }

            // 2. Priority, Category & Custom Tags
            item {
                NanaCard {
                    Text(strings.t("Priority & Organization", "Prioritas & Kategori"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val prios = listOf(
                            "URGENT" to palette.tagPeach,
                            "HIGH" to palette.tagPink,
                            "MEDIUM" to palette.tagLavender,
                            "LOW" to palette.tagSage
                        )
                        prios.forEach { (pKey, pColor) ->
                            val selected = priority == pKey
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) pColor else palette.surfaceVariant,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.onBackground else palette.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { priority = pKey }
                            ) {
                                Text(
                                    text = strings.priorityLabel(pKey),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = palette.onBackground,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.t("Task Status", "Status Tugas"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "TODO" to strings.t("To Do", "Belum"),
                            "IN_PROGRESS" to strings.t("Doing", "Dikerjakan"),
                            "DONE" to strings.t("Done", "Selesai")
                        ).forEach { (sKey, sLbl) ->
                            FilterChip(
                                selected = status == sKey,
                                onClick = { status = sKey },
                                label = { Text(sLbl) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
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

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.t("Custom Tags", "Tag Kustom"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = tagInput,
                            onValueChange = { tagInput = it },
                            placeholder = { Text(strings.t("Add a tag...", "Tambah tag...")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            enabled = tagInput.isNotBlank(),
                            onClick = {
                                val cleaned = tagInput.trim().removePrefix("#")
                                if (cleaned.isNotEmpty() && cleaned !in tags) {
                                    tags = tags + cleaned
                                }
                                tagInput = ""
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add tag")
                        }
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
                                    trailingIcon = {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Schedule, Dates, Time & Duration
            item {
                NanaCard {
                    Text(strings.t("Dates & Time Block", "Tanggal & Estimasi Waktu"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PickerFieldTile(
                            label = strings.t("Start Date", "Tanggal Mulai"),
                            value = startEpoch?.let { DateUtils.formatShortDate(it, lang) } ?: strings.t("Optional", "Opsional"),
                            icon = Icons.Rounded.EventAvailable,
                            onClick = { showStartDatePicker = true },
                            modifier = Modifier.weight(1f).testTag("task_start_date_btn")
                        )
                        PickerFieldTile(
                            label = strings.t("Due Date", "Tenggat"),
                            value = dueEpoch?.let { DateUtils.formatShortDate(it, lang) } ?: strings.t("No deadline", "Tanpa tenggat"),
                            icon = Icons.Rounded.Event,
                            onClick = { showDueDatePicker = true },
                            modifier = Modifier.weight(1f).testTag("task_due_date_btn")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val timeDisplay = if (startHour != null && endHour != null) {
                        "${DateUtils.formatTime(startHour!!, startMinute ?: 0)} – ${DateUtils.formatTime(endHour!!, endMinute ?: 0)}"
                    } else {
                        strings.t("Set start & end time", "Atur jam mulai & selesai")
                    }
                    PickerFieldTile(
                        label = strings.t("Time Window", "Rentang Waktu"),
                        value = timeDisplay,
                        icon = Icons.Rounded.Schedule,
                        onClick = { showTimeRangePicker = true },
                        modifier = Modifier.fillMaxWidth().testTag("task_time_range_btn")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        strings.t(
                            "Estimated Duration: ${DateUtils.formatDuration(estimatedMinutes, lang)}",
                            "Estimasi Durasi: ${DateUtils.formatDuration(estimatedMinutes, lang)}"
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 45, 60, 90, 120).forEach { mins ->
                            FilterChip(
                                selected = estimatedMinutes == mins,
                                onClick = { estimatedMinutes = mins },
                                label = { Text(DateUtils.formatDuration(mins, lang)) }
                            )
                        }
                    }
                }
            }

            // 4. Reminder & Recurrence
            item {
                NanaCard {
                    Text(strings.t("Reminders & Repeat", "Pengingat & Pengulangan"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.t("Enable reminder", "Aktifkan pengingat"))
                        Switch(checked = hasReminder, onCheckedChange = { hasReminder = it })
                    }
                    if (hasReminder) {
                        if (startHour == null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            PickerFieldTile(
                                label = strings.t("Reminder Time", "Jam Pengingat"),
                                value = DateUtils.formatTime(reminderHour, reminderMinute),
                                icon = Icons.Rounded.NotificationsActive,
                                onClick = { showReminderTimePicker = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0 to strings.t("At time", "Tepat waktu"),
                                5 to strings.t("5m before", "5 mnt sblm"),
                                15 to strings.t("15m before", "15 mnt sblm"),
                                30 to strings.t("30m before", "30 mnt sblm"),
                                60 to strings.t("1h before", "1 jam sblm"),
                                1440 to strings.t("1d before", "1 hari sblm")
                            )
                                .forEach { (mins, lbl) ->
                                    FilterChip(
                                        selected = reminderMinutesBefore == mins,
                                        onClick = { reminderMinutesBefore = mins },
                                        label = { Text(lbl) }
                                    )
                                }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.t("Alarm sound", "Suara pengingat"), style = MaterialTheme.typography.labelLarge)
                            Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
                        }
                        if (soundEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("CHIME" to "Nada Jelas 🔔", "GENTLE" to "Lembut ✨", "SILENT" to "Senyap 🔕").forEach { (k, lbl) ->
                                    FilterChip(
                                        selected = soundKey == k,
                                        onClick = { soundKey = k },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.t("Recurring Schedule", "Jadwal Berulang"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("NONE", "DAILY", "WEEKLY", "MONTHLY").forEach { rKey ->
                            FilterChip(
                                selected = recurrence == rKey,
                                onClick = { recurrence = rKey },
                                label = { Text(strings.recurrenceLabel(rKey)) }
                            )
                        }
                    }
                }
            }

            // 5. Subtasks & Checklist
            item {
                NanaCard {
                    val doneSubs = subtasks.count { it.done }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.t("Subtasks & Checklist", "Subtugas & Checklist"), style = MaterialTheme.typography.titleMedium)
                        if (subtasks.isNotEmpty()) {
                            CategoryPill(text = "$doneSubs/${subtasks.size}", color = palette.tagSage)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newSubtaskTitle,
                            onValueChange = { newSubtaskTitle = it },
                            placeholder = { Text(strings.t("Add a step...", "Tambah langkah...")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("subtask_input")
                        )
                        FilledTonalButton(
                            enabled = newSubtaskTitle.isNotBlank(),
                            modifier = Modifier.testTag("subtask_add_btn"),
                            onClick = {
                                subtasks = subtasks + SubtaskItem(
                                    id = UUID.randomUUID().toString(),
                                    title = newSubtaskTitle.trim(),
                                    done = false
                                )
                                newSubtaskTitle = ""
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    subtasks.forEach { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedCuteCheckbox(
                                checked = st.done,
                                accentColor = palette.primary,
                                onToggle = {
                                    subtasks = subtasks.map { if (it.id == st.id) it.copy(done = !it.done) else it }
                                }
                            )
                            if (editingSubtaskId == st.id) {
                                OutlinedTextField(
                                    value = st.title,
                                    onValueChange = { updated ->
                                        subtasks = subtasks.map { if (it.id == st.id) it.copy(title = updated) else it }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { editingSubtaskId = null }) {
                                    Icon(Icons.Rounded.Done, contentDescription = "Finish editing")
                                }
                            } else {
                                Text(
                                    text = st.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { editingSubtaskId = st.id }
                                )
                                IconButton(onClick = { editingSubtaskId = st.id }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit subtask", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { subtasks = subtasks.filterNot { it.id == st.id } }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove subtask", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 6. Photo Attachments
            item {
                NanaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.t("Attachments", "Lampiran"), style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = {
                                attachmentPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.t("Add Image", "Tambah Gambar"))
                        }
                    }
                    if (attachments.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            attachments.forEach { path ->
                                Box(modifier = Modifier.size(96.dp)) {
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = "Task attachment",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clickable { attachments = attachments - path }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(36.dp)) }
        }
    }

    if (showStartDatePicker) {
        NanaDatePickerDialog(
            title = strings.t("Select Start Date", "Pilih Tanggal Mulai"),
            initialEpochDay = startEpoch ?: DateUtils.todayEpochDay(),
            allowClear = true,
            onDismiss = { showStartDatePicker = false },
            onConfirm = { picked ->
                startEpoch = picked
                if (picked != null && dueEpoch != null && dueEpoch!! < picked) {
                    dueEpoch = picked
                }
            }
        )
    }

    if (showDueDatePicker) {
        NanaDatePickerDialog(
            title = strings.t("Select Due Date", "Pilih Tanggal Tenggat"),
            initialEpochDay = dueEpoch ?: startEpoch ?: DateUtils.todayEpochDay(),
            minEpochDay = startEpoch,
            allowClear = true,
            onDismiss = { showDueDatePicker = false },
            onConfirm = { picked -> dueEpoch = picked }
        )
    }

    if (showTimeRangePicker) {
        NanaTimeRangePickerDialog(
            title = strings.t("Task Time Window", "Rentang Waktu Tugas"),
            initialStartHour = startHour ?: 9,
            initialStartMinute = startMinute ?: 0,
            initialEndHour = endHour ?: ((startHour ?: 9) + 1).coerceAtMost(23),
            initialEndMinute = endMinute ?: 0,
            allowFlexibleTime = true,
            onClearTime = {
                startHour = null
                startMinute = null
                endHour = null
                endMinute = null
            },
            onDismiss = { showTimeRangePicker = false },
            onConfirm = { sH, sM, eH, eM, crosses ->
                startHour = sH
                startMinute = sM
                endHour = eH
                endMinute = eM
                estimatedMinutes = DateUtils.durationMinutes(sH, sM, eH, eM, crosses).coerceAtLeast(5)
            }
        )
    }

    if (showReminderTimePicker) {
        NanaSingleTimePickerDialog(
            title = strings.t("Reminder Time", "Waktu Pengingat"),
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            onDismiss = { showReminderTimePicker = false },
            onConfirm = { h, m -> reminderHour = h; reminderMinute = m }
        )
    }

    if (showDeleteConfirm && existingTask != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.t("Delete Task?", "Hapus Tugas?")) },
            text = { Text(strings.t("This task and its subtasks will be removed.", "Tugas ini beserta subtugasnya akan dihapus.")) },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.t("Cancel", "Batal")) } },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDelete(existingTask)
                        showDeleteConfirm = false
                        onBack()
                    }
                ) { Text(strings.t("Delete", "Hapus")) }
            }
        )
    }
}

@Composable
fun PickerFieldTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, palette.outline),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = palette.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
