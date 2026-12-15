package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NotificationsNone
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.NanaUiState
import com.example.ui.components.*
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ProductivityIntelligence
import java.io.File

@Composable
fun DashboardScreen(
    state: NanaUiState,
    onNavigatePlanner: (Int) -> Unit,
    onNavigateHabits: () -> Unit,
    onNavigateJournal: () -> Unit,
    onNavigateNotes: () -> Unit,
    onNavigateGoals: () -> Unit,
    onNavigateStats: () -> Unit,
    onNavigateThemes: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenCreateMenu: () -> Unit,
    onOpenTaskDetail: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleSchedule: (ScheduleEntity) -> Unit,
    onToggleHabitToday: (Long, Long, Boolean) -> Unit,
    onQuickAddSchedule: () -> Unit,
    onQuickAddTask: () -> Unit,
    onQuickAddNote: () -> Unit,
    onOpenFocusTimer: (TaskEntity?) -> Unit,
    onRescheduleOverdueToToday: () -> Unit,
    onApplyRoutinePack: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }
    val lang = state.preferences.languageCode
    var miniSelectedDay by remember { mutableStateOf(today) }

    val daySchedules = remember(state.schedules, miniSelectedDay) {
        state.schedules.filter { it.dateEpochDay == miniSelectedDay }
            .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
    }
    val todaySchedules = remember(state.schedules, today) {
        state.schedules.filter { it.dateEpochDay == today }
            .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
    }
    val todayTasks = remember(state.tasks, today) {
        state.tasks.filter { it.dueEpochDay == null || it.dueEpochDay == today }
    }
    val overdueTasks = remember(state.tasks, today) {
        state.tasks.filter { !it.isCompleted && it.dueEpochDay != null && it.dueEpochDay < today }
    }
    val activeHabits = remember(state.habits) { state.habits.filter { !it.isArchived } }
    val habitsDoneToday = remember(activeHabits, state.habitLogs, today) {
        activeHabits.count { h -> state.habitLogs.any { it.habitId == h.id && it.epochDay == today && it.completed } }
    }
    val habitsUnfinished = (activeHabits.size - habitsDoneToday).coerceAtLeast(0)
    val activeGoals = remember(state.planGoals) { state.planGoals.filter { !it.isCompleted } }

    val tasksDoneCount = todayTasks.count { it.isCompleted }
    val completedActivities = tasksDoneCount + todaySchedules.count { it.isCompleted } + habitsDoneToday
    val totalActivities = todayTasks.size + todaySchedules.size + activeHabits.size
    val progress = if (totalActivities == 0) 0f else completedActivities.toFloat() / totalActivities.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(550),
        label = "dashProgress"
    )

    val focusedToday = if (state.preferences.focusedEpochDay == today) state.preferences.focusedMinutesToday else 0
    val dailyScore = remember(state.tasks, state.schedules, state.habits, state.habitLogs, state.journals, focusedToday, today) {
        ProductivityIntelligence.computeDailyScore(
            today = today,
            tasks = state.tasks,
            schedules = state.schedules,
            habits = state.habits,
            habitLogs = state.habitLogs,
            journals = state.journals,
            focusedMinutesToday = focusedToday
        )
    }

    val activeRemindersCount = remember(state.reminders) { state.reminders.count { it.isActive } }
    val recentJournal = remember(state.journals) { state.journals.firstOrNull { !it.isDraft } ?: state.journals.firstOrNull() }
    val quickNotes = remember(state.notes) { state.notes.filter { !it.isArchived }.take(3) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        DateUtils.formatFullDate(today, lang).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = palette.onSurfaceMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${strings.greetingForHour(DateUtils.currentHour())}, ${state.preferences.userName}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        strings.quoteForDay(today),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BadgedBox(
                    badge = {
                        if (activeRemindersCount > 0) {
                            Badge(containerColor = palette.primary) {
                                Text("$activeRemindersCount", color = Color.White)
                            }
                        }
                    }
                ) {
                    IconButton(onClick = onOpenReminders) {
                        Icon(
                            Icons.Rounded.NotificationsNone,
                            contentDescription = strings.t("Reminders", "Pengingat"),
                            tint = palette.onBackground
                        )
                    }
                }
                IconButton(onClick = onOpenCreateMenu) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = strings.t("Create", "Buat"),
                        tint = palette.onBackground
                    )
                }
            }
        }

        // Today progress
        item {
            Surface(
                onClick = onNavigateStats,
                shape = palette.cardShape(),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            strings.t("Today", "Hari ini").uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = palette.onSurfaceMuted
                        )
                        Text(
                            "${strings.t("Score", "Skor")} $dailyScore",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${(animatedProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.displaySmall,
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onBackground
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            strings.t(
                                "$completedActivities of $totalActivities activities",
                                "$completedActivities dari $totalActivities aktivitas"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = palette.primary,
                        trackColor = palette.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DashStat(
                            label = strings.t("Tasks", "Tugas"),
                            value = "$tasksDoneCount/${todayTasks.size}",
                            modifier = Modifier.weight(1f)
                        )
                        DashStat(
                            label = strings.t("Agenda", "Agenda"),
                            value = "${todaySchedules.size}",
                            modifier = Modifier.weight(1f)
                        )
                        DashStat(
                            label = strings.t("Habits", "Habit"),
                            value = "$habitsDoneToday/${activeHabits.size}",
                            modifier = Modifier.weight(1f)
                        )
                        DashStat(
                            label = strings.t("Focus", "Fokus"),
                            value = "${focusedToday}m",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick modules
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickModuleTile(
                        iconKind = NanaIconKind.JOURNAL,
                        label = strings.t("Journal", "Jurnal"),
                        tint = palette.tagPink,
                        tag = "tile_journal",
                        onClick = onNavigateJournal,
                        modifier = Modifier.weight(1f)
                    )
                    QuickModuleTile(
                        iconKind = NanaIconKind.NOTES,
                        label = strings.t("Notes", "Catatan"),
                        tint = palette.tagSage,
                        tag = "tile_notes",
                        onClick = onNavigateNotes,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickModuleTile(
                        iconKind = NanaIconKind.GOALS,
                        label = strings.t("Goals", "Goals"),
                        tint = palette.tagPeach,
                        tag = "tile_goals",
                        onClick = onNavigateGoals,
                        modifier = Modifier.weight(1f)
                    )
                    QuickModuleTile(
                        iconKind = NanaIconKind.EXPLORE,
                        label = strings.t("More", "Lainnya"),
                        tint = palette.tagCream,
                        tag = "tile_explore",
                        onClick = onOpenExplore,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Overdue note
        if (overdueTasks.isNotEmpty()) {
            item {
                Surface(
                    shape = palette.cardShape(),
                    color = palette.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.t(
                                    "${overdueTasks.size} overdue tasks",
                                    "${overdueTasks.size} tugas tertunda"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                strings.t("Move them to today?", "Pindahkan ke hari ini?"),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted
                            )
                        }
                        TextButton(
                            onClick = onRescheduleOverdueToToday,
                            modifier = Modifier.testTag("reschedule_overdue_btn")
                        ) {
                            Text(strings.t("Move", "Pindahkan"))
                        }
                    }
                }
            }
        }

        // Quick add row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionButton(
                    text = strings.t("Task", "Tugas"),
                    onClick = onQuickAddTask,
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    text = strings.t("Agenda", "Agenda"),
                    onClick = onQuickAddSchedule,
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    text = strings.t("Note", "Catatan"),
                    onClick = onQuickAddNote,
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    text = strings.t("Focus", "Fokus"),
                    onClick = { onOpenFocusTimer(todayTasks.firstOrNull { !it.isCompleted }) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Week strip + agenda
        item {
            val miniWeek = remember(miniSelectedDay) { DateUtils.weekEpochDays(miniSelectedDay) }
            Surface(
                shape = palette.cardShape(),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(-7L, 0L, 7L).forEach { offset ->
                                val d = today + offset
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .clickable { miniSelectedDay = d }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        when (offset) {
                                            -7L -> strings.t("Prev", "Sebelum")
                                            0L -> strings.t("This week", "Minggu ini")
                                            else -> strings.t("Next", "Berikut")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (d == miniSelectedDay) palette.onBackground else palette.onSurfaceMuted
                                    )
                                }
                            }
                        }
                        Text(
                            strings.t("All", "Semua"),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onNavigatePlanner(0) }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        miniWeek.forEach { d ->
                            val selected = d == miniSelectedDay
                            val isToday = d == today
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { miniSelectedDay = d }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    DateUtils.dayOfWeekShort(d, lang).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                                    color = palette.onSurfaceMuted
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                selected -> palette.primary
                                                isToday -> palette.primaryContainer
                                                else -> Color.Transparent
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        DateUtils.dayOfMonth(d).toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            selected -> Color.White
                                            isToday -> palette.onBackground
                                            else -> palette.onSurfaceMuted
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    NanaHairline()
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (miniSelectedDay == today) strings.t("Agenda", "Agenda")
                            else DateUtils.formatCompactDate(miniSelectedDay, lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${daySchedules.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceMuted
                        )
                    }

                    if (daySchedules.isEmpty()) {
                        Text(
                            strings.t("Nothing scheduled. Tap to add.", "Belum ada jadwal. Ketuk untuk tambah."),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .clickable(onClick = onQuickAddSchedule)
                        )
                    } else {
                        daySchedules.take(4).forEachIndexed { index, sched ->
                            if (index > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                NanaHairline()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    DateUtils.formatTime(sched.startHour, sched.startMinute),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = palette.onSurfaceMuted,
                                    modifier = Modifier.width(46.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        sched.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (sched.isCompleted) TextDecoration.LineThrough else null,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                AnimatedCuteCheckbox(
                                    checked = sched.isCompleted,
                                    accentColor = colorForTagKey(sched.colorKey),
                                    onToggle = { onToggleSchedule(sched) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tasks today
        item {
            Surface(
                shape = palette.cardShape(),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            strings.t("Tasks", "Tugas"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            strings.t("See all", "Lihat semua"),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onNavigatePlanner(1) }
                        )
                    }
                    if (todayTasks.isEmpty()) {
                        Text(
                            strings.t("No tasks for today.", "Belum ada tugas hari ini."),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .clickable(onClick = onQuickAddTask)
                        )
                    } else {
                        todayTasks.take(5).forEachIndexed { index, task ->
                            if (index > 0) {
                                Spacer(modifier = Modifier.height(2.dp))
                                NanaHairline()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenTaskDetail(task) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnimatedCuteCheckbox(
                                    checked = task.isCompleted,
                                    accentColor = colorForTagKey(task.colorKey),
                                    onToggle = { onToggleTask(task) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        strings.categoryLabel(task.category),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onSurfaceMuted
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = palette.onSurfaceMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Habits
        item {
            Surface(
                shape = palette.cardShape(),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            strings.t("Habits", "Kebiasaan"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "$habitsDoneToday/${activeHabits.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (activeHabits.isEmpty()) {
                        Text(
                            strings.t("Start your first daily habit.", "Mulai kebiasaan harian pertamamu."),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                            modifier = Modifier.clickable(onClick = onNavigateHabits)
                        )
                    } else {
                        activeHabits.take(4).forEachIndexed { index, habit ->
                            val done = state.habitLogs.any { it.habitId == habit.id && it.epochDay == today && it.completed }
                            if (index > 0) {
                                Spacer(modifier = Modifier.height(2.dp))
                                NanaHairline()
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(colorForTagKey(habit.colorKey).copy(alpha = 0.30f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(habit.emoji, style = MaterialTheme.typography.bodyMedium)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    habit.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedCuteCheckbox(
                                    checked = done,
                                    accentColor = colorForTagKey(habit.colorKey),
                                    onToggle = { onToggleHabitToday(habit.id, today, done) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Journal + notes preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onNavigateJournal,
                    shape = palette.cardShape(),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        NanaSectionLabel(
                            text = strings.t("Journal", "Jurnal"),
                            trailing = {
                                Text(
                                    "${state.journals.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onSurfaceMuted
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (recentJournal == null) {
                            Text(
                                strings.t("Write about today.", "Tulis tentang hari ini."),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted
                            )
                        } else {
                            Text(
                                "${recentJournal.moodEmoji} ${recentJournal.title.ifBlank { recentJournal.content }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                DateUtils.formatCompactDate(recentJournal.dateEpochDay, lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted
                            )
                            recentJournal.photoPath?.let { p ->
                                Spacer(modifier = Modifier.height(8.dp))
                                AsyncImage(
                                    model = File(p),
                                    contentDescription = "Foto jurnal",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onNavigateNotes,
                    shape = palette.cardShape(),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        NanaSectionLabel(
                            text = strings.t("Notes", "Catatan"),
                            trailing = {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = palette.onSurfaceMuted,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable(onClick = onQuickAddNote)
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (quickNotes.isEmpty()) {
                            Text(
                                strings.t("Capture an idea.", "Simpan sebuah ide."),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted
                            )
                        } else {
                            quickNotes.forEachIndexed { index, n ->
                                if (index > 0) Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "· ${n.title.ifBlank { n.content }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onBackground.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Goals
        item {
            if (activeGoals.isNotEmpty()) {
                val topGoal = activeGoals.first()
                Surface(
                    onClick = onNavigateGoals,
                    shape = palette.cardShape(),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NanaSectionLabel(
                                text = strings.t("Goal progress", "Progres goal"),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${topGoal.progressPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            topGoal.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        topGoal.deadlineEpochDay?.let { dl ->
                            Text(
                                strings.t(
                                    "Target ${DateUtils.formatShortDate(dl, lang)}",
                                    "Target ${DateUtils.formatShortDate(dl, lang)}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (topGoal.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = colorForTagKey(topGoal.colorKey),
                            trackColor = palette.surfaceVariant
                        )
                    }
                }
            }
        }

        // Starter packs for a brand-new user
        if (todaySchedules.isEmpty() && state.habits.isEmpty() && state.tasks.isEmpty()) {
            item {
                Surface(
                    shape = palette.cardShape(),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            strings.t("Start with a routine", "Mulai dengan rutinitas"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            strings.t("Pick a ready-made pack, then edit it.", "Pilih paket siap pakai, lalu edit."),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "MORNING" to strings.t("Morning", "Pagi"),
                                "STUDY" to strings.t("Study", "Belajar"),
                                "SELFCARE" to strings.t("Self-care", "Perawatan diri")
                            ).forEach { (key, label) ->
                                OutlinedButton(
                                    onClick = { onApplyRoutinePack(key) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    Column(modifier = modifier) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.onBackground
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(1.dp, palette.outline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = palette.onSurfaceMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                color = palette.onBackground,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickModuleTile(
    iconKind: NanaIconKind,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    val shape = RoundedCornerShape(28.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.7f)),
        shadowElevation = 1.dp,
        modifier = modifier.testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.95f),
                            tint.copy(alpha = 0.55f),
                            palette.surface.copy(alpha = 0.55f)
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.surface.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    NanaSvgIcon(kind = iconKind, size = 18.dp, tint = palette.onBackground, accentFill = tint)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
