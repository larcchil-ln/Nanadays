package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import java.io.File
import java.util.UUID

@Composable
fun GoalEditorScreen(
    existingGoal: PlanGoalEntity?,
    availableTasks: List<TaskEntity>,
    lang: String,
    onPickAndCopyPhoto: (Uri, (String) -> Unit) -> Unit,
    onSave: (PlanGoalEntity) -> Unit,
    onDelete: ((PlanGoalEntity) -> Unit)? = null,
    onBack: () -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current

    var title by remember(existingGoal) { mutableStateOf(existingGoal?.title ?: "") }
    var notes by remember(existingGoal) { mutableStateOf(existingGoal?.notes ?: "") }
    var horizon by remember(existingGoal) { mutableStateOf(existingGoal?.horizon ?: "SHORT") }
    var category by remember(existingGoal) { mutableStateOf(existingGoal?.category ?: "Personal") }
    var colorKey by remember(existingGoal) { mutableStateOf(existingGoal?.colorKey ?: "lavender") }
    var deadlineEpoch by remember(existingGoal) { mutableStateOf<Long?>(existingGoal?.deadlineEpochDay) }
    var visionImagePath by remember(existingGoal) { mutableStateOf(existingGoal?.visionImagePath) }
    var milestones by remember(existingGoal) {
        mutableStateOf(existingGoal?.let { JsonListHelper.parseSubtasks(it.milestonesJson) } ?: emptyList())
    }
    var steps by remember(existingGoal) {
        mutableStateOf(existingGoal?.let { JsonListHelper.parseSubtasks(it.stepsJson) } ?: emptyList())
    }
    var linkedTaskIds by remember(existingGoal) {
        mutableStateOf(existingGoal?.let { JsonListHelper.parseLongList(it.linkedTaskIdsJson).toSet() } ?: emptySet())
    }

    var newMilestoneText by remember { mutableStateOf("") }
    var newStepText by remember { mutableStateOf("") }
    var showDeadlinePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickAndCopyPhoto(uri) { path -> visionImagePath = path }
        }
    }

    val totalItems = milestones.size + steps.size
    val computedPct = if (totalItems == 0) {
        if (existingGoal?.isCompleted == true) 100 else (existingGoal?.progressPercent ?: 0)
    } else {
        ((milestones.count { it.done } + steps.count { it.done }) * 100) / totalItems
    }

    val accent = colorForTagKey(colorKey)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                    Text(
                        if (existingGoal == null) "Goal Baru" else "Edit Goal",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (existingGoal != null && onDelete != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = true
                            } else {
                                val periodType = if (horizon == "MONTHLY" || horizon == "YEARLY") "MONTHLY" else "WEEKLY"
                                val periodKey = if (periodType == "MONTHLY") DateUtils.currentMonthKey() else DateUtils.currentWeekKey()
                                onSave(
                                    PlanGoalEntity(
                                        id = existingGoal?.id ?: 0L,
                                        periodType = existingGoal?.periodType ?: periodType,
                                        periodKey = existingGoal?.periodKey ?: periodKey,
                                        title = title.trim(),
                                        kind = "TARGET",
                                        isCompleted = computedPct >= 100,
                                        notes = notes.trim(),
                                        createdAt = existingGoal?.createdAt ?: System.currentTimeMillis(),
                                        horizon = horizon,
                                        category = category,
                                        deadlineEpochDay = deadlineEpoch,
                                        milestonesJson = JsonListHelper.serializeSubtasks(milestones),
                                        stepsJson = JsonListHelper.serializeSubtasks(steps),
                                        linkedTaskIdsJson = JsonListHelper.serializeLongList(linkedTaskIds.toList()),
                                        visionImagePath = visionImagePath,
                                        colorKey = colorKey,
                                        progressPercent = computedPct
                                    )
                                )
                                onBack()
                            }
                        },
                        shape = palette.buttonShape(),
                        modifier = Modifier.testTag("save_goal_button")
                    ) {
                        Text("Simpan Goal")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NanaCard(containerColor = accent.copy(alpha = 0.14f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                title.ifBlank { "Impian Hebatmu Berikutnya ✨" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Progres otomatis dari milestone & langkah aksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted
                            )
                        }
                        Text(
                            "$computedPct%",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
            }

            // Title, Horizon, Category, Deadline & Notes
            item {
                NanaCard {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; titleError = false },
                        label = { Text("Judul Goal *") },
                        placeholder = { Text("Mis. Lulus S2 Cumlaude / Tabungan Liburan") },
                        isError = titleError,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_title_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Periode / Horizon", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "SHORT" to "Jangka Pendek",
                            "LONG" to "Jangka Panjang",
                            "MONTHLY" to "Bulanan",
                            "YEARLY" to "Tahunan"
                        ).forEach { (k, lbl) ->
                            FilterChip(selected = horizon == k, onClick = { horizon = k }, label = { Text(lbl) })
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Kategori", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Personal", "Career", "Study", "Wellness", "Finance", "Creative").forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(strings.categoryLabel(c)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    PickerFieldTile(
                        label = "Target Deadline",
                        value = deadlineEpoch?.let { DateUtils.formatShortDate(it, lang) } ?: "Belum ditentukan",
                        icon = Icons.Rounded.Event,
                        onClick = { showDeadlinePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (deadlineEpoch != null) {
                        TextButton(onClick = { deadlineEpoch = null }) { Text("Hapus deadline") }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Warna Goal", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorTagSelector(selectedKey = colorKey, onSelect = { colorKey = it })

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Motivasi & catatan detail") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Vision Board Photo
            item {
                NanaCard {
                    Text("Foto Vision Board (Opsional)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!visionImagePath.isNullOrBlank()) {
                        AsyncImage(
                            model = File(visionImagePath!!),
                            contentDescription = "Vision photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Ganti Foto") }
                            TextButton(onClick = { visionImagePath = null }) { Text("Hapus Foto") }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pilih Foto Vision Board dari Galeri")
                        }
                    }
                }
            }

            // Milestones
            item {
                NanaCard {
                    Text("Milestone Pencapaian", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newMilestoneText,
                            onValueChange = { newMilestoneText = it },
                            placeholder = { Text("Mis. Selesai riset kampus...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            enabled = newMilestoneText.isNotBlank(),
                            onClick = {
                                milestones = milestones + SubtaskItem(UUID.randomUUID().toString(), newMilestoneText.trim(), false)
                                newMilestoneText = ""
                            }
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Tambah milestone") }
                    }
                    milestones.forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCuteCheckbox(
                                checked = m.done,
                                accentColor = accent,
                                onToggle = { milestones = milestones.map { if (it.id == m.id) it.copy(done = !it.done) else it } }
                            )
                            Text(m.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { milestones = milestones.filterNot { it.id == m.id } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Action Steps
            item {
                NanaCard {
                    Text("Langkah Aksi Kecil", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newStepText,
                            onValueChange = { newStepText = it },
                            placeholder = { Text("Mis. Latihan soal 30 menit/hari...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            enabled = newStepText.isNotBlank(),
                            onClick = {
                                steps = steps + SubtaskItem(UUID.randomUUID().toString(), newStepText.trim(), false)
                                newStepText = ""
                            }
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Tambah langkah") }
                    }
                    steps.forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCuteCheckbox(
                                checked = s.done,
                                accentColor = accent,
                                onToggle = { steps = steps.map { if (it.id == s.id) it.copy(done = !it.done) else it } }
                            )
                            Text(s.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { steps = steps.filterNot { it.id == s.id } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Linked Tasks
            if (availableTasks.isNotEmpty()) {
                item {
                    NanaCard {
                        Text("Hubungkan ke Tugas (${linkedTaskIds.size} dipilih)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        availableTasks.take(10).forEach { task ->
                            val selected = task.id in linkedTaskIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        linkedTaskIds = if (selected) linkedTaskIds - task.id else linkedTaskIds + task.id
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selected,
                                    onCheckedChange = {
                                        linkedTaskIds = if (selected) linkedTaskIds - task.id else linkedTaskIds + task.id
                                    }
                                )
                                Text(task.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }

    if (showDeadlinePicker) {
        NanaDatePickerDialog(
            title = "Pilih Target Deadline",
            initialEpochDay = deadlineEpoch ?: DateUtils.todayEpochDay(),
            onDismiss = { showDeadlinePicker = false },
            onConfirm = { picked -> deadlineEpoch = picked }
        )
    }

    if (showDeleteConfirm && existingGoal != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Goal?") },
            text = { Text("Yakin ingin menghapus '${existingGoal.title}'?") },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") } },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDelete(existingGoal)
                        showDeleteConfirm = false
                        onBack()
                    }
                ) { Text("Hapus") }
            }
        )
    }
}
