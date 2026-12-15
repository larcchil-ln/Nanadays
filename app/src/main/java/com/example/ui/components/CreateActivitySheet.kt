package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FrauncesFontFamily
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
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                strings.t("New entry", "Entri baru").uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = palette.onSurfaceMuted
            )
            Text(
                strings.t("What do you want to add?", "Mau tambah apa?"),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = palette.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))

            CreateMenuOptionRow(
                iconKind = NanaIconKind.TASK,
                title = strings.t("Task", "Tugas"),
                subtitle = strings.t("To-do with priority and reminder", "Tugas dengan prioritas dan pengingat"),
                tint = palette.tagPink,
                tag = "create_option_task",
                onClick = { onDismiss(); onCreateTask() }
            )
            NanaHairline()
            CreateMenuOptionRow(
                iconKind = NanaIconKind.SCHEDULE,
                title = strings.t("Schedule", "Jadwal"),
                subtitle = strings.t("Time block on your daily timeline", "Blok waktu di timeline harian"),
                tint = palette.tagPeach,
                tag = "create_option_schedule",
                onClick = { onDismiss(); onCreateSchedule() }
            )
            NanaHairline()
            CreateMenuOptionRow(
                iconKind = NanaIconKind.HABITS,
                title = strings.t("Habit", "Kebiasaan"),
                subtitle = strings.t("Daily routine with a streak", "Rutinitas harian dengan streak"),
                tint = palette.tagSage,
                tag = "create_option_habit",
                onClick = { onDismiss(); onCreateHabit() }
            )
            NanaHairline()
            CreateMenuOptionRow(
                iconKind = NanaIconKind.JOURNAL,
                title = strings.t("Journal", "Jurnal"),
                subtitle = strings.t("Mood, gratitude and a photo", "Mood, rasa syukur, dan foto"),
                tint = palette.tagLavender,
                tag = "create_option_journal",
                onClick = { onDismiss(); onCreateJournal() }
            )
            NanaHairline()
            CreateMenuOptionRow(
                iconKind = NanaIconKind.NOTES,
                title = strings.t("Note", "Catatan"),
                subtitle = strings.t("Free note with folders and checklists", "Catatan bebas dengan folder dan checklist"),
                tint = palette.tagCream,
                tag = "create_option_note",
                onClick = { onDismiss(); onCreateNote() }
            )
            NanaHairline()
            CreateMenuOptionRow(
                iconKind = NanaIconKind.GOALS,
                title = strings.t("Goal", "Goal"),
                subtitle = strings.t("Target with milestones", "Target dengan tahapan"),
                tint = palette.tagBlue,
                tag = "create_option_goal",
                onClick = { onDismiss(); onCreateGoal() }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CreateMenuOptionRow(
    iconKind: NanaIconKind,
    title: String,
    subtitle: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    val palette = LocalNanaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .nanaBounceClick(onClick)
            .testTag(tag)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.30f)),
            contentAlignment = Alignment.Center
        ) {
            NanaSvgIcon(kind = iconKind, size = 20.dp, tint = palette.onBackground, accentFill = tint)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.onSurfaceMuted
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.onSurfaceMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
