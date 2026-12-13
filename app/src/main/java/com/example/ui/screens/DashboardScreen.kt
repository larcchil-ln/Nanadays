package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.NanaUiState
import com.example.ui.components.*
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ThemeDesignStyle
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Nunu Hero Welcome Banner matching mockup
        item {
            Surface(
                shape = palette.cardShape(),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, palette.outline.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.verticalGradient(
                            when (palette.designStyle) {
                                ThemeDesignStyle.SOFT_MINIMALIST -> listOf(palette.surface, palette.surfaceVariant.copy(alpha = 0.65f))
                                ThemeDesignStyle.MIDNIGHT_FOCUS -> listOf(palette.surface, palette.primaryContainer.copy(alpha = 0.55f))
                                ThemeDesignStyle.PASTEL_GLASS -> listOf(palette.tagPink.copy(alpha = 0.45f), palette.tagBlue.copy(alpha = 0.40f))
                                else -> listOf(palette.tagPink.copy(alpha = 0.48f), palette.tagCream.copy(alpha = 0.52f))
                            }
                        )
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        // Top Branding Bar + Notification Bell
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    "NanaDay ✿",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontFamily = FrauncesFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    strings.t("Small steps, big dreams ♡", "Langkah kecil, mimpi besar ♡"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (activeRemindersCount > 0) {
                                            Badge(containerColor = palette.primary) {
                                                Text("$activeRemindersCount", color = Color.White)
                                            }
                                        }
                                    }
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.surface.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onOpenReminders)
                                            .testTag("dashboard_bell_btn")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            NanaSvgIcon(
                                                kind = NanaIconKind.BELL,
                                                size = 22.dp,
                                                tint = palette.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Greeting + Nunu Mascot
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${strings.greetingForHour(DateUtils.currentHour())}, ${state.preferences.userName}!",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    strings.quoteForDay(today),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    DateUtils.formatFullDate(today, lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (palette.designStyle != ThemeDesignStyle.SOFT_MINIMALIST) {
                                Spacer(modifier = Modifier.width(10.dp))
                                NunuMascot(
                                    mood = if (completedActivities > 0 && completedActivities == totalActivities) NunuMood.CHEER else NunuMood.HAPPY,
                                    size = 92.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Asymmetric Bento: Circular Progress Ring + 4 Summary Counter Pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                NanaCard(
                    modifier = Modifier.weight(0.95f),
                    onClick = onNavigateStats
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = 11.dp.toPx()
                                val pad = strokeW / 2f
                                drawArc(
                                    color = palette.surfaceVariant,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = Size(size.width - strokeW, size.height - strokeW),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = palette.primary,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = Size(size.width - strokeW, size.height - strokeW),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "$completedActivities/$totalActivities",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    strings.t("Today", "Aktivitas\nHari Ini"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "${(animatedProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = palette.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashCounterRow(
                        iconKind = NanaIconKind.TASK,
                        tint = palette.tagPink,
                        text = "$tasksDoneCount ${strings.t("Tasks done", "Tugas selesai")}",
                        onClick = { onNavigatePlanner(1) }
                    )
                    DashCounterRow(
                        iconKind = NanaIconKind.PLANNER,
                        tint = palette.tagPeach,
                        text = "${todaySchedules.size} ${strings.t("Agenda today", "Agenda hari ini")}",
                        onClick = { onNavigatePlanner(0) }
                    )
                    DashCounterRow(
                        iconKind = NanaIconKind.HABITS,
                        tint = palette.tagSage,
                        text = "$habitsUnfinished ${strings.t("Habits left", "Habit tersisa")}",
                        onClick = onNavigateHabits
                    )
                    DashCounterRow(
                        iconKind = NanaIconKind.GOALS,
                        tint = palette.tagLavender,
                        text = "${activeGoals.size} ${strings.t("Goals active", "Goal aktif")}",
                        onClick = onNavigateGoals
                    )
                }
            }
        }

        // 3. 4 Pastel Quick-Access Tiles (Journal, Notes, Goals, Explore)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    tint = palette.tagCream,
                    tag = "tile_notes",
                    onClick = onNavigateNotes,
                    modifier = Modifier.weight(1f)
                )
                QuickModuleTile(
                    iconKind = NanaIconKind.GOALS,
                    label = strings.t("Goals", "Goals"),
                    tint = palette.tagSage,
                    tag = "tile_goals",
                    onClick = onNavigateGoals,
                    modifier = Modifier.weight(1f)
                )
                QuickModuleTile(
                    iconKind = NanaIconKind.EXPLORE,
                    label = strings.t("Explore", "Jelajah"),
                    tint = palette.tagLavender,
                    tag = "tile_explore",
                    onClick = onOpenExplore,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Overdue rescue prompt if needed
        if (overdueTasks.isNotEmpty()) {
            item {
                Surface(
                    shape = palette.cardShape(),
                    color = palette.tagPink.copy(alpha = if (palette.isDarkByDefault) 0.22f else 0.38f),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NanaSvgIcon(kind = NanaIconKind.SPARKLE, size = 22.dp, tint = palette.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${overdueTasks.size} tugas tertunda",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Pindahkan ke hari ini agar tetap rapi?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = onRescheduleOverdueToToday,
                            shape = palette.buttonShape(),
                            modifier = Modifier.testTag("reschedule_overdue_btn")
                        ) { Text("Jadwalkan") }
                    }
                }
            }
        }

        // 5. Interactive Mini Calendar Strip
        item {
            val miniWeek = remember(miniSelectedDay) { DateUtils.weekEpochDays(miniSelectedDay) }
            NanaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.t("Mini Calendar", "Kalender Mini"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        IconButton(onClick = { miniSelectedDay -= 7 }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Minggu lalu")
                        }
                        IconButton(onClick = { miniSelectedDay += 7 }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Minggu depan")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    miniWeek.forEach { d ->
                        val selected = d == miniSelectedDay
                        val isToday = d == today
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        selected -> palette.primary
                                        isToday -> palette.primaryContainer.copy(alpha = 0.6f)
                                        else -> palette.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                )
                                .clickable { miniSelectedDay = d }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                DateUtils.dayOfWeekShort(d, lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                DateUtils.dayOfMonth(d).toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else palette.onBackground
                            )
                        }
                    }
                }
            }
        }

        // 6. Asymmetric Row: Today's Agenda Timeline + Jaga Konsistensi Kecil Nunu Card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                NanaCard(modifier = Modifier.weight(1.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (miniSelectedDay == today) strings.t("Today's Agenda", "Agenda Hari Ini")
                            else DateUtils.formatCompactDate(miniSelectedDay, lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            strings.t("All >", "Semua >"),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onNavigatePlanner(0) }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (daySchedules.isEmpty()) {
                        Text(
                            strings.t("No agenda yet. Tap to add!", "Belum ada agenda. Ketuk tambah!"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable(onClick = onQuickAddSchedule)
                        )
                    } else {
                        daySchedules.take(4).forEach { sched ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colorForTagKey(sched.colorKey))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${DateUtils.formatTime(sched.startHour, sched.startMinute)} • ${sched.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (sched.isCompleted) TextDecoration.LineThrough else null,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Checkbox(
                                    checked = sched.isCompleted,
                                    onCheckedChange = { onToggleSchedule(sched) },
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                // Right Nunu Consistency + Focus Launcher Card
                NanaCard(
                    modifier = Modifier.weight(0.9f),
                    containerColor = palette.tagCream.copy(alpha = if (palette.isDarkByDefault) 0.16f else 0.55f),
                    onClick = { onOpenFocusTimer(todayTasks.firstOrNull { !it.isCompleted }) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            strings.t("Keep Small\nConsistency", "Jaga\nKonsistensi Kecil"),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        NunuMascot(mood = NunuMood.COZY, size = 70.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        CategoryPill(
                            text = "Skor $dailyScore • Focus ${focusedToday}m",
                            color = palette.tagPeach
                        )
                    }
                }
            }
        }

        // 7. Unfinished Habits & Habit Hari Ini
        item {
            NanaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.t("Habits Today", "Habit Hari Ini"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        strings.t("See all >", "Lihat semua >"),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onNavigateHabits)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (activeHabits.isEmpty()) {
                    Text(
                        strings.t("Tap here to build your first daily habit.", "Ketuk di sini untuk membuat habit pertamamu."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onNavigateHabits)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        activeHabits.forEach { habit ->
                            val done = state.habitLogs.any { it.habitId == habit.id && it.epochDay == today && it.completed }
                            val tagColor = colorForTagKey(habit.colorKey)
                            Surface(
                                shape = palette.cardShape(),
                                color = if (done) tagColor.copy(alpha = 0.40f) else palette.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, if (done) tagColor else palette.outline.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(palette.cardShape())
                                    .nanaBounceClick { onToggleHabitToday(habit.id, today, done) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(habit.emoji, style = MaterialTheme.typography.titleLarge)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        habit.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (done) "Selesai ✓" else "Ketuk",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (done) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Goals Progress Card
        item {
            NanaCard(onClick = onNavigateGoals) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.t("Goal Progress", "Progres Goals"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        strings.t("Manage >", "Lihat semua >"),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val topGoal = activeGoals.firstOrNull() ?: state.planGoals.firstOrNull()
                if (topGoal == null) {
                    Text(
                        strings.t("Set a short-term or yearly goal with milestones.", "Buat target mingguan, bulanan, atau impian tahunanmu."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(topGoal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            topGoal.deadlineEpochDay?.let { dl ->
                                Text(
                                    "Target: ${DateUtils.formatShortDate(dl, lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            "${topGoal.progressPercent}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = palette.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (topGoal.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = colorForTagKey(topGoal.colorKey),
                        trackColor = palette.surfaceVariant
                    )
                }
            }
        }

        // 9. Starter Packs if brand new user
        if (todaySchedules.isEmpty() && state.habits.isEmpty() && state.tasks.isEmpty()) {
            item {
                NanaCard(containerColor = palette.tagSage.copy(alpha = if (palette.isDarkByDefault) 0.16f else 0.30f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NanaSvgIcon(kind = NanaIconKind.SPARKLE, size = 18.dp)
                        Text(
                            strings.t("Starter Routine Packs", "Paket Rutinitas Siap Pakai"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(onClick = { onApplyRoutinePack("MORNING") }, label = { Text("Pagi Produktif") })
                        AssistChip(onClick = { onApplyRoutinePack("STUDY") }, label = { Text("Fokus Belajar") })
                        AssistChip(onClick = { onApplyRoutinePack("SELFCARE") }, label = { Text("Self-Care Malam") })
                    }
                }
            }
        }

        // 10. Two-Column Quick Journal + Quick Notes Cards matching mockup
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NanaCard(
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateJournal
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Jurnal Terbaru", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${state.journals.size}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (recentJournal == null) {
                        Text(
                            "Ceritakan perasaanmu hari ini bersama Nunu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "${recentJournal.moodEmoji} ${DateUtils.formatCompactDate(recentJournal.dateEpochDay, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            recentJournal.title.ifBlank { recentJournal.content },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        recentJournal.photoPath?.let { p ->
                            Spacer(modifier = Modifier.height(6.dp))
                            AsyncImage(
                                model = File(p),
                                contentDescription = "Foto jurnal",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }

                NanaCard(
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateNotes
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Catatan Cepat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        NanaSvgIcon(kind = NanaIconKind.ADD, size = 18.dp, tint = palette.primary, modifier = Modifier.clickable(onClick = onQuickAddNote))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (quickNotes.isEmpty()) {
                        Text(
                            "Simpan ide, checklist, atau catatan penting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        quickNotes.forEach { n ->
                            Text(
                                "• ${n.title.ifBlank { n.content }}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        // 11. Tambah Aktivitas CTA + Tugas Hari Ini Ringkas
        item {
            NanaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.t("Recent Tasks", "Ringkasan Tugas Hari Ini"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FilledTonalButton(
                        onClick = onOpenCreateMenu,
                        shape = palette.buttonShape(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        NanaSvgIcon(kind = NanaIconKind.ADD, size = 16.dp, tint = palette.onBackground)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.t("Add Activity", "Tambah Aktivitas"))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (todayTasks.isEmpty()) {
                    Text(
                        strings.t("All tasks for today are done! Tap Add Activity to start.", "Semua tugas hari ini beres! Ketuk Tambah Aktivitas untuk mulai."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onQuickAddTask)
                    )
                } else {
                    todayTasks.take(4).forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenTaskDetail(task) }
                                .padding(vertical = 3.dp),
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
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${strings.priorityLabel(normalizePriority(task.priority))} • ${strings.categoryLabel(task.category)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun DashCounterRow(
    iconKind: NanaIconKind,
    tint: Color,
    text: String,
    onClick: () -> Unit
) {
    val palette = LocalNanaPalette.current
    Surface(
        shape = palette.cardShape(),
        color = palette.surface.copy(alpha = if (palette.useGlassSurface) 0.72f else 0.96f),
        border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(palette.cardShape())
            .nanaBounceClick(onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = if (palette.isDarkByDefault) 0.35f else 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                NanaSvgIcon(kind = iconKind, size = 16.dp, tint = palette.onBackground, accentFill = tint)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
    Surface(
        shape = palette.cardShape(),
        color = tint.copy(alpha = if (palette.isDarkByDefault) 0.22f else 0.45f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.7f)),
        modifier = modifier
            .clip(palette.cardShape())
            .nanaBounceClick(onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface.copy(alpha = 0.9f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    NanaSvgIcon(kind = iconKind, size = 22.dp, tint = palette.onBackground, accentFill = tint)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}
