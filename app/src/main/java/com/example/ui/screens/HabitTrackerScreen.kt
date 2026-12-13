package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ProductivityIntelligence

@Composable
fun HabitTrackerScreen(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    lang: String,
    onCreateHabit: () -> Unit,
    onOpenHabitDetail: (HabitEntity) -> Unit,
    onToggleHabitDay: (Long, Long, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }
    val weekDays = remember(today) { DateUtils.weekEpochDays(today) }
    var showArchived by remember { mutableStateOf(false) }

    val displayed = remember(habits, showArchived) {
        habits.filter { it.isArchived == showArchived }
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
                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Kembali")
                }
                Column {
                    Text(strings.t("Habit Tracker", "Pelacak Kebiasaan"), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        strings.t("Tap any habit for calendar & streak analytics", "Ketuk kebiasaan buat lihat kalender & analitik streak"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onCreateHabit, modifier = Modifier.testTag("habits_add_btn")) {
                Icon(Icons.Rounded.AddCircle, contentDescription = "Tambah Kebiasaan", tint = palette.primary)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showArchived,
                onClick = { showArchived = false },
                label = { Text(strings.t("Active (${habits.count { !it.isArchived }})", "Aktif (${habits.count { !it.isArchived }})")) }
            )
            FilterChip(
                selected = showArchived,
                onClick = { showArchived = true },
                label = { Text(strings.t("Archived (${habits.count { it.isArchived }})", "Arsip (${habits.count { it.isArchived }})")) }
            )
        }

        if (displayed.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                CuteEmptyState(
                    title = if (showArchived) strings.t("No archived habits", "Belum ada kebiasaan terarsip")
                    else strings.t("No habits tracked yet", "Belum ada kebiasaan"),
                    subtitle = strings.t("Create a habit with custom frequency, target, and streak tracking.", "Buat kebiasaan dengan jadwal hari, target, dan streak otomatis."),
                    actionLabel = if (showArchived) null else strings.t("New Habit", "Kebiasaan Baru"),
                    onAction = if (showArchived) null else onCreateHabit
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayed, key = { it.id }) { habit ->
                    val tagColor = colorForTagKey(habit.colorKey)
                    val completedDays = remember(logs, habit.id) {
                        logs.filter { it.habitId == habit.id && it.completed }.map { it.epochDay }.toSet()
                    }
                    val stats = remember(completedDays, habit, today) {
                        ProductivityIntelligence.calculateHabitStreaks(habit, completedDays, today)
                    }
                    val weeklyDone = weekDays.count { it in completedDays }
                    val weeklyPct = (weeklyDone.toFloat() / habit.targetPerWeek.coerceAtLeast(1)).coerceIn(0f, 1f)

                    NanaCard(
                        accentStripeColor = tagColor,
                        onClick = { onOpenHabitDetail(habit) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = CircleShape,
                                    color = tagColor.copy(alpha = 0.30f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(habit.emoji, style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(habit.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        strings.t(
                                            "🔥 ${stats.currentStreak} streak • $weeklyDone/${habit.targetPerWeek} wk • ${habit.targetValue} ${habit.targetUnit}",
                                            "🔥 ${stats.currentStreak} beruntun • $weeklyDone/${habit.targetPerWeek} mgg • ${habit.targetValue} ${habit.targetUnit}"
                                        ),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val doneToday = today in completedDays
                            AnimatedCuteCheckbox(
                                checked = doneToday,
                                accentColor = tagColor,
                                onToggle = { onToggleHabitDay(habit.id, today, doneToday) }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { weeklyPct },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = tagColor,
                            trackColor = palette.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            weekDays.forEach { d ->
                                val done = d in completedDays
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleHabitDay(habit.id, d, done) }
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        DateUtils.dayOfWeekShort(d, lang).take(2),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (done) tagColor else palette.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (done) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "Selesai",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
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
}
