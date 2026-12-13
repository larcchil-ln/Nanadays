package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ShareExportPayload
import com.example.util.ShareSection
import java.io.File

@Composable
fun GoalsScreen(
    planGoals: List<PlanGoalEntity>,
    tasks: List<TaskEntity>,
    habits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    lang: String,
    onCreateGoal: () -> Unit,
    onEditGoal: (PlanGoalEntity) -> Unit,
    onSaveGoal: (PlanGoalEntity) -> Unit,
    onDeleteGoal: (PlanGoalEntity) -> Unit,
    onOpenTaskDetail: (TaskEntity) -> Unit,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Semua Goals, 1=Vision Board, 2=Evaluasi
    var horizonFilter by remember { mutableStateOf("ALL") }
    var evalMode by remember { mutableStateOf("WEEKLY") }
    var expandedGoalId by remember { mutableStateOf<Long?>(null) }
    var showEvalAddDialog by remember { mutableStateOf(false) }
    var evalTitle by remember { mutableStateOf("") }
    var evalKind by remember { mutableStateOf("EVALUATION") }
    var evalNotes by remember { mutableStateOf("") }
    var showShareDialog by remember { mutableStateOf(false) }

    val primaryGoals = remember(planGoals) {
        planGoals.filter { it.kind == "TARGET" || it.milestonesJson != "[]" || it.visionImagePath != null }
    }
    val filteredGoals = remember(primaryGoals, horizonFilter) {
        if (horizonFilter == "ALL") primaryGoals else primaryGoals.filter { it.horizon == horizonFilter }
    }
    val visionGoals = remember(planGoals) {
        planGoals.filter { !it.visionImagePath.isNullOrBlank() || it.kind == "TARGET" }
    }

    val evalPeriodKey = remember(evalMode) {
        if (evalMode == "WEEKLY") DateUtils.currentWeekKey() else DateUtils.currentMonthKey()
    }
    val evalItems = remember(planGoals, evalMode, evalPeriodKey) {
        planGoals.filter { it.periodType == evalMode && it.periodKey == evalPeriodKey }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Kembali")
                }
                Column {
                    Text(
                        strings.t("Goals & Vision", "Goals & Vision Board"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FrauncesFontFamily
                    )
                    Text(
                        strings.t("Long-term dreams & milestone tracker", "Mimpi jangka pendek, panjang & evaluasi berkala"),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurfaceMuted
                    )
                }
            }
            Row {
                IconButton(onClick = { showShareDialog = true }, modifier = Modifier.testTag("goals_share_btn")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan")
                }
                IconButton(
                    onClick = {
                        if (activeTab == 2) showEvalAddDialog = true else onCreateGoal()
                    },
                    modifier = Modifier.testTag("goals_add_btn")
                ) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = "Tambah Goal", tint = palette.primary)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "🎯 Goals",
                1 to "🖼️ Vision",
                2 to "📝 Evaluasi"
            ).forEach { (idx, lbl) ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    label = { Text(lbl, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (activeTab) {
            0 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "Semua",
                        "SHORT" to "Jangka Pendek",
                        "LONG" to "Jangka Panjang",
                        "MONTHLY" to "Bulanan",
                        "YEARLY" to "Tahunan"
                    ).forEach { (key, lbl) ->
                        FilterChip(
                            selected = horizonFilter == key,
                            onClick = { horizonFilter = key },
                            label = { Text(lbl) }
                        )
                    }
                }

                if (filteredGoals.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        CuteEmptyState(
                            title = "Belum ada goal di kategori ini",
                            subtitle = "Tetapkan impianmu dengan milestone, langkah aksi, foto vision board, dan tugas terhubung.",
                            actionLabel = "Buat Goal Baru",
                            onAction = onCreateGoal
                        )
                    }
                } else {
                    val completedGoalCount = filteredGoals.count { it.isCompleted || it.progressPercent >= 100 }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = palette.cardShape(),
                                color = palette.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, palette.outline)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    NunuMascot(
                                        mood = if (completedGoalCount > 0) NunuMood.CHEER else NunuMood.HAPPY,
                                        size = 54.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (completedGoalCount > 0) "$completedGoalCount Goal tercapai! Keren!"
                                            else "${filteredGoals.size} Goal aktif sedang diperjuangkan",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Ketuk goal untuk centang milestone & lihat langkah selanjutnya.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.onSurfaceMuted
                                        )
                                    }
                                }
                            }
                        }

                        items(filteredGoals, key = { it.id }) { goal ->
                            GoalDetailCard(
                                goal = goal,
                                tasks = tasks,
                                lang = lang,
                                expanded = expandedGoalId == goal.id,
                                onToggleExpand = {
                                    expandedGoalId = if (expandedGoalId == goal.id) null else goal.id
                                },
                                onEdit = { onEditGoal(goal) },
                                onSave = onSaveGoal,
                                onDelete = { onDeleteGoal(goal) },
                                onOpenTaskDetail = onOpenTaskDetail
                            )
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }

            1 -> {
                if (visionGoals.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        CuteEmptyState(
                            title = "Vision Board masih kosong",
                            subtitle = "Tambahkan goal beserta foto impian atau kutipan motivasi agar selalu semangat!",
                            actionLabel = "Tambah Vision",
                            onAction = onCreateGoal
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visionGoals, key = { it.id }) { goal ->
                            val accent = colorForTagKey(goal.colorKey)
                            Surface(
                                shape = palette.cardShape(),
                                color = palette.surface,
                                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(palette.cardShape())
                                    .clickable { onEditGoal(goal) }
                            ) {
                                Column {
                                    if (!goal.visionImagePath.isNullOrBlank()) {
                                        AsyncImage(
                                            model = File(goal.visionImagePath),
                                            contentDescription = goal.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(126.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(92.dp)
                                                .background(accent.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            NunuMascot(mood = NunuMood.HAPPY, size = 58.dp)
                                        }
                                    }
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            goal.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "${goal.progressPercent}% • ${horizonLabel(goal.horizon)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = accent
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { (goal.progressPercent / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                            color = accent,
                                            trackColor = palette.surfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height(80.dp))
                        }
                    }
                }
            }

            else -> {
                val periodTasksDone = tasks.count {
                    it.isCompleted && (it.dueEpochDay == null || (it.dueEpochDay >= today - if (evalMode == "WEEKLY") 7 else 30))
                }
                val periodHabitLogs = habitLogs.count {
                    it.completed && it.epochDay >= today - if (evalMode == "WEEKLY") 7 else 30
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = evalMode == "WEEKLY",
                                onClick = { evalMode = "WEEKLY" },
                                label = { Text("Mingguan (${DateUtils.currentWeekKey()})") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = evalMode == "MONTHLY",
                                onClick = { evalMode = "MONTHLY" },
                                label = { Text("Bulanan (${DateUtils.currentMonthKey()})") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        NanaCard(containerColor = palette.primaryContainer.copy(alpha = 0.38f)) {
                            Text("Ringkasan Pencapaian Periode Ini", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surface,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("$periodTasksDone", style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.Bold, color = palette.primary)
                                        Text("Tugas selesai", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surface,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("$periodHabitLogs", style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.Bold, color = palette.tagSage)
                                        Text("Check-in habit", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    if (evalItems.isEmpty()) {
                        item {
                            CuteEmptyState(
                                title = "Belum ada catatan evaluasi",
                                subtitle = "Tulis prioritas, refleksi kendala, atau kemenangan kecilmu untuk periode ini.",
                                actionLabel = "Tambah Evaluasi",
                                onAction = { showEvalAddDialog = true }
                            )
                        }
                    } else {
                        items(evalItems, key = { it.id }) { goal ->
                            NanaCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AnimatedCuteCheckbox(
                                        checked = goal.isCompleted,
                                        accentColor = palette.primary,
                                        onToggle = {
                                            val next = !goal.isCompleted
                                            onSaveGoal(goal.copy(isCompleted = next, progressPercent = if (next) 100 else 0))
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            when (goal.kind) {
                                                "PRIORITY" -> "⭐ Prioritas"
                                                "ACHIEVEMENT" -> "🏆 Pencapaian"
                                                "EVALUATION" -> "📝 Evaluasi"
                                                else -> "🎯 Target"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.primary
                                        )
                                        Text(
                                            goal.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (goal.isCompleted) TextDecoration.LineThrough else null
                                        )
                                        if (goal.notes.isNotBlank()) {
                                            Text(goal.notes, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteGoal(goal) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus")
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showEvalAddDialog) {
        AlertDialog(
            onDismissRequest = { showEvalAddDialog = false },
            title = { Text(if (evalMode == "WEEKLY") "Evaluasi Mingguan" else "Evaluasi Bulanan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "PRIORITY" to "⭐ Prioritas",
                            "EVALUATION" to "📝 Evaluasi",
                            "ACHIEVEMENT" to "🏆 Pencapaian"
                        ).forEach { (k, lbl) ->
                            FilterChip(selected = evalKind == k, onClick = { evalKind = k }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(
                        value = evalTitle,
                        onValueChange = { evalTitle = it },
                        label = { Text("Judul / poin utama") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = evalNotes,
                        onValueChange = { evalNotes = it },
                        label = { Text("Refleksi & rencana perbaikan") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showEvalAddDialog = false }) { Text("Batal") } },
            confirmButton = {
                Button(
                    enabled = evalTitle.isNotBlank(),
                    onClick = {
                        onSaveGoal(
                            PlanGoalEntity(
                                periodType = evalMode,
                                periodKey = evalPeriodKey,
                                title = evalTitle.trim(),
                                kind = evalKind,
                                notes = evalNotes.trim()
                            )
                        )
                        evalTitle = ""
                        evalNotes = ""
                        showEvalAddDialog = false
                    }
                ) { Text("Simpan") }
            }
        )
    }

    if (showShareDialog) {
        ShareExportDialog(
            payload = ShareExportPayload(
                title = "Goals & Vision Board NanaDay",
                subtitle = DateUtils.formatFullDate(today, lang),
                sections = listOf(
                    ShareSection(
                        "Daftar Goals",
                        filteredGoals.map { "${it.progressPercent}% • ${it.title} (${horizonLabel(it.horizon)})" }
                    )
                )
            ),
            onDismiss = { showShareDialog = false },
            onFeedback = onFeedback
        )
    }
}

@Composable
private fun GoalDetailCard(
    goal: PlanGoalEntity,
    tasks: List<TaskEntity>,
    lang: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onSave: (PlanGoalEntity) -> Unit,
    onDelete: () -> Unit,
    onOpenTaskDetail: (TaskEntity) -> Unit
) {
    val palette = LocalNanaPalette.current
    val accent = colorForTagKey(goal.colorKey)
    val milestones = remember(goal.milestonesJson) { JsonListHelper.parseSubtasks(goal.milestonesJson) }
    val steps = remember(goal.stepsJson) { JsonListHelper.parseSubtasks(goal.stepsJson) }
    val linkedIds = remember(goal.linkedTaskIdsJson) { JsonListHelper.parseLongList(goal.linkedTaskIdsJson).toSet() }
    val linkedTasks = remember(tasks, linkedIds) { tasks.filter { it.id in linkedIds } }

    fun recomputeGoal(newMilestones: List<SubtaskItem>, newSteps: List<SubtaskItem>): PlanGoalEntity {
        val total = newMilestones.size + newSteps.size
        val pct = if (total == 0) {
            if (goal.isCompleted) 100 else goal.progressPercent
        } else {
            ((newMilestones.count { it.done } + newSteps.count { it.done }) * 100) / total
        }
        return goal.copy(
            milestonesJson = JsonListHelper.serializeSubtasks(newMilestones),
            stepsJson = JsonListHelper.serializeSubtasks(newSteps),
            progressPercent = pct,
            isCompleted = pct >= 100
        )
    }

    NanaCard(
        accentStripeColor = accent,
        onClick = onToggleExpand
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryPill(text = horizonLabel(goal.horizon), color = accent)
                    CategoryPill(text = goal.category, color = palette.tagBlue)
                    if (goal.deadlineEpochDay != null) {
                        Text(
                            "📅 ${DateUtils.formatShortDate(goal.deadlineEpochDay, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (goal.isCompleted) TextDecoration.LineThrough else null
                )
            }
            Text(
                "${goal.progressPercent}%",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (goal.progressPercent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
            color = accent,
            trackColor = palette.surfaceVariant
        )

        if (expanded) {
            Spacer(modifier = Modifier.height(10.dp))
            if (!goal.visionImagePath.isNullOrBlank()) {
                AsyncImage(
                    model = File(goal.visionImagePath),
                    contentDescription = goal.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (goal.notes.isNotBlank()) {
                Text(goal.notes, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (milestones.isNotEmpty()) {
                Text("Milestone (${milestones.count { it.done }}/${milestones.size})", style = MaterialTheme.typography.labelLarge)
                milestones.forEach { m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedCuteCheckbox(
                            checked = m.done,
                            accentColor = accent,
                            onToggle = {
                                val next = milestones.map { if (it.id == m.id) it.copy(done = !it.done) else it }
                                onSave(recomputeGoal(next, steps))
                            }
                        )
                        Text(
                            m.title,
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = if (m.done) TextDecoration.LineThrough else null
                        )
                    }
                }
            }

            if (steps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Langkah Aksi (${steps.count { it.done }}/${steps.size})", style = MaterialTheme.typography.labelLarge)
                steps.forEach { st ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedCuteCheckbox(
                            checked = st.done,
                            accentColor = accent,
                            onToggle = {
                                val next = steps.map { if (it.id == st.id) it.copy(done = !it.done) else it }
                                onSave(recomputeGoal(milestones, next))
                            }
                        )
                        Text(
                            st.title,
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = if (st.done) TextDecoration.LineThrough else null
                        )
                    }
                }
            }

            if (linkedTasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text("Tugas Terhubung", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    linkedTasks.forEach { t ->
                        AssistChip(
                            onClick = { onOpenTaskDetail(t) },
                            label = { Text("${if (t.isCompleted) "✓" else "○"} ${t.title}") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = {
                    val nextDone = !goal.isCompleted
                    onSave(goal.copy(isCompleted = nextDone, progressPercent = if (nextDone) 100 else 0))
                }) {
                    Text(if (goal.isCompleted) "Tandai Aktif Lagi" else "Tandai Tercapai ✓")
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Goal")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Goal", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private fun horizonLabel(horizon: String): String = when (horizon) {
    "SHORT" -> "Jangka Pendek"
    "LONG" -> "Jangka Panjang"
    "MONTHLY" -> "Bulanan"
    "YEARLY" -> "Tahunan"
    else -> horizon
}
