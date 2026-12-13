package com.example.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.HabitLogEntity
import com.example.data.local.NanaDatabase
import com.example.data.local.ReminderEntity
import com.example.data.local.ReminderLogEntity
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
        if (notifId != -1) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
        }

        val reminderId = intent.getLongExtra(ReminderReceiver.EXTRA_REMINDER_ID, -1L)
        val sourceType = intent.getStringExtra(ReminderReceiver.EXTRA_SOURCE_TYPE) ?: "CUSTOM"
        val sourceId = intent.getLongExtra(ReminderReceiver.EXTRA_SOURCE_ID, -1L)
        val title = intent.getStringExtra(ReminderReceiver.EXTRA_TITLE) ?: "Pengingat NanaDay"
        val message = intent.getStringExtra(ReminderReceiver.EXTRA_MESSAGE) ?: ""
        val soundEnabled = intent.getBooleanExtra(ReminderReceiver.EXTRA_SOUND_ENABLED, true)
        val soundKey = intent.getStringExtra(ReminderReceiver.EXTRA_SOUND_KEY) ?: "CHIME"
        val repeatRule = intent.getStringExtra(ReminderReceiver.EXTRA_REPEAT_RULE) ?: "NONE"

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = NanaDatabase.getInstance(context)
                val now = System.currentTimeMillis()

                when (action) {
                    ACTION_COMPLETE -> {
                        when (sourceType) {
                            "TASK" -> {
                                val task = db.taskDao().getById(sourceId)
                                if (task != null && !task.isCompleted) {
                                    db.taskDao().update(
                                        task.copy(isCompleted = true, status = "DONE", completedAt = now)
                                    )
                                }
                            }
                            "SCHEDULE" -> {
                                val sched = db.scheduleDao().getById(sourceId)
                                if (sched != null && !sched.isCompleted) {
                                    db.scheduleDao().update(sched.copy(isCompleted = true))
                                }
                            }
                            "HABIT" -> {
                                if (sourceId > 0L) {
                                    db.habitDao().insertLog(
                                        HabitLogEntity(habitId = sourceId, epochDay = DateUtils.todayEpochDay(), completed = true)
                                    )
                                }
                            }
                        }
                        if (reminderId > 0L) {
                            val rem = db.reminderDao().getById(reminderId)
                            if (rem != null && rem.repeatRule == "NONE") {
                                db.reminderDao().update(rem.copy(isActive = false, isSnoozed = false))
                                ReminderScheduler.cancelAlarm(context, rem.id)
                            }
                        }
                        db.reminderLogDao().insert(
                            ReminderLogEntity(
                                reminderId = reminderId,
                                sourceType = sourceType,
                                sourceId = sourceId,
                                title = title,
                                message = message,
                                eventType = "COMPLETED",
                                eventAtMillis = now
                            )
                        )
                    }

                    ACTION_SNOOZE -> {
                        val snoozeAt = now + 10 * 60_000L
                        val targetId = if (reminderId > 0L) {
                            val existing = db.reminderDao().getById(reminderId)
                            if (existing != null) {
                                val snoozed = existing.copy(
                                    triggerAtMillis = snoozeAt,
                                    isActive = true,
                                    isSnoozed = true
                                )
                                db.reminderDao().update(snoozed)
                                ReminderScheduler.scheduleAlarm(context, snoozed)
                                existing.id
                            } else -1L
                        } else -1L

                        if (targetId <= 0L) {
                            val newId = db.reminderDao().insert(
                                ReminderEntity(
                                    sourceType = sourceType,
                                    sourceId = sourceId,
                                    title = title,
                                    message = message,
                                    triggerAtMillis = snoozeAt,
                                    repeatRule = repeatRule,
                                    soundEnabled = soundEnabled,
                                    soundKey = soundKey,
                                    isActive = true,
                                    isSnoozed = true
                                )
                            )
                            val rem = db.reminderDao().getById(newId)
                            if (rem != null) ReminderScheduler.scheduleAlarm(context, rem)
                        }
                        db.reminderLogDao().insert(
                            ReminderLogEntity(
                                reminderId = reminderId,
                                sourceType = sourceType,
                                sourceId = sourceId,
                                title = title,
                                message = "Ditunda 10 menit",
                                eventType = "SNOOZED",
                                eventAtMillis = now
                            )
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE = "com.example.nanaday.ACTION_REMINDER_COMPLETE"
        const val ACTION_SNOOZE = "com.example.nanaday.ACTION_REMINDER_SNOOZE"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_OPEN_SOURCE_TYPE = "open_source_type"
        const val EXTRA_OPEN_SOURCE_ID = "open_source_id"
    }
}
