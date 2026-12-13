package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalNanaPalette
import com.example.ui.theme.MonoFontFamily
import com.example.util.DateUtils
import com.example.util.LocalNanaStrings
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun NanaDatePickerDialog(
    title: String,
    initialEpochDay: Long?,
    minEpochDay: Long? = null,
    maxEpochDay: Long? = null,
    allowClear: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Long?) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    val today = remember { DateUtils.todayEpochDay() }
    val initialValid = (initialEpochDay ?: today).let { d ->
        when {
            minEpochDay != null && d < minEpochDay -> minEpochDay
            maxEpochDay != null && d > maxEpochDay -> maxEpochDay
            else -> d
        }
    }

    var selectedEpoch by remember { mutableStateOf<Long?>(initialValid) }
    val initCal = remember(initialValid) { DateUtils.epochDayToCalendar(initialValid) }
    var displayYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var showMonthYearGrid by remember { mutableStateOf(false) }

    val lang = if (strings.isIndonesian) "ID" else "EN"
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(if (isLandscape) 0.86f else 0.94f)
                .widthIn(max = if (isLandscape) 640.dp else 440.dp),
            shape = palette.cardShape(),
            color = palette.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.2.dp, palette.outline)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.labelLarge, color = palette.primary)
                        Text(
                            selectedEpoch?.let { DateUtils.formatFullDate(it, lang) }
                                ?: strings.t("No date selected", "Belum ada tanggal"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (allowClear) {
                        TextButton(onClick = { onConfirm(null); onDismiss() }) {
                            Text(strings.t("Clear", "Hapus"))
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.t("Close", "Tutup"))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val todayEnabled = (minEpochDay == null || today >= minEpochDay) && (maxEpochDay == null || today <= maxEpochDay)
                    val tomorrow = today + 1L
                    val tomorrowEnabled = (minEpochDay == null || tomorrow >= minEpochDay) && (maxEpochDay == null || tomorrow <= maxEpochDay)

                    FilterChip(
                        selected = selectedEpoch == today,
                        enabled = todayEnabled,
                        onClick = {
                            selectedEpoch = today
                            val c = DateUtils.epochDayToCalendar(today)
                            displayYear = c.get(Calendar.YEAR)
                            displayMonth = c.get(Calendar.MONTH)
                        },
                        leadingIcon = { Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.t("Today", "Hari Ini")) },
                        modifier = Modifier.testTag("date_quick_today")
                    )
                    FilterChip(
                        selected = selectedEpoch == tomorrow,
                        enabled = tomorrowEnabled,
                        onClick = {
                            selectedEpoch = tomorrow
                            val c = DateUtils.epochDayToCalendar(tomorrow)
                            displayYear = c.get(Calendar.YEAR)
                            displayMonth = c.get(Calendar.MONTH)
                        },
                        leadingIcon = { Icon(Icons.Rounded.WbTwilight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.t("Tomorrow", "Besok")) },
                        modifier = Modifier.testTag("date_quick_tomorrow")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = {
                            if (displayMonth == 0) {
                                displayMonth = 11; displayYear--
                            } else displayMonth--
                        }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showMonthYearGrid = !showMonthYearGrid }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                DateUtils.formatMonthYear(displayYear, displayMonth, lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                if (showMonthYearGrid) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Switch month or year",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = {
                            if (displayMonth == 11) {
                                displayMonth = 0; displayYear++
                            } else displayMonth++
                        }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                        }
                    }
                }

                AnimatedVisibility(visible = showMonthYearGrid) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.surfaceVariant.copy(alpha = 0.5f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            IconButton(onClick = { displayYear-- }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Previous year")
                            }
                            Text(
                                displayYear.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            IconButton(onClick = { displayYear++ }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Next year")
                            }
                        }
                        val monthShort = if (strings.isIndonesian) {
                            listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
                        } else {
                            listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                        }
                        monthShort.chunked(4).forEachIndexed { rowIdx, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.forEachIndexed { colIdx, mName ->
                                    val mIdx = rowIdx * 4 + colIdx
                                    val active = mIdx == displayMonth
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) palette.primary else palette.surface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                displayMonth = mIdx
                                                showMonthYearGrid = false
                                            }
                                    ) {
                                        Text(
                                            mName,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) Color.White else palette.onBackground,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val headers = if (strings.isIndonesian) {
                    listOf("Sn", "Sl", "Rb", "Km", "Jm", "Sb", "Mg")
                } else {
                    listOf("M", "T", "W", "T", "F", "S", "S")
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    headers.forEach { h ->
                        Text(
                            h,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val cells = remember(displayYear, displayMonth) {
                    DateUtils.monthGridEpochDays(displayYear, displayMonth)
                }
                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        week.forEach { epoch ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (epoch != null) {
                                    val isEnabled = (minEpochDay == null || epoch >= minEpochDay) &&
                                        (maxEpochDay == null || epoch <= maxEpochDay)
                                    val isSelected = selectedEpoch == epoch
                                    val isToday = epoch == today
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> palette.primary
                                                    isToday -> palette.primaryContainer.copy(alpha = 0.55f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .then(
                                                if (isToday && !isSelected)
                                                    Modifier.border(1.5.dp, palette.primary, CircleShape)
                                                else Modifier
                                            )
                                            .clickable(enabled = isEnabled) { selectedEpoch = epoch },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = DateUtils.dayOfMonth(epoch).toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                !isEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                                                isSelected -> Color.White
                                                else -> palette.onBackground
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (minEpochDay != null) {
                    Text(
                        strings.t(
                            "Minimum allowed date: ${DateUtils.formatShortDate(minEpochDay, lang)}",
                            "Tanggal minimum: ${DateUtils.formatShortDate(minEpochDay, lang)}"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.t("Cancel", "Batal"))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = selectedEpoch != null,
                        shape = palette.buttonShape(),
                        modifier = Modifier.testTag("date_picker_confirm"),
                        onClick = {
                            onConfirm(selectedEpoch)
                            onDismiss()
                        }
                    ) {
                        Text(strings.t("Select Date", "Pilih Tanggal"))
                    }
                }
            }
        }
    }
}

@Composable
fun NanaSingleTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current
    var hour24 by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var minute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }
    var use24Hour by remember { mutableStateOf(false) }
    var selectingMinutes by remember { mutableStateOf(false) }
    var keyboardInputMode by remember { mutableStateOf(false) }

    val config = LocalConfiguration.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE || maxWidth >= 520.dp
            Surface(
                modifier = Modifier
                    .fillMaxWidth(if (isLandscape) 0.90f else 0.92f)
                    .widthIn(max = if (isLandscape) 640.dp else 390.dp),
                shape = RoundedCornerShape(28.dp),
                color = palette.surface,
                tonalElevation = 8.dp,
                border = BorderStroke(1.dp, palette.outline)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Format1224Toggle(use24Hour = use24Hour, onToggle = { use24Hour = it })
                    }

                    ResponsiveClockDialBody(
                        isLandscape = isLandscape,
                        hour24 = hour24,
                        minute = minute,
                        use24Hour = use24Hour,
                        selectingMinutes = selectingMinutes,
                        keyboardInputMode = keyboardInputMode,
                        onSelectingMinutesChange = { selectingMinutes = it },
                        onHourChange = { hour24 = it },
                        onMinuteChange = { minute = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { keyboardInputMode = !keyboardInputMode },
                            modifier = Modifier.testTag("time_input_mode_toggle")
                        ) {
                            Icon(
                                if (keyboardInputMode) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                                contentDescription = if (keyboardInputMode) "Mode Jam Analog" else "Input Angka Manual",
                                tint = palette.onSurfaceMuted
                            )
                        }
                        Row {
                            TextButton(onClick = onDismiss) { Text(strings.t("Cancel", "Batal")) }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                shape = palette.buttonShape(),
                                modifier = Modifier.testTag("single_time_confirm"),
                                onClick = { onConfirm(hour24, minute); onDismiss() }
                            ) {
                                Text(strings.t("OK", "Pilih"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NanaTimeRangePickerDialog(
    title: String,
    initialStartHour: Int,
    initialStartMinute: Int,
    initialEndHour: Int,
    initialEndMinute: Int,
    initialCrossesMidnight: Boolean = false,
    allowFlexibleTime: Boolean = false,
    onClearTime: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (startH: Int, startM: Int, endH: Int, endM: Int, crossesMidnight: Boolean) -> Unit
) {
    val strings = LocalNanaStrings.current
    val palette = LocalNanaPalette.current

    var editingEnd by remember { mutableStateOf(false) }
    var use24Hour by remember { mutableStateOf(false) }
    var selectingMinutes by remember { mutableStateOf(false) }
    var keyboardInputMode by remember { mutableStateOf(false) }

    var startH by remember { mutableIntStateOf(initialStartHour.coerceIn(0, 23)) }
    var startM by remember { mutableIntStateOf(initialStartMinute.coerceIn(0, 59)) }
    var endH by remember { mutableIntStateOf(initialEndHour.coerceIn(0, 23)) }
    var endM by remember { mutableIntStateOf(initialEndMinute.coerceIn(0, 59)) }
    var crossesMidnight by remember { mutableStateOf(initialCrossesMidnight) }

    val durationMins = DateUtils.durationMinutes(startH, startM, endH, endM, crossesMidnight)
    val isValid = durationMins > 0 && (crossesMidnight || (endH * 60 + endM) > (startH * 60 + startM))
    val config = LocalConfiguration.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE || maxWidth >= 520.dp
            Surface(
                modifier = Modifier
                    .fillMaxWidth(if (isLandscape) 0.92f else 0.94f)
                    .widthIn(max = if (isLandscape) 680.dp else 410.dp),
                shape = RoundedCornerShape(28.dp),
                color = palette.surface,
                tonalElevation = 8.dp,
                border = BorderStroke(1.2.dp, palette.outline)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Format1224Toggle(use24Hour = use24Hour, onToggle = { use24Hour = it })
                    }

                    if (allowFlexibleTime && onClearTime != null) {
                        FilledTonalButton(
                            onClick = {
                                onClearTime()
                                onDismiss()
                            },
                            shape = palette.buttonShape(),
                            modifier = Modifier.fillMaxWidth().testTag("time_flexible_clear")
                        ) {
                            Icon(Icons.Rounded.AllInclusive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.t("Flexible (No specific time)", "Tanpa jam khusus (Fleksibel)"))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeTabCard(
                            label = strings.t("Start Time", "Mulai"),
                            timeText = DateUtils.formatTime(startH, startM, use24Hour),
                            selected = !editingEnd,
                            onClick = { editingEnd = false; selectingMinutes = false },
                            modifier = Modifier.weight(1f).testTag("time_tab_start")
                        )
                        TimeTabCard(
                            label = strings.t("End Time", "Selesai"),
                            timeText = DateUtils.formatTime(endH, endM, use24Hour),
                            selected = editingEnd,
                            onClick = { editingEnd = true; selectingMinutes = false },
                            modifier = Modifier.weight(1f).testTag("time_tab_end")
                        )
                    }

                    ResponsiveClockDialBody(
                        isLandscape = isLandscape,
                        hour24 = if (editingEnd) endH else startH,
                        minute = if (editingEnd) endM else startM,
                        use24Hour = use24Hour,
                        selectingMinutes = selectingMinutes,
                        keyboardInputMode = keyboardInputMode,
                        onSelectingMinutesChange = { selectingMinutes = it },
                        onHourChange = { h -> if (editingEnd) endH = h else startH = h },
                        onMinuteChange = { m -> if (editingEnd) endM = m else startM = m },
                        extraLeftContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isValid) palette.primaryContainer else MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = if (isValid) {
                                            "Durasi: ${DateUtils.formatDuration(durationMins, if (strings.isIndonesian) "ID" else "EN")}"
                                        } else {
                                            strings.t("Invalid time range", "Rentang waktu tidak valid")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isValid) palette.onBackground else MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        strings.t("Crosses midnight", "Lewati tengah malam"),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = crossesMidnight,
                                        onCheckedChange = { crossesMidnight = it }
                                    )
                                }
                            }
                        }
                    )

                    if (!isValid) {
                        Text(
                            strings.t(
                                "End time must be after start time (or enable 'Crosses midnight').",
                                "Waktu selesai harus setelah waktu mulai (atau aktifkan 'Lewati tengah malam')."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { keyboardInputMode = !keyboardInputMode },
                            modifier = Modifier.testTag("time_range_input_mode_toggle")
                        ) {
                            Icon(
                                if (keyboardInputMode) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                                contentDescription = if (keyboardInputMode) "Mode Jam Analog" else "Input Angka Manual",
                                tint = palette.onSurfaceMuted
                            )
                        }
                        Row {
                            TextButton(onClick = onDismiss) {
                                Text(strings.t("Cancel", "Batal"))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                enabled = isValid,
                                shape = palette.buttonShape(),
                                modifier = Modifier.testTag("time_range_confirm"),
                                onClick = {
                                    onConfirm(startH, startM, endH, endM, crossesMidnight)
                                    onDismiss()
                                }
                            ) {
                                Text(strings.t("OK", "Simpan"))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResponsiveClockDialBody(
    isLandscape: Boolean,
    hour24: Int,
    minute: Int,
    use24Hour: Boolean,
    selectingMinutes: Boolean,
    keyboardInputMode: Boolean,
    onSelectingMinutesChange: (Boolean) -> Unit,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    extraLeftContent: (@Composable () -> Unit)? = null
) {
    val palette = LocalNanaPalette.current
    val isPm = hour24 >= 12
    val displayHour = if (use24Hour) {
        hour24
    } else {
        when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
    }

    @Composable
    fun DigitalSelectorPanel(modifier: Modifier = Modifier) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (keyboardInputMode) {
                KeyboardNumericTimeInput(
                    hour24 = hour24,
                    minute = minute,
                    use24Hour = use24Hour,
                    onHourChange = onHourChange,
                    onMinuteChange = onMinuteChange
                )
            } else {
                // M3 Big Hour : Minute Selector Boxes (matching screenshot)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (!selectingMinutes) palette.primaryContainer else palette.surfaceVariant,
                        border = if (!selectingMinutes) BorderStroke(1.5.dp, palette.primary) else null,
                        modifier = Modifier
                            .widthIn(min = 84.dp)
                            .height(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectingMinutesChange(false) }
                            .testTag("time_box_hour")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = String.format(Locale.US, "%02d", displayHour),
                                fontSize = 36.sp,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (!selectingMinutes) palette.primary else palette.onBackground
                            )
                        }
                    }
                    Text(
                        ":",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onBackground,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectingMinutes) palette.primaryContainer else palette.surfaceVariant,
                        border = if (selectingMinutes) BorderStroke(1.5.dp, palette.primary) else null,
                        modifier = Modifier
                            .widthIn(min = 84.dp)
                            .height(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectingMinutesChange(true) }
                            .testTag("time_box_minute")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = String.format(Locale.US, "%02d", minute),
                                fontSize = 36.sp,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectingMinutes) palette.primary else palette.onBackground
                            )
                        }
                    }
                }
            }

            if (!use24Hour) {
                // AM / PM segmented toggle matching screenshot (soft pink active state)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceVariant,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.width(188.dp).height(40.dp)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        listOf(false to "AM", true to "PM").forEach { (pm, lbl) ->
                            val selected = isPm == pm
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(if (selected) palette.tagPink else Color.Transparent)
                                    .clickable {
                                        val nextH = if (pm) {
                                            if (hour24 < 12) hour24 + 12 else hour24
                                        } else {
                                            if (hour24 >= 12) hour24 - 12 else hour24
                                        }
                                        onHourChange(nextH)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    lbl,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = palette.onBackground
                                )
                            }
                        }
                    }
                }
            }

            if (extraLeftContent != null) {
                extraLeftContent()
            }
        }
    }

    if (isLandscape) {
        // Side-by-side layout matching the attached screenshot!
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            DigitalSelectorPanel(modifier = Modifier.weight(1f))
            if (!keyboardInputMode) {
                Box(
                    modifier = Modifier.weight(1.05f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularAnalogClockDial(
                        hour24 = hour24,
                        minute = minute,
                        use24Hour = use24Hour,
                        selectingMinutes = selectingMinutes,
                        onSelectHour = { h ->
                            onHourChange(h)
                            onSelectingMinutesChange(true)
                        },
                        onSelectMinute = onMinuteChange
                    )
                }
            }
        }
    } else {
        // Vertical portrait layout: Digital boxes + AM/PM above, Circular Analog Dial below
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DigitalSelectorPanel(modifier = Modifier.fillMaxWidth())
            if (!keyboardInputMode) {
                CircularAnalogClockDial(
                    hour24 = hour24,
                    minute = minute,
                    use24Hour = use24Hour,
                    selectingMinutes = selectingMinutes,
                    onSelectHour = { h ->
                        onHourChange(h)
                        onSelectingMinutesChange(true)
                    },
                    onSelectMinute = onMinuteChange
                )
            }
        }
    }
}

@Composable
private fun CircularAnalogClockDial(
    hour24: Int,
    minute: Int,
    use24Hour: Boolean,
    selectingMinutes: Boolean,
    onSelectHour: (Int) -> Unit,
    onSelectMinute: (Int) -> Unit
) {
    val palette = LocalNanaPalette.current
    val dialSize = 236.dp
    val outerLabels = remember(selectingMinutes) {
        if (selectingMinutes) {
            listOf("00", "05", "10", "15", "20", "25", "30", "35", "40", "45", "50", "55")
        } else {
            listOf("12", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")
        }
    }
    val inner24Labels = remember {
        listOf("00", "13", "14", "15", "16", "17", "18", "19", "20", "21", "22", "23")
    }

    val isPm = hour24 >= 12
    val isInnerRingSelected = use24Hour && !selectingMinutes && (hour24 == 0 || hour24 >= 13)

    val activeStep12 = if (selectingMinutes) {
        minute / 5f
    } else {
        (hour24 % 12).toFloat()
    }
    val activeAngleDeg = if (selectingMinutes) minute * 6f else (hour24 % 12) * 30f

    fun handlePointer(offset: Offset, widthPx: Float, heightPx: Float, commitHourSwitch: Boolean) {
        val cx = widthPx / 2f
        val cy = heightPx / 2f
        val dx = offset.x - cx
        val dy = offset.y - cy
        val dist = hypot(dx, dy)
        val radius = minOf(cx, cy)
        // Angle clockwise from 12 o'clock (0 deg at top)
        val angleRad = atan2(dx, -dy)
        var angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
        if (angleDeg < 0f) angleDeg += 360f

        if (selectingMinutes) {
            val pickedMin = (angleDeg / 6f).roundToInt() % 60
            onSelectMinute(pickedMin)
        } else {
            val sector12 = (angleDeg / 30f).roundToInt() % 12
            val finalHour24 = if (use24Hour) {
                val innerHit = dist < radius * 0.64f
                if (innerHit) {
                    if (sector12 == 0) 0 else sector12 + 12
                } else {
                    if (sector12 == 0) 12 else sector12
                }
            } else {
                when {
                    !isPm && sector12 == 0 -> 0
                    !isPm -> sector12
                    isPm && sector12 == 0 -> 12
                    else -> sector12 + 12
                }
            }
            if (commitHourSwitch) {
                onSelectHour(finalHour24)
            } else {
                // During drag, keep on hour until release, or update smoothly
                onSelectHour(finalHour24)
            }
        }
    }

    var liveDragHourSwitch by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(dialSize)
            .clip(CircleShape)
            .background(palette.surfaceVariant.copy(alpha = 0.72f))
            .pointerInput(selectingMinutes, use24Hour, isPm) {
                detectTapGestures { offset ->
                    handlePointer(offset, size.width.toFloat(), size.height.toFloat(), commitHourSwitch = true)
                }
            }
            .pointerInput(selectingMinutes, use24Hour, isPm) {
                detectDragGestures(
                    onDragStart = { offset ->
                        liveDragHourSwitch = false
                        // Update value immediately without hopping to minutes mid-drag
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val angleDeg = ((Math.toDegrees(atan2(dx, -dy).toDouble()).toFloat()) + 360f) % 360f
                        if (selectingMinutes) {
                            onSelectMinute((angleDeg / 6f).roundToInt() % 60)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = change.position.x - cx
                        val dy = change.position.y - cy
                        val dist = hypot(dx, dy)
                        val radius = minOf(cx, cy)
                        val angleDeg = ((Math.toDegrees(atan2(dx, -dy).toDouble()).toFloat()) + 360f) % 360f
                        if (selectingMinutes) {
                            onSelectMinute((angleDeg / 6f).roundToInt() % 60)
                        } else {
                            val sector12 = (angleDeg / 30f).roundToInt() % 12
                            val h = if (use24Hour) {
                                if (dist < radius * 0.64f) (if (sector12 == 0) 0 else sector12 + 12)
                                else (if (sector12 == 0) 12 else sector12)
                            } else {
                                if (!isPm) sector12 else if (sector12 == 0) 12 else sector12 + 12
                            }
                            onSelectHour(h)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Clock Hand & Selector Circle Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            val handDist = if (isInnerRingSelected) radius * 0.50f else radius * 0.78f
            val rad = (activeAngleDeg - 90f) * (PI / 180.0)
            val tip = Offset(
                x = center.x + (handDist * cos(rad)).toFloat(),
                y = center.y + (handDist * sin(rad)).toFloat()
            )
            // Center pivot
            drawCircle(color = palette.primary, radius = 4.dp.toPx(), center = center)
            // Hand line
            drawLine(
                color = palette.primary,
                start = center,
                end = tip,
                strokeWidth = 2.2.dp.toPx()
            )
            // Selector orb
            drawCircle(
                color = palette.primary,
                radius = 19.dp.toPx(),
                center = tip
            )
            if (selectingMinutes && minute % 5 != 0) {
                drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = tip)
            }
        }

        // Outer ring numbers
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val radiusDp = maxWidth / 2f
            val outerOffsetDp = radiusDp * 0.78f
            val innerOffsetDp = radiusDp * 0.50f

            outerLabels.forEachIndexed { idx, label ->
                val angleRad = (idx * 30.0 - 90.0) * (PI / 180.0)
                val isSelected = if (selectingMinutes) {
                    minute == idx * 5
                } else {
                    !isInnerRingSelected && (hour24 % 12) == idx
                }
                val xPx = outerOffsetDp * cos(angleRad).toFloat()
                val yPx = outerOffsetDp * sin(angleRad).toFloat()

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(xPx.roundToPx(), yPx.roundToPx()) }
                        .size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else palette.onBackground
                    )
                }
            }

            if (use24Hour && !selectingMinutes) {
                inner24Labels.forEachIndexed { idx, label ->
                    val angleRad = (idx * 30.0 - 90.0) * (PI / 180.0)
                    val target24 = if (idx == 0) 0 else idx + 12
                    val isSelected = isInnerRingSelected && hour24 == target24
                    val xPx = innerOffsetDp * cos(angleRad).toFloat()
                    val yPx = innerOffsetDp * sin(angleRad).toFloat()

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(xPx.roundToPx(), yPx.roundToPx()) }
                            .size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else palette.onSurfaceMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardNumericTimeInput(
    hour24: Int,
    minute: Int,
    use24Hour: Boolean,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit
) {
    val palette = LocalNanaPalette.current
    val isPm = hour24 >= 12
    val displayHour = if (use24Hour) {
        hour24
    } else {
        when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
    }

    var hourText by remember(displayHour, use24Hour) {
        mutableStateOf(String.format(Locale.US, "%02d", displayHour))
    }
    var minText by remember(minute) {
        mutableStateOf(String.format(Locale.US, "%02d", minute))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = hourText,
            onValueChange = { raw ->
                val digits = raw.filter(Char::isDigit).take(2)
                hourText = digits
                digits.toIntOrNull()?.let { parsed ->
                    if (use24Hour) {
                        if (parsed in 0..23) onHourChange(parsed)
                    } else if (parsed in 1..12) {
                        val h24 = when {
                            !isPm && parsed == 12 -> 0
                            !isPm -> parsed
                            isPm && parsed == 12 -> 12
                            else -> parsed + 12
                        }
                        onHourChange(h24)
                    }
                }
            },
            label = { Text("Jam") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = MonoFontFamily,
                textAlign = TextAlign.Center
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.width(88.dp)
        )
        Text(
            ":",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onBackground,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        OutlinedTextField(
            value = minText,
            onValueChange = { raw ->
                val digits = raw.filter(Char::isDigit).take(2)
                minText = digits
                digits.toIntOrNull()?.let { parsed ->
                    if (parsed in 0..59) onMinuteChange(parsed)
                }
            },
            label = { Text("Menit") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = MonoFontFamily,
                textAlign = TextAlign.Center
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.width(88.dp)
        )
    }
}

@Composable
private fun Format1224Toggle(
    use24Hour: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val palette = LocalNanaPalette.current
    Surface(
        shape = RoundedCornerShape(50),
        color = palette.surfaceVariant
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            listOf(false to "12j", true to "24j").forEach { (is24, lbl) ->
                val active = use24Hour == is24
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) palette.primary else Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onToggle(is24) }
                ) {
                    Text(
                        lbl,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else palette.onBackground,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeTabCard(
    label: String,
    timeText: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNanaPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) palette.primaryContainer else palette.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.primary else palette.outline),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(timeText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
