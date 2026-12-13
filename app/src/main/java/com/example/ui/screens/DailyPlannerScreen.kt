package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleEntity
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.*

@Composable
fun DailyPlannerScreen(
    schedules: List<ScheduleEntity>,
    lang: String,
    selectedDateEpoch: Long,
    onDateChange: (Long) -> Unit,
    onSaveSchedule: (ScheduleEntity) -> Unit,
    onToggleComplete: (ScheduleEntity) -> Unit,
    onDeleteSchedule: (ScheduleEntity) -> Unit,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    var editingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var createDefaultHour by remember { mutableIntStateOf(9) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    val daySchedules = remember(schedules, selectedDateEpoch) {
        schedules.filter { it.dateEpochDay == selectedDateEpoch }
            .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
    }

    val freeGaps = remember(daySchedules) {
        ProductivityIntelligence.findFreeTimeGaps(daySchedules)
    }

    val hours = remember { (0..23).toList() }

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
                Column(modifier = Modifier.clickable { showDatePicker = true }) {
                    Text(strings.t("Daily Planner", "Perencana Harian"), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${DateUtils.formatFullDate(selectedDateEpoch, lang)} ▾",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primary
                    )
                }
            }
            Row {
                IconButton(
                    onClick = { showShareDialog = true },
                    modifier = Modifier.testTag("planner_share_btn")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan Jadwal Harian")
                }
                IconButton(
                    onClick = {
                        createDefaultHour = DateUtils.currentHour()
                        showCreate = true
                    },
                    modifier = Modifier.testTag("planner_add_btn")
                ) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = "Tambah Jadwal", tint = palette.primary)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilledTonalIconButton(onClick = { onDateChange(selectedDateEpoch - 1) }) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Hari sebelumnya")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.t("Pick Date", "Pilih Tanggal"))
                }
                TextButton(onClick = { onDateChange(DateUtils.todayEpochDay()) }) {
                    Text(strings.t("Today", "Hari Ini"), fontWeight = FontWeight.Bold)
                }
            }
            FilledTonalIconButton(onClick = { onDateChange(selectedDateEpoch + 1) }) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Hari berikutnya")
            }
        }

        // Smart Free Time Gap Finder Strip
        if (freeGaps.isNotEmpty()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(
                    "✨ ${strings.t("Free slots (tap to schedule)", "Slot kosong (ketuk untuk jadwalkan)")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    freeGaps.forEach { gap ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.tagSage.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, palette.tagSage),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    createDefaultHour = gap.startHour
                                    showCreate = true
                                }
                        ) {
                            Text(
                                text = "${DateUtils.formatTime(gap.startHour, gap.startMinute)}–${DateUtils.formatTime(gap.endHour, gap.endMinute)} (${DateUtils.formatDuration(gap.durationMinutes, lang)})",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(hours, key = { it }) { hour ->
                val hourItems = daySchedules.filter { it.startHour == hour }
                val isCurrentHour = selectedDateEpoch == DateUtils.todayEpochDay() && hour == DateUtils.currentHour()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.width(56.dp).padding(top = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = DateUtils.formatTime(hour, 0),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            fontWeight = if (isCurrentHour) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrentHour) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isCurrentHour) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    isCurrentHour -> palette.primaryContainer.copy(alpha = 0.28f)
                                    hourItems.isEmpty() -> palette.surface.copy(alpha = 0.62f)
                                    else -> palette.surfaceVariant.copy(alpha = 0.50f)
                                }
                            )
                            .clickable {
                                createDefaultHour = hour
                                showCreate = true
                            }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hourItems.isEmpty()) {
                            Text(
                                text = strings.t("+ Tap to schedule", "+ Ketuk buat jadwalkan"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            )
                        } else {
                            hourItems.forEach { sched ->
                                val tagColor = colorForTagKey(sched.colorKey)
                                val dur = DateUtils.durationMinutes(
                                    sched.startHour, sched.startMinute, sched.endHour, sched.endMinute, sched.crossesMidnight
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = tagColor.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, tagColor.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingSchedule = sched }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AnimatedCuteCheckbox(
                                            checked = sched.isCompleted,
                                            accentColor = tagColor,
                                            onToggle = { onToggleComplete(sched) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = sched.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                textDecoration = if (sched.isCompleted) TextDecoration.LineThrough else null
                                            )
                                            Text(
                                                text = "${DateUtils.formatTime(sched.startHour, sched.startMinute)}–${DateUtils.formatTime(sched.endHour, sched.endMinute)} (${DateUtils.formatDuration(dur, lang)}) • ${strings.categoryLabel(sched.category)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (sched.location.isNotBlank()) {
                                                Text(
                                                    text = "📍 ${sched.location}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.primary
                                                )
                                            }
                                            if (sched.description.isNotBlank()) {
                                                Text(
                                                    text = sched.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            if (sched.hasReminder) {
                                                Icon(
                                                    Icons.Rounded.NotificationsActive,
                                                    contentDescription = "Pengingat aktif",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = palette.primary
                                                )
                                            }
                                            if (sched.recurrence != "NONE") {
                                                Text("🔁", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }

    if (showDatePicker) {
        NanaDatePickerDialog(
            title = strings.t("Jump to Date", "Pilih Tanggal"),
            initialEpochDay = selectedDateEpoch,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked -> if (picked != null) onDateChange(picked) }
        )
    }

    if (showCreate) {
        ScheduleEditorSheet(
            initial = null,
            defaultEpochDay = selectedDateEpoch,
            defaultStartHour = createDefaultHour,
            existingSchedules = schedules,
            lang = lang,
            onDismiss = { showCreate = false },
            onSave = onSaveSchedule
        )
    }

    editingSchedule?.let { current ->
        ScheduleEditorSheet(
            initial = current,
            defaultEpochDay = current.dateEpochDay,
            existingSchedules = schedules,
            lang = lang,
            onDismiss = { editingSchedule = null },
            onSave = onSaveSchedule,
            onDelete = onDeleteSchedule
        )
    }

    if (showShareDialog) {
        val payload = ShareExportPayload(
            title = strings.t("Daily Planner", "Jadwal Harian"),
            subtitle = DateUtils.formatFullDate(selectedDateEpoch, lang),
            sections = listOf(
                ShareSection(
                    heading = strings.t("Today's Timeline", "Timeline Hari Ini"),
                    lines = if (daySchedules.isEmpty()) {
                        listOf(strings.t("Open schedule day", "Belum ada jadwal"))
                    } else {
                        daySchedules.map {
                            val check = if (it.isCompleted) "✓" else "○"
                            "$check ${DateUtils.formatTime(it.startHour, it.startMinute)} ${it.title} (${strings.categoryLabel(it.category)})"
                        }
                    }
                )
            )
        )
        ShareExportDialog(
            payload = payload,
            onDismiss = { showShareDialog = false },
            onFeedback = onFeedback
        )
    }
}
