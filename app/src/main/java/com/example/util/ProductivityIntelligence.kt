package com.example.util

import com.example.data.local.*

data class TimeGap(
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int
) {
    val durationMinutes: Int
        get() = (endHour * 60 + endMinute) - (startHour * 60 + startMinute)
}

data class HabitStreakStats(
    val currentStreak: Int,
    val longestStreak: Int
)

object ProductivityIntelligence {

    /**
     * Checks if a candidate schedule overlaps any existing schedule on the same date.
     */
    fun findScheduleOverlap(
        candidate: ScheduleEntity,
        existing: List<ScheduleEntity>
    ): ScheduleEntity? {
        val candStart = candidate.startHour * 60 + candidate.startMinute
        val candEndRaw = candidate.endHour * 60 + candidate.endMinute
        val candEnd = if (candidate.crossesMidnight && candEndRaw <= candStart) candEndRaw + 24 * 60 else candEndRaw

        return existing.firstOrNull { item ->
            if (item.id == candidate.id && item.id != 0L) return@firstOrNull false
            if (item.dateEpochDay != candidate.dateEpochDay) return@firstOrNull false
            val s = item.startHour * 60 + item.startMinute
            val eRaw = item.endHour * 60 + item.endMinute
            val e = if (item.crossesMidnight && eRaw <= s) eRaw + 24 * 60 else eRaw
            candStart < e && s < candEnd
        }
    }

    /**
     * Finds available free time slots (>= 30 mins) between 07:00 and 22:00 on a day.
     */
    fun findFreeTimeGaps(daySchedules: List<ScheduleEntity>): List<TimeGap> {
        val dayStart = 7 * 60
        val dayEnd = 22 * 60
        val busy = daySchedules.mapNotNull { s ->
            val st = (s.startHour * 60 + s.startMinute).coerceIn(dayStart, dayEnd)
            val enRaw = if (s.crossesMidnight && (s.endHour * 60 + s.endMinute) <= st) dayEnd else (s.endHour * 60 + s.endMinute)
            val en = enRaw.coerceIn(dayStart, dayEnd)
            if (en > st) st to en else null
        }.sortedBy { it.first }

        val merged = mutableListOf<Pair<Int, Int>>()
        busy.forEach { (st, en) ->
            if (merged.isEmpty() || st > merged.last().second) {
                merged.add(st to en)
            } else {
                val last = merged.removeAt(merged.lastIndex)
                merged.add(last.first to maxOf(last.second, en))
            }
        }

        val gaps = mutableListOf<TimeGap>()
        var cursor = dayStart
        merged.forEach { (st, en) ->
            if (st - cursor >= 30) {
                gaps.add(TimeGap(cursor / 60, cursor % 60, st / 60, st % 60))
            }
            cursor = maxOf(cursor, en)
        }
        if (dayEnd - cursor >= 30) {
            gaps.add(TimeGap(cursor / 60, cursor % 60, dayEnd / 60, dayEnd % 60))
        }
        return gaps.take(4)
    }

    /**
     * Calculates current and longest streak respecting the habit's scheduled weekdays!
     */
    fun calculateHabitStreaks(
        habit: HabitEntity,
        completedDays: Set<Long>,
        today: Long
    ): HabitStreakStats {
        if (completedDays.isEmpty()) return HabitStreakStats(0, 0)
        val scheduledWeekdays = habit.selectedWeekdays
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
            .ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }

        fun isScheduled(day: Long): Boolean = when (habit.frequencyType) {
            "DAILY" -> true
            "WEEKDAYS" -> DateUtils.dayOfWeekIso(day) in 1..5
            else -> DateUtils.dayOfWeekIso(day) in scheduledWeekdays
        }

        // Current streak walking backward from today (if today isn't done yet, check from yesterday)
        var current = 0
        var cursor = today
        if (cursor !in completedDays && isScheduled(cursor)) {
            cursor -= 1
        }
        var guard = 0
        while (guard < 365) {
            if (cursor in completedDays) {
                current++
            } else if (isScheduled(cursor)) {
                break
            }
            cursor -= 1
            guard++
        }

        // Longest streak across all recorded days
        val minDay = completedDays.minOrNull() ?: today
        var best = current
        var running = 0
        for (d in minDay..today) {
            if (d in completedDays) {
                running++
                if (running > best) best = running
            } else if (isScheduled(d)) {
                running = 0
            }
        }

        return HabitStreakStats(currentStreak = current, longestStreak = best)
    }

    /**
     * Weighted 0..100 daily productivity score combining tasks, schedules, habits, journal, and focus minutes.
     */
    fun computeDailyScore(
        today: Long,
        tasks: List<TaskEntity>,
        schedules: List<ScheduleEntity>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        journals: List<JournalEntity>,
        focusedMinutesToday: Int
    ): Int {
        val todayTasks = tasks.filter { it.dueEpochDay == today || it.dueEpochDay == null }
        val todaySched = schedules.filter { it.dateEpochDay == today }
        val activeHabits = habits.filter { !it.isArchived }

        val taskScore = if (todayTasks.isEmpty()) 0f else (todayTasks.count { it.isCompleted }.toFloat() / todayTasks.size) * 35f
        val schedScore = if (todaySched.isEmpty()) 0f else (todaySched.count { it.isCompleted }.toFloat() / todaySched.size) * 25f
        val habitDone = activeHabits.count { h -> habitLogs.any { it.habitId == h.id && it.epochDay == today && it.completed } }
        val habitScore = if (activeHabits.isEmpty()) 0f else (habitDone.toFloat() / activeHabits.size) * 25f
        val journalBonus = if (journals.any { it.dateEpochDay == today && !it.isDraft }) 5f else 0f
        val focusBonus = ((focusedMinutesToday / 25f).coerceAtMost(1f)) * 10f

        return (taskScore + schedScore + habitScore + journalBonus + focusBonus).toInt().coerceIn(0, 100)
    }
}
