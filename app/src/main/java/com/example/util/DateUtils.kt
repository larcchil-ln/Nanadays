package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateUtils {
    fun todayEpochDay(): Long = calendarToEpochDay(Calendar.getInstance())

    fun calendarToEpochDay(cal: Calendar): Long {
        val c = cal.clone() as Calendar
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        return TimeUnit.MILLISECONDS.toDays(utc.timeInMillis)
    }

    fun epochDayToCalendar(epochDay: Long): Calendar {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        val local = Calendar.getInstance()
        local.clear()
        local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        return local
    }

    fun formatFullDate(epochDay: Long, lang: String): String {
        val locale = if (lang == "ID") Locale("id", "ID") else Locale.ENGLISH
        val sdf = SimpleDateFormat("EEEE, d MMM yyyy", locale)
        return sdf.format(epochDayToCalendar(epochDay).time)
    }

    fun formatShortDate(epochDay: Long, lang: String): String {
        val locale = if (lang == "ID") Locale("id", "ID") else Locale.ENGLISH
        val sdf = SimpleDateFormat("d MMM yyyy", locale)
        return sdf.format(epochDayToCalendar(epochDay).time)
    }

    fun formatCompactDate(epochDay: Long, lang: String): String {
        val locale = if (lang == "ID") Locale("id", "ID") else Locale.ENGLISH
        val sdf = SimpleDateFormat("d MMM", locale)
        return sdf.format(epochDayToCalendar(epochDay).time)
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int, lang: String): String {
        val locale = if (lang == "ID") Locale("id", "ID") else Locale.ENGLISH
        val cal = Calendar.getInstance()
        cal.set(year, monthZeroBased, 1)
        val sdf = SimpleDateFormat("MMMM yyyy", locale)
        return sdf.format(cal.time)
    }

    fun formatTimestamp(millis: Long, lang: String): String {
        val locale = if (lang == "ID") Locale("id", "ID") else Locale.ENGLISH
        val sdf = SimpleDateFormat("d MMM, HH:mm", locale)
        return sdf.format(Date(millis))
    }

    fun formatTime(hour: Int, minute: Int, use24Hour: Boolean = true): String {
        if (use24Hour) {
            return String.format(Locale.US, "%02d:%02d", hour, minute)
        }
        val amPm = if (hour < 12) "AM" else "PM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
    }

    fun durationMinutes(
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        crossesMidnight: Boolean
    ): Int {
        val start = startHour * 60 + startMinute
        val end = endHour * 60 + endMinute
        return if (crossesMidnight && end <= start) (24 * 60 - start) + end else end - start
    }

    fun formatDuration(minutes: Int, lang: String = "EN"): String {
        if (minutes <= 0) return if (lang == "ID") "0 mnt" else "0m"
        val h = minutes / 60
        val m = minutes % 60
        return if (lang == "ID") {
            when {
                h > 0 && m > 0 -> "${h}j ${m}m"
                h > 0 -> "${h} jam"
                else -> "${m} mnt"
            }
        } else {
            when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m}m"
            }
        }
    }

    fun currentWeekKey(epochDay: Long = todayEpochDay()): String {
        val cal = epochDayToCalendar(epochDay)
        cal.firstDayOfWeek = Calendar.MONDAY
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        val year = cal.get(Calendar.YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun currentMonthKey(epochDay: Long = todayEpochDay()): String {
        val cal = epochDayToCalendar(epochDay)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun weekEpochDays(anchorEpochDay: Long): List<Long> {
        val cal = epochDayToCalendar(anchorEpochDay)
        cal.firstDayOfWeek = Calendar.MONDAY
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diffToMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_MONTH, diffToMonday)
        val start = calendarToEpochDay(cal)
        return (0..6).map { start + it }
    }

    fun monthGridEpochDays(year: Int, monthZeroBased: Int): List<Long?> {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, monthZeroBased, 1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon...
        val leadingBlanks = if (firstDayOfWeek == Calendar.SUNDAY) 6 else firstDayOfWeek - Calendar.MONDAY
        val cells = mutableListOf<Long?>()
        repeat(leadingBlanks) { cells.add(null) }
        val firstEpoch = calendarToEpochDay(cal)
        for (i in 0 until daysInMonth) {
            cells.add(firstEpoch + i)
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun dayOfMonth(epochDay: Long): Int =
        epochDayToCalendar(epochDay).get(Calendar.DAY_OF_MONTH)

    fun dayOfWeekIso(epochDay: Long): Int {
        // Returns 1=Mon .. 7=Sun
        val calDow = epochDayToCalendar(epochDay).get(Calendar.DAY_OF_WEEK)
        return if (calDow == Calendar.SUNDAY) 7 else calDow - 1
    }

    fun addMonthsEpochDay(epochDay: Long, months: Int): Long {
        val cal = epochDayToCalendar(epochDay)
        cal.add(Calendar.MONTH, months)
        return calendarToEpochDay(cal)
    }

    fun dayOfWeekShort(epochDay: Long, lang: String): String {
        val locale = if (lang == "ID") Locale("id", "ID") else Locale.ENGLISH
        val sdf = SimpleDateFormat("EEE", locale)
        return sdf.format(Date(epochDayToCalendar(epochDay).timeInMillis))
    }

    fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    fun currentMinute(): Int = Calendar.getInstance().get(Calendar.MINUTE)
}
