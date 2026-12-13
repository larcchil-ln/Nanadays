package com.example.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.NanaDatabase
import com.example.data.local.ReminderLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val sourceType = intent.getStringExtra(EXTRA_SOURCE_TYPE) ?: "CUSTOM"
        val sourceId = intent.getLongExtra(EXTRA_SOURCE_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Pengingat NanaDay"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Waktunya aktivitasmu bersama Nunu!"
        val soundEnabled = intent.getBooleanExtra(EXTRA_SOUND_ENABLED, true)
        val soundKey = intent.getStringExtra(EXTRA_SOUND_KEY) ?: "CHIME"
        val repeatRule = intent.getStringExtra(EXTRA_REPEAT_RULE) ?: "NONE"

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.ensureChannels(context)
                val db = NanaDatabase.getInstance(context)
                val now = System.currentTimeMillis()

                if (reminderId > 0L) {
                    val rem = db.reminderDao().getById(reminderId)
                    if (rem == null || !rem.isActive) {
                        return@launch
                    }
                    // Deduplication guard: prevent duplicate fire within 45 seconds
                    if (rem.lastTriggeredAt > 0L && (now - rem.lastTriggeredAt) < 45_000L) {
                        return@launch
                    }
                    // Skip if underlying task/schedule was already marked completed
                    val alreadyCompleted = when (rem.sourceType) {
                        "TASK" -> db.taskDao().getById(rem.sourceId)?.isCompleted == true
                        "SCHEDULE" -> db.scheduleDao().getById(rem.sourceId)?.isCompleted == true
                        else -> false
                    }
                    if (alreadyCompleted && rem.repeatRule == "NONE") {
                        db.reminderDao().update(rem.copy(isActive = false))
                        return@launch
                    }

                    // Record trigger timestamp and schedule next repeat if recurring
                    val nextTrigger = ReminderScheduler.nextOccurrenceAfter(now, rem.repeatRule)
                    val updated = if (nextTrigger != null) {
                        rem.copy(triggerAtMillis = nextTrigger, isSnoozed = false, lastTriggeredAt = now, isActive = true)
                    } else {
                        rem.copy(lastTriggeredAt = now, isActive = false, isSnoozed = false)
                    }
                    db.reminderDao().update(updated)
                    if (updated.isActive && nextTrigger != null) {
                        ReminderScheduler.scheduleAlarm(context, updated)
                    }
                    db.reminderLogDao().insert(
                        ReminderLogEntity(
                            reminderId = rem.id,
                            sourceType = rem.sourceType,
                            sourceId = rem.sourceId,
                            title = rem.title,
                            message = rem.message,
                            eventType = "TRIGGERED",
                            eventAtMillis = now
                        )
                    )
                }

                postNotification(
                    context = context,
                    notifId = if (reminderId > 0L) ReminderScheduler.requestCodeFor(reminderId) else 9999,
                    reminderId = reminderId,
                    sourceType = sourceType,
                    sourceId = sourceId,
                    title = title,
                    message = message,
                    soundEnabled = soundEnabled,
                    soundKey = soundKey,
                    repeatRule = repeatRule
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_SOURCE_TYPE = "extra_source_type"
        const val EXTRA_SOURCE_ID = "extra_source_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
        const val EXTRA_SOUND_KEY = "extra_sound_key"
        const val EXTRA_REPEAT_RULE = "extra_repeat_rule"

        fun postNotification(
            context: Context,
            notifId: Int,
            reminderId: Long,
            sourceType: String,
            sourceId: Long,
            title: String,
            message: String,
            soundEnabled: Boolean,
            soundKey: String,
            repeatRule: String = "NONE"
        ) {
            ReminderScheduler.ensureChannels(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = ReminderScheduler.channelIdFor(soundEnabled, soundKey)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ReminderActionReceiver.EXTRA_OPEN_SOURCE_TYPE, sourceType)
                putExtra(ReminderActionReceiver.EXTRA_OPEN_SOURCE_ID, sourceId)
            }
            val openPi = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val completeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
                action = ReminderActionReceiver.ACTION_COMPLETE
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_SOURCE_TYPE, sourceType)
                putExtra(EXTRA_SOURCE_ID, sourceId)
                putExtra(EXTRA_TITLE, title)
                putExtra(ReminderActionReceiver.EXTRA_NOTIF_ID, notifId)
            }
            val completePi = PendingIntent.getBroadcast(
                context,
                notifId + 300000,
                completeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
                action = ReminderActionReceiver.ACTION_SNOOZE
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_SOURCE_TYPE, sourceType)
                putExtra(EXTRA_SOURCE_ID, sourceId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_MESSAGE, message)
                putExtra(EXTRA_SOUND_ENABLED, soundEnabled)
                putExtra(EXTRA_SOUND_KEY, soundKey)
                putExtra(EXTRA_REPEAT_RULE, repeatRule)
                putExtra(ReminderActionReceiver.EXTRA_NOTIF_ID, notifId)
            }
            val snoozePi = PendingIntent.getBroadcast(
                context,
                notifId + 600000,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val pillLabel = when (sourceType) {
                "TASK" -> "TUGAS"
                "SCHEDULE" -> "JADWAL"
                "HABIT" -> "HABIT"
                else -> "NUNU"
            }
            val repeatText = when (repeatRule) {
                "DAILY" -> "Harian"
                "WEEKLY" -> "Mingguan"
                else -> if (soundEnabled) "Nada Aktif" else "Hening"
            }
            val footerCheer = when (sourceType) {
                "TASK" -> "Satu langkah selesai bikin harimu makin ringan ♡"
                "SCHEDULE" -> "Waktunya bersinar di jadwal berikutnya bersama Nunu ✿"
                "HABIT" -> "Jaga streak kebiasaan baikmu tetap menyala ✨"
                else -> "Nunu siap menemani langkah kecilmu hari ini ♡"
            }

            val nunuSticker = buildKawaiiNunuBitmap(sourceType)

            val collapsedViews = RemoteViews(context.packageName, R.layout.notification_nana_collapsed).apply {
                setTextViewText(R.id.notif_pill, pillLabel)
                setTextViewText(R.id.notif_meta, "NanaDay • $repeatText")
                setTextViewText(R.id.notif_title, title)
                setTextViewText(R.id.notif_body, message)
                setImageViewBitmap(R.id.notif_nunu_sticker, nunuSticker)
            }

            val expandedViews = RemoteViews(context.packageName, R.layout.notification_nana_expanded).apply {
                setTextViewText(R.id.notif_pill, pillLabel)
                setTextViewText(R.id.notif_meta, "Pengingat • $repeatText")
                setTextViewText(R.id.notif_title, title)
                setTextViewText(R.id.notif_body, message)
                setTextViewText(R.id.notif_footer, footerCheer)
                setImageViewBitmap(R.id.notif_nunu_sticker, nunuSticker)
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_nana_notif_cloud)
                .setLargeIcon(nunuSticker)
                .setColor(0xFFE06B92.toInt())
                .setColorized(false)
                .setSubText("Pengingat Pintar")
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(collapsedViews)
                .setCustomBigContentView(expandedViews)
                .setPriority(if (soundEnabled) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .addAction(0, "Lihat Detail", openPi)
                .addAction(0, "Tunda 10m", snoozePi)

            if (sourceType in listOf("TASK", "SCHEDULE", "HABIT") && sourceId > 0L) {
                builder.addAction(0, "Tandai Selesai", completePi)
            }
            if (!soundEnabled) {
                builder.setSilent(true)
            }

            nm.notify(notifId, builder.build())
        }

        private fun buildKawaiiNunuBitmap(sourceType: String): Bitmap {
            val size = 160
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val s = size.toFloat()

            val (topBg, bottomBg, badgeStroke) = when (sourceType) {
                "TASK" -> Triple(0xFFFDE4EE.toInt(), 0xFFF8CBE0.toInt(), 0xFFEA9DBE.toInt())
                "SCHEDULE" -> Triple(0xFFFFEDE1.toInt(), 0xFFFFD8C4.toInt(), 0xFFF2AF91.toInt())
                "HABIT" -> Triple(0xFFE5F6EC.toInt(), 0xFFCDEBD9.toInt(), 0xFF93CEAB.toInt())
                else -> Triple(0xFFEEE8FD.toInt(), 0xFFE1D4FB.toInt(), 0xFFB8A3EB.toInt())
            }

            // Rounded pastel sticker card backdrop
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, s, s, topBg, bottomBg, Shader.TileMode.CLAMP)
            }
            val cardRect = RectF(s * 0.04f, s * 0.04f, s * 0.96f, s * 0.96f)
            canvas.drawRoundRect(cardRect, s * 0.28f, s * 0.28f, bgPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = s * 0.03f
                color = badgeStroke
            }
            canvas.drawRoundRect(cardRect, s * 0.28f, s * 0.28f, borderPaint)

            // Cute golden-pink sparkles in sky
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFB74D.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(s * 0.22f, s * 0.25f, s * 0.035f, starPaint)
            canvas.drawCircle(s * 0.80f, s * 0.22f, s * 0.045f, starPaint)

            // Cute Nunu cloud silhouette
            val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(s * 0.34f, s * 0.56f, s * 0.17f, cloudPaint)
            canvas.drawCircle(s * 0.50f, s * 0.44f, s * 0.21f, cloudPaint)
            canvas.drawCircle(s * 0.67f, s * 0.56f, s * 0.16f, cloudPaint)
            canvas.drawRoundRect(
                RectF(s * 0.22f, s * 0.52f, s * 0.79f, s * 0.74f),
                s * 0.12f,
                s * 0.12f,
                cloudPaint
            )

            // Soft cocoa outline around Nunu base
            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF6B4F62.toInt()
                style = Paint.Style.STROKE
                strokeWidth = s * 0.025f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(s * 0.29f, s * 0.74f, s * 0.71f, s * 0.74f, outlinePaint)

            // Pink blush cheeks
            val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFA9C2.toInt()
                alpha = 185
            }
            canvas.drawOval(RectF(s * 0.29f, s * 0.56f, s * 0.38f, s * 0.62f), blushPaint)
            canvas.drawOval(RectF(s * 0.62f, s * 0.56f, s * 0.71f, s * 0.62f), blushPaint)

            // Kawaii dark cocoa eyes with white catchlight
            val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4B3745.toInt() }
            canvas.drawCircle(s * 0.41f, s * 0.53f, s * 0.036f, eyePaint)
            canvas.drawCircle(s * 0.59f, s * 0.53f, s * 0.036f, eyePaint)
            canvas.drawCircle(s * 0.40f, s * 0.518f, s * 0.012f, cloudPaint)
            canvas.drawCircle(s * 0.58f, s * 0.518f, s * 0.012f, cloudPaint)

            // Cute happy smile curve
            val smilePath = Path().apply {
                moveTo(s * 0.46f, s * 0.58f)
                quadTo(s * 0.50f, s * 0.635f, s * 0.54f, s * 0.58f)
            }
            canvas.drawPath(smilePath, outlinePaint)

            return bmp
        }
    }
}
