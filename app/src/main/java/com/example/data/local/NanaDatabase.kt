package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ScheduleEntity::class,
        TaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        JournalEntity::class,
        NoteEntity::class,
        PlanGoalEntity::class,
        ReminderEntity::class,
        ReminderLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class NanaDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun journalDao(): JournalDao
    abstract fun noteDao(): NoteDao
    abstract fun planGoalDao(): PlanGoalDao
    abstract fun reminderDao(): ReminderDao
    abstract fun reminderLogDao(): ReminderLogDao

    companion object {
        @Volatile
        private var INSTANCE: NanaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE schedules ADD COLUMN location TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE schedules ADD COLUMN reminderMinutesBefore INTEGER NOT NULL DEFAULT 15")
                db.execSQL("ALTER TABLE schedules ADD COLUMN recurrence TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE schedules ADD COLUMN crossesMidnight INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE tasks ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN startEpochDay INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN startHour INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN startMinute INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN endHour INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN endMinute INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN estimatedMinutes INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderMinutesBefore INTEGER NOT NULL DEFAULT 15")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN subtasksJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN attachmentPathsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN colorKey TEXT NOT NULL DEFAULT 'peach'")

                db.execSQL("ALTER TABLE habits ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habits ADD COLUMN frequencyType TEXT NOT NULL DEFAULT 'DAILY'")
                db.execSQL("ALTER TABLE habits ADD COLUMN selectedWeekdays TEXT NOT NULL DEFAULT '1,2,3,4,5,6,7'")
                db.execSQL("ALTER TABLE habits ADD COLUMN startEpochDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN targetValue INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE habits ADD COLUMN targetUnit TEXT NOT NULL DEFAULT 'times'")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderHour INTEGER NOT NULL DEFAULT 8")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderMinute INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN trackingMethod TEXT NOT NULL DEFAULT 'CHECKLIST'")
                db.execSQL("ALTER TABLE habits ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE journals ADD COLUMN timeHour INTEGER NOT NULL DEFAULT 20")
                db.execSQL("ALTER TABLE journals ADD COLUMN timeMinute INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE journals ADD COLUMN gratitude TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE journals ADD COLUMN highlights TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE journals ADD COLUMN reflection TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE journals ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE journals ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE notes ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE notes ADD COLUMN folder TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE notes ADD COLUMN layoutMode TEXT NOT NULL DEFAULT 'STANDARD'")
                db.execSQL("ALTER TABLE notes ADD COLUMN checklistJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE schedules ADD COLUMN soundEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE schedules ADD COLUMN soundKey TEXT NOT NULL DEFAULT 'CHIME'")

                db.execSQL("ALTER TABLE tasks ADD COLUMN status TEXT NOT NULL DEFAULT 'TODO'")
                db.execSQL("UPDATE tasks SET status = 'DONE' WHERE isCompleted = 1")
                db.execSQL("ALTER TABLE tasks ADD COLUMN soundEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tasks ADD COLUMN soundKey TEXT NOT NULL DEFAULT 'CHIME'")

                db.execSQL("ALTER TABLE habits ADD COLUMN soundEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE habits ADD COLUMN soundKey TEXT NOT NULL DEFAULT 'CHIME'")

                db.execSQL("ALTER TABLE notes ADD COLUMN subfolder TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE notes ADD COLUMN coverStyle TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE notes ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE notes ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE plan_goals ADD COLUMN horizon TEXT NOT NULL DEFAULT 'SHORT'")
                db.execSQL("ALTER TABLE plan_goals ADD COLUMN category TEXT NOT NULL DEFAULT 'Personal'")
                db.execSQL("ALTER TABLE plan_goals ADD COLUMN deadlineEpochDay INTEGER")
                db.execSQL("ALTER TABLE plan_goals ADD COLUMN milestonesJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE plan_goals ADD COLUMN stepsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE plan_goals ADD COLUMN linkedTaskIdsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE plan_goals ADD COLUMN visionImagePath TEXT")
                db.execSQL("ALTER TABLE plan_goals ADD COLUMN colorKey TEXT NOT NULL DEFAULT 'lavender'")
                db.execSQL("ALTER TABLE plan_goals ADD COLUMN progressPercent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE plan_goals SET progressPercent = 100 WHERE isCompleted = 1")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reminders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sourceType TEXT NOT NULL,
                        sourceId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        triggerAtMillis INTEGER NOT NULL,
                        leadMinutes INTEGER NOT NULL DEFAULT 0,
                        repeatRule TEXT NOT NULL DEFAULT 'NONE',
                        soundEnabled INTEGER NOT NULL DEFAULT 1,
                        soundKey TEXT NOT NULL DEFAULT 'CHIME',
                        isActive INTEGER NOT NULL DEFAULT 1,
                        isSnoozed INTEGER NOT NULL DEFAULT 0,
                        lastTriggeredAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reminder_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        reminderId INTEGER NOT NULL,
                        sourceType TEXT NOT NULL,
                        sourceId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        eventAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): NanaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NanaDatabase::class.java,
                    "nanaday_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
