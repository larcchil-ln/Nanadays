package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleEntity
import com.example.data.local.TaskEntity
import com.example.data.local.normalizePriority
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ShareExportPayload
import com.example.util.ShareSection
import java.util.Calendar

@Composable
fun CalendarScreen(
    schedules: List<ScheduleEntity>,
    tasks: List<TaskEntity>,
    lang: String,
    selectedDateEpoch: Long,
    onSelectDate: (Long) -> Unit,
    onToggleSchedule: (ScheduleEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onAddScheduleForDate: (Long) -> Unit,
    onAddTaskForDate: (Long) -> Unit,
    onOpenDailyPlanner: (Long) -> Unit,
    onFeedback: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }

    var viewMode by remember { mutableIntStateOf(0) } // 0=Monthly, 1=Weekly, 2=Daily
    val selectedCal = remember(selectedDateEpoch) { DateUtils.epochDayToCalendar(selectedDateEpoch) }
    var displayYear by remember(selectedDateEpoch) { mutableIntStateOf(selectedCal.get(Calendar.YEAR)) }
    var displayMonth by remember(selectedDateEpoch) { mutableIntStateOf(selectedCal.get(Calendar.MONTH)) }
    var showShareDialog by remember { mutableStateOf(false) }

    val daySchedules = remember(schedules, selectedDateEpoch) {
        schedules.filter { it.dateEpochDay == selectedDateEpoch }
            .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
    }
    val dayTasks = remember(tasks, selectedDateEpoch) {
        tasks.filter { it.dueEpochDay == selectedDateEpoch }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(strings.t("Calendar", "Kalender"), style = MaterialTheme.typography.headlineSmall)
                Text(
                    DateUtils.formatMonthYear(displayYear, displayMonth, lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = { showShareDialog = true }, modifier = Modifier.testTag("calendar_share_btn")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Calendar")
                }
                TextButton(onClick = {
                    val tCal = DateUtils.epochDayToCalendar(today)
                    displayYear = tCal.get(Calendar.YEAR)
                    displayMonth = tCal.get(Calendar.MONTH)
                    onSelectDate(today)
                }) {
                    Text(strings.t("Today", "Hari Ini"), fontWeight = FontWeight.Bold)
                }
            }
        }

        // View Switcher: Monthly / Weekly / Daily
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to strings.t("Monthly", "Bulanan"),
                1 to strings.t("Weekly", "Mingguan"),
                2 to strings.t("Daily", "Harian")
            ).forEach { (idx, label) ->
                FilterChip(
                    selected = viewMode == idx,
                    onClick = { viewMode = idx },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (viewMode == 0) {
                item {
                    NanaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = {
                                if (displayMonth == 0) {
                                    displayMonth = 11; displayYear--
                                } else displayMonth--
                            }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev month")
                            }
                            Text(
                                DateUtils.formatMonthYear(displayYear, displayMonth, lang),
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(onClick = {
                                if (displayMonth == 11) {
                                    displayMonth = 0; displayYear++
                                } else displayMonth++
                            }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val weekHeaders = if (strings.isIndonesian) {
                            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                        } else {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekHeaders.forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val cells = remember(displayYear, displayMonth) {
                            DateUtils.monthGridEpochDays(displayYear, displayMonth)
                        }
                        cells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                week.forEach { epoch ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (epoch != null) {
                                            val isSelected = epoch == selectedDateEpoch
                                            val isToday = epoch == today
                                            val hasSched = schedules.any { it.dateEpochDay == epoch }
                                            val hasTask = tasks.any { it.dueEpochDay == epoch }
                                            Column(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> palette.primary
                                                            isToday -> palette.primaryContainer
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .clickable { onSelectDate(epoch) },
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = DateUtils.dayOfMonth(epoch).toString(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                                                )
                                                if (hasSched || hasTask) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        if (hasSched) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(if (isSelected) Color.White else palette.tagPeach)
                                                            )
                                                        }
                                                        if (hasTask) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(if (isSelected) Color.White else palette.tagLavender)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (viewMode == 1) {
                item {
                    val weekDays = remember(selectedDateEpoch) { DateUtils.weekEpochDays(selectedDateEpoch) }
                    NanaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onSelectDate(selectedDateEpoch - 7) }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev week")
                            }
                            Text(
                                "${DateUtils.formatShortDate(weekDays.first(), lang)} – ${DateUtils.formatShortDate(weekDays.last(), lang)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(onClick = { onSelectDate(selectedDateEpoch + 7) }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next week")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            weekDays.forEach { d ->
                                val isSelected = d == selectedDateEpoch
                                val count = schedules.count { it.dateEpochDay == d } + tasks.count { it.dueEpochDay == d }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) palette.primary else palette.surfaceVariant)
                                        .clickable { onSelectDate(d) }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        DateUtils.dayOfWeekShort(d, lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        DateUtils.dayOfMonth(d).toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                                    )
                                    if (count > 0) {
                                        Text(
                                            "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else palette.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    NanaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onSelectDate(selectedDateEpoch - 1) }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev day")
                            }
                            Text(
                                DateUtils.formatFullDate(selectedDateEpoch, lang),
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(onClick = { onSelectDate(selectedDateEpoch + 1) }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                            }
                        }
                    }
                }
            }

            // Selected Day Agenda & Deadlines
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        DateUtils.formatFullDate(selectedDateEpoch, lang),
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = { onOpenDailyPlanner(selectedDateEpoch) }) {
                        Text(strings.t("Open Timeline", "Buka Timeline"))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onAddScheduleForDate(selectedDateEpoch) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.t("Add Agenda", "Tambah Agenda"))
                    }
                    FilledTonalButton(
                        onClick = { onAddTaskForDate(selectedDateEpoch) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.t("Add Deadline", "Tambah Tugas"))
                    }
                }
            }

            if (daySchedules.isEmpty() && dayTasks.isEmpty()) {
                item {
                    CuteEmptyState(
                        title = strings.t("Clear day!", "Hari yang tenang!"),
                        subtitle = strings.t("No agendas or deadlines on this date.", "Belum ada agenda atau tenggat di tanggal ini.")
                    )
                }
            } else {
                items(daySchedules, key = { "s_${it.id}" }) { sched ->
                    NanaCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCuteCheckbox(
                                checked = sched.isCompleted,
                                accentColor = colorForTagKey(sched.colorKey),
                                onToggle = { onToggleSchedule(sched) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    sched.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    textDecoration = if (sched.isCompleted) TextDecoration.LineThrough else null
                                )
                                Text(
                                    "${DateUtils.formatTime(sched.startHour, sched.startMinute)}–${DateUtils.formatTime(sched.endHour, sched.endMinute)} • ${strings.categoryLabel(sched.category)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CategoryPill(text = strings.t("Agenda", "Agenda"), color = colorForTagKey(sched.colorKey))
                        }
                    }
                }

                items(dayTasks, key = { "t_${it.id}" }) { task ->
                    NanaCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCuteCheckbox(
                                checked = task.isCompleted,
                                accentColor = palette.primary,
                                onToggle = { onToggleTask(task) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                                )
                                Text(
                                    "${strings.priorityLabel(normalizePriority(task.priority))} • ${strings.categoryLabel(task.category)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CategoryPill(text = strings.t("Deadline", "Tenggat"), color = palette.tagLavender)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }

    if (showShareDialog) {
        ShareExportDialog(
            payload = ShareExportPayload(
                title = strings.t("Calendar Schedule", "Kalender & Agenda"),
                subtitle = DateUtils.formatFullDate(selectedDateEpoch, lang),
                sections = listOf(
                    ShareSection(
                        strings.t("Agendas", "Agenda"),
                        daySchedules.map { "${DateUtils.formatTime(it.startHour, it.startMinute)} ${it.title}" }
                    ),
                    ShareSection(
                        strings.t("Deadlines", "Tenggat Tugas"),
                        dayTasks.map { "${it.title} (${strings.priorityLabel(normalizePriority(it.priority))})" }
                    )
                )
            ),
            onDismiss = { showShareDialog = false },
            onFeedback = onFeedback
        )
    }
}
