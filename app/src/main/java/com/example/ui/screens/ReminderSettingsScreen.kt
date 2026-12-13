package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ReminderEntity
import com.example.data.local.ReminderLogEntity
import com.example.data.local.UserPreferences
import com.example.notifications.ReminderScheduler
import com.example.ui.components.CuteEmptyState
import com.example.ui.components.NanaCard
import com.example.ui.components.NunuMascot
import com.example.ui.components.NunuMood
import com.example.ui.theme.LocalNanaPalette
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSettingsScreen(
    preferences: UserPreferences,
    reminders: List<ReminderEntity>,
    logs: List<ReminderLogEntity>,
    onToggleNotifications: (Boolean) -> Unit,
    onUpdateSound: (Boolean, String?) -> Unit,
    onSendTestNotification: () -> Unit,
    onToggleReminderActive: (ReminderEntity) -> Unit,
    onSnoozeReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onClearLogs: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var notifPermGranted by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    var exactAlarmAllowed by remember { mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifPermGranted = ReminderScheduler.hasNotificationPermission(context)
                exactAlarmAllowed = ReminderScheduler.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermGranted = granted
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reminder_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.t("Back", "Kembali"))
                    }
                },
                title = {
                    Text(
                        strings.t("Alarms & Notifications", "Pengaturan Alarm & Notifikasi"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NanaCard(containerColor = palette.primaryContainer.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NunuMascot(mood = NunuMood.HAPPY, size = 72.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.t("Real-Time Local Reminders", "Pengingat Lokal Tepat Waktu"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                strings.t(
                                    "Alarms remain active offline and reschedule automatically after device restart.",
                                    "Semua alarm tersimpan offline dan otomatis dijadwalkan ulang saat HP dinyalakan."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Permissions & System Status
            item {
                NanaCard {
                    Text(
                        strings.t("Device Permission Status", "Status Izin & Ketepatan Alarm"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // POST_NOTIFICATIONS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.t("Notification Permission", "Izin Notifikasi"), fontWeight = FontWeight.SemiBold)
                            Text(
                                if (notifPermGranted) strings.t("Granted & ready", "Aktif — notifikasi bisa muncul")
                                else strings.t("Required to display reminders", "Diperlukan agar notifikasi tampil"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (notifPermGranted) palette.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        if (!notifPermGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            FilledTonalButton(
                                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                shape = palette.buttonShape(),
                                modifier = Modifier.testTag("grant_notif_permission")
                            ) {
                                Text(strings.t("Allow", "Izinkan"))
                            }
                        } else {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.primary)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.outline.copy(alpha = 0.5f))

                    // Exact Alarm permission (Android 12+)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.t("Exact Alarm Precision", "Izin Alarm Akurat"), fontWeight = FontWeight.SemiBold)
                            Text(
                                if (exactAlarmAllowed) strings.t("Exact minute alarms active", "Alarm berbunyi tepat di menit yang dipilih")
                                else strings.t("Enable for exact timing without delay", "Aktifkan agar alarm tidak telat oleh sistem"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (exactAlarmAllowed) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!exactAlarmAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                shape = palette.buttonShape()
                            ) {
                                Text(strings.t("Enable", "Buka Izin"))
                            }
                        } else {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = palette.primary)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.outline.copy(alpha = 0.5f))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BatterySaver, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            strings.t(
                                "Tip: Exclude NanaDay from aggressive battery optimization if your device delays background alarms.",
                                "Tips: Kecualikan NanaDay dari penghemat baterai agresif agar alarm selalu tepat waktu."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Master Toggle & Sound Preferences
            item {
                NanaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.t("Enable Reminders", "Aktifkan Semua Pengingat"), fontWeight = FontWeight.Bold)
                            Text(
                                strings.t("Schedule alarms for tasks, agenda & habits", "Jadwalkan notifikasi tugas, agenda & habit"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            modifier = Modifier.testTag("switch_all_notifications")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.outline.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.t("Notification Sound", "Suara Alarm & Notifikasi"), fontWeight = FontWeight.Bold)
                            Text(
                                strings.t("Choose chime or silent mode", "Pilih nada notifikasi atau mode senyap"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.reminderSoundEnabled,
                            onCheckedChange = { onUpdateSound(it, null) },
                            modifier = Modifier.testTag("switch_sound_enabled")
                        )
                    }

                    if (preferences.reminderSoundEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "CHIME" to strings.t("Clear Chime", "Nada Jelas 🔔"),
                                "GENTLE" to strings.t("Gentle", "Lembut ✨"),
                                "SILENT" to strings.t("Silent", "Senyap 🔕")
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = preferences.defaultReminderSound == key,
                                    onClick = { onUpdateSound(key != "SILENT", key) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (!notifPermGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                            }
                        },
                        shape = palette.buttonShape(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_notification_button")
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.t("Send Test Notification Now", "Kirim Tes Notifikasi Sekarang"))
                    }
                }
            }

            // Active Reminders List
            item {
                Text(
                    strings.t("Scheduled Reminders (${reminders.size})", "Daftar Pengingat Terjadwal (${reminders.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (reminders.isEmpty()) {
                item {
                    CuteEmptyState(
                        title = strings.t("No reminders scheduled yet", "Belum ada alarm terjadwal"),
                        subtitle = strings.t(
                            "Enable reminder toggles in Task, Schedule, or Habit editors.",
                            "Aktifkan pengingat saat membuat Tugas, Jadwal, atau Habit ya!"
                        )
                    )
                }
            } else {
                items(reminders, key = { it.id }) { rem ->
                    NanaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.tagLavender.copy(alpha = 0.55f)
                                    ) {
                                        Text(
                                            when (rem.sourceType) {
                                                "TASK" -> "Tugas"
                                                "SCHEDULE" -> "Jadwal"
                                                "HABIT" -> "Habit"
                                                else -> "Pengingat"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (rem.isSnoozed) {
                                        Text("Ditunda ⏰", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(rem.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(rem.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Jadwal: ${DateUtils.formatTimestamp(rem.triggerAtMillis, preferences.languageCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary
                                )
                            }
                            Switch(
                                checked = rem.isActive,
                                onCheckedChange = { onToggleReminderActive(rem) }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onSnoozeReminder(rem) },
                                shape = palette.buttonShape(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tunda 10m")
                            }
                            TextButton(onClick = { onDeleteReminder(rem) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.t("Remove", "Hapus"))
                            }
                        }
                    }
                }
            }

            // Trigger History Logs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.t("Reminder History", "Riwayat Pengingat"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (logs.isNotEmpty()) {
                        TextButton(onClick = onClearLogs) {
                            Text(strings.t("Clear", "Bersihkan"))
                        }
                    }
                }
            }

            if (logs.isEmpty()) {
                item {
                    Text(
                        strings.t("No reminder activity recorded yet.", "Belum ada riwayat alarm yang berjalan."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(logs.take(15), key = { it.id }) { log ->
                    Surface(
                        shape = palette.cardShape(),
                        color = palette.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${log.eventType} • ${DateUtils.formatTimestamp(log.eventAtMillis, preferences.languageCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
