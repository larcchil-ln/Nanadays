package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNanaPalette
import com.example.util.LocalNanaStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateActivitySheet(
    onDismiss: () -> Unit,
    onCreateTask: () -> Unit,
    onCreateSchedule: () -> Unit,
    onCreateHabit: () -> Unit,
    onCreateJournal: () -> Unit,
    onCreateNote: () -> Unit,
    onCreateGoal: () -> Unit
) {
    val palette = LocalNanaPalette.current
    val strings = LocalNanaStrings.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cozy Nunu Header Banner matching mockup
            Surface(
                shape = palette.cardShape(),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, palette.outline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    palette.tagPink.copy(alpha = if (palette.isDarkByDefault) 0.25f else 0.55f),
                                    palette.tagCream.copy(alpha = if (palette.isDarkByDefault) 0.20f else 0.60f)
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.t("Create New", "Tambah Baru"),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                strings.t(
                                    "Pick what you'd like to plan next:",
                                    "Pilih jenis aktivitas yang ingin kamu buat:"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        NunuMascot(mood = NunuMood.HAPPY, size = 68.dp)
                    }
                }
            }

            CreateMenuOptionCard(
                iconKind = NanaIconKind.TASK,
                title = strings.t("New Task", "Task Baru"),
                subtitle = strings.t("Create task, subtasks, priority & alarm", "Buat tugas baru dengan prioritas & alarm"),
                tint = palette.tagPink,
                tag = "create_option_task",
                onClick = { onDismiss(); onCreateTask() }
            )

            CreateMenuOptionCard(
                iconKind = NanaIconKind.SCHEDULE,
                title = strings.t("New Schedule", "Schedule Baru"),
                subtitle = strings.t("Plan daily timeline & location alert", "Buat agenda terjadwal di timeline harian"),
                tint = palette.tagPeach,
                tag = "create_option_schedule",
                onClick = { onDismiss(); onCreateSchedule() }
            )

            CreateMenuOptionCard(
                iconKind = NanaIconKind.HABITS,
                title = strings.t("New Habit", "Habit Baru"),
                subtitle = strings.t("Build daily routines & keep streaks alive", "Buat kebiasaan baru & kumpulkan streak"),
                tint = palette.tagSage,
                tag = "create_option_habit",
                onClick = { onDismiss(); onCreateHabit() }
            )

            CreateMenuOptionCard(
                iconKind = NanaIconKind.JOURNAL,
                title = strings.t("New Journal", "Journal Baru"),
                subtitle = strings.t("Capture mood, gratitude & photo memories", "Tulis jurnal harian dengan mood & foto"),
                tint = palette.tagLavender,
                tag = "create_option_journal",
                onClick = { onDismiss(); onCreateJournal() }
            )

            CreateMenuOptionCard(
                iconKind = NanaIconKind.NOTES,
                title = strings.t("New Note", "Note Baru"),
                subtitle = strings.t("Rich notes with folders, covers & checklist", "Buat catatan baru dengan folder & format rapi"),
                tint = palette.tagCream,
                tag = "create_option_note",
                onClick = { onDismiss(); onCreateNote() }
            )

            CreateMenuOptionCard(
                iconKind = NanaIconKind.GOALS,
                title = strings.t("New Goal", "Goal Baru"),
                subtitle = strings.t("Set milestones, steps & vision board", "Buat tujuan jangka pendek hingga tahunan"),
                tint = palette.tagBlue,
                tag = "create_option_goal",
                onClick = { onDismiss(); onCreateGoal() }
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CreateMenuOptionCard(
    iconKind: NanaIconKind,
    title: String,
    subtitle: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    val palette = LocalNanaPalette.current
    Surface(
        shape = palette.cardShape(),
        color = tint.copy(alpha = if (palette.isDarkByDefault) 0.20f else 0.36f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(palette.cardShape())
            .nanaBounceClick(onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.surface.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                NanaSvgIcon(kind = iconKind, size = 24.dp, tint = palette.onBackground, accentFill = tint)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
