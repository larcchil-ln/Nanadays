package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.example.data.local.JsonListHelper
import com.example.data.local.TaskEntity
import com.example.data.local.normalizePriority
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ShareExportPayload
import com.example.util.ShareSection

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    lang: String,
    onCreateTask: () -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleSubtask: (TaskEntity, String) -> Unit,
    onRescheduleTomorrow: (TaskEntity) -> Unit,
    onStartFocusTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onFeedback: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=All, 1=Today, 2=Upcoming, 3=Completed
    var searchQuery by remember { mutableStateOf("") }
    var filterPriority by remember { mutableStateOf("ALL") }
    var sortBy by remember { mutableStateOf("DEADLINE") }
    var showShareDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        strings.t("All Tasks", "Semua"),
        strings.t("Today", "Hari Ini"),
        strings.t("Upcoming", "Mendatang"),
        strings.t("Completed", "Selesai")
    )

    val filteredTasks = remember(tasks, selectedTab, searchQuery, filterPriority, sortBy, today) {
        tasks.filter { task ->
            val tabMatch = when (selectedTab) {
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
            tabMatch && queryMatch && prioMatch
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(strings.t("To-Do List", "Daftar Tugas"), style = MaterialTheme.typography.headlineSmall)
                Text(
                    strings.t(
                        "${tasks.count { !it.isCompleted }} pending • ${tasks.count { it.isCompleted }} done",
                        "${tasks.count { !it.isCompleted }} aktif • ${tasks.count { it.isCompleted }} selesai"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = { showShareDialog = true }, modifier = Modifier.testTag("tasks_share_btn")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan Daftar Tugas")
                }
                IconButton(onClick = onCreateTask, modifier = Modifier.testTag("tasks_add_btn")) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = "Tambah Tugas", tint = palette.primary)
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = palette.background,
            divider = {}
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.t("Search tasks, categories or tags...", "Cari tugas, kategori, atau tag...")) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("tasks_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("ALL", "URGENT", "HIGH", "MEDIUM", "LOW").forEach { key ->
                    FilterChip(
                        selected = filterPriority == key,
                        onClick = { filterPriority = key },
                        label = {
                            Text(if (key == "ALL") strings.t("All", "Semua") else strings.priorityLabel(key))
                        }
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
        }

        if (filteredTasks.isEmpty()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                CuteEmptyState(
                    title = strings.t("No tasks here yet", "Belum ada tugas di sini"),
                    subtitle = strings.t("Create a detailed task with subtasks, timing, and tags.", "Yuk buat tugas lengkap dengan subtugas, jam pengerjaan, dan tag."),
                    actionLabel = strings.t("New Task", "Tugas Baru"),
                    onAction = onCreateTask
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredTasks, key = { it.id }) { task ->
                    val normPrio = normalizePriority(task.priority)
                    val prioColor = when (normPrio) {
                        "URGENT" -> palette.tagPeach
                        "HIGH" -> palette.tagPink
                        "MEDIUM" -> palette.tagLavender
                        else -> palette.tagSage
                    }
                    val labelColor = colorForTagKey(task.colorKey)
                    val subtasks = remember(task.subtasksJson) { JsonListHelper.parseSubtasks(task.subtasksJson) }
                    val attachments = remember(task.attachmentPathsJson) { JsonListHelper.parseStringList(task.attachmentPathsJson) }
                    val isOverdue = !task.isCompleted && task.dueEpochDay != null && task.dueEpochDay < today

                    NanaCard(
                        accentStripeColor = labelColor,
                        onClick = { onOpenTask(task) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCuteCheckbox(
                                checked = task.isCompleted,
                                accentColor = labelColor,
                                onToggle = { onToggleTask(task) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                                )
                                if (task.notes.isNotBlank()) {
                                    Text(
                                        text = task.notes,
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
                                            text = "📅 ${DateUtils.formatCompactDate(due, lang)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (task.startHour != null && task.endHour != null) {
                                        Text(
                                            text = "🕒 ${DateUtils.formatTime(task.startHour, task.startMinute ?: 0)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (task.recurrence != "NONE") {
                                        Text("🔁 ${strings.recurrenceLabel(task.recurrence)}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                    }
                                    if (attachments.isNotEmpty()) {
                                        Text("📎 ${attachments.size}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (!task.isCompleted) {
                                IconButton(onClick = { onStartFocusTask(task) }) {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        contentDescription = "Fokuskan tugas ini",
                                        tint = palette.primary
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteTask(task) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus Tugas",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!task.isCompleted && (task.dueEpochDay == null || task.dueEpochDay <= today)) {
                            Row(
                                modifier = Modifier
                                    .padding(start = 48.dp, top = 4.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "⏭ ${strings.t("Move to tomorrow", "Geser ke besok")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onRescheduleTomorrow(task) }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (subtasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val doneCount = subtasks.count { it.done }
                            Column(modifier = Modifier.padding(start = 44.dp)) {
                                LinearProgressIndicator(
                                    progress = { doneCount.toFloat() / subtasks.size.coerceAtLeast(1) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = labelColor,
                                    trackColor = palette.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                subtasks.take(3).forEach { st ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onToggleSubtask(task, st.id) }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (st.done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                            contentDescription = null,
                                            tint = if (st.done) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            st.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            textDecoration = if (st.done) TextDecoration.LineThrough else null
                                        )
                                    }
                                }
                                if (subtasks.size > 3) {
                                    Text(
                                        strings.t("+${subtasks.size - 3} more subtasks", "+${subtasks.size - 3} langkah lagi"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (showShareDialog) {
        val activeLines = filteredTasks.filter { !it.isCompleted }.map {
            "[ ] ${it.title} (${strings.priorityLabel(normalizePriority(it.priority))})"
        }
        val doneLines = filteredTasks.filter { it.isCompleted }.map { "[✓] ${it.title}" }
        ShareExportDialog(
            payload = ShareExportPayload(
                title = strings.t("To-Do List", "Daftar Tugas"),
                subtitle = DateUtils.formatFullDate(today, lang),
                sections = listOf(
                    ShareSection(strings.t("To Do", "Belum Selesai"), activeLines),
                    ShareSection(strings.t("Completed", "Selesai"), doneLines)
                )
            ),
            onDismiss = { showShareDialog = false },
            onFeedback = onFeedback
        )
    }
}
