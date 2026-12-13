package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dateEpochDay: Long,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val category: String = "Routine",
    val colorKey: String = "peach",
    val hasReminder: Boolean = false,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val location: String = "",
    val reminderMinutesBefore: Int = 15,
    val recurrence: String = "NONE", // NONE, DAILY, WEEKDAYS, WEEKLY, MONTHLY
    val crossesMidnight: Boolean = false,
    val soundEnabled: Boolean = true,
    val soundKey: String = "CHIME"
)

data class SubtaskItem(
    val id: String,
    val title: String,
    val done: Boolean = false
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dueEpochDay: Long? = null,
    val priority: String = "MEDIUM", // URGENT, HIGH, MEDIUM, LOW
    val category: String = "Personal",
    val hasReminder: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val tags: String = "",
    val startEpochDay: Long? = null,
    val startHour: Int? = null,
    val startMinute: Int? = null,
    val endHour: Int? = null,
    val endMinute: Int? = null,
    val estimatedMinutes: Int = 30,
    val reminderMinutesBefore: Int = 15,
    val recurrence: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY
    val subtasksJson: String = "[]",
    val attachmentPathsJson: String = "[]",
    val colorKey: String = "peach",
    val status: String = if (isCompleted) "DONE" else "TODO", // TODO, IN_PROGRESS, DONE
    val soundEnabled: Boolean = true,
    val soundKey: String = "CHIME"
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "🌸",
    val colorKey: String = "sage",
    val targetPerWeek: Int = 7,
    val createdAt: Long = System.currentTimeMillis(),
    val description: String = "",
    val frequencyType: String = "DAILY", // DAILY, WEEKDAYS, CUSTOM
    val selectedWeekdays: String = "1,2,3,4,5,6,7", // 1=Mon..7=Sun
    val startEpochDay: Long = 0L,
    val targetValue: Int = 1,
    val targetUnit: String = "kali",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val trackingMethod: String = "CHECKLIST", // CHECKLIST, COUNT
    val isArchived: Boolean = false,
    val soundEnabled: Boolean = true,
    val soundKey: String = "CHIME"
)

@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "epochDay"])
data class HabitLogEntity(
    val habitId: Long,
    val epochDay: Long,
    val completed: Boolean = true
)

@Entity(tableName = "journals")
data class JournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val title: String,
    val content: String,
    val moodEmoji: String = "😊",
    val moodLabel: String = "Happy",
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val timeHour: Int = 20,
    val timeMinute: Int = 0,
    val gratitude: String = "",
    val highlights: String = "",
    val reflection: String = "",
    val tags: String = "",
    val isDraft: Boolean = false
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "Ideas",
    val colorKey: String = "cream",
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val tags: String = "",
    val folder: String = "General",
    val layoutMode: String = "STANDARD", // STANDARD, CHECKLIST, CORNELL
    val checklistJson: String = "[]",
    val subfolder: String = "",
    val coverStyle: String = "NONE", // NONE, PASTEL_BAND, DOT_GRID, KAWAII_HEADER
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false
)

@Entity(tableName = "plan_goals")
data class PlanGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val periodType: String, // WEEKLY or MONTHLY
    val periodKey: String,
    val title: String,
    val kind: String = "TARGET", // TARGET, PRIORITY, EVALUATION, ACHIEVEMENT
    val isCompleted: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val horizon: String = "SHORT", // SHORT, LONG, MONTHLY, YEARLY
    val category: String = "Personal",
    val deadlineEpochDay: Long? = null,
    val milestonesJson: String = "[]",
    val stepsJson: String = "[]",
    val linkedTaskIdsJson: String = "[]",
    val visionImagePath: String? = null,
    val colorKey: String = "lavender",
    val progressPercent: Int = if (isCompleted) 100 else 0
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceType: String, // TASK, SCHEDULE, HABIT, CUSTOM
    val sourceId: Long,
    val title: String,
    val message: String,
    val triggerAtMillis: Long,
    val leadMinutes: Int = 0,
    val repeatRule: String = "NONE", // NONE, DAILY, WEEKDAYS, WEEKLY, MONTHLY
    val soundEnabled: Boolean = true,
    val soundKey: String = "CHIME", // CHIME, GENTLE, SILENT
    val isActive: Boolean = true,
    val isSnoozed: Boolean = false,
    val lastTriggeredAt: Long = 0L
)

@Entity(tableName = "reminder_logs")
data class ReminderLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reminderId: Long,
    val sourceType: String,
    val sourceId: Long,
    val title: String,
    val message: String,
    val eventType: String, // SCHEDULED, TRIGGERED, SNOOZED, COMPLETED, CANCELLED
    val eventAtMillis: Long = System.currentTimeMillis()
)

object JsonListHelper {
    fun parseSubtasks(json: String): List<SubtaskItem> {
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SubtaskItem(
                    id = o.optString("id", "st_$i"),
                    title = o.optString("title", ""),
                    done = o.optBoolean("done", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeSubtasks(items: List<SubtaskItem>): String {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("done", it.done)
            })
        }
        return arr.toString()
    }

    fun parseStringList(json: String): List<String> {
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    fun parseLongList(json: String): List<Long> {
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.optLong(i, -1L) }.filter { it > 0L }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeLongList(items: List<Long>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }
}

fun normalizePriority(raw: String): String = when (raw.uppercase()) {
    "URGENT" -> "URGENT"
    "HIGH", "IMPORTANT" -> "HIGH"
    "MEDIUM", "NORMAL" -> "MEDIUM"
    "LOW" -> "LOW"
    else -> "MEDIUM"
}
