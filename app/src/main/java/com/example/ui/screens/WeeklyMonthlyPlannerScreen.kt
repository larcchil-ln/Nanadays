package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.example.data.local.PlanGoalEntity
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ShareExportPayload
import com.example.util.ShareSection

@Composable
fun WeeklyMonthlyPlannerScreen(
    planGoals: List<PlanGoalEntity>,
    lang: String,
    onSaveGoal: (PlanGoalEntity) -> Unit,
    onDeleteGoal: (PlanGoalEntity) -> Unit,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    var mode by remember { mutableStateOf("WEEKLY") } // WEEKLY or MONTHLY
    val periodKey = remember(mode) {
        if (mode == "WEEKLY") DateUtils.currentWeekKey() else DateUtils.currentMonthKey()
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newKind by remember { mutableStateOf("TARGET") }
    var newNotes by remember { mutableStateOf("") }
    var showShareDialog by remember { mutableStateOf(false) }

    val itemsForPeriod = remember(planGoals, mode, periodKey) {
        planGoals.filter { it.periodType == mode && it.periodKey == periodKey }
    }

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
                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Back")
                }
                Column {
                    Text(
                        strings.t("Weekly & Monthly", "Rencana Mingguan & Bulanan"),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(periodKey, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row {
                IconButton(onClick = { showShareDialog = true }, modifier = Modifier.testTag("goals_share_btn")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share Plan")
                }
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("goals_add_btn")) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = "Add Goal", tint = palette.primary)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = mode == "WEEKLY",
                onClick = { mode = "WEEKLY" },
                label = { Text(strings.t("Weekly Planner", "Mingguan")) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = mode == "MONTHLY",
                onClick = { mode = "MONTHLY" },
                label = { Text(strings.t("Monthly Planner", "Bulanan")) },
                modifier = Modifier.weight(1f)
            )
        }

        if (itemsForPeriod.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                CuteEmptyState(
                    title = if (mode == "WEEKLY") strings.t("Plan your week", "Rencanakan minggumu") else strings.t("Plan your month", "Rencanakan bulanmu"),
                    subtitle = strings.t("Add targets, priorities, evaluations, and achievements.", "Tambahkan target, prioritas, evaluasi, dan pencapaian."),
                    actionLabel = strings.t("Add Item", "Tambah"),
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            val doneGoals = itemsForPeriod.count { it.isCompleted }
            val goalPct = doneGoals.toFloat() / itemsForPeriod.size.coerceAtLeast(1)
            val grouped = itemsForPeriod.groupBy { it.kind }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "period_progress") {
                    NanaCard(containerColor = palette.primaryContainer.copy(alpha = 0.4f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                strings.t("Period Progress", "Progres Periode"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "$doneGoals/${itemsForPeriod.size} (${(goalPct * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = palette.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { goalPct },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                            color = palette.primary,
                            trackColor = palette.surface
                        )
                    }
                }
                listOf("TARGET", "PRIORITY", "EVALUATION", "ACHIEVEMENT").forEach { kind ->
                    val list = grouped[kind].orEmpty()
                    if (list.isNotEmpty()) {
                        item(key = "header_$kind") {
                            Text(
                                text = when (kind) {
                                    "TARGET" -> "🎯 ${strings.t("Targets", "Target")}"
                                    "PRIORITY" -> "⭐ ${strings.t("Priorities", "Prioritas")}"
                                    "EVALUATION" -> "📝 ${strings.t("Evaluation", "Evaluasi")}"
                                    else -> "🏆 ${strings.t("Achievements", "Pencapaian")}"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        items(list, key = { it.id }) { goal ->
                            NanaCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AnimatedCuteCheckbox(
                                        checked = goal.isCompleted,
                                        accentColor = palette.primary,
                                        onToggle = { onSaveGoal(goal.copy(isCompleted = !goal.isCompleted)) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            goal.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (goal.isCompleted) TextDecoration.LineThrough else null
                                        )
                                        if (goal.notes.isNotBlank()) {
                                            Text(
                                                goal.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteGoal(goal) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (mode == "WEEKLY") strings.t("New Weekly Item", "Target Mingguan Baru") else strings.t("New Monthly Item", "Target Bulanan Baru")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "TARGET" to strings.t("Target", "Target"),
                            "PRIORITY" to strings.t("Priority", "Prioritas"),
                            "EVALUATION" to strings.t("Eval", "Evaluasi"),
                            "ACHIEVEMENT" to strings.t("Win", "Pencapaian")
                        ).forEach { (k, lbl) ->
                            FilterChip(
                                selected = newKind == k,
                                onClick = { newKind = k },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text(strings.t("Title", "Judul")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newNotes,
                        onValueChange = { newNotes = it },
                        label = { Text(strings.t("Notes (optional)", "Catatan (opsional)")) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(strings.t("Cancel", "Batal")) }
            },
            confirmButton = {
                Button(
                    enabled = newTitle.isNotBlank(),
                    onClick = {
                        onSaveGoal(
                            PlanGoalEntity(
                                periodType = mode,
                                periodKey = periodKey,
                                title = newTitle.trim(),
                                kind = newKind,
                                notes = newNotes.trim()
                            )
                        )
                        newTitle = ""
                        newNotes = ""
                        showAddDialog = false
                    }
                ) {
                    Text(strings.t("Save", "Simpan"))
                }
            }
        )
    }

    if (showShareDialog) {
        val sections = listOf("TARGET", "PRIORITY", "EVALUATION", "ACHIEVEMENT").mapNotNull { k ->
            val lines = itemsForPeriod.filter { it.kind == k }.map {
                val mark = if (it.isCompleted) "✓" else "○"
                "$mark ${it.title}"
            }
            val secTitle = when (k) {
                "TARGET" -> strings.t("Targets", "Target")
                "PRIORITY" -> strings.t("Priorities", "Prioritas")
                "EVALUATION" -> strings.t("Evaluation", "Evaluasi")
                else -> strings.t("Achievements", "Pencapaian")
            }
            if (lines.isEmpty()) null else ShareSection(secTitle, lines)
        }
        ShareExportDialog(
            payload = ShareExportPayload(
                title = if (mode == "WEEKLY") strings.t("Weekly Planner", "Rencana Mingguan") else strings.t("Monthly Planner", "Rencana Bulanan"),
                subtitle = periodKey,
                sections = sections.ifEmpty { listOf(ShareSection(strings.t("Goals", "Target"), listOf(strings.t("No goals added yet", "Belum ada target")))) }
            ),
            onDismiss = { showShareDialog = false },
            onFeedback = onFeedback
        )
    }
}
