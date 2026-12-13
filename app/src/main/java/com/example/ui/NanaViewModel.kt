package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NanaRepository
import com.example.data.local.*
import com.example.notifications.ReminderReceiver
import com.example.notifications.ReminderScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class NanaUiState(
    val preferences: UserPreferences = UserPreferences(),
    val schedules: List<ScheduleEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val journals: List<JournalEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val planGoals: List<PlanGoalEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val reminderLogs: List<ReminderLogEntity> = emptyList()
)

class NanaViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = NanaRepository.getInstance(application)
    private val prefsManager = PreferencesManager(application)
    private val appContext: Context = application.applicationContext

    val uiState: StateFlow<NanaUiState> = combine(
        repo.userPreferences,
        repo.schedules,
        repo.tasks,
        repo.habits,
        repo.habitLogs
    ) { prefs, schedules, tasks, habits, logs ->
        NanaUiState(
            preferences = prefs,
            schedules = schedules,
            tasks = tasks,
            habits = habits,
            habitLogs = logs
        )
    }.combine(repo.journals) { state, journals ->
        state.copy(journals = journals)
    }.combine(repo.notes) { state, notes ->
        state.copy(notes = notes)
    }.combine(repo.planGoals) { state, goals ->
        state.copy(planGoals = goals)
    }.combine(repo.reminders) { state, reminders ->
        state.copy(reminders = reminders)
    }.combine(repo.reminderLogs) { state, logs ->
        state.copy(reminderLogs = logs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NanaUiState()
    )

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _confettiTrigger = MutableStateFlow(0)
    val confettiTrigger: StateFlow<Int> = _confettiTrigger.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.rescheduleAllActiveReminders(appContext)
        }
    }

    fun triggerConfetti() {
        _confettiTrigger.value += 1
    }

    fun showToast(msg: String) {
        viewModelScope.launch { _toastMessage.emit(msg) }
    }

    // Schedules + Real Local Alarm Scheduling
    fun saveSchedule(item: ScheduleEntity, feedback: String? = null) {
        viewModelScope.launch {
            val id = repo.saveSchedule(item)
            val prefs = uiState.value.preferences
            if (item.hasReminder && prefs.notificationsEnabled && !item.isCompleted) {
                val triggerAt = ReminderScheduler.computeTriggerMillis(
                    epochDay = item.dateEpochDay,
                    hour = item.startHour,
                    minute = item.startMinute,
                    leadMinutes = item.reminderMinutesBefore,
                    repeatRule = item.recurrence
                )
                if (triggerAt != null) {
                    val soundOn = item.soundEnabled && prefs.reminderSoundEnabled
                    val soundKey = if (soundOn) item.soundKey else "SILENT"
                    repo.upsertAndScheduleReminder(
                        context = appContext,
                        sourceType = "SCHEDULE",
                        sourceId = id,
                        title = "Jadwal NanaDay • ${item.title}",
                        message = "${DateUtils.formatTime(item.startHour, item.startMinute)} • ${item.location.ifBlank { item.category }}",
                        triggerAtMillis = triggerAt,
                        leadMinutes = item.reminderMinutesBefore,
                        repeatRule = item.recurrence,
                        soundEnabled = soundOn,
                        soundKey = soundKey
                    )
                } else {
                    repo.cancelReminderForSource(appContext, "SCHEDULE", id)
                }
            } else {
                repo.cancelReminderForSource(appContext, "SCHEDULE", id)
            }
            if (feedback != null) showToast(feedback)
        }
    }

    fun toggleScheduleComplete(item: ScheduleEntity) {
        val next = !item.isCompleted
        saveSchedule(item.copy(isCompleted = next))
        if (next) checkDailyCelebration(extraCompleted = 1)
    }

    fun deleteSchedule(item: ScheduleEntity) {
        viewModelScope.launch {
            repo.cancelReminderForSource(appContext, "SCHEDULE", item.id)
            repo.deleteSchedule(item)
        }
    }

    // Tasks + Real Local Alarm Scheduling + Kanban Status
    fun saveTask(item: TaskEntity, feedback: String? = null) {
        viewModelScope.launch {
            val id = repo.saveTask(item)
            val prefs = uiState.value.preferences
            val due = item.dueEpochDay
            if (item.hasReminder && due != null && prefs.notificationsEnabled && !item.isCompleted) {
                val baseH = item.startHour ?: item.reminderHour
                val baseM = item.startMinute ?: item.reminderMinute
                val triggerAt = ReminderScheduler.computeTriggerMillis(
                    epochDay = due,
                    hour = baseH,
                    minute = baseM,
                    leadMinutes = item.reminderMinutesBefore,
                    repeatRule = item.recurrence
                )
                if (triggerAt != null) {
                    val soundOn = item.soundEnabled && prefs.reminderSoundEnabled
                    val soundKey = if (soundOn) item.soundKey else "SILENT"
                    repo.upsertAndScheduleReminder(
                        context = appContext,
                        sourceType = "TASK",
                        sourceId = id,
                        title = "Pengingat Tugas • ${item.title}",
                        message = "${DateUtils.formatTime(baseH, baseM)} • ${item.category}",
                        triggerAtMillis = triggerAt,
                        leadMinutes = item.reminderMinutesBefore,
                        repeatRule = item.recurrence,
                        soundEnabled = soundOn,
                        soundKey = soundKey
                    )
                } else {
                    repo.cancelReminderForSource(appContext, "TASK", id)
                }
            } else {
                repo.cancelReminderForSource(appContext, "TASK", id)
            }
            if (feedback != null) showToast(feedback)
        }
    }

    fun toggleTaskComplete(item: TaskEntity) {
        viewModelScope.launch {
            val updated = repo.toggleTaskWithRecurrence(item)
            if (updated.isCompleted) {
                repo.cancelReminderForSource(appContext, "TASK", item.id)
                val today = DateUtils.todayEpochDay()
                val todayDoneAfter = uiState.value.tasks.count {
                    (it.id == item.id || it.isCompleted) && (it.dueEpochDay == today || it.dueEpochDay == null)
                }
                if (todayDoneAfter >= uiState.value.preferences.dailyTargetTasks || (todayDoneAfter > 0 &&
                        uiState.value.tasks.none { it.id != item.id && !it.isCompleted && it.dueEpochDay == today })
                ) {
                    triggerConfetti()
                }
            } else if (updated.hasReminder && updated.dueEpochDay != null && uiState.value.preferences.notificationsEnabled) {
                saveTask(updated)
            }
        }
    }

    fun updateTaskStatus(item: TaskEntity, newStatus: String) {
        val nextCompleted = newStatus == "DONE"
        if (nextCompleted != item.isCompleted) {
            toggleTaskComplete(item)
        } else {
            saveTask(item.copy(status = newStatus))
        }
    }

    fun toggleSubtask(task: TaskEntity, subtaskId: String) {
        val list = JsonListHelper.parseSubtasks(task.subtasksJson).map {
            if (it.id == subtaskId) it.copy(done = !it.done) else it
        }
        saveTask(task.copy(subtasksJson = JsonListHelper.serializeSubtasks(list)))
    }

    fun rescheduleTaskTo(task: TaskEntity, targetEpochDay: Long, feedback: String) {
        saveTask(task.copy(dueEpochDay = targetEpochDay), feedback)
    }

    fun rescheduleOverdueTasksToToday(feedback: String) {
        val today = DateUtils.todayEpochDay()
        viewModelScope.launch {
            val overdue = uiState.value.tasks.filter {
                !it.isCompleted && it.dueEpochDay != null && it.dueEpochDay < today
            }
            overdue.forEach { repo.saveTask(it.copy(dueEpochDay = today)) }
            if (overdue.isNotEmpty()) showToast(feedback)
        }
    }

    fun deleteTask(item: TaskEntity) {
        viewModelScope.launch {
            repo.cancelReminderForSource(appContext, "TASK", item.id)
            repo.deleteTask(item)
        }
    }

    // Focus Timer Persistence
    fun recordFocusSession(minutes: Int, completeTask: TaskEntity? = null) {
        viewModelScope.launch {
            prefsManager.addFocusedMinutes(minutes)
            if (completeTask != null && !completeTask.isCompleted) {
                repo.toggleTaskWithRecurrence(completeTask)
                repo.cancelReminderForSource(appContext, "TASK", completeTask.id)
            }
            triggerConfetti()
            showToast("Keren! $minutes menit fokus tercatat ✨")
        }
    }

    // Starter Routine Packs
    fun applyStarterRoutinePack(packKey: String) {
        val today = DateUtils.todayEpochDay()
        viewModelScope.launch {
            when (packKey) {
                "MORNING" -> {
                    repo.saveSchedule(ScheduleEntity(title = "Minum Air & Peregangan Pagi", dateEpochDay = today, startHour = 7, startMinute = 0, endHour = 7, endMinute = 30, category = "Wellness", colorKey = "sage"))
                    repo.saveSchedule(ScheduleEntity(title = "Rencanakan Prioritas Hari Ini", dateEpochDay = today, startHour = 8, startMinute = 0, endHour = 8, endMinute = 30, category = "Routine", colorKey = "peach"))
                    repo.saveHabit(HabitEntity(name = "Minum Air 2 Liter", emoji = "💧", colorKey = "blue", targetValue = 2000, targetUnit = "ml", trackingMethod = "COUNT", startEpochDay = today))
                    showToast("Paket Rutinitas Pagi siap dipakai! ☀️")
                }
                "STUDY" -> {
                    repo.saveSchedule(ScheduleEntity(title = "Sesi Fokus Belajar / Kerja", dateEpochDay = today, startHour = 9, startMinute = 30, endHour = 11, endMinute = 0, category = "Focus", colorKey = "lavender"))
                    repo.saveTask(TaskEntity(title = "Tinjau catatan & target utama", priority = "HIGH", category = "Study", dueEpochDay = today, estimatedMinutes = 45, colorKey = "lavender"))
                    repo.saveHabit(HabitEntity(name = "Baca Buku 20 Menit", emoji = "📖", colorKey = "lavender", targetValue = 20, targetUnit = "menit", trackingMethod = "COUNT", startEpochDay = today))
                    showToast("Paket Fokus Belajar ditambahkan! 📚")
                }
                "SELFCARE" -> {
                    repo.saveSchedule(ScheduleEntity(title = "Jurnal Malam & Detoks Layar", dateEpochDay = today, startHour = 21, startMinute = 0, endHour = 21, endMinute = 45, category = "Wellness", colorKey = "pink"))
                    repo.saveHabit(HabitEntity(name = "Tidur Sebelum 22.30", emoji = "💤", colorKey = "pink", targetValue = 1, targetUnit = "kali", trackingMethod = "CHECKLIST", startEpochDay = today))
                    showToast("Paket Self-Care Malam ditambahkan! 🌸")
                }
            }
        }
    }

    // Habits + Real Recurring Alarm
    fun saveHabit(item: HabitEntity, feedback: String? = null) {
        viewModelScope.launch {
            val id = repo.saveHabit(item)
            val prefs = uiState.value.preferences
            if (item.reminderEnabled && !item.isArchived && prefs.notificationsEnabled) {
                val baseDay = maxOf(DateUtils.todayEpochDay(), item.startEpochDay.takeIf { it > 0L } ?: DateUtils.todayEpochDay())
                val repeatRule = if (item.frequencyType == "WEEKDAYS") "WEEKDAYS" else "DAILY"
                val triggerAt = ReminderScheduler.computeTriggerMillis(
                    epochDay = baseDay,
                    hour = item.reminderHour,
                    minute = item.reminderMinute,
                    leadMinutes = 0,
                    repeatRule = repeatRule
                )
                if (triggerAt != null) {
                    val soundOn = item.soundEnabled && prefs.reminderSoundEnabled
                    val soundKey = if (soundOn) item.soundKey else "SILENT"
                    repo.upsertAndScheduleReminder(
                        context = appContext,
                        sourceType = "HABIT",
                        sourceId = id,
                        title = "Pengingat Kebiasaan • ${item.emoji} ${item.name}",
                        message = "Target: ${item.targetValue} ${item.targetUnit}",
                        triggerAtMillis = triggerAt,
                        leadMinutes = 0,
                        repeatRule = repeatRule,
                        soundEnabled = soundOn,
                        soundKey = soundKey
                    )
                }
            } else {
                repo.cancelReminderForSource(appContext, "HABIT", id)
            }
            if (feedback != null) showToast(feedback)
        }
    }

    fun deleteHabit(item: HabitEntity) {
        viewModelScope.launch {
            repo.cancelReminderForSource(appContext, "HABIT", item.id)
            repo.deleteHabit(item)
        }
    }

    fun toggleHabitToday(habitId: Long, epochDay: Long, currentlyDone: Boolean) {
        viewModelScope.launch {
            repo.toggleHabitLog(habitId, epochDay, currentlyDone)
            if (!currentlyDone) {
                val activeHabits = uiState.value.habits.filter { !it.isArchived }
                val totalHabits = activeHabits.size
                val doneTodayAfter = uiState.value.habitLogs.count { it.epochDay == epochDay && it.completed } + 1
                if (totalHabits > 0 && doneTodayAfter >= totalHabits) {
                    triggerConfetti()
                }
            }
        }
    }

    // Journals
    fun saveJournal(item: JournalEntity, feedback: String? = null) {
        viewModelScope.launch {
            repo.saveJournal(item)
            if (feedback != null) showToast(feedback)
        }
    }

    fun deleteJournal(item: JournalEntity) {
        viewModelScope.launch { repo.deleteJournal(item) }
    }

    // Notes
    suspend fun saveNoteAndReturnId(item: NoteEntity): Long = repo.saveNote(item)

    fun saveNote(item: NoteEntity) {
        viewModelScope.launch { repo.saveNote(item) }
    }

    fun toggleNoteFavorite(note: NoteEntity) {
        saveNote(note.copy(isFavorite = !note.isFavorite, updatedAt = System.currentTimeMillis()))
    }

    fun toggleNoteArchive(note: NoteEntity) {
        saveNote(note.copy(isArchived = !note.isArchived, updatedAt = System.currentTimeMillis()))
        showToast(if (note.isArchived) "Catatan dikeluarkan dari arsip" else "Catatan diarsipkan")
    }

    fun duplicateNote(note: NoteEntity) {
        viewModelScope.launch {
            repo.saveNote(
                note.copy(
                    id = 0L,
                    title = "${note.title} (Salinan)",
                    isPinned = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
            showToast("Catatan berhasil diduplikasi!")
        }
    }

    fun deleteNote(item: NoteEntity) {
        viewModelScope.launch { repo.deleteNote(item) }
    }

    // PlanGoals
    fun savePlanGoal(item: PlanGoalEntity, feedback: String? = null) {
        viewModelScope.launch {
            repo.savePlanGoal(item)
            if (item.isCompleted || item.progressPercent >= 100) triggerConfetti()
            if (feedback != null) showToast(feedback)
        }
    }

    fun deletePlanGoal(item: PlanGoalEntity) {
        viewModelScope.launch { repo.deletePlanGoal(item) }
    }

    // Reminders & Alarms Management
    fun toggleReminderActive(reminder: ReminderEntity) {
        viewModelScope.launch {
            repo.toggleReminderActive(appContext, reminder)
        }
    }

    fun snoozeReminder(reminder: ReminderEntity, minutes: Int = 10) {
        viewModelScope.launch {
            repo.snoozeReminder(appContext, reminder, minutes)
            showToast("Pengingat ditunda $minutes menit ⏰")
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repo.deleteReminder(appContext, reminder)
            showToast("Pengingat dihapus")
        }
    }

    fun clearReminderLogs() {
        viewModelScope.launch {
            repo.clearReminderLogs()
            showToast("Riwayat pengingat dibersihkan")
        }
    }

    fun sendTestNotification() {
        val prefs = uiState.value.preferences
        ReminderReceiver.postNotification(
            context = appContext,
            notifId = 8888,
            reminderId = -1L,
            sourceType = "CUSTOM",
            sourceId = -1L,
            title = "Halo dari Nunu! ☁️✨",
            message = "Tes notifikasi & suara pengingat NanaDay berhasil berjalan tepat waktu!",
            soundEnabled = prefs.reminderSoundEnabled,
            soundKey = prefs.defaultReminderSound,
            repeatRule = "NONE"
        )
        showToast("Notifikasi tes dikirim! Cek panel notifikasi ✨")
    }

    // Preferences
    fun updateUserName(name: String) = viewModelScope.launch { repo.updateUserName(name) }
    fun updateTheme(themeId: String) = viewModelScope.launch { repo.updateTheme(themeId) }
    fun updateCustomAccent(hex: String?) = viewModelScope.launch { repo.updateCustomAccent(hex) }
    fun updateDarkMode(mode: String) = viewModelScope.launch { repo.updateDarkMode(mode) }
    fun updateNotifications(enabled: Boolean) = viewModelScope.launch {
        repo.updateNotificationsEnabled(enabled)
        if (enabled) repo.rescheduleAllActiveReminders(appContext)
    }
    fun updateReminderSound(enabled: Boolean, soundKey: String? = null) = viewModelScope.launch {
        repo.updateReminderSound(enabled, soundKey)
    }
    fun updateLanguage(code: String) = viewModelScope.launch { repo.updateLanguage(code) }
    fun updateDailyTarget(target: Int) = viewModelScope.launch { repo.updateDailyTarget(target) }
    fun updateShowDecorations(show: Boolean) = viewModelScope.launch { repo.updateShowDecorations(show) }
    fun updateTextScale(scale: String) = viewModelScope.launch { repo.updateTextScale(scale) }

    fun savePickedPhotoToInternal(uri: Uri, prefix: String, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                try {
                    val dir = File(appContext.filesDir, "photos").apply { mkdirs() }
                    val file = File(dir, "${prefix}_${UUID.randomUUID()}.jpg")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                    file.absolutePath
                } catch (_: Exception) {
                    null
                }
            }
            if (savedPath != null) onSaved(savedPath)
        }
    }

    fun updateProfilePhoto(uri: Uri) {
        savePickedPhotoToInternal(uri, "avatar") { path ->
            viewModelScope.launch { repo.updateProfilePhotoPath(path) }
        }
    }

    // Backup & Restore / Templates
    suspend fun exportBackupJson(): String = repo.exportFullBackupJson()

    fun importBackupJson(json: String, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            repo.importFullBackupJson(json)
                .onSuccess {
                    repo.rescheduleAllActiveReminders(appContext)
                    showToast(successMsg)
                }
                .onFailure { showToast("$errorMsg: ${it.localizedMessage ?: ""}") }
        }
    }

    suspend fun exportThemeTemplateJson(): String = repo.exportThemeTemplateJson()

    fun importThemeTemplateJson(json: String, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            repo.importThemeTemplateJson(json)
                .onSuccess { showToast(successMsg) }
                .onFailure { showToast(errorMsg) }
        }
    }

    fun resetAllData(msg: String) {
        viewModelScope.launch {
            repo.resetAllData()
            showToast(msg)
        }
    }

    private fun checkDailyCelebration(extraCompleted: Int = 0) {
        val today = DateUtils.todayEpochDay()
        val todaySched = uiState.value.schedules.filter { it.dateEpochDay == today }
        val remaining = todaySched.count { !it.isCompleted } - extraCompleted
        if (todaySched.isNotEmpty() && remaining <= 0) {
            triggerConfetti()
        }
    }
}
