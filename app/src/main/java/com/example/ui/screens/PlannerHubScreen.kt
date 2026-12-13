package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.*
import java.util.Calendar

@Composable
fun PlannerHubScreen(
    tasks: List<TaskEntity>,
    schedules: List<ScheduleEntity>,
    habits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    lang: String,
    selectedDateEpoch: Long,
    initialMode: Int = 0, // 0=Timeline(Hari), 1=Daftar, 2=Kanban, 3=Mingguan, 4=Bulanan
    onSelectDate: (Long) -> Unit,
    onCreateTask: (Long) -> Unit,
    onOpenTaskDetail: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onUpdateTaskStatus: (TaskEntity, String) -> Unit,
    onToggleSubtask: (TaskEntity, String) -> Unit,
    onRescheduleTomorrow: (TaskEntity) -> Unit,
    onStartFocusTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onSaveSchedule: (ScheduleEntity) -> Unit,
    onToggleScheduleComplete: (ScheduleEntity) -> Unit,
    onDeleteSchedule: (ScheduleEntity) -> Unit,
    onToggleHabitDay: (Long, Long, Boolean) -> Unit,
    onFeedback: (String) -> Unit
) {
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current
    val today = remember { DateUtils.todayEpochDay() }

    var activeMode by remember(initialMode) { mutableIntStateOf(initialMode) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterPriority by remember { mutableStateOf("ALL") }
    var filterCategory by remember { mutableStateOf("ALL") }
    var sortBy by remember { mutableStateOf("DEADLINE") }
    var taskSubTab by remember { mutableIntStateOf(0) } // 0=Semua, 1=Hari Ini, 2=Mendatang, 3=Selesai
    var kanbanLane by remember { mutableIntStateOf(0) } // 0=TODO, 1=IN_PROGRESS, 2=DONE

    var editingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var showCreateSchedule by remember { mutableStateOf(false) }
    var createDefaultHour by remember { mutableIntStateOf(DateUtils.currentHour()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    val selectedCal = remember(selectedDateEpoch) { DateUtils.epochDayToCalendar(selectedDateEpoch) }
    var displayYear by remember(selectedDateEpoch) { mutableIntStateOf(selectedCal.get(Calendar.YEAR)) }
    var displayMonth by remember(selectedDateEpoch) { mutableIntStateOf(selectedCal.get(Calendar.MONTH)) }

    val weekDays = remember(selectedDateEpoch) { DateUtils.weekEpochDays(selectedDateEpoch) }
    val daySchedules = remember(schedules, selectedDateEpoch) {
        schedules.filter { it.dateEpochDay == selectedDateEpoch }
            .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
    }
    val dayTimedTasks = remember(tasks, selectedDateEpoch) {
        tasks.filter { it.dueEpochDay == selectedDateEpoch && it.startHour != null }
            .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
    }
    val freeGaps = remember(daySchedules) {
        ProductivityIntelligence.findFreeTimeGaps(daySchedules)
    }

    val filteredTasks = remember(tasks, taskSubTab, searchQuery, filterPriority, filterCategory, sortBy, today) {
        tasks.filter { task ->
            val tabMatch = when (taskSubTab) {
                1 -> !task.isCompleted && (task.dueEpochDay == null || task.dueEpochDay == today)
                2 -> !task.isCompleted && (task.dueEpochDay != null && task.dueEpochDay > today)
                3 -> task.isCompleted
                else -> true
            }
            val queryMatch = searchQuery.isBlank() ||
                task.title.contains(searchQuery, ignoreCase = true) ||
                task.category.contains(searchQuery, ignoreCase = true) ||
                task.tags.contains(searchQuery, ignoreCase = true) ||
                task.notes.contains(searchQuery, ignoreCase = true)
            val normPrio = normalizePriority(task.priority)
            val prioMatch = filterPriority == "ALL" || normPrio == filterPriority
            val catMatch = filterCategory == "ALL" || task.category.equals(filterCategory, ignoreCase = true)
            tabMatch && queryMatch && prioMatch && catMatch
        }.let { list ->
            when (sortBy) {
                "PRIORITY" -> list.sortedWith(
                    compareBy<TaskEntity> { it.isCompleted }
                        .thenBy {
                            when (normalizePriority(it.priority)) {
                                "URGENT" -> 0
                                "HIGH" -> 1
                                "MEDIUM" -> 2
                                else -> 3
                            }
                        }
                )
                "NEWEST" -> list.sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenByDescending { it.createdAt })
                else -> list.sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.dueEpochDay ?: Long.MAX_VALUE })
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Planner Header matching mockup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    strings.t("Planner", "Planner"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    strings.t("Shape your day, realize your plans.", "Atur hari, wujudkan rencana."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { searchVisible = !searchVisible },
                    modifier = Modifier.testTag("planner_search_toggle")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = strings.t("Search", "Cari"))
                }
                IconButton(onClick = { showShareDialog = true }, modifier = Modifier.testTag("planner_hub_share")) {
                    Icon(Icons.Rounded.Share, contentDescription = strings.t("Share", "Bagikan"))
                }
                FilledTonalIconButton(
                    onClick = {
                        if (activeMode == 0) {
                            createDefaultHour = DateUtils.currentHour()
                            showCreateSchedule = true
                        } else {
                            onCreateTask(selectedDateEpoch)
                        }
                    },
                    modifier = Modifier.testTag("planner_hub_add")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = strings.t("Add", "Tambah"), tint = palette.primary)
                }
            }
        }

        // 5-Mode View Switcher Pills: Timeline (Hari) | Daftar | Kanban | Mingguan | Bulanan
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to strings.t("Timeline", "Hari & Timeline"),
                1 to strings.t("Task List", "Daftar Tugas"),
                2 to strings.t("Kanban", "Kanban"),
                3 to strings.t("Weekly", "Mingguan"),
                4 to strings.t("Monthly", "Bulanan")
            ).forEach { (idx, label) ->
                val selected = activeMode == idx
                Surface(
                    shape = palette.buttonShape(),
                    color = if (selected) palette.primary else palette.surfaceVariant,
                    border = if (selected) null else BorderStroke(1.dp, palette.outline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(palette.buttonShape())
                        .clickable { activeMode = idx }
                        .testTag("planner_mode_$idx")
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else palette.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = searchVisible || activeMode == 1) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.t("Search tasks, categories, tags...", "Cari tugas, kategori, atau tag...")) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    singleLine = true,
                    shape = palette.cardShape(),
                    modifier = Modifier.fillMaxWidth().testTag("planner_search_input")
                )
            }
        }

        when (activeMode) {
            // 0: DAILY TIMELINE (00:00-23:00 + 7-Day Week Strip + Nunu Banner)
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                DateUtils.formatFullDate(selectedDateEpoch, lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row {
                                IconButton(onClick = { showDatePicker = true }) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pilih tanggal", tint = palette.primary)
                                }
                                TextButton(onClick = { onSelectDate(today) }) {
                                    Text(strings.t("Today", "Hari Ini"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 7-day interactive pill strip (Sen..Min)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            weekDays.forEach { d ->
                                val isSel = d == selectedDateEpoch
                                val isToday = d == today
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = when {
                                        isSel -> palette.primary
                                        isToday -> palette.primaryContainer.copy(alpha = 0.65f)
                                        else -> palette.surface
                                    },
                                    border = BorderStroke(1.dp, if (isSel) palette.primary else palette.outline.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectDate(d) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            DateUtils.dayOfWeekShort(d, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            DateUtils.dayOfMonth(d).toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) Color.White else palette.onBackground
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Free time gap quick strip
                    if (freeGaps.isNotEmpty()) {
                        item {
                            Column {
                                Text(
                                    "✨ ${strings.t("Free slots (tap to schedule)", "Slot kosong (ketuk untuk jadwalkan)")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    freeGaps.forEach { gap ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = palette.tagSage.copy(alpha = if (palette.isDarkByDefault) 0.25f else 0.45f),
                                            border = BorderStroke(1.dp, palette.tagSage),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    createDefaultHour = gap.startHour
                                                    showCreateSchedule = true
                                                }
                                        ) {
                                            Text(
                                                "${DateUtils.formatTime(gap.startHour, gap.startMinute)}–${DateUtils.formatTime(gap.endHour, gap.endMinute)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 24-hour Timeline (00:00 - 23:00)
                    items((0..23).toList(), key = { "hr_$it" }) { hour ->
                        val hourSchedules = daySchedules.filter { it.startHour == hour }
                        val hourTasks = dayTimedTasks.filter { it.startHour == hour }
                        val isCurrentHour = selectedDateEpoch == today && hour == DateUtils.currentHour()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.width(54.dp).padding(top = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    DateUtils.formatTime(hour, 0),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    fontWeight = if (isCurrentHour) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrentHour) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isCurrentHour) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(palette.primary))
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(palette.cardShape())
                                    .background(
                                        when {
                                            isCurrentHour -> palette.primaryContainer.copy(alpha = 0.25f)
                                            hourSchedules.isEmpty() && hourTasks.isEmpty() -> palette.surface.copy(alpha = 0.55f)
                                            else -> palette.surfaceVariant.copy(alpha = 0.45f)
                                        }
                                    )
                                    .clickable {
                                        createDefaultHour = hour
                                        showCreateSchedule = true
                                    }
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (hourSchedules.isEmpty() && hourTasks.isEmpty()) {
                                    Text(
                                        strings.t("+ Tap to schedule", "+ Ketuk buat jadwalkan"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                } else {
                                    hourSchedules.forEach { sched ->
                                        val tagColor = colorForTagKey(sched.colorKey)
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = tagColor.copy(alpha = if (palette.isDarkByDefault) 0.22f else 0.34f),
                                            border = BorderStroke(1.dp, tagColor.copy(alpha = 0.65f)),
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
                                                    onToggle = { onToggleScheduleComplete(sched) }
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        sched.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        textDecoration = if (sched.isCompleted) TextDecoration.LineThrough else null
                                                    )
                                                    Text(
                                                        "${DateUtils.formatTime(sched.startHour, sched.startMinute)}–${DateUtils.formatTime(sched.endHour, sched.endMinute)} • Jadwal",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (sched.location.isNotBlank()) {
                                                        Text("📍 ${sched.location}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                                    }
                                                }
                                                if (sched.hasReminder) {
                                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                    hourTasks.forEach { task ->
                                        val tagColor = colorForTagKey(task.colorKey)
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = tagColor.copy(alpha = if (palette.isDarkByDefault) 0.20f else 0.28f),
                                            border = BorderStroke(1.dp, tagColor.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenTaskDetail(task) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                AnimatedCuteCheckbox(
                                                    checked = task.isCompleted,
                                                    accentColor = tagColor,
                                                    onToggle = { onToggleTask(task) }
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        task.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                                                    )
                                                    Text(
                                                        "${DateUtils.formatTime(task.startHour ?: 9, task.startMinute ?: 0)} • Task",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                CategoryPill(text = "Task", color = palette.tagPink)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cozy Nunu Motivation Card at bottom matching mockup
                    item {
                        NanaCard(containerColor = palette.tagCream.copy(alpha = if (palette.isDarkByDefault) 0.16f else 0.55f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NunuMascot(mood = NunuMood.HAPPY, size = 76.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        strings.t(
                                            "Today is a small step toward big dreams!",
                                            "Hari ini adalah langkah kecil menuju impian besar!"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("NanaDay", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            // 1: TO-DO LIST (All / Today / Upcoming / Completed + Search + Filters + Sorting)
            1 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to strings.t("All", "Semua"),
                            1 to strings.t("Today", "Hari Ini"),
                            2 to strings.t("Upcoming", "Mendatang"),
                            3 to strings.t("Completed", "Selesai")
                        ).forEach { (idx, lbl) ->
                            FilterChip(
                                selected = taskSubTab == idx,
                                onClick = { taskSubTab = idx },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL", "URGENT", "HIGH", "MEDIUM", "LOW").forEach { key ->
                            FilterChip(
                                selected = filterPriority == key,
                                onClick = { filterPriority = key },
                                label = { Text(if (key == "ALL") strings.t("All Priority", "Semua Prioritas") else strings.priorityLabel(key)) }
                            )
                        }
                        AssistChip(
                            onClick = {
                                sortBy = when (sortBy) {
                                    "DEADLINE" -> "PRIORITY"
                                    "PRIORITY" -> "NEWEST"
                                    else -> "DEADLINE"
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = {
                                Text(
                                    when (sortBy) {
                                        "PRIORITY" -> strings.t("Sort: Priority", "Urut: Prioritas")
                                        "NEWEST" -> strings.t("Sort: Newest", "Urut: Terbaru")
                                        else -> strings.t("Sort: Deadline", "Urut: Tenggat")
                                    }
                                )
                            }
                        )
                    }

                    if (filteredTasks.isEmpty()) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                            CuteEmptyState(
                                title = strings.t("No tasks found", "Belum ada tugas di sini"),
                                subtitle = strings.t("Create a task with subtasks, priority & alarm.", "Yuk buat tugas baru lengkap dengan subtugas & alarm."),
                                actionLabel = strings.t("New Task", "Task Baru"),
                                onAction = { onCreateTask(selectedDateEpoch) }
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredTasks, key = { it.id }) { task ->
                                PlannerTaskCard(
                                    task = task,
                                    today = today,
                                    lang = lang,
                                    onOpenDetail = { onOpenTaskDetail(task) },
                                    onToggleTask = { onToggleTask(task) },
                                    onToggleSubtask = { subId -> onToggleSubtask(task, subId) },
                                    onRescheduleTomorrow = { onRescheduleTomorrow(task) },
                                    onStartFocus = { onStartFocusTask(task) },
                                    onDelete = { onDeleteTask(task) }
                                )
                            }
                            item { Spacer(modifier = Modifier.height(84.dp)) }
                        }
                    }
                }
            }

            // 2: KANBAN BOARD (TODO / IN_PROGRESS / DONE)
            2 -> {
                val todoList = remember(filteredTasks) { filteredTasks.filter { !it.isCompleted && it.status != "IN_PROGRESS" } }
                val doingList = remember(filteredTasks) { filteredTasks.filter { !it.isCompleted && it.status == "IN_PROGRESS" } }
                val doneList = remember(filteredTasks) { filteredTasks.filter { it.isCompleted || it.status == "DONE" } }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(0, "${strings.t("To Do", "Belum")} (${todoList.size})", palette.tagPink),
                            Triple(1, "${strings.t("Doing", "Dikerjakan")} (${doingList.size})", palette.tagCream),
                            Triple(2, "${strings.t("Done", "Selesai")} (${doneList.size})", palette.tagSage)
                        ).forEach { (idx, label, tint) ->
                            val selected = kanbanLane == idx
                            Surface(
                                shape = palette.buttonShape(),
                                color = if (selected) tint else palette.surfaceVariant,
                                border = BorderStroke(1.2.dp, if (selected) palette.primary else palette.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(palette.buttonShape())
                                    .clickable { kanbanLane = idx }
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }

                    val laneTasks = when (kanbanLane) {
                        1 -> doingList
                        2 -> doneList
                        else -> todoList
                    }

                    if (laneTasks.isEmpty()) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                            CuteEmptyState(
                                title = strings.t("Empty Kanban lane", "Kolom ini masih kosong"),
                                subtitle = strings.t("Move tasks here or create a new one.", "Pindahkan tugas ke kolom ini atau tambah tugas baru."),
                                actionLabel = strings.t("New Task", "Task Baru"),
                                onAction = { onCreateTask(selectedDateEpoch) }
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(laneTasks, key = { "kb_${it.id}" }) { task ->
                                val accent = colorForTagKey(task.colorKey)
                                NanaCard(accentStripeColor = accent, onClick = { onOpenTaskDetail(task) }) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (task.notes.isNotBlank()) {
                                                Text(
                                                    task.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CategoryPill(text = strings.priorityLabel(normalizePriority(task.priority)), color = accent)
                                                task.dueEpochDay?.let { d ->
                                                    CategoryPill(text = DateUtils.formatCompactDate(d, lang), color = palette.tagBlue)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (kanbanLane != 0) {
                                            OutlinedButton(
                                                onClick = { onUpdateTaskStatus(task, "TODO") },
                                                shape = palette.buttonShape(),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) { Text("← Belum") }
                                        }
                                        if (kanbanLane != 1) {
                                            FilledTonalButton(
                                                onClick = { onUpdateTaskStatus(task, "IN_PROGRESS") },
                                                shape = palette.buttonShape(),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) { Text("Dikerjakan") }
                                        }
                                        if (kanbanLane != 2) {
                                            Button(
                                                onClick = { onUpdateTaskStatus(task, "DONE") },
                                                shape = palette.buttonShape(),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) { Text("Selesai ✓") }
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(84.dp)) }
                        }
                    }
                }
            }

            // 3: WEEKLY VIEW
            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        NanaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onSelectDate(selectedDateEpoch - 7) }) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Minggu lalu")
                                }
                                Text(
                                    "${DateUtils.formatShortDate(weekDays.first(), lang)} – ${DateUtils.formatShortDate(weekDays.last(), lang)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { onSelectDate(selectedDateEpoch + 7) }) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Minggu depan")
                                }
                            }
                        }
                    }

                    items(weekDays, key = { "wk_$it" }) { day ->
                        val dScheds = schedules.filter { it.dateEpochDay == day }.sortedBy { it.startHour * 60 + it.startMinute }
                        val dTasks = tasks.filter { it.dueEpochDay == day }
                        val isToday = day == today
                        NanaCard(
                            accentStripeColor = if (isToday) palette.primary else palette.tagBlue,
                            onClick = { onSelectDate(day); activeMode = 0 }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        DateUtils.formatFullDate(day, lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToday) palette.primary else palette.onBackground
                                    )
                                    if (isToday) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        CategoryPill(text = "Hari Ini", color = palette.primaryContainer)
                                    }
                                }
                                Text(
                                    "${dScheds.size + dTasks.size} item",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (dScheds.isNotEmpty() || dTasks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                dScheds.take(3).forEach { s ->
                                    Text(
                                        "• ${DateUtils.formatTime(s.startHour, s.startMinute)} ${s.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                dTasks.take(3).forEach { t ->
                                    Text(
                                        "☐ ${t.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    strings.t("Open day — tap to schedule", "Hari kosong — ketuk untuk jadwalkan"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            // 4: MONTHLY CALENDAR VIEW
            4 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                }) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan lalu") }
                                Text(
                                    DateUtils.formatMonthYear(displayYear, displayMonth, lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = {
                                    if (displayMonth == 11) {
                                        displayMonth = 0; displayYear++
                                    } else displayMonth++
                                }) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan depan") }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            val headers = if (strings.isIndonesian) listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                            else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                            Row(modifier = Modifier.fillMaxWidth()) {
                                headers.forEach { h ->
                                    Text(
                                        h,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            val cells = remember(displayYear, displayMonth) { DateUtils.monthGridEpochDays(displayYear, displayMonth) }
                            cells.chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                    week.forEach { epoch ->
                                        Box(
                                            modifier = Modifier.weight(1f).height(44.dp),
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
                                                        DateUtils.dayOfMonth(epoch).toString(),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) Color.White else palette.onBackground
                                                    )
                                                    if (hasSched || hasTask) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            if (hasSched) Box(Modifier.size(5.dp).clip(CircleShape).background(if (isSelected) Color.White else palette.tagPeach))
                                                            if (hasTask) Box(Modifier.size(5.dp).clip(CircleShape).background(if (isSelected) Color.White else palette.tagLavender))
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

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showCreateSchedule = true },
                                shape = palette.buttonShape(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.t("Add Agenda", "Tambah Agenda"))
                            }
                            FilledTonalButton(
                                onClick = { onCreateTask(selectedDateEpoch) },
                                shape = palette.buttonShape(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.t("Add Task", "Tambah Tugas"))
                            }
                        }
                    }

                    val selTasks = tasks.filter { it.dueEpochDay == selectedDateEpoch }
                    if (daySchedules.isEmpty() && selTasks.isEmpty()) {
                        item {
                            CuteEmptyState(
                                title = strings.t("Clear day!", "Hari yang tenang!"),
                                subtitle = strings.t("No agendas or deadlines on this date.", "Belum ada agenda atau tenggat di tanggal ini.")
                            )
                        }
                    } else {
                        items(daySchedules, key = { "ms_${it.id}" }) { sched ->
                            NanaCard(onClick = { editingSchedule = sched }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AnimatedCuteCheckbox(
                                        checked = sched.isCompleted,
                                        accentColor = colorForTagKey(sched.colorKey),
                                        onToggle = { onToggleScheduleComplete(sched) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sched.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${DateUtils.formatTime(sched.startHour, sched.startMinute)}–${DateUtils.formatTime(sched.endHour, sched.endMinute)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                                        )
                                    }
                                    CategoryPill(text = "Schedule", color = colorForTagKey(sched.colorKey))
                                }
                            }
                        }
                        items(selTasks, key = { "mt_${it.id}" }) { task ->
                            NanaCard(onClick = { onOpenTaskDetail(task) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AnimatedCuteCheckbox(
                                        checked = task.isCompleted,
                                        accentColor = colorForTagKey(task.colorKey),
                                        onToggle = { onToggleTask(task) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(strings.priorityLabel(normalizePriority(task.priority)), style = MaterialTheme.typography.labelSmall)
                                    }
                                    CategoryPill(text = "Task", color = palette.tagPink)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }
        }
    }

    if (showDatePicker) {
        NanaDatePickerDialog(
            title = strings.t("Jump to Date", "Pilih Tanggal"),
            initialEpochDay = selectedDateEpoch,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked -> if (picked != null) onSelectDate(picked) }
        )
    }

    if (showCreateSchedule) {
        ScheduleEditorSheet(
            initial = null,
            defaultEpochDay = selectedDateEpoch,
            defaultStartHour = createDefaultHour,
            existingSchedules = schedules,
            lang = lang,
            onDismiss = { showCreateSchedule = false },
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
        ShareExportDialog(
            payload = ShareExportPayload(
                title = strings.t("NanaDay Planner", "Planner NanaDay"),
                subtitle = DateUtils.formatFullDate(selectedDateEpoch, lang),
                sections = listOf(
                    ShareSection(
                        strings.t("Today's Agenda", "Agenda Hari Ini"),
                        daySchedules.map { "${DateUtils.formatTime(it.startHour, it.startMinute)} ${it.title}" }
                    ),
                    ShareSection(
                        strings.t("Tasks", "Daftar Tugas"),
                        filteredTasks.take(15).map { "${if (it.isCompleted) "[✓]" else "[ ]"} ${it.title}" }
                    )
                )
            ),
            onDismiss = { showShareDialog = false },
            onFeedback = onFeedback
        )
    }
}

@Composable
private fun PlannerTaskCard(
    task: TaskEntity,
    today: Long,
    lang: String,
    onOpenDetail: () -> Unit,
    onToggleTask: () -> Unit,
    onToggleSubtask: (String) -> Unit,
    onRescheduleTomorrow: () -> Unit,
    onStartFocus: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current
    val normPrio = normalizePriority(task.priority)
    val prioColor = when (normPrio) {
        "URGENT" -> palette.tagPeach
        "HIGH" -> palette.tagPink
        "MEDIUM" -> palette.tagLavender
        else -> palette.tagSage
    }
    val labelColor = colorForTagKey(task.colorKey)
    val subtasks = remember(task.subtasksJson) { JsonListHelper.parseSubtasks(task.subtasksJson) }
    val isOverdue = !task.isCompleted && task.dueEpochDay != null && task.dueEpochDay < today

    NanaCard(accentStripeColor = labelColor, onClick = onOpenDetail) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedCuteCheckbox(
                checked = task.isCompleted,
                accentColor = labelColor,
                onToggle = onToggleTask
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                )
                if (task.notes.isNotBlank()) {
                    Text(
                        task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryPill(text = strings.priorityLabel(normPrio), color = prioColor)
                    CategoryPill(text = strings.categoryLabel(task.category), color = palette.tagBlue)
                    if (isOverdue) {
                        CategoryPill(text = strings.t("Overdue", "Terlewat"), color = MaterialTheme.colorScheme.errorContainer)
                    }
                    task.dueEpochDay?.let { due ->
                        Text(
                            "📅 ${DateUtils.formatCompactDate(due, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (task.startHour != null) {
                        Text(
                            "🕒 ${DateUtils.formatTime(task.startHour, task.startMinute ?: 0)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                        )
                    }
                }
            }
            if (!task.isCompleted) {
                IconButton(onClick = onStartFocus) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Fokus", tint = palette.primary)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (subtasks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            val doneCount = subtasks.count { it.done }
            Column(modifier = Modifier.padding(start = 48.dp)) {
                LinearProgressIndicator(
                    progress = { doneCount.toFloat() / subtasks.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    color = labelColor,
                    trackColor = palette.surfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                subtasks.take(2).forEach { st ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onToggleSubtask(st.id) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (st.done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (st.done) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(st.title, style = MaterialTheme.typography.bodySmall, textDecoration = if (st.done) TextDecoration.LineThrough else null)
                    }
                }
            }
        }
        if (!task.isCompleted && (task.dueEpochDay == null || task.dueEpochDay <= today)) {
            Text(
                "⏭ ${strings.t("Move to tomorrow", "Geser ke besok")}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(start = 48.dp, top = 4.dp)
                    .clickable(onClick = onRescheduleTomorrow)
            )
        }
    }
}
