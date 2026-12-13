package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.NanaUiState
import com.example.ui.components.NanaCard
import com.example.ui.components.NanaIconKind
import com.example.ui.components.NanaSvgIcon
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.findThemeTemplate
import com.example.util.LocalNanaStrings
import com.example.util.ShareExportUtils
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ProfileScreen(
    state: NanaUiState,
    onUpdateName: (String) -> Unit,
    onUpdatePhoto: (Uri) -> Unit,
    onUpdateDarkMode: (String) -> Unit,
    onUpdateNotifications: (Boolean) -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onUpdateTextScale: (String) -> Unit = {},
    onOpenThemeGallery: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenWeeklyMonthly: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenDailyPlanner: () -> Unit,
    onOpenReminders: () -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onResetAllData: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = state.preferences

    var showEditName by remember { mutableStateOf(false) }
    var nameDraft by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreJsonDraft by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUpdatePhoto(uri)
    }

    val backupDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    onImportBackupJson(content)
                }
            } catch (_: Exception) {
                onFeedback(strings.t("Failed to read backup file", "Gagal membaca file cadangan"))
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdateNotifications(granted)
        if (!granted) {
            onFeedback(strings.t("Notification permission denied", "Izin notifikasi ditolak"))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            NanaCard(containerColor = palette.surfaceVariant) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        if (prefs.profilePhotoPath != null) {
                            AsyncImage(
                                model = File(prefs.profilePhotoPath),
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_avatar_default_1797189389845),
                                contentDescription = "Default profile avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prefs.userName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { showEditName = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("edit_name_btn")
                            ) {
                                Text(strings.t("Edit Name", "Edit Nama"), style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(strings.t("Photo", "Foto"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Planner Features Hub
        item {
            NanaCard {
                Text(strings.t("Planner Modules", "Fitur NanaDay"), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                val activeThemeName = findThemeTemplate(prefs.selectedThemeId).name
                val activeAlarms = state.reminders.count { it.isActive }
                ProfileNavRow(NanaIconKind.THEME, strings.t("Theme Gallery", "Galeri Tema"), activeThemeName, onOpenThemeGallery)
                ProfileNavRow(NanaIconKind.BELL, strings.t("Alarms & Notifications", "Alarm & Notifikasi"), "$activeAlarms aktif", onOpenReminders)
                ProfileNavRow(NanaIconKind.PLANNER, strings.t("Unified Planner", "Planner Terpadu"), "${state.schedules.size + state.tasks.size}", onOpenDailyPlanner)
                ProfileNavRow(NanaIconKind.JOURNAL, strings.t("Daily Journal", "Jurnal Harian"), "${state.journals.size}", onOpenJournal)
                ProfileNavRow(NanaIconKind.HABITS, strings.t("Habit Tracker", "Pelacak Kebiasaan"), "${state.habits.size}", onOpenHabits)
                ProfileNavRow(NanaIconKind.GOALS, strings.t("Goals & Vision Board", "Goals & Vision Board"), "${state.planGoals.size}", onOpenWeeklyMonthly)
                ProfileNavRow(NanaIconKind.NOTES, strings.t("Notes", "Catatan"), "${state.notes.size}", onOpenNotes)
                ProfileNavRow(NanaIconKind.INSIGHTS, strings.t("Insights & Statistics", "Insights & Statistik"), null, onOpenStats)
            }
        }

        // Settings Card
        item {
            NanaCard {
                Text(strings.t("Preferences", "Pengaturan"), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                Text(strings.t("Theme Mode", "Mode Tampilan"), style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "THEME_DEFAULT" to strings.t("Auto", "Tema"),
                        "LIGHT" to strings.t("Light", "Terang"),
                        "DARK" to strings.t("Dark", "Gelap")
                    ).forEach { (mode, lbl) ->
                        FilterChip(
                            selected = prefs.darkModeSetting == mode,
                            onClick = { onUpdateDarkMode(mode) },
                            label = { Text(lbl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.t("Local Reminders", "Notifikasi Pengingat"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            strings.t("Offline schedule & task alerts", "Pengingat jadwal & tugas offline"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { want ->
                            if (want && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val has = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!has) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateNotifications(true)
                                }
                            } else {
                                onUpdateNotifications(want)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(strings.t("Language / Bahasa", "Bahasa"), style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.languageCode == "ID",
                        onClick = { onUpdateLanguage("ID") },
                        label = { Text("Bahasa Indonesia") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = prefs.languageCode == "EN",
                        onClick = { onUpdateLanguage("EN") },
                        label = { Text("English") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(strings.t("Text Size", "Ukuran Teks"), style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "NORMAL" to strings.t("Normal", "Normal"),
                        "LARGE" to strings.t("Large", "Besar"),
                        "XLARGE" to strings.t("Huge", "Ekstra")
                    ).forEach { (key, lbl) ->
                        FilterChip(
                            selected = prefs.textScale == key,
                            onClick = { onUpdateTextScale(key) },
                            label = { Text(lbl, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    strings.t("Preview: small steps, big dreams", "Contoh: langkah kecil, mimpi besar"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Backup & Restore + Reset
        item {
            NanaCard {
                Text(strings.t("Offline Data & Backup", "Data Offline & Cadangan"), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                val json = onExportBackupJson()
                                ShareExportUtils.shareJsonFile(
                                    context,
                                    json,
                                    "nanaday_backup_${System.currentTimeMillis()}",
                                    strings.t("Export NanaDay Backup", "Ekspor Cadangan NanaDay")
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.t("Export Backup", "Ekspor"))
                    }
                    FilledTonalButton(
                        onClick = { showRestoreDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.t("Restore", "Pulihkan"))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().testTag("reset_data_btn")
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.t("Reset All Data", "Hapus Semua Data"))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text(strings.t("Edit Name", "Edit Nama")) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    label = { Text(strings.t("Your name", "Namamu")) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = { TextButton(onClick = { showEditName = false }) { Text(strings.t("Cancel", "Batal")) } },
            confirmButton = {
                Button(onClick = { onUpdateName(nameDraft); showEditName = false }) {
                    Text(strings.t("Save", "Simpan"))
                }
            }
        )
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text(strings.t("Restore Backup", "Pulihkan Cadangan")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showRestoreDialog = false
                            backupDocPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.t("Pick .json Backup File", "Pilih File .json"))
                    }
                    Text(
                        strings.t("Or paste backup JSON below:", "Atau tempel JSON cadangan di bawah:"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = restoreJsonDraft,
                        onValueChange = { restoreJsonDraft = it },
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showRestoreDialog = false }) { Text(strings.t("Cancel", "Batal")) } },
            confirmButton = {
                Button(
                    enabled = restoreJsonDraft.isNotBlank(),
                    onClick = {
                        onImportBackupJson(restoreJsonDraft)
                        restoreJsonDraft = ""
                        showRestoreDialog = false
                    }
                ) {
                    Text(strings.t("Restore", "Pulihkan"))
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(strings.t("Reset All Data?", "Hapus Semua Data?")) },
            text = {
                Text(
                    strings.t(
                        "This permanently deletes all schedules, tasks, habits, journals, notes, and settings on this device.",
                        "Semua jadwal, tugas, kebiasaan, jurnal, catatan, dan pengaturan di perangkat ini akan dihapus permanen."
                    )
                )
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text(strings.t("Cancel", "Batal")) } },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onResetAllData()
                        showResetConfirm = false
                    }
                ) {
                    Text(strings.t("Reset", "Hapus"))
                }
            }
        )
    }
}

@Composable
private fun ProfileNavRow(
    iconKind: NanaIconKind,
    title: String,
    badge: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NanaSvgIcon(kind = iconKind, size = 22.dp, tint = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (badge != null) {
            Text(
                badge,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
