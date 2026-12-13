package com.example.data

import android.content.Context
import com.example.data.local.*
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.findThemeTemplate
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class NanaRepository(
    private val db: NanaDatabase,
    private val prefs: PreferencesManager
) {
    val schedules: Flow<List<ScheduleEntity>> = db.scheduleDao().observeAll()
    val tasks: Flow<List<TaskEntity>> = db.taskDao().observeAll()
    val habits: Flow<List<HabitEntity>> = db.habitDao().observeHabits()
    val habitLogs: Flow<List<HabitLogEntity>> = db.habitDao().observeLogs()
    val journals: Flow<List<JournalEntity>> = db.journalDao().observeAll()
    val notes: Flow<List<NoteEntity>> = db.noteDao().observeAll()
    val planGoals: Flow<List<PlanGoalEntity>> = db.planGoalDao().observeAll()
    val reminders: Flow<List<ReminderEntity>> = db.reminderDao().observeAll()
    val reminderLogs: Flow<List<ReminderLogEntity>> = db.reminderLogDao().observeRecent()
    val userPreferences: Flow<UserPreferences> = prefs.preferencesFlow

    // Schedule CRUD + Recurrence expansion on initial creation
    suspend fun saveSchedule(item: ScheduleEntity): Long {
        if (item.id != 0L) {
            db.scheduleDao().update(item)
            return item.id
        }
        val firstId = db.scheduleDao().insert(item)
        if (item.recurrence != "NONE") {
            val extraDays: List<Long> = when (item.recurrence) {
                "DAILY" -> (1L..6L).map { item.dateEpochDay + it }
                "WEEKDAYS" -> (1L..10L).map { item.dateEpochDay + it }.filter { DateUtils.dayOfWeekIso(it) in 1..5 }
                "WEEKLY" -> (1L..3L).map { item.dateEpochDay + it * 7L }
                "MONTHLY" -> (1..2).map { DateUtils.addMonthsEpochDay(item.dateEpochDay, it) }
                else -> emptyList()
            }
            extraDays.forEach { d ->
                db.scheduleDao().insert(item.copy(id = 0L, dateEpochDay = d))
            }
        }
        return firstId
    }

    suspend fun deleteSchedule(item: ScheduleEntity) = db.scheduleDao().delete(item)

    // Task CRUD + Recurring task spawn on completion
    suspend fun saveTask(item: TaskEntity): Long {
        val synced = item.copy(
            status = when {
                item.isCompleted -> "DONE"
                item.status == "DONE" -> "TODO"
                else -> item.status
            }
        )
        return if (synced.id == 0L) db.taskDao().insert(synced)
        else {
            db.taskDao().update(synced)
            synced.id
        }
    }

    suspend fun toggleTaskWithRecurrence(item: TaskEntity): TaskEntity {
        val nextDone = !item.isCompleted
        val updated = item.copy(
            isCompleted = nextDone,
            status = if (nextDone) "DONE" else "TODO",
            completedAt = if (nextDone) System.currentTimeMillis() else null
        )
        db.taskDao().update(updated)
        if (nextDone && item.recurrence != "NONE") {
            val baseDue = item.dueEpochDay ?: DateUtils.todayEpochDay()
            val nextDue = when (item.recurrence) {
                "DAILY" -> baseDue + 1L
                "WEEKLY" -> baseDue + 7L
                "MONTHLY" -> DateUtils.addMonthsEpochDay(baseDue, 1)
                else -> baseDue + 1L
            }
            val resetSubtasks = JsonListHelper.serializeSubtasks(
                JsonListHelper.parseSubtasks(item.subtasksJson).map { it.copy(done = false) }
            )
            db.taskDao().insert(
                item.copy(
                    id = 0L,
                    startEpochDay = item.startEpochDay?.let { nextDue - (baseDue - it).coerceAtLeast(0L) },
                    dueEpochDay = nextDue,
                    isCompleted = false,
                    status = "TODO",
                    completedAt = null,
                    subtasksJson = resetSubtasks,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        return updated
    }

    suspend fun deleteTask(item: TaskEntity) = db.taskDao().delete(item)

    // Habit CRUD
    suspend fun saveHabit(item: HabitEntity): Long =
        if (item.id == 0L) db.habitDao().insertHabit(item)
        else {
            db.habitDao().updateHabit(item)
            item.id
        }

    suspend fun deleteHabit(item: HabitEntity) {
        db.habitDao().deleteLogsForHabit(item.id)
        db.habitDao().deleteHabit(item)
    }

    suspend fun toggleHabitLog(habitId: Long, epochDay: Long, currentlyDone: Boolean) {
        if (currentlyDone) db.habitDao().deleteLog(habitId, epochDay)
        else db.habitDao().insertLog(HabitLogEntity(habitId, epochDay, true))
    }

    // Journal CRUD
    suspend fun saveJournal(item: JournalEntity): Long =
        if (item.id == 0L) db.journalDao().insert(item)
        else {
            db.journalDao().update(item)
            item.id
        }

    suspend fun deleteJournal(item: JournalEntity) = db.journalDao().delete(item)

    // Note CRUD
    suspend fun saveNote(item: NoteEntity): Long =
        if (item.id == 0L) db.noteDao().insert(item)
        else {
            db.noteDao().update(item)
            item.id
        }

    suspend fun deleteNote(item: NoteEntity) = db.noteDao().delete(item)

    // PlanGoal CRUD
    suspend fun savePlanGoal(item: PlanGoalEntity): Long =
        if (item.id == 0L) db.planGoalDao().insert(item)
        else {
            db.planGoalDao().update(item)
            item.id
        }

    suspend fun deletePlanGoal(item: PlanGoalEntity) = db.planGoalDao().delete(item)

    // Reminders & Alarms
    suspend fun upsertAndScheduleReminder(
        context: Context,
        sourceType: String,
        sourceId: Long,
        title: String,
        message: String,
        triggerAtMillis: Long,
        leadMinutes: Int,
        repeatRule: String,
        soundEnabled: Boolean,
        soundKey: String
    ): Long = ReminderScheduler.upsertAndSchedule(
        context = context,
        db = db,
        sourceType = sourceType,
        sourceId = sourceId,
        title = title,
        message = message,
        triggerAtMillis = triggerAtMillis,
        leadMinutes = leadMinutes,
        repeatRule = repeatRule,
        soundEnabled = soundEnabled,
        soundKey = soundKey
    )

    suspend fun cancelReminderForSource(context: Context, sourceType: String, sourceId: Long) {
        ReminderScheduler.cancelForSource(context, db, sourceType, sourceId)
    }

    suspend fun rescheduleAllActiveReminders(context: Context) {
        ReminderScheduler.rescheduleAllActive(context, db)
    }

    suspend fun toggleReminderActive(context: Context, reminder: ReminderEntity) {
        val next = !reminder.isActive
        val updated = reminder.copy(isActive = next, isSnoozed = false)
        db.reminderDao().update(updated)
        if (next) {
            ReminderScheduler.scheduleAlarm(context, updated)
        } else {
            ReminderScheduler.cancelAlarm(context, updated.id)
        }
    }

    suspend fun snoozeReminder(context: Context, reminder: ReminderEntity, minutes: Int = 10) {
        val snoozeAt = System.currentTimeMillis() + minutes * 60_000L
        val updated = reminder.copy(triggerAtMillis = snoozeAt, isActive = true, isSnoozed = true)
        db.reminderDao().update(updated)
        ReminderScheduler.scheduleAlarm(context, updated)
        db.reminderLogDao().insert(
            ReminderLogEntity(
                reminderId = reminder.id,
                sourceType = reminder.sourceType,
                sourceId = reminder.sourceId,
                title = reminder.title,
                message = "Ditunda $minutes menit",
                eventType = "SNOOZED"
            )
        )
    }

    suspend fun deleteReminder(context: Context, reminder: ReminderEntity) {
        ReminderScheduler.cancelAlarm(context, reminder.id)
        db.reminderDao().delete(reminder)
    }

    suspend fun clearReminderLogs() = db.reminderLogDao().deleteAll()

    // Preferences
    suspend fun updateUserName(name: String) = prefs.updateUserName(name)
    suspend fun updateProfilePhotoPath(path: String?) = prefs.updateProfilePhotoPath(path)
    suspend fun updateTheme(themeId: String) = prefs.updateTheme(findThemeTemplate(themeId).id)
    suspend fun updateCustomAccent(hex: String?) = prefs.updateCustomAccent(hex)
    suspend fun updateDarkMode(mode: String) = prefs.updateDarkMode(mode)
    suspend fun updateNotificationsEnabled(enabled: Boolean) = prefs.updateNotificationsEnabled(enabled)
    suspend fun updateReminderSound(enabled: Boolean, soundKey: String? = null) = prefs.updateReminderSound(enabled, soundKey)
    suspend fun updateLanguage(code: String) = prefs.updateLanguage(code)
    suspend fun updateDailyTarget(target: Int) = prefs.updateDailyTarget(target)
    suspend fun updateShowDecorations(show: Boolean) = prefs.updateShowDecorations(show)
    suspend fun updateTextScale(scale: String) = prefs.updateTextScale(scale)

    // Backup & Restore JSON (v3 backward-compatible with v1 & v2)
    suspend fun exportFullBackupJson(): String {
        val p = prefs.getOnce()
        val root = JSONObject()
        root.put("app", "NanaDay")
        root.put("version", 3)
        root.put("exportedAt", System.currentTimeMillis())

        val prefObj = JSONObject().apply {
            put("userName", p.userName)
            put("selectedThemeId", p.selectedThemeId)
            put("customAccentHex", p.customAccentHex ?: "")
            put("darkModeSetting", p.darkModeSetting)
            put("notificationsEnabled", p.notificationsEnabled)
            put("reminderSoundEnabled", p.reminderSoundEnabled)
            put("defaultReminderSound", p.defaultReminderSound)
            put("languageCode", p.languageCode)
            put("dailyTargetTasks", p.dailyTargetTasks)
            put("showDecorations", p.showDecorations)
        }
        root.put("preferences", prefObj)

        val schedArr = JSONArray()
        db.scheduleDao().getAllOnce().forEach {
            schedArr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("description", it.description)
                put("dateEpochDay", it.dateEpochDay)
                put("startHour", it.startHour)
                put("startMinute", it.startMinute)
                put("endHour", it.endHour)
                put("endMinute", it.endMinute)
                put("category", it.category)
                put("colorKey", it.colorKey)
                put("hasReminder", it.hasReminder)
                put("isCompleted", it.isCompleted)
                put("createdAt", it.createdAt)
                put("location", it.location)
                put("reminderMinutesBefore", it.reminderMinutesBefore)
                put("recurrence", it.recurrence)
                put("crossesMidnight", it.crossesMidnight)
                put("soundEnabled", it.soundEnabled)
                put("soundKey", it.soundKey)
            })
        }
        root.put("schedules", schedArr)

        val taskArr = JSONArray()
        db.taskDao().getAllOnce().forEach {
            taskArr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("notes", it.notes)
                put("dueEpochDay", it.dueEpochDay ?: JSONObject.NULL)
                put("priority", it.priority)
                put("category", it.category)
                put("hasReminder", it.hasReminder)
                put("reminderHour", it.reminderHour)
                put("reminderMinute", it.reminderMinute)
                put("isCompleted", it.isCompleted)
                put("completedAt", it.completedAt ?: JSONObject.NULL)
                put("createdAt", it.createdAt)
                put("tags", it.tags)
                put("startEpochDay", it.startEpochDay ?: JSONObject.NULL)
                put("startHour", it.startHour ?: JSONObject.NULL)
                put("startMinute", it.startMinute ?: JSONObject.NULL)
                put("endHour", it.endHour ?: JSONObject.NULL)
                put("endMinute", it.endMinute ?: JSONObject.NULL)
                put("estimatedMinutes", it.estimatedMinutes)
                put("reminderMinutesBefore", it.reminderMinutesBefore)
                put("recurrence", it.recurrence)
                put("subtasksJson", it.subtasksJson)
                put("attachmentPathsJson", it.attachmentPathsJson)
                put("colorKey", it.colorKey)
                put("status", it.status)
                put("soundEnabled", it.soundEnabled)
                put("soundKey", it.soundKey)
            })
        }
        root.put("tasks", taskArr)

        val habitArr = JSONArray()
        db.habitDao().getAllHabitsOnce().forEach {
            habitArr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("emoji", it.emoji)
                put("colorKey", it.colorKey)
                put("targetPerWeek", it.targetPerWeek)
                put("createdAt", it.createdAt)
                put("description", it.description)
                put("frequencyType", it.frequencyType)
                put("selectedWeekdays", it.selectedWeekdays)
                put("startEpochDay", it.startEpochDay)
                put("targetValue", it.targetValue)
                put("targetUnit", it.targetUnit)
                put("reminderEnabled", it.reminderEnabled)
                put("reminderHour", it.reminderHour)
                put("reminderMinute", it.reminderMinute)
                put("trackingMethod", it.trackingMethod)
                put("isArchived", it.isArchived)
                put("soundEnabled", it.soundEnabled)
                put("soundKey", it.soundKey)
            })
        }
        root.put("habits", habitArr)

        val logArr = JSONArray()
        db.habitDao().getAllLogsOnce().forEach {
            logArr.put(JSONObject().apply {
                put("habitId", it.habitId)
                put("epochDay", it.epochDay)
                put("completed", it.completed)
            })
        }
        root.put("habitLogs", logArr)

        val journalArr = JSONArray()
        db.journalDao().getAllOnce().forEach {
            journalArr.put(JSONObject().apply {
                put("id", it.id)
                put("dateEpochDay", it.dateEpochDay)
                put("title", it.title)
                put("content", it.content)
                put("moodEmoji", it.moodEmoji)
                put("moodLabel", it.moodLabel)
                put("photoPath", it.photoPath ?: "")
                put("createdAt", it.createdAt)
                put("updatedAt", it.updatedAt)
                put("timeHour", it.timeHour)
                put("timeMinute", it.timeMinute)
                put("gratitude", it.gratitude)
                put("highlights", it.highlights)
                put("reflection", it.reflection)
                put("tags", it.tags)
                put("isDraft", it.isDraft)
            })
        }
        root.put("journals", journalArr)

        val noteArr = JSONArray()
        db.noteDao().getAllOnce().forEach {
            noteArr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("content", it.content)
                put("category", it.category)
                put("colorKey", it.colorKey)
                put("isPinned", it.isPinned)
                put("updatedAt", it.updatedAt)
                put("tags", it.tags)
                put("folder", it.folder)
                put("layoutMode", it.layoutMode)
                put("checklistJson", it.checklistJson)
                put("subfolder", it.subfolder)
                put("coverStyle", it.coverStyle)
                put("isFavorite", it.isFavorite)
                put("isArchived", it.isArchived)
            })
        }
        root.put("notes", noteArr)

        val goalArr = JSONArray()
        db.planGoalDao().getAllOnce().forEach {
            goalArr.put(JSONObject().apply {
                put("id", it.id)
                put("periodType", it.periodType)
                put("periodKey", it.periodKey)
                put("title", it.title)
                put("kind", it.kind)
                put("isCompleted", it.isCompleted)
                put("notes", it.notes)
                put("createdAt", it.createdAt)
                put("horizon", it.horizon)
                put("category", it.category)
                put("deadlineEpochDay", it.deadlineEpochDay ?: JSONObject.NULL)
                put("milestonesJson", it.milestonesJson)
                put("stepsJson", it.stepsJson)
                put("linkedTaskIdsJson", it.linkedTaskIdsJson)
                put("visionImagePath", it.visionImagePath ?: "")
                put("colorKey", it.colorKey)
                put("progressPercent", it.progressPercent)
            })
        }
        root.put("planGoals", goalArr)

        val remArr = JSONArray()
        db.reminderDao().getAllOnce().forEach {
            remArr.put(JSONObject().apply {
                put("id", it.id)
                put("sourceType", it.sourceType)
                put("sourceId", it.sourceId)
                put("title", it.title)
                put("message", it.message)
                put("triggerAtMillis", it.triggerAtMillis)
                put("leadMinutes", it.leadMinutes)
                put("repeatRule", it.repeatRule)
                put("soundEnabled", it.soundEnabled)
                put("soundKey", it.soundKey)
                put("isActive", it.isActive)
                put("isSnoozed", it.isSnoozed)
                put("lastTriggeredAt", it.lastTriggeredAt)
            })
        }
        root.put("reminders", remArr)

        return root.toString(2)
    }

    suspend fun importFullBackupJson(jsonString: String): Result<Unit> = runCatching {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "NanaDay") { "File cadangan NanaDay tidak valid" }

        clearDatabaseOnly()

        root.optJSONObject("preferences")?.let { pref ->
            prefs.updateUserName(pref.optString("userName", "Nana"))
            prefs.updateTheme(findThemeTemplate(pref.optString("selectedThemeId", "kawaii_dream")).id)
            prefs.updateCustomAccent(pref.optString("customAccentHex").takeIf { it.isNotBlank() })
            prefs.updateDarkMode(pref.optString("darkModeSetting", "THEME_DEFAULT"))
            prefs.updateNotificationsEnabled(pref.optBoolean("notificationsEnabled", true))
            prefs.updateReminderSound(
                pref.optBoolean("reminderSoundEnabled", true),
                pref.optString("defaultReminderSound", "CHIME")
            )
            prefs.updateLanguage(pref.optString("languageCode", "ID"))
            prefs.updateDailyTarget(pref.optInt("dailyTargetTasks", 5))
            prefs.updateShowDecorations(pref.optBoolean("showDecorations", true))
        }

        val schedArr = root.optJSONArray("schedules") ?: JSONArray()
        for (i in 0 until schedArr.length()) {
            val o = schedArr.getJSONObject(i)
            db.scheduleDao().insert(
                ScheduleEntity(
                    id = o.optLong("id", 0L),
                    title = o.getString("title"),
                    description = o.optString("description", ""),
                    dateEpochDay = o.getLong("dateEpochDay"),
                    startHour = o.getInt("startHour"),
                    startMinute = o.getInt("startMinute"),
                    endHour = o.getInt("endHour"),
                    endMinute = o.getInt("endMinute"),
                    category = o.optString("category", "Routine"),
                    colorKey = o.optString("colorKey", "peach"),
                    hasReminder = o.optBoolean("hasReminder", false),
                    isCompleted = o.optBoolean("isCompleted", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    location = o.optString("location", ""),
                    reminderMinutesBefore = o.optInt("reminderMinutesBefore", 15),
                    recurrence = o.optString("recurrence", "NONE"),
                    crossesMidnight = o.optBoolean("crossesMidnight", false),
                    soundEnabled = o.optBoolean("soundEnabled", true),
                    soundKey = o.optString("soundKey", "CHIME")
                )
            )
        }

        val taskArr = root.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until taskArr.length()) {
            val o = taskArr.getJSONObject(i)
            val due = if (o.isNull("dueEpochDay")) null else o.getLong("dueEpochDay")
            val compAt = if (o.isNull("completedAt")) null else o.getLong("completedAt")
            val startD = if (!o.has("startEpochDay") || o.isNull("startEpochDay")) null else o.getLong("startEpochDay")
            val sH = if (!o.has("startHour") || o.isNull("startHour")) null else o.getInt("startHour")
            val sM = if (!o.has("startMinute") || o.isNull("startMinute")) null else o.getInt("startMinute")
            val eH = if (!o.has("endHour") || o.isNull("endHour")) null else o.getInt("endHour")
            val eM = if (!o.has("endMinute") || o.isNull("endMinute")) null else o.getInt("endMinute")
            val done = o.optBoolean("isCompleted", false)
            db.taskDao().insert(
                TaskEntity(
                    id = o.optLong("id", 0L),
                    title = o.getString("title"),
                    notes = o.optString("notes", ""),
                    dueEpochDay = due,
                    priority = normalizePriority(o.optString("priority", "MEDIUM")),
                    category = o.optString("category", "Personal"),
                    hasReminder = o.optBoolean("hasReminder", false),
                    reminderHour = o.optInt("reminderHour", 9),
                    reminderMinute = o.optInt("reminderMinute", 0),
                    isCompleted = done,
                    completedAt = compAt,
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    tags = o.optString("tags", ""),
                    startEpochDay = startD,
                    startHour = sH,
                    startMinute = sM,
                    endHour = eH,
                    endMinute = eM,
                    estimatedMinutes = o.optInt("estimatedMinutes", 30),
                    reminderMinutesBefore = o.optInt("reminderMinutesBefore", 15),
                    recurrence = o.optString("recurrence", "NONE"),
                    subtasksJson = o.optString("subtasksJson", "[]"),
                    attachmentPathsJson = o.optString("attachmentPathsJson", "[]"),
                    colorKey = o.optString("colorKey", "peach"),
                    status = o.optString("status", if (done) "DONE" else "TODO"),
                    soundEnabled = o.optBoolean("soundEnabled", true),
                    soundKey = o.optString("soundKey", "CHIME")
                )
            )
        }

        val habitArr = root.optJSONArray("habits") ?: JSONArray()
        for (i in 0 until habitArr.length()) {
            val o = habitArr.getJSONObject(i)
            db.habitDao().insertHabit(
                HabitEntity(
                    id = o.optLong("id", 0L),
                    name = o.getString("name"),
                    emoji = o.optString("emoji", "🌸"),
                    colorKey = o.optString("colorKey", "sage"),
                    targetPerWeek = o.optInt("targetPerWeek", 7),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    description = o.optString("description", ""),
                    frequencyType = o.optString("frequencyType", "DAILY"),
                    selectedWeekdays = o.optString("selectedWeekdays", "1,2,3,4,5,6,7"),
                    startEpochDay = o.optLong("startEpochDay", 0L),
                    targetValue = o.optInt("targetValue", 1),
                    targetUnit = o.optString("targetUnit", "kali"),
                    reminderEnabled = o.optBoolean("reminderEnabled", false),
                    reminderHour = o.optInt("reminderHour", 8),
                    reminderMinute = o.optInt("reminderMinute", 0),
                    trackingMethod = o.optString("trackingMethod", "CHECKLIST"),
                    isArchived = o.optBoolean("isArchived", false),
                    soundEnabled = o.optBoolean("soundEnabled", true),
                    soundKey = o.optString("soundKey", "CHIME")
                )
            )
        }

        val logArr = root.optJSONArray("habitLogs") ?: JSONArray()
        for (i in 0 until logArr.length()) {
            val o = logArr.getJSONObject(i)
            db.habitDao().insertLog(
                HabitLogEntity(
                    habitId = o.getLong("habitId"),
                    epochDay = o.getLong("epochDay"),
                    completed = o.optBoolean("completed", true)
                )
            )
        }

        val journalArr = root.optJSONArray("journals") ?: JSONArray()
        for (i in 0 until journalArr.length()) {
            val o = journalArr.getJSONObject(i)
            db.journalDao().insert(
                JournalEntity(
                    id = o.optLong("id", 0L),
                    dateEpochDay = o.getLong("dateEpochDay"),
                    title = o.optString("title", ""),
                    content = o.optString("content", ""),
                    moodEmoji = o.optString("moodEmoji", "😊"),
                    moodLabel = o.optString("moodLabel", "Happy"),
                    photoPath = o.optString("photoPath").takeIf { it.isNotBlank() },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    timeHour = o.optInt("timeHour", 20),
                    timeMinute = o.optInt("timeMinute", 0),
                    gratitude = o.optString("gratitude", ""),
                    highlights = o.optString("highlights", ""),
                    reflection = o.optString("reflection", ""),
                    tags = o.optString("tags", ""),
                    isDraft = o.optBoolean("isDraft", false)
                )
            )
        }

        val noteArr = root.optJSONArray("notes") ?: JSONArray()
        for (i in 0 until noteArr.length()) {
            val o = noteArr.getJSONObject(i)
            db.noteDao().insert(
                NoteEntity(
                    id = o.optLong("id", 0L),
                    title = o.optString("title", ""),
                    content = o.optString("content", ""),
                    category = o.optString("category", "Ideas"),
                    colorKey = o.optString("colorKey", "cream"),
                    isPinned = o.optBoolean("isPinned", false),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    tags = o.optString("tags", ""),
                    folder = o.optString("folder", "General"),
                    layoutMode = o.optString("layoutMode", "STANDARD"),
                    checklistJson = o.optString("checklistJson", "[]"),
                    subfolder = o.optString("subfolder", ""),
                    coverStyle = o.optString("coverStyle", "NONE"),
                    isFavorite = o.optBoolean("isFavorite", false),
                    isArchived = o.optBoolean("isArchived", false)
                )
            )
        }

        val goalArr = root.optJSONArray("planGoals") ?: JSONArray()
        for (i in 0 until goalArr.length()) {
            val o = goalArr.getJSONObject(i)
            val deadline = if (!o.has("deadlineEpochDay") || o.isNull("deadlineEpochDay")) null else o.getLong("deadlineEpochDay")
            val comp = o.optBoolean("isCompleted", false)
            db.planGoalDao().insert(
                PlanGoalEntity(
                    id = o.optLong("id", 0L),
                    periodType = o.getString("periodType"),
                    periodKey = o.getString("periodKey"),
                    title = o.getString("title"),
                    kind = o.optString("kind", "TARGET"),
                    isCompleted = comp,
                    notes = o.optString("notes", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    horizon = o.optString("horizon", "SHORT"),
                    category = o.optString("category", "Personal"),
                    deadlineEpochDay = deadline,
                    milestonesJson = o.optString("milestonesJson", "[]"),
                    stepsJson = o.optString("stepsJson", "[]"),
                    linkedTaskIdsJson = o.optString("linkedTaskIdsJson", "[]"),
                    visionImagePath = o.optString("visionImagePath").takeIf { it.isNotBlank() },
                    colorKey = o.optString("colorKey", "lavender"),
                    progressPercent = o.optInt("progressPercent", if (comp) 100 else 0)
                )
            )
        }

        val remArr = root.optJSONArray("reminders") ?: JSONArray()
        for (i in 0 until remArr.length()) {
            val o = remArr.getJSONObject(i)
            db.reminderDao().insert(
                ReminderEntity(
                    id = o.optLong("id", 0L),
                    sourceType = o.optString("sourceType", "CUSTOM"),
                    sourceId = o.optLong("sourceId", 0L),
                    title = o.optString("title", ""),
                    message = o.optString("message", ""),
                    triggerAtMillis = o.optLong("triggerAtMillis", 0L),
                    leadMinutes = o.optInt("leadMinutes", 0),
                    repeatRule = o.optString("repeatRule", "NONE"),
                    soundEnabled = o.optBoolean("soundEnabled", true),
                    soundKey = o.optString("soundKey", "CHIME"),
                    isActive = o.optBoolean("isActive", true),
                    isSnoozed = o.optBoolean("isSnoozed", false),
                    lastTriggeredAt = o.optLong("lastTriggeredAt", 0L)
                )
            )
        }
    }

    suspend fun exportThemeTemplateJson(): String {
        val p = prefs.getOnce()
        return JSONObject().apply {
            put("templateType", "NanaDayTheme")
            put("version", 1)
            put("selectedThemeId", p.selectedThemeId)
            put("customAccentHex", p.customAccentHex ?: "")
            put("darkModeSetting", p.darkModeSetting)
            put("showDecorations", p.showDecorations)
        }.toString(2)
    }

    suspend fun importThemeTemplateJson(jsonString: String): Result<String> = runCatching {
        val o = JSONObject(jsonString)
        require(o.optString("templateType") == "NanaDayTheme") { "Template tema tidak valid" }
        val themeId = findThemeTemplate(o.getString("selectedThemeId")).id
        val accent = o.optString("customAccentHex").takeIf { it.isNotBlank() }
        val dark = o.optString("darkModeSetting", "THEME_DEFAULT")
        val deco = o.optBoolean("showDecorations", true)
        prefs.updateTheme(themeId)
        prefs.updateCustomAccent(accent)
        prefs.updateDarkMode(dark)
        prefs.updateShowDecorations(deco)
        themeId
    }

    private suspend fun clearDatabaseOnly() {
        db.scheduleDao().deleteAll()
        db.taskDao().deleteAll()
        db.habitDao().deleteAllLogs()
        db.habitDao().deleteAllHabits()
        db.journalDao().deleteAll()
        db.noteDao().deleteAll()
        db.planGoalDao().deleteAll()
        db.reminderDao().deleteAll()
        db.reminderLogDao().deleteAll()
    }

    suspend fun resetAllData() {
        clearDatabaseOnly()
        prefs.resetPreferences()
    }

    companion object {
        @Volatile
        private var INSTANCE: NanaRepository? = null

        fun getInstance(context: Context): NanaRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NanaRepository(
                    NanaDatabase.getInstance(context),
                    PreferencesManager(context)
                ).also { INSTANCE = it }
            }
        }
    }
}
