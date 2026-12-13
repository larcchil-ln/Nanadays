package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    task: TaskEntity,
    reminder: ReminderEntity?,
    lang: String,
    onToggleComplete: (TaskEntity) -> Unit,
    onUpdateStatus: (TaskEntity, String) -> Unit,
    onToggleSubtask: (TaskEntity, String) -> Unit,
    onStartFocus: (TaskEntity) -> Unit,
    onEdit: () -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onOpenReminderSettings: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current
    val today = remember { DateUtils.todayEpochDay() }
    val accent = colorForTagKey(task.colorKey)
    val normPrio = normalizePriority(task.priority)
    val subtasks = remember(task.subtasksJson) { JsonListHelper.parseSubtasks(task.subtasksJson) }
    val attachments = remember(task.attachmentPathsJson) { JsonListHelper.parseStringList(task.attachmentPathsJson) }
    val tags = remember(task.tags) { task.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() } }
    val isOverdue = !task.isCompleted && task.dueEpochDay != null && task.dueEpochDay < today

    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("task_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.t("Back", "Kembali"))
                    }
                },
                title = {
                    Text(
                        strings.t("Task Details", "Detail Tugas"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("task_detail_edit")) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.t("Edit", "Edit"))
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("task_detail_delete")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.t("Delete", "Hapus"), tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Card
            item {
                NanaCard(accentStripeColor = accent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedCuteCheckbox(
                            checked = task.isCompleted,
                            accentColor = accent,
                            onToggle = { onToggleComplete(task) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CategoryPill(text = strings.priorityLabel(normPrio), color = accent)
                                CategoryPill(text = strings.categoryLabel(task.category), color = palette.tagBlue)
                                if (isOverdue) {
                                    CategoryPill(
                                        text = strings.t("Overdue", "Terlewat"),
                                        color = MaterialTheme.colorScheme.errorContainer
                                    )
                                }
                            }
                        }
                    }

                    if (task.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tags.forEach { t ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.surfaceVariant
                                ) {
                                    Text(
                                        "#$t",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Kanban Status Switcher
            item {
                NanaCard {
                    Text(
                        strings.t("Task Status", "Status Pengerjaan"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "TODO" to strings.t("To Do", "Belum"),
                            "IN_PROGRESS" to strings.t("Doing", "Dikerjakan"),
                            "DONE" to strings.t("Done", "Selesai")
                        ).forEach { (statusKey, label) ->
                            val selected = task.status == statusKey || (task.isCompleted && statusKey == "DONE")
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateStatus(task, statusKey) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Dates, Time & Reminder Info
            item {
                NanaCard {
                    Text(
                        strings.t("Schedule & Reminder", "Waktu & Pengingat"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    DetailMetaRow(
                        icon = Icons.Rounded.EventAvailable,
                        label = strings.t("Start Date", "Tanggal Mulai"),
                        value = task.startEpochDay?.let { DateUtils.formatFullDate(it, lang) }
                            ?: strings.t("Not set", "Tidak ditentukan")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailMetaRow(
                        icon = Icons.Rounded.Event,
                        label = strings.t("Due Date", "Tenggat"),
                        value = task.dueEpochDay?.let { DateUtils.formatFullDate(it, lang) }
                            ?: strings.t("No deadline", "Tanpa tenggat")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val timeText = if (task.startHour != null && task.endHour != null) {
                        "${DateUtils.formatTime(task.startHour, task.startMinute ?: 0)} – ${DateUtils.formatTime(task.endHour, task.endMinute ?: 0)}"
                    } else {
                        strings.t("Flexible (No specific time)", "Fleksibel (Tanpa jam khusus)")
                    }
                    DetailMetaRow(
                        icon = Icons.Rounded.Schedule,
                        label = strings.t("Time Window", "Jam Pengerjaan"),
                        value = timeText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailMetaRow(
                        icon = Icons.Rounded.Timer,
                        label = strings.t("Estimated Duration", "Estimasi Durasi"),
                        value = DateUtils.formatDuration(task.estimatedMinutes, lang)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailMetaRow(
                        icon = Icons.Rounded.Repeat,
                        label = strings.t("Recurrence", "Pengulangan"),
                        value = strings.recurrenceLabel(task.recurrence)
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.outline.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (task.hasReminder) strings.t("Reminder Active", "Alarm Pengingat Aktif")
                                else strings.t("No reminder", "Pengingat Tidak Aktif"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val remDesc = when {
                                reminder != null && reminder.isActive ->
                                    "${DateUtils.formatTimestamp(reminder.triggerAtMillis, lang)} • ${if (reminder.soundEnabled) reminder.soundKey else "SENYAP"}"
                                task.hasReminder ->
                                    "${DateUtils.formatTime(task.startHour ?: task.reminderHour, task.startMinute ?: task.reminderMinute)} (${task.reminderMinutesBefore} mnt sblm)"
                                else -> strings.t("Tap Edit to set an alarm", "Ketuk Edit untuk atur alarm")
                            }
                            Text(
                                remDesc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onOpenReminderSettings) {
                            Text(strings.t("Alarms", "Pengaturan"))
                        }
                    }
                }
            }

            // Subtasks Checklist
            if (subtasks.isNotEmpty()) {
                item {
                    val doneCount = subtasks.count { it.done }
                    NanaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.t("Subtasks", "Subtugas"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            CategoryPill(text = "$doneCount/${subtasks.size}", color = palette.tagSage)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { doneCount.toFloat() / subtasks.size.coerceAtLeast(1) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = palette.primary,
                            trackColor = palette.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        subtasks.forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnimatedCuteCheckbox(
                                    checked = st.done,
                                    accentColor = palette.primary,
                                    onToggle = { onToggleSubtask(task, st.id) }
                                )
                                Text(
                                    text = st.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (st.done) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Attachments
            if (attachments.isNotEmpty()) {
                item {
                    NanaCard {
                        Text(strings.t("Attachments", "Lampiran"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            attachments.forEach { path ->
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Lampiran tugas",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Action CTAs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!task.isCompleted) {
                        OutlinedButton(
                            onClick = { onStartFocus(task) },
                            shape = palette.buttonShape(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.t("Focus Now", "Mode Fokus"))
                        }
                    }
                    Button(
                        onClick = onEdit,
                        shape = palette.buttonShape(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.t("Edit Task", "Ubah Tugas"))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.t("Delete Task?", "Hapus Tugas?")) },
            text = { Text(strings.t("This task will be permanently removed.", "Tugas ini beserta alarmnya akan dihapus.")) },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.t("Cancel", "Batal")) }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDelete(task)
                        showDeleteConfirm = false
                        onBack()
                    }
                ) { Text(strings.t("Delete", "Hapus")) }
            }
        )
    }
}

@Composable
private fun DetailMetaRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    val palette = LocalNanaPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.SemiBold)
        }
    }
}
