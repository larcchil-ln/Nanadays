package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.ui.components.CategoryPill
import com.example.ui.components.NanaCard
import com.example.ui.components.colorForTagKey
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import com.example.util.ProductivityIntelligence
import java.util.Calendar

@Composable
fun HabitDetailScreen(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    lang: String,
    onToggleDay: (Long, Long, Boolean) -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: (HabitEntity) -> Unit,
    onDelete: (HabitEntity) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }
    val tagColor = colorForTagKey(habit.colorKey)

    val todayCal = remember(today) { DateUtils.epochDayToCalendar(today) }
    var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val habitDays = remember(logs, habit.id) {
        logs.filter { it.habitId == habit.id && it.completed }.map { it.epochDay }.toSet()
    }

    val streakStats = remember(habitDays, habit, today) {
        ProductivityIntelligence.calculateHabitStreaks(habit, habitDays, today)
    }
    val currentStreak = streakStats.currentStreak
    val longestStreak = streakStats.longestStreak

    val weekDays = remember(today) { DateUtils.weekEpochDays(today) }
    val weeklyDone = weekDays.count { it in habitDays }
    val weeklyPct = (weeklyDone.toFloat() / habit.targetPerWeek.coerceAtLeast(1)).coerceIn(0f, 1f)

    val monthCells = remember(displayYear, displayMonth) {
        DateUtils.monthGridEpochDays(displayYear, displayMonth)
    }
    val validMonthDays = monthCells.filterNotNull()
    val monthDoneCount = validMonthDays.count { it in habitDays }
    val monthRate = if (validMonthDays.isEmpty()) 0 else ((monthDoneCount * 100f) / validMonthDays.size).toInt()
    val doneToday = today in habitDays

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Bar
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
                Text(strings.t("Habit Details", "Detail Kebiasaan"), style = MaterialTheme.typography.titleLarge)
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Habit")
                }
                IconButton(onClick = { onToggleArchive(habit) }) {
                    Icon(
                        if (habit.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                        contentDescription = "Archive"
                    )
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner Card
            item {
                NanaCard(containerColor = tagColor.copy(alpha = 0.22f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.surface,
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(habit.emoji, style = MaterialTheme.typography.headlineMedium)
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            if (habit.description.isNotBlank()) {
                                Text(habit.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val freqLabel = when (habit.frequencyType) {
                                    "DAILY" -> strings.t("Daily", "Harian")
                                    "WEEKDAYS" -> strings.t("Weekdays", "Hari Kerja")
                                    else -> strings.t("Custom", "Kustom")
                                }
                                CategoryPill(text = freqLabel, color = tagColor)
                                CategoryPill(text = "${habit.targetValue} ${habit.targetUnit}", color = palette.tagBlue)
                                if (habit.isArchived) {
                                    CategoryPill(text = strings.t("Archived", "Diarsipkan"), color = palette.outline)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onToggleDay(habit.id, today, doneToday) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (doneToday) palette.surface else tagColor,
                            contentColor = if (doneToday) palette.onBackground else Color.White
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (doneToday) strings.t("Completed Today!", "Selesai Hari Ini!")
                            else strings.t("Mark Today Complete", "Tandai Selesai Hari Ini")
                        )
                    }
                }
            }

            // Streaks Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NanaCard(modifier = Modifier.weight(1f)) {
                        Text("🔥 ${strings.t("Current Streak", "Streak Saat Ini")}", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "$currentStreak ${strings.t("days", "hari")}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = palette.primary
                        )
                    }
                    NanaCard(modifier = Modifier.weight(1f)) {
                        Text("🏆 ${strings.t("Longest Streak", "Streak Terpanjang")}", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "$longestStreak ${strings.t("days", "hari")}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = tagColor
                        )
                    }
                }
            }

            // Weekly Progress & Monthly Statistics
            item {
                NanaCard {
                    Text(strings.t("Weekly & Monthly Statistics", "Statistik Mingguan & Bulanan"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.t("This week", "Minggu ini"), style = MaterialTheme.typography.bodyMedium)
                        Text("$weeklyDone / ${habit.targetPerWeek}", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { weeklyPct },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = tagColor,
                        trackColor = palette.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(strings.t("This month", "Bulan ini"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$monthDoneCount ${strings.t("days", "hari")} ($monthRate%)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.t("All-time total", "Total keseluruhan"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${habitDays.size} ${strings.t("check-ins", "kali")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Interactive Completion Calendar
            item {
                NanaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = {
                            if (displayMonth == 0) { displayMonth = 11; displayYear-- } else displayMonth--
                        }) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev month") }
                        Text(
                            DateUtils.formatMonthYear(displayYear, displayMonth, lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = {
                            if (displayMonth == 11) { displayMonth = 0; displayYear++ } else displayMonth++
                        }) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month") }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        val dayCols = if (strings.isIndonesian) {
                            listOf("Sn", "Sl", "Rb", "Km", "Jm", "Sb", "Mg")
                        } else {
                            listOf("M", "T", "W", "T", "F", "S", "S")
                        }
                        dayCols.forEach { d ->
                            Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    monthCells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { epoch ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (epoch != null) {
                                        val completed = epoch in habitDays
                                        val canTap = epoch <= today
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (completed) tagColor else palette.surfaceVariant.copy(alpha = 0.5f))
                                                .then(
                                                    if (epoch == today && !completed)
                                                        Modifier.border(1.5.dp, palette.primary, CircleShape)
                                                    else Modifier
                                                )
                                                .clickable(enabled = canTap) {
                                                    onToggleDay(habit.id, epoch, completed)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                DateUtils.dayOfMonth(epoch).toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (completed) Color.White else palette.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.t("Delete Habit?", "Hapus Kebiasaan?")) },
            text = { Text(strings.t("All streak history for this habit will be deleted.", "Semua riwayat streak untuk kebiasaan ini akan dihapus.")) },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.t("Cancel", "Batal")) } },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDelete(habit)
                        showDeleteConfirm = false
                        onBack()
                    }
                ) { Text(strings.t("Delete", "Hapus")) }
            }
        )
    }
}
