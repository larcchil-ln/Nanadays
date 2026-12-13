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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings

@Composable
fun HabitEditorScreen(
    existingHabit: HabitEntity?,
    lang: String,
    onSave: (HabitEntity) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }

    var name by remember(existingHabit) { mutableStateOf(existingHabit?.name ?: "") }
    var description by remember(existingHabit) { mutableStateOf(existingHabit?.description ?: "") }
    var emoji by remember(existingHabit) { mutableStateOf(existingHabit?.emoji ?: "🌸") }
    var colorKey by remember(existingHabit) { mutableStateOf(existingHabit?.colorKey ?: "sage") }
    var frequencyType by remember(existingHabit) { mutableStateOf(existingHabit?.frequencyType ?: "DAILY") }
    var selectedDays by remember(existingHabit) {
        mutableStateOf(
            existingHabit?.selectedWeekdays?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet()
                ?: setOf(1, 2, 3, 4, 5, 6, 7)
        )
    }
    var targetPerWeek by remember(existingHabit) { mutableIntStateOf(existingHabit?.targetPerWeek ?: 7) }
    var startEpoch by remember(existingHabit) {
        mutableLongStateOf(if ((existingHabit?.startEpochDay ?: 0L) > 0L) existingHabit!!.startEpochDay else today)
    }
    var targetValueText by remember(existingHabit) { mutableStateOf((existingHabit?.targetValue ?: 1).toString()) }
    var targetUnit by remember(existingHabit) { mutableStateOf(existingHabit?.targetUnit ?: "kali") }
    var trackingMethod by remember(existingHabit) { mutableStateOf(existingHabit?.trackingMethod ?: "CHECKLIST") }
    var reminderEnabled by remember(existingHabit) { mutableStateOf(existingHabit?.reminderEnabled ?: false) }
    var reminderHour by remember(existingHabit) { mutableIntStateOf(existingHabit?.reminderHour ?: 8) }
    var reminderMinute by remember(existingHabit) { mutableIntStateOf(existingHabit?.reminderMinute ?: 0) }
    var soundEnabled by remember(existingHabit) { mutableStateOf(existingHabit?.soundEnabled ?: true) }
    var soundKey by remember(existingHabit) { mutableStateOf(existingHabit?.soundKey ?: "CHIME") }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showReminderPicker by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }

    val emojis = listOf("💧", "🌸", "📖", "🧘", "🏃", "🥗", "💤", "✍️", "☀️", "🎨", "💊", "🎧")
    val units = if (strings.isIndonesian) {
        listOf("kali", "menit", "ml", "halaman", "langkah", "gelas")
    } else {
        listOf("times", "mins", "ml", "pages", "steps", "cups")
    }
    val tagColor = colorForTagKey(colorKey)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Surface(
            color = palette.surface,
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
                    Text(
                        if (existingHabit == null) strings.t("Create Habit", "Buat Kebiasaan")
                        else strings.t("Edit Habit", "Edit Kebiasaan"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            nameError = true
                        } else {
                            val parsedTarget = targetValueText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            onSave(
                                HabitEntity(
                                    id = existingHabit?.id ?: 0L,
                                    name = name.trim(),
                                    emoji = emoji,
                                    colorKey = colorKey,
                                    targetPerWeek = targetPerWeek.coerceIn(1, 7),
                                    createdAt = existingHabit?.createdAt ?: System.currentTimeMillis(),
                                    description = description.trim(),
                                    frequencyType = frequencyType,
                                    selectedWeekdays = selectedDays.sorted().joinToString(","),
                                    startEpochDay = startEpoch,
                                    targetValue = parsedTarget,
                                    targetUnit = targetUnit.ifBlank { "times" },
                                    reminderEnabled = reminderEnabled,
                                    reminderHour = reminderHour,
                                    reminderMinute = reminderMinute,
                                    trackingMethod = trackingMethod,
                                    isArchived = existingHabit?.isArchived ?: false,
                                    soundEnabled = soundEnabled,
                                    soundKey = if (soundEnabled) soundKey else "SILENT"
                                )
                            )
                            onBack()
                        }
                    },
                    shape = palette.buttonShape(),
                    modifier = Modifier.testTag("save_habit_button")
                ) {
                    Text(strings.t("Save Habit", "Simpan"))
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Preview Hero Pill
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = tagColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, tagColor.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.surface,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, style = MaterialTheme.typography.headlineMedium)
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                name.ifBlank { strings.t("Your New Habit", "Kebiasaan Barumu") },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val freqPreview = when (frequencyType) {
                                "DAILY" -> strings.t("Daily", "Harian")
                                "WEEKDAYS" -> strings.t("Weekdays", "Hari Kerja")
                                else -> strings.t("Custom", "Kustom")
                            }
                            Text(
                                "${targetValueText.ifBlank { "1" }} $targetUnit • $freqPreview • $targetPerWeek/${strings.t("wk", "mgg")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Identity: Name, Description, Icon, Color
            item {
                NanaCard {
                    Text(strings.t("Habit Identity", "Identitas Kebiasaan"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; nameError = false },
                        label = { Text(strings.t("Habit name *", "Nama kebiasaan *")) },
                        isError = nameError,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("habit_name_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.t("Why this matters (optional)", "Deskripsi / motivasi (opsional)")) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.t("Icon", "Ikon"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        emojis.forEach { e ->
                            Surface(
                                shape = CircleShape,
                                color = if (emoji == e) palette.primaryContainer else palette.surfaceVariant,
                                border = BorderStroke(if (emoji == e) 2.dp else 0.dp, palette.primary),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { emoji = e }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(e, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.t("Color Palette", "Warna"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    ColorTagSelector(selectedKey = colorKey, onSelect = { colorKey = it })
                }
            }

            // Frequency & Weekly Goal
            item {
                NanaCard {
                    Text(strings.t("Frequency & Schedule", "Frekuensi & Jadwal"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "DAILY" to strings.t("Daily", "Harian"),
                            "WEEKDAYS" to strings.t("Weekdays", "Hari Kerja"),
                            "CUSTOM" to strings.t("Custom", "Kustom")
                        ).forEach { (key, lbl) ->
                            FilterChip(
                                selected = frequencyType == key,
                                onClick = {
                                    frequencyType = key
                                    when (key) {
                                        "DAILY" -> {
                                            selectedDays = setOf(1, 2, 3, 4, 5, 6, 7)
                                            targetPerWeek = 7
                                        }
                                        "WEEKDAYS" -> {
                                            selectedDays = setOf(1, 2, 3, 4, 5)
                                            targetPerWeek = 5
                                        }
                                    }
                                },
                                label = { Text(lbl) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val dayLabels = if (strings.isIndonesian) {
                        listOf(1 to "Sn", 2 to "Sl", 3 to "Rb", 4 to "Km", 5 to "Jm", 6 to "Sb", 7 to "Mg")
                    } else {
                        listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dayLabels.forEach { (dow, lbl) ->
                            val active = dow in selectedDays
                            Surface(
                                shape = CircleShape,
                                color = if (active) tagColor else palette.surfaceVariant,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val next = if (active && selectedDays.size > 1) selectedDays - dow else selectedDays + dow
                                        selectedDays = next
                                        frequencyType = if (next.size == 7) "DAILY" else if (next == setOf(1, 2, 3, 4, 5)) "WEEKDAYS" else "CUSTOM"
                                        targetPerWeek = next.size
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        lbl,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else palette.onBackground
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.t("Weekly Goal", "Target Mingguan"), style = MaterialTheme.typography.labelLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (targetPerWeek > 1) targetPerWeek-- }) { Text("-") }
                            Text("$targetPerWeek / 7 ${strings.t("days", "hari")}", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { if (targetPerWeek < 7) targetPerWeek++ }) { Text("+") }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    PickerFieldTile(
                        label = strings.t("Start Date", "Tanggal Mulai"),
                        value = DateUtils.formatShortDate(startEpoch, lang),
                        icon = Icons.Rounded.CalendarToday,
                        onClick = { showStartDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Target, Unit, Tracking Method & Reminder
            item {
                NanaCard {
                    Text(strings.t("Tracking & Reminder", "Metode & Pengingat"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(strings.t("Tracking Method", "Metode Pelacakan"), style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = trackingMethod == "CHECKLIST",
                            onClick = { trackingMethod = "CHECKLIST" },
                            label = { Text(strings.t("Daily Checklist", "Checklist Harian")) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = trackingMethod == "COUNT",
                            onClick = { trackingMethod = "COUNT" },
                            label = { Text(strings.t("Target & Unit", "Target & Satuan")) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = targetValueText,
                            onValueChange = { targetValueText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(strings.t("Target", "Target")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetUnit,
                            onValueChange = { targetUnit = it },
                            label = { Text(strings.t("Unit", "Satuan")) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        units.forEach { u ->
                            AssistChip(onClick = { targetUnit = u }, label = { Text(u) })
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.t("Daily reminder", "Pengingat harian"))
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                    if (reminderEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        PickerFieldTile(
                            label = strings.t("Reminder Time", "Jam Pengingat"),
                            value = DateUtils.formatTime(reminderHour, reminderMinute),
                            icon = Icons.Rounded.NotificationsActive,
                            onClick = { showReminderPicker = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.t("Notification sound", "Bunyikan suara pengingat"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
                        }
                        if (soundEnabled) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "CHIME" to "🔔 Lonceng",
                                    "GENTLE" to "🎵 Lembut",
                                    "SILENT" to "🔕 Getar"
                                ).forEach { (key, lbl) ->
                                    FilterChip(
                                        selected = soundKey == key,
                                        onClick = { soundKey = key },
                                        label = { Text(lbl) }
                                    )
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
            title = strings.t("Habit Start Date", "Tanggal Mulai Kebiasaan"),
            initialEpochDay = startEpoch,
            onDismiss = { showStartDatePicker = false },
            onConfirm = { picked -> if (picked != null) startEpoch = picked }
        )
    }

    if (showReminderPicker) {
        NanaSingleTimePickerDialog(
            title = strings.t("Habit Reminder Time", "Waktu Pengingat"),
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            onDismiss = { showReminderPicker = false },
            onConfirm = { h, m -> reminderHour = h; reminderMinute = m }
        )
    }
}
