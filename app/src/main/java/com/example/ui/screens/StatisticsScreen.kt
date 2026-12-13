package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.NanaUiState
import com.example.ui.components.CategoryPill
import com.example.ui.components.NanaCard
import com.example.ui.components.NunuMascot
import com.example.ui.components.NunuMood
import com.example.ui.components.StationeryWashiCard
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ProductivityIntelligence

@Composable
fun StatisticsScreen(
    state: NanaUiState,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }
    val lang = state.preferences.languageCode

    var rangeMode by remember { mutableIntStateOf(1) } // 0=Daily, 1=Weekly, 2=Monthly

    val totalTasks = state.tasks.size
    val completedTasks = state.tasks.count { it.isCompleted }
    val taskPct = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks

    val completedSchedules = state.schedules.count { it.isCompleted }

    val weekDays = remember(today) { DateUtils.weekEpochDays(today) }
    val weeklyHabitPossible = (state.habits.filter { !it.isArchived }.size * 7).coerceAtLeast(1)
    val weeklyHabitDone = state.habitLogs.count { it.epochDay in weekDays && it.completed }
    val habitPct = if (state.habits.none { !it.isArchived }) 0f else (weeklyHabitDone.toFloat() / weeklyHabitPossible).coerceIn(0f, 1f)

    val focusedToday = if (state.preferences.focusedEpochDay == today) state.preferences.focusedMinutesToday else 0
    val dailyScore = remember(state, focusedToday, today) {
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

    val animatedTaskPct by animateFloatAsState(taskPct, tween(600), label = "taskPct")
    val animatedHabitPct by animateFloatAsState(habitPct, tween(600), label = "habitPct")

    val chartData: List<Pair<String, Int>> = remember(rangeMode, state.tasks, state.schedules, state.habitLogs, today, lang) {
        when (rangeMode) {
            0 -> {
                listOf(
                    strings.t("Tasks", "Tugas") to state.tasks.count { it.isCompleted && (it.dueEpochDay == today || it.dueEpochDay == null) },
                    strings.t("Agenda", "Jadwal") to state.schedules.count { it.isCompleted && it.dateEpochDay == today },
                    strings.t("Habits", "Kebiasaan") to state.habitLogs.count { it.epochDay == today && it.completed },
                    strings.t("Journal", "Jurnal") to state.journals.count { it.dateEpochDay == today }
                )
            }
            1 -> {
                weekDays.map { d ->
                    val count = state.tasks.count { it.isCompleted && it.dueEpochDay == d } +
                        state.schedules.count { it.isCompleted && it.dateEpochDay == d } +
                        state.habitLogs.count { it.epochDay == d && it.completed }
                    DateUtils.dayOfWeekShort(d, lang).take(3) to count
                }
            }
            else -> {
                (3 downTo 0).map { w ->
                    val end = today - w * 7L
                    val start = end - 6L
                    val count = state.tasks.count { it.isCompleted && (it.dueEpochDay in start..end) } +
                        state.schedules.count { it.isCompleted && (it.dateEpochDay in start..end) } +
                        state.habitLogs.count { it.epochDay in start..end && it.completed }
                    "${strings.t("W", "Mgg ")}${4 - w}" to count
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Kembali")
            }
            Text(
                strings.t("Statistics", "Statistik Produktivitas"),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FrauncesFontFamily
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to strings.t("Daily", "Harian"),
                1 to strings.t("Weekly", "Mingguan"),
                2 to strings.t("Monthly", "Bulanan")
            ).forEach { (idx, label) ->
                FilterChip(
                    selected = rangeMode == idx,
                    onClick = { rangeMode = idx },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Nunu Motivation & Daily Score
            item {
                NanaCard(containerColor = palette.primaryContainer.copy(alpha = 0.36f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NunuMascot(
                            mood = if (dailyScore >= 70) NunuMood.CHEER else NunuMood.HAPPY,
                            size = 54.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (dailyScore >= 70) "Produktivitasmu bersinar hari ini! ✨"
                                else "Langkah kecil tetap membawa perubahan besar 🌱",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Insights dihitung langsung dari tugas, agenda, kebiasaan, jurnal, dan goals aktifmu.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted
                            )
                        }
                    }
                }
            }

            // Hero Focus & Daily Score Bento
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NanaCard(
                        modifier = Modifier.weight(1f),
                        containerColor = palette.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Text(strings.t("Today's Score", "Skor Hari Ini"), style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "$dailyScore / 100",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = palette.primary
                        )
                    }
                    NanaCard(
                        modifier = Modifier.weight(1f),
                        containerColor = palette.tagPeach.copy(alpha = 0.24f)
                    ) {
                        Text(strings.t("Total Focus", "Total Fokus"), style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            DateUtils.formatDuration(state.preferences.focusedMinutesTotal, lang),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Productivity Bar Chart
            item {
                StationeryWashiCard(tapeColor = palette.tagPeach) {
                    Text(strings.t("Activity Completed", "Aktivitas Selesai"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(14.dp))
                    val maxVal = (chartData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    ) {
                        val count = chartData.size.coerceAtLeast(1)
                        val slotW = size.width / count
                        val barW = (slotW * 0.48f).coerceAtMost(44.dp.toPx())
                        chartData.forEachIndexed { idx, (_, value) ->
                            val ratio = value.toFloat() / maxVal.toFloat()
                            val barH = (size.height - 20f) * ratio.coerceAtLeast(0.06f)
                            val left = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = palette.surfaceVariant,
                                topLeft = Offset(left, 0f),
                                size = Size(barW, size.height - 12f),
                                cornerRadius = CornerRadius(24f, 24f)
                            )
                            drawRoundRect(
                                color = if (value > 0) palette.primary else palette.outline,
                                topLeft = Offset(left, size.height - 12f - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(24f, 24f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        chartData.forEach { (lbl, value) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    value.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Task & Habit Donuts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NanaCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(92.dp)) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = palette.surfaceVariant,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 20f, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = palette.primary,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedTaskPct,
                                        useCenter = false,
                                        style = Stroke(width = 20f, cap = StrokeCap.Round)
                                    )
                                }
                                Text(
                                    "${(animatedTaskPct * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(strings.t("Tasks Done", "Tugas Selesai"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                "$completedTasks / $totalTasks",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    NanaCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(92.dp)) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = palette.surfaceVariant,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 20f, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = palette.tagSage,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedHabitPct,
                                        useCenter = false,
                                        style = Stroke(width = 20f, cap = StrokeCap.Round)
                                    )
                                }
                                Text(
                                    "${(animatedHabitPct * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(strings.t("Weekly Habits", "Kebiasaan"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                "$weeklyHabitDone ${strings.t("logs", "catatan")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Achievements Summary
            item {
                NanaCard(accentStripeColor = palette.tagLavender) {
                    Text(strings.t("Achievements & Milestones", "Lencana Pencapaian"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    val achievements = listOf(
                        Triple("🌟 ${strings.t("First Step", "Langkah Pertama")}", completedTasks >= 1, palette.tagPeach),
                        Triple("📅 ${strings.t("Time Keeper", "Pengatur Waktu")}", completedSchedules >= 3, palette.tagBlue),
                        Triple("⚡ ${strings.t("Focus Warrior", "Pejuang Fokus")}", state.preferences.focusedMinutesTotal >= 25, palette.tagPeach),
                        Triple("🌱 ${strings.t("Habit Builder", "Pembangun Kebiasaan")}", state.habitLogs.size >= 5, palette.tagSage),
                        Triple("📔 ${strings.t("Storyteller", "Pencerita Hebat")}", state.journals.isNotEmpty(), palette.tagPink),
                        Triple("🎯 ${strings.t("Goal Getter", "Penakluk Target")}", state.planGoals.any { it.isCompleted }, palette.tagLavender)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        achievements.forEach { (title, unlocked, color) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(title, style = MaterialTheme.typography.bodyMedium)
                                CategoryPill(
                                    text = if (unlocked) strings.t("Unlocked", "Terbuka") else strings.t("Locked", "Terkunci"),
                                    color = if (unlocked) color else palette.outline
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
