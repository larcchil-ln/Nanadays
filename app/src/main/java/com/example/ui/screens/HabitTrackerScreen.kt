package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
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

    val activeHabits = habits.filter { !it.isArchived }
    val doneToday = activeHabits.count { habit ->
        logs.any { it.habitId == habit.id && it.epochDay == today && it.completed }
    }

    val displayed = remember(habits, showArchived) {
        habits.filter { it.isArchived == showArchived }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NanaTopBar(
            title = strings.t("Habits", "Kebiasaan"),
            subtitle = if (activeHabits.isEmpty()) strings.t("Build your rhythm", "Bangun ritmemu")
            else strings.t("$doneToday of ${activeHabits.size} done today", "$doneToday dari ${activeHabits.size} hari ini"),
            onBack = onBack,
            actions = {
                IconButton(onClick = onCreateHabit, modifier = Modifier.testTag("habits_add_btn")) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Tambah Kebiasaan",
                        tint = palette.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NanaSegmented(
                options = listOf(
                    strings.t("Active", "Aktif"),
                    strings.t("Archived", "Arsip")
                ),
                selectedIndex = if (showArchived) 1 else 0,
                onSelect = { showArchived = it == 1 }
            )

            if (!showArchived && activeHabits.isNotEmpty()) {
                val progress = doneToday.toFloat() / activeHabits.size
                Surface(
                    shape = palette.cardShape(),
                    color = palette.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                strings.t("Today", "Hari ini").uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                                color = palette.onSurfaceMuted
                            )
                            Text(
                                "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = palette.primary,
                            trackColor = palette.surfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (displayed.isEmpty()) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                CuteEmptyState(
                    title = if (showArchived) strings.t("No archived habits", "Belum ada kebiasaan terarsip")
                    else strings.t("No habits tracked yet", "Belum ada kebiasaan"),
                    subtitle = strings.t(
                        "Pick one small habit. Set the days, then tap to keep the streak.",
                        "Pilih satu kebiasaan kecil. Atur harinya, lalu ketuk untuk menjaga streak."
                    ),
                    actionLabel = if (showArchived) null else strings.t("New Habit", "Kebiasaan Baru"),
                    onAction = if (showArchived) null else onCreateHabit
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    val doneTodayHabit = today in completedDays

                    Surface(
                        onClick = { onOpenHabitDetail(habit) },
                        shape = palette.cardShape(),
                        color = palette.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tagColor.copy(alpha = 0.30f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(habit.emoji, style = MaterialTheme.typography.titleLarge)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        habit.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        strings.t(
                                            "${stats.currentStreak} day streak · $weeklyDone/${habit.targetPerWeek} this week",
                                            "${stats.currentStreak} hari beruntun · $weeklyDone/${habit.targetPerWeek} minggu ini"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onSurfaceMuted
                                    )
                                }
                                AnimatedCuteCheckbox(
                                    checked = doneTodayHabit,
                                    accentColor = tagColor,
                                    onToggle = { onToggleHabitDay(habit.id, today, doneTodayHabit) }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { weeklyPct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = tagColor,
                                trackColor = palette.surfaceVariant
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                weekDays.forEach { d ->
                                    val done = d in completedDays
                                    val isToday = d == today
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onToggleHabitDay(habit.id, d, done) }
                                            .padding(horizontal = 3.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            DateUtils.dayOfWeekShort(d, lang).uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                                            color = if (isToday) palette.onBackground else palette.onSurfaceMuted
                                        )
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        done -> tagColor
                                                        isToday -> palette.surfaceVariant
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .then(
                                                    if (!done && !isToday) {
                                                        Modifier.background(palette.surfaceVariant.copy(alpha = 0.55f))
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Selesai",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            } else {
                                                Text(
                                                    DateUtils.dayOfMonth(d).toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.onSurfaceMuted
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
}
