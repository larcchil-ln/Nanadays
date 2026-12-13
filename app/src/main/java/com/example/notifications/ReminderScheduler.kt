package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.local.NanaDatabase
import com.example.data.local.ReminderEntity
import com.example.data.local.ReminderLogEntity
import com.example.util.DateUtils
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_CHIME = "nanaday_reminders_chime"
    const val CHANNEL_GENTLE = "nanaday_reminders_gentle"
    const val CHANNEL_SILENT = "nanaday_reminders_silent"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val audioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val chimeChannel = NotificationChannel(
            CHANNEL_CHIME,
            "Pengingat NanaDay (Nada Jelas)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat tugas, jadwal, dan kebiasaan dengan suara notifikasi"
            enableVibration(true)
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), audioAttr)
        }

        val gentleChannel = NotificationChannel(
            CHANNEL_GENTLE,
            "Pengingat NanaDay (Lembut)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Pengingat harian dengan nada lembut"
            enableVibration(true)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT,
            "Pengingat NanaDay (Senyap)",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Pengingat tanpa suara"
            setSound(null, null)
            enableVibration(false)
        }

        nm.createNotificationChannel(chimeChannel)
        nm.createNotificationChannel(gentleChannel)
        nm.createNotificationChannel(silentChannel)
    }

    fun channelIdFor(soundEnabled: Boolean, soundKey: String): String {
        if (!soundEnabled || soundKey.equals("SILENT", ignoreCase = true)) return CHANNEL_SILENT
        return if (soundKey.equals("GENTLE", ignoreCase = true)) CHANNEL_GENTLE else CHANNEL_CHIME
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun computeTriggerMillis(
        epochDay: Long,
        hour: Int,
        minute: Int,
        leadMinutes: Int,
        repeatRule: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val cal = DateUtils.epochDayToCalendar(epochDay).apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var trigger = cal.timeInMillis - (leadMinutes.coerceAtLeast(0) * 60_000L)
        if (trigger > nowMillis) {
            if (repeatRule == "WEEKDAYS") {
                val c = Calendar.getInstance().apply { timeInMillis = trigger }
                while (c.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || c.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                    c.add(Calendar.DAY_OF_MONTH, 1)
                }
                return c.timeInMillis
            }
            return trigger
        }

        if (repeatRule == "NONE") {
            return null
        }

        val c = Calendar.getInstance().apply { timeInMillis = trigger }
        var guard = 0
        while (c.timeInMillis <= nowMillis && guard < 400) {
            when (repeatRule) {
                "DAILY", "WEEKDAYS" -> c.add(Calendar.DAY_OF_MONTH, 1)
                "WEEKLY" -> c.add(Calendar.DAY_OF_MONTH, 7)
                "MONTHLY" -> c.add(Calendar.MONTH, 1)
                else -> c.add(Calendar.DAY_OF_MONTH, 1)
            }
            guard++
        }
        if (repeatRule == "WEEKDAYS") {
            while (c.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || c.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                c.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        trigger = c.timeInMillis
        return if (trigger > nowMillis) trigger else null
    }

    fun nextOccurrenceAfter(currentTriggerMillis: Long, repeatRule: String): Long? {
        if (repeatRule == "NONE") return null
        val c = Calendar.getInstance().apply { timeInMillis = currentTriggerMillis }
        val now = System.currentTimeMillis()
        var guard = 0
        do {
            when (repeatRule) {
                "DAILY", "WEEKDAYS" -> c.add(Calendar.DAY_OF_MONTH, 1)
                "WEEKLY" -> c.add(Calendar.DAY_OF_MONTH, 7)
                "MONTHLY" -> c.add(Calendar.MONTH, 1)
                else -> return null
            }
            if (repeatRule == "WEEKDAYS") {
                while (c.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || c.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                    c.add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            guard++
        } while (c.timeInMillis <= now && guard < 400)
        return c.timeInMillis
    }

    fun scheduleAlarm(context: Context, reminder: ReminderEntity) {
        if (!reminder.isActive) {
            cancelAlarm(context, reminder.id)
            return
        }
        if (reminder.triggerAtMillis <= System.currentTimeMillis()) return
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildBroadcastPendingIntent(context, reminder)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
        }
    }

    fun cancelAlarm(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCodeFor(reminderId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    suspend fun upsertAndSchedule(
        context: Context,
        db: NanaDatabase,
        sourceType: String,
        sourceId: Long,
        title: String,
        message: String,
        triggerAtMillis: Long,
        leadMinutes: Int,
        repeatRule: String,
        soundEnabled: Boolean,
        soundKey: String
    ): Long {
        val dao = db.reminderDao()
        val existing = dao.getBySource(sourceType, sourceId)
        val entity = if (existing != null) {
            existing.copy(
                title = title,
                message = message,
                triggerAtMillis = triggerAtMillis,
                leadMinutes = leadMinutes,
                repeatRule = repeatRule,
                soundEnabled = soundEnabled,
                soundKey = soundKey,
                isActive = true,
                isSnoozed = false
            )
        } else {
            ReminderEntity(
                sourceType = sourceType,
                sourceId = sourceId,
                title = title,
                message = message,
                triggerAtMillis = triggerAtMillis,
                leadMinutes = leadMinutes,
                repeatRule = repeatRule,
                soundEnabled = soundEnabled,
                soundKey = soundKey,
                isActive = true
            )
        }
        val savedId = if (existing != null) {
            dao.update(entity)
            existing.id
        } else {
            dao.insert(entity)
        }
        val armed = entity.copy(id = savedId)
        scheduleAlarm(context, armed)
        db.reminderLogDao().insert(
            ReminderLogEntity(
                reminderId = savedId,
                sourceType = sourceType,
                sourceId = sourceId,
                title = title,
                message = message,
                eventType = "SCHEDULED"
            )
        )
        return savedId
    }

    suspend fun cancelForSource(
        context: Context,
        db: NanaDatabase,
        sourceType: String,
        sourceId: Long
    ) {
        val existing = db.reminderDao().getBySource(sourceType, sourceId) ?: return
        cancelAlarm(context, existing.id)
        db.reminderDao().deleteBySource(sourceType, sourceId)
        db.reminderLogDao().insert(
            ReminderLogEntity(
                reminderId = existing.id,
                sourceType = sourceType,
                sourceId = sourceId,
                title = existing.title,
                message = existing.message,
                eventType = "CANCELLED"
            )
        )
    }

    suspend fun rescheduleAllActive(context: Context, db: NanaDatabase) {
        ensureChannels(context)
        val now = System.currentTimeMillis()
        val activeList = db.reminderDao().getActiveOnce()
        activeList.forEach { rem ->
            if (rem.triggerAtMillis > now) {
                scheduleAlarm(context, rem)
            } else if (rem.repeatRule != "NONE") {
                val next = nextOccurrenceAfter(rem.triggerAtMillis, rem.repeatRule)
                if (next != null) {
                    val updated = rem.copy(triggerAtMillis = next, isSnoozed = false)
                    db.reminderDao().update(updated)
                    scheduleAlarm(context, updated)
                }
            }
        }
    }

    fun requestCodeFor(reminderId: Long): Int = (1000 + (reminderId % 200000L)).toInt()

    private fun buildBroadcastPendingIntent(context: Context, reminder: ReminderEntity): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderReceiver.EXTRA_SOURCE_TYPE, reminder.sourceType)
            putExtra(ReminderReceiver.EXTRA_SOURCE_ID, reminder.sourceId)
            putExtra(ReminderReceiver.EXTRA_TITLE, reminder.title)
            putExtra(ReminderReceiver.EXTRA_MESSAGE, reminder.message)
            putExtra(ReminderReceiver.EXTRA_SOUND_ENABLED, reminder.soundEnabled)
            putExtra(ReminderReceiver.EXTRA_SOUND_KEY, reminder.soundKey)
            putExtra(ReminderReceiver.EXTRA_REPEAT_RULE, reminder.repeatRule)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(reminder.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
