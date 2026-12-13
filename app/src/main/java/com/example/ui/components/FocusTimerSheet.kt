package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.LocalNanaStrings
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerSheet(
    targetTask: TaskEntity?,
    focusedMinutesToday: Int,
    onDismiss: () -> Unit,
    onFinishSession: (minutes: Int, completeTask: TaskEntity?) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current

    val initialMinutes = remember(targetTask) {
        targetTask?.estimatedMinutes?.coerceIn(5, 90) ?: 25
    }
    var selectedPresetMinutes by remember(initialMinutes) { mutableIntStateOf(initialMinutes) }
    var secondsLeft by remember(initialMinutes) { mutableIntStateOf(initialMinutes * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var isBreakMode by remember { mutableStateOf(false) }
    var markTaskDoneOnFinish by remember { mutableStateOf(targetTask != null) }

    LaunchedEffect(isRunning, secondsLeft) {
        if (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft == 0) {
                isRunning = false
                if (!isBreakMode) {
                    onFinishSession(selectedPresetMinutes, if (markTaskDoneOnFinish) targetTask else null)
                    onDismiss()
                }
            }
        }
    }

    val totalSeconds = (selectedPresetMinutes * 60).coerceAtLeast(1)
    val progress = 1f - (secondsLeft.toFloat() / totalSeconds.toFloat())
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(350),
        label = "focusProgress"
    )

    val mins = secondsLeft / 60
    val secs = secondsLeft % 60
    val ringColor = if (isBreakMode) palette.tagSage else palette.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBreakMode) strings.t("Gentle Break", "Waktu Istirahat")
                        else strings.t("Focus Mode", "Mode Fokus"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.t(
                            "Focused today: $focusedMinutesToday mins",
                            "Total fokus hari ini: $focusedMinutesToday menit"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CategoryPill(
                    text = if (isBreakMode) "☕ ${strings.t("Break", "Rehat")}" else "⚡ ${strings.t("Deep Work", "Fokus")}",
                    color = ringColor
                )
            }

            if (targetTask != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.t("Focusing on:", "Sedang mengerjakan:"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                targetTask.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Preset Duration Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(15, false, "15 mnt"),
                    Triple(25, false, "25 mnt (Pomodoro)"),
                    Triple(45, false, "45 mnt (Deep)"),
                    Triple(5, true, "5 mnt Rehat")
                ).forEach { (m, brk, lbl) ->
                    val selected = selectedPresetMinutes == m && isBreakMode == brk
                    FilterChip(
                        selected = selected,
                        onClick = {
                            isRunning = false
                            isBreakMode = brk
                            selectedPresetMinutes = m
                            secondsLeft = m * 60
                        },
                        label = { Text(lbl) }
                    )
                }
            }

            // Circular Animated Countdown Dial
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(210.dp)
                    .padding(6.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 16.dp.toPx()
                    val pad = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    drawArc(
                        color = palette.surfaceVariant,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = palette.onBackground,
                        modifier = Modifier.testTag("focus_timer_readout")
                    )
                    Text(
                        text = if (isRunning) strings.t("Stay calm & focused", "Tetap tenang & fokus ✨")
                        else strings.t("Ready when you are", "Siap kapan pun kamu mulai"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (targetTask != null && !isBreakMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        strings.t("Mark task done after focus", "Tandai tugas selesai saat fokus beres"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = markTaskDoneOnFinish,
                        onCheckedChange = { markTaskDoneOnFinish = it }
                    )
                }
            }

            // Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        secondsLeft = selectedPresetMinutes * 60
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.t("Reset", "Ulang"))
                }

                Button(
                    onClick = { isRunning = !isRunning },
                    colors = ButtonDefaults.buttonColors(containerColor = ringColor, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("focus_play_pause_btn")
                ) {
                    Icon(
                        if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isRunning) strings.t("Pause", "Jeda")
                        else strings.t("Start", "Mulai"),
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = {
                        isRunning = false
                        val elapsedMins = ((totalSeconds - secondsLeft) / 60).coerceAtLeast(1)
                        if (!isBreakMode) {
                            onFinishSession(elapsedMins, if (markTaskDoneOnFinish) targetTask else null)
                        }
                        onDismiss()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("focus_finish_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.t("Log", "Catat"))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
