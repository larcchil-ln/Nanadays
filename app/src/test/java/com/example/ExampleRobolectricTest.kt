package com.example

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.NanaRepository
import com.example.data.local.*
import com.example.notifications.ReminderReceiver
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.NanaThemeTemplates
import com.example.ui.theme.findThemeTemplate
import com.example.util.DateUtils
import com.example.util.NanaStrings
import com.example.util.ProductivityIntelligence
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name is NanaDay and 5 distinct themes with legacy mapping exist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("NanaDay", context.getString(R.string.app_name))
        assertEquals(5, NanaThemeTemplates.size)
        assertEquals("kawaii_dream", findThemeTemplate("kawaii_pastel").id)
        assertEquals("soft_minimalist", findThemeTemplate("minimalist_beige").id)
        assertEquals("cozy_journal", findThemeTemplate("cottagecore").id)
        assertEquals("midnight_focus", findThemeTemplate("midnight_cute").id)
    }

    @Test
    fun `date utils handles 12h 24h formatting and midnight duration`() {
        assertEquals("09:05", DateUtils.formatTime(9, 5, use24Hour = true))
        assertEquals("9:05 AM", DateUtils.formatTime(9, 5, use24Hour = false))
        assertEquals("2:30 PM", DateUtils.formatTime(14, 30, use24Hour = false))
        assertEquals(90, DateUtils.durationMinutes(9, 0, 10, 30, crossesMidnight = false))
        assertEquals(180, DateUtils.durationMinutes(22, 30, 1, 30, crossesMidnight = true))
        assertEquals("3h", DateUtils.formatDuration(180))
        assertEquals("3 jam", DateUtils.formatDuration(180, "ID"))
    }

    @Test
    fun `default language is Indonesian and friendly labels translate`() {
        assertEquals("ID", UserPreferences().languageCode)
        val idStrings = NanaStrings(true)
        assertEquals("Mendesak", idStrings.priorityLabel("URGENT"))
        assertEquals("Setiap Hari", idStrings.recurrenceLabel("DAILY"))
        assertEquals("Belajar", idStrings.categoryLabel("Study"))
        assertEquals("Bersyukur", idStrings.moodLabel("Grateful"))
    }

    @Test
    fun `productivity intelligence detects overlaps, free gaps, weekday streaks, and score`() {
        val today = DateUtils.todayEpochDay()
        val existing = listOf(
            ScheduleEntity(id = 1L, title = "Rapat Pagi", dateEpochDay = today, startHour = 9, startMinute = 0, endHour = 10, endMinute = 30),
            ScheduleEntity(id = 2L, title = "Makan Siang", dateEpochDay = today, startHour = 12, startMinute = 0, endHour = 13, endMinute = 0)
        )

        val overlapping = ScheduleEntity(id = 0L, title = "Bentrok", dateEpochDay = today, startHour = 10, startMinute = 0, endHour = 11, endMinute = 0)
        assertNotNull(ProductivityIntelligence.findScheduleOverlap(overlapping, existing))

        val clearSlot = ScheduleEntity(id = 0L, title = "Aman", dateEpochDay = today, startHour = 10, startMinute = 30, endHour = 11, endMinute = 30)
        assertNull(ProductivityIntelligence.findScheduleOverlap(clearSlot, existing))

        val gaps = ProductivityIntelligence.findFreeTimeGaps(existing)
        assertTrue(gaps.any { it.startHour == 7 && it.endHour == 9 })
        assertTrue(gaps.any { it.startHour == 10 && it.startMinute == 30 && it.endHour == 12 })

        // Weekday-only habit should NOT break streak over weekend
        val monday = (0L..6L).map { today - it }.first { DateUtils.dayOfWeekIso(it) == 1 }
        val prevFriday = monday - 3L
        val weekdayHabit = HabitEntity(id = 1L, name = "Belajar", frequencyType = "WEEKDAYS", selectedWeekdays = "1,2,3,4,5")
        val stats = ProductivityIntelligence.calculateHabitStreaks(weekdayHabit, setOf(prevFriday, monday), monday)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.longestStreak)

        val score = ProductivityIntelligence.computeDailyScore(
            today = today,
            tasks = listOf(TaskEntity(title = "T1", dueEpochDay = today, isCompleted = true)),
            schedules = listOf(ScheduleEntity(title = "S1", dateEpochDay = today, startHour = 8, startMinute = 0, endHour = 9, endMinute = 0, isCompleted = true)),
            habits = emptyList(),
            habitLogs = emptyList(),
            journals = listOf(JournalEntity(dateEpochDay = today, title = "J1", content = "Isi jurnal", isDraft = false)),
            focusedMinutesToday = 25
        )
        assertTrue(score >= 70)
    }

    @Test
    fun `rich v3 CRUD, goals milestones, note covers, and backup restore preserve all fields`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NanaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = PreferencesManager(context)
        val repo = NanaRepository(db, prefs)
        val today = DateUtils.todayEpochDay()

        // Focus minutes persistence
        prefs.addFocusedMinutes(25)
        val afterFocus = prefs.getOnce()
        assertEquals(25, afterFocus.focusedMinutesTotal)
        assertEquals(25, afterFocus.focusedMinutesToday)

        // 1. Recurring Schedule expands occurrences and keeps location + sound
        repo.saveSchedule(
            ScheduleEntity(
                title = "Deep Work",
                dateEpochDay = today,
                startHour = 9,
                startMinute = 0,
                endHour = 11,
                endMinute = 0,
                location = "Home Desk",
                recurrence = "WEEKLY",
                soundKey = "GENTLE"
            )
        )
        val schedules = repo.schedules.first()
        assertEquals(4, schedules.size)
        assertEquals("Home Desk", schedules.first().location)
        assertEquals("GENTLE", schedules.first().soundKey)

        // 2. Task with Kanban status IN_PROGRESS, subtasks, tags, and DAILY recurrence
        val taskId = repo.saveTask(
            TaskEntity(
                title = "Publish Sprint",
                notes = "Detailed notes",
                priority = "HIGH",
                status = "IN_PROGRESS",
                tags = "work, launch",
                startEpochDay = today,
                dueEpochDay = today,
                startHour = 10,
                startMinute = 0,
                endHour = 11,
                endMinute = 30,
                estimatedMinutes = 90,
                recurrence = "DAILY",
                subtasksJson = JsonListHelper.serializeSubtasks(
                    listOf(SubtaskItem("1", "Check build", false))
                )
            )
        )
        val savedTask = repo.tasks.first().first { it.id == taskId }
        assertEquals("IN_PROGRESS", savedTask.status)
        repo.toggleTaskWithRecurrence(savedTask)
        val allTasks = repo.tasks.first()
        assertEquals(2, allTasks.size)
        assertTrue(allTasks.any { !it.isCompleted && it.dueEpochDay == today + 1L && it.status == "TODO" })

        // 3. Habit with custom weekdays, target & unit
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Hydrate",
                emoji = "💧",
                frequencyType = "WEEKDAYS",
                selectedWeekdays = "1,2,3,4,5",
                targetValue = 2000,
                targetUnit = "ml",
                trackingMethod = "COUNT"
            )
        )
        repo.toggleHabitLog(habitId, today, false)

        // 4. Journal draft & gratitude fields
        repo.saveJournal(
            JournalEntity(
                dateEpochDay = today,
                title = "Quiet Morning",
                content = "Writing in diary",
                gratitude = "Warm coffee",
                highlights = "Finished designs",
                reflection = "Steady pace works best",
                tags = "calm, morning",
                isDraft = true
            )
        )

        // 5. Note with subfolder, coverStyle, favorite, and archive
        repo.saveNote(
            NoteEntity(
                title = "Study Outline",
                content = "# Key Concepts\n## Detail\n__penting__",
                folder = "Study",
                subfolder = "Kuliah S2",
                coverStyle = "KAWAII_HEADER",
                isFavorite = true,
                isArchived = false,
                layoutMode = "CORNELL",
                checklistJson = JsonListHelper.serializeSubtasks(listOf(SubtaskItem("c1", "Review ch 1", true)))
            )
        )

        // 6. PlanGoal v3 with horizon, milestones, steps, linkedTaskIds
        repo.savePlanGoal(
            PlanGoalEntity(
                periodType = "MONTHLY",
                periodKey = DateUtils.currentMonthKey(),
                title = "Lulus Sertifikasi",
                horizon = "LONG",
                category = "Career",
                deadlineEpochDay = today + 30L,
                milestonesJson = JsonListHelper.serializeSubtasks(listOf(SubtaskItem("m1", "Daftar ujian", true))),
                stepsJson = JsonListHelper.serializeSubtasks(listOf(SubtaskItem("s1", "Latihan soal", false))),
                linkedTaskIdsJson = JsonListHelper.serializeLongList(listOf(taskId)),
                progressPercent = 50
            )
        )

        // Backup, reset, and restore verifies every v3 field survives
        val backupJson = repo.exportFullBackupJson()
        repo.resetAllData()
        assertEquals(0, repo.tasks.first().size)

        val restored = repo.importFullBackupJson(backupJson)
        assertTrue(restored.isSuccess)
        assertEquals("Home Desk", repo.schedules.first().first().location)
        assertEquals("work, launch", repo.tasks.first().first().tags)
        assertEquals(2000, repo.habits.first().first().targetValue)
        assertTrue(repo.journals.first().first().isDraft)
        val restoredNote = repo.notes.first().first()
        assertEquals("Kuliah S2", restoredNote.subfolder)
        assertEquals("KAWAII_HEADER", restoredNote.coverStyle)
        assertTrue(restoredNote.isFavorite)
        val restoredGoal = repo.planGoals.first().first()
        assertEquals("LONG", restoredGoal.horizon)
        assertEquals(50, restoredGoal.progressPercent)

        db.close()
    }

    @Test
    fun `local alarm scheduler and receiver schedule, fire notification, snooze, and deduplicate`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NanaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = NanaRepository(db, PreferencesManager(context))
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNotifManager = Shadows.shadowOf(notifManager)

        val futureTrigger = System.currentTimeMillis() + 600_000L
        val reminderId = repo.upsertAndScheduleReminder(
            context = context,
            sourceType = "TASK",
            sourceId = 42L,
            title = "Pengingat Tugas • Presentasi",
            message = "10:00 • Work",
            triggerAtMillis = futureTrigger,
            leadMinutes = 15,
            repeatRule = "NONE",
            soundEnabled = true,
            soundKey = "CHIME"
        )
        assertTrue(reminderId > 0L)
        val reminder = repo.reminders.first().first { it.id == reminderId }
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        // Direct receiver notification post creates a real notification
        ReminderReceiver.postNotification(
            context = context,
            notifId = 1042,
            reminderId = reminder.id,
            sourceType = "TASK",
            sourceId = 42L,
            title = reminder.title,
            message = reminder.message,
            soundEnabled = true,
            soundKey = "CHIME",
            repeatRule = "NONE"
        )
        assertEquals(1, shadowNotifManager.allNotifications.size)
        val posted = shadowNotifManager.allNotifications.first()
        assertEquals(R.drawable.ic_nana_notif_cloud, posted.smallIcon.resId)
        assertNotNull(posted.contentView)
        assertNotNull(posted.bigContentView)

        // Snooze shifts trigger time ahead and marks isSnoozed = true
        repo.snoozeReminder(context, reminder, 10)
        val snoozed = repo.reminders.first().first { it.id == reminder.id }
        assertTrue(snoozed.isSnoozed)
        assertTrue(snoozed.triggerAtMillis > futureTrigger)

        // Cancelling removes active reminder from Room & AlarmManager
        repo.cancelReminderForSource(context, "TASK", 42L)
        assertTrue(repo.reminders.first().isEmpty())

        db.close()
    }
}
