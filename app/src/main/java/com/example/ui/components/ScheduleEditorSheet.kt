package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleEntity
import com.example.ui.screens.PickerFieldTile
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ProductivityIntelligence

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleEditorSheet(
    initial: ScheduleEntity?,
    defaultEpochDay: Long,
    defaultStartHour: Int = 9,
    existingSchedules: List<ScheduleEntity> = emptyList(),
    lang: String,
    onDismiss: () -> Unit,
    onSave: (ScheduleEntity) -> Unit,
    onDelete: ((ScheduleEntity) -> Unit)? = null
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var dateEpoch by remember { mutableStateOf(initial?.dateEpochDay ?: defaultEpochDay) }
    var startHour by remember { mutableIntStateOf(initial?.startHour ?: defaultStartHour) }
    var startMin by remember { mutableIntStateOf(initial?.startMinute ?: 0) }
    var endHour by remember { mutableIntStateOf(initial?.endHour ?: (defaultStartHour + 1).coerceAtMost(23)) }
    var endMin by remember { mutableIntStateOf(initial?.endMinute ?: 0) }
    var crossesMidnight by remember { mutableStateOf(initial?.crossesMidnight ?: false) }
    var category by remember { mutableStateOf(initial?.category ?: "Routine") }
    var colorKey by remember { mutableStateOf(initial?.colorKey ?: "peach") }
    var hasReminder by remember { mutableStateOf(initial?.hasReminder ?: false) }
    var reminderMinutesBefore by remember { mutableIntStateOf(initial?.reminderMinutesBefore ?: 15) }
    var soundEnabled by remember { mutableStateOf(initial?.soundEnabled ?: true) }
    var soundKey by remember { mutableStateOf(initial?.soundKey ?: "CHIME") }
    var recurrence by remember { mutableStateOf(initial?.recurrence ?: "NONE") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeRangePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    val durationMins = DateUtils.durationMinutes(startHour, startMin, endHour, endMin, crossesMidnight)
    val accentColor = colorForTagKey(colorKey)
    val categories = listOf("Routine", "Focus", "Meeting", "Study", "Wellness", "Social", "Travel")
    val overlap = remember(dateEpoch, startHour, startMin, endHour, endMin, crossesMidnight, existingSchedules) {
        ProductivityIntelligence.findScheduleOverlap(
            candidate = ScheduleEntity(
                id = initial?.id ?: 0L,
                title = title,
                dateEpochDay = dateEpoch,
                startHour = startHour,
                startMinute = startMin,
                endHour = endHour,
                endMinute = endMin,
                crossesMidnight = crossesMidnight
            ),
            existing = existingSchedules
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (initial == null) strings.t("Schedule Activity", "Jadwalkan Aktivitas")
                    else strings.t("Edit Activity", "Edit Aktivitas"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (initial != null && onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Live Visual Timeline Range Preview Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title.ifBlank { strings.t("Activity Preview", "Pratinjau Jadwal") },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        CategoryPill(
                            text = DateUtils.formatDuration(durationMins.coerceAtLeast(0), lang),
                            color = accentColor
                        )
                    }

                    // 24-hour ruler bar with active time range highlight
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                    ) {
                        val totalMins = 24f * 60f
                        drawRoundRect(
                            color = palette.surface.copy(alpha = 0.85f),
                            topLeft = Offset(0f, 6f),
                            size = Size(size.width, 10.dp.toPx()),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        val startFrac = (startHour * 60 + startMin) / totalMins
                        val endFrac = if (crossesMidnight && (endHour * 60 + endMin) <= (startHour * 60 + startMin)) {
                            1f
                        } else {
                            ((endHour * 60 + endMin) / totalMins).coerceIn(startFrac, 1f)
                        }
                        val leftX = size.width * startFrac
                        val blockW = ((endFrac - startFrac) * size.width).coerceAtLeast(18f)
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(leftX, 3f),
                            size = Size(blockW, 14.dp.toPx()),
                            cornerRadius = CornerRadius(16f, 16f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "🕒 ${DateUtils.formatTime(startHour, startMin)} – ${DateUtils.formatTime(endHour, endMin)}" +
                                if (crossesMidnight) " (+1 hr)" else "",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.SemiBold
                        )
                        if (location.isNotBlank()) {
                            Text("📍 ${location.take(22)}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (overlap != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            strings.t(
                                "Overlaps with \"${overlap.title}\" (${DateUtils.formatTime(overlap.startHour, overlap.startMinute)}–${DateUtils.formatTime(overlap.endHour, overlap.endMinute)})",
                                "Bentrok dengan \"${overlap.title}\" (${DateUtils.formatTime(overlap.startHour, overlap.startMinute)}–${DateUtils.formatTime(overlap.endHour, overlap.endMinute)})"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; titleError = false },
                label = { Text(strings.t("Activity title *", "Nama aktivitas *")) },
                isError = titleError,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("schedule_title_input")
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(strings.t("Location (optional)", "Lokasi (opsional)")) },
                leadingIcon = { Icon(Icons.Rounded.Place, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.t("Notes / description", "Deskripsi / catatan")) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Interactive Date & Time Range Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PickerFieldTile(
                    label = strings.t("Date", "Tanggal"),
                    value = DateUtils.formatShortDate(dateEpoch, lang),
                    icon = Icons.Rounded.CalendarToday,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f).testTag("schedule_date_btn")
                )
                PickerFieldTile(
                    label = strings.t("Time Range", "Jam"),
                    value = "${DateUtils.formatTime(startHour, startMin)}–${DateUtils.formatTime(endHour, endMin)}",
                    icon = Icons.Rounded.Schedule,
                    onClick = { showTimeRangePicker = true },
                    modifier = Modifier.weight(1f).testTag("schedule_time_btn")
                )
            }

            Text(strings.t("Category", "Kategori"), style = MaterialTheme.typography.labelLarge)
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

            Text(strings.t("Color Tag", "Warna"), style = MaterialTheme.typography.labelLarge)
            ColorTagSelector(selectedKey = colorKey, onSelect = { colorKey = it })

            // Reminder & Recurrence
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(strings.t("Reminder alert", "Notifikasi pengingat"), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = hasReminder, onCheckedChange = { hasReminder = it })
            }
            if (hasReminder) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to strings.t("At start", "Saat mulai"),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.t("Sound alert", "Suara alarm"), style = MaterialTheme.typography.labelLarge)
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

            Text(strings.t("Repeat", "Pengulangan"), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("NONE", "DAILY", "WEEKDAYS", "WEEKLY", "MONTHLY").forEach { rKey ->
                    FilterChip(
                        selected = recurrence == rKey,
                        onClick = { recurrence = rKey },
                        label = { Text(strings.recurrenceLabel(rKey)) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onDismiss, shape = palette.buttonShape(), modifier = Modifier.weight(1f)) {
                    Text(strings.t("Cancel", "Batal"))
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            titleError = true
                        } else {
                            onSave(
                                ScheduleEntity(
                                    id = initial?.id ?: 0L,
                                    title = title.trim(),
                                    description = description.trim(),
                                    dateEpochDay = dateEpoch,
                                    startHour = startHour,
                                    startMinute = startMin,
                                    endHour = endHour,
                                    endMinute = endMin,
                                    category = category,
                                    colorKey = colorKey,
                                    hasReminder = hasReminder,
                                    isCompleted = initial?.isCompleted ?: false,
                                    createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                                    location = location.trim(),
                                    reminderMinutesBefore = reminderMinutesBefore,
                                    recurrence = recurrence,
                                    crossesMidnight = crossesMidnight,
                                    soundEnabled = soundEnabled && soundKey != "SILENT",
                                    soundKey = soundKey
                                )
                            )
                            onDismiss()
                        }
                    },
                    shape = palette.buttonShape(),
                    modifier = Modifier.weight(1f).testTag("save_schedule_button")
                ) {
                    Text(strings.t("Save Schedule", "Simpan Jadwal"))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDatePicker) {
        NanaDatePickerDialog(
            title = strings.t("Schedule Date", "Tanggal Jadwal"),
            initialEpochDay = dateEpoch,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked -> if (picked != null) dateEpoch = picked }
        )
    }

    if (showTimeRangePicker) {
        NanaTimeRangePickerDialog(
            title = strings.t("Activity Time", "Waktu Aktivitas"),
            initialStartHour = startHour,
            initialStartMinute = startMin,
            initialEndHour = endHour,
            initialEndMinute = endMin,
            initialCrossesMidnight = crossesMidnight,
            onDismiss = { showTimeRangePicker = false },
            onConfirm = { sH, sM, eH, eM, crosses ->
                startHour = sH
                startMin = sM
                endHour = eH
                endMin = eM
                crossesMidnight = crosses
            }
        )
    }

    if (showDeleteConfirm && initial != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.t("Delete Activity?", "Hapus Jadwal?")) },
            text = { Text(strings.t("Remove this scheduled activity?", "Hapus jadwal aktivitas ini?")) },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.t("Cancel", "Batal")) } },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDelete(initial)
                        showDeleteConfirm = false
                        onDismiss()
                    }
                ) { Text(strings.t("Delete", "Hapus")) }
            }
        )
    }
}
