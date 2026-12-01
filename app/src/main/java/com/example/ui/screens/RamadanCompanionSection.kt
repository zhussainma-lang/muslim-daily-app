package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.model.PrayerDaySchedule
import com.example.domain.model.PrayerNotificationSound
import com.example.domain.model.RamadanCompanionState
import com.example.domain.model.SuhoorAlarmMode
import com.example.domain.model.SuhoorAlarmSettings
import com.example.domain.model.UserSettings
import com.example.notifications.NotificationSoundPreviewer
import com.example.notifications.SuhoorTimeCalculator
import com.example.ui.theme.AlignedEmerald
import com.example.ui.theme.ArabicAmiriFamily
import com.example.ui.theme.DisplayCinzelFamily
import com.example.ui.theme.MonoClockFamily
import com.example.ui.util.TimeFormatters
import java.time.LocalTime
import java.util.Locale

private val reflectionPrompts = listOf(
    "What blessing are you most grateful for as you break your fast today?",
    "Whom did you remember in your dua before Iftar today?",
    "How did fasting shape your patience and mindfulness today?",
    "What ayah or spiritual moment stood out most to you today?",
    "What small act of kindness or charity can you carry into tomorrow?"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RamadanCompanionCard(
    schedule: PrayerDaySchedule,
    settings: UserSettings,
    ramadanState: RamadanCompanionState,
    openReflectionInitially: Boolean = false,
    onConsumeOpenReflection: () -> Unit = {},
    onToggleDayFasted: (Int) -> Unit,
    onSetDayFasted: (Int, Boolean) -> Unit,
    onSaveReflection: (Int, String) -> Unit,
    onUpdatePostIftarPromptEnabled: (Boolean) -> Unit,
    onUpdateSuhoorAlarm: (SuhoorAlarmSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val defaultDay = remember(schedule.isRamadan, schedule.hijriDay, ramadanState.fastedDays) {
        if (schedule.isRamadan) {
            schedule.hijriDay.coerceIn(1, 30)
        } else {
            (1..30).firstOrNull { !ramadanState.fastedDays.contains(it) } ?: 1
        }
    }

    var selectedDay by rememberSaveable(defaultDay) { mutableIntStateOf(defaultDay) }
    var showTrackerGrid by rememberSaveable { mutableStateOf(schedule.isRamadan) }
    var showSuhoorDialog by rememberSaveable { mutableStateOf(false) }
    var showReflectionDialog by rememberSaveable { mutableStateOf(false) }

    if (openReflectionInitially && !showReflectionDialog) {
        showReflectionDialog = true
        onConsumeOpenReflection()
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateSuhoorAlarm(ramadanState.suhoorAlarm.copy(enabled = true))
        }
    }

    val nowLocal = remember(schedule.dateKey) { LocalTime.now() }
    val maghribTime = remember(schedule.maghrib24) {
        runCatching { LocalTime.parse(schedule.maghrib24) }.getOrNull()
    }
    val isPostIftarWindow = maghribTime != null && !nowLocal.isBefore(maghribTime)

    val suhoorTime24 = remember(schedule.imsak24, ramadanState.suhoorAlarm) {
        SuhoorTimeCalculator.resolveSuhoorTime24(schedule.imsak24, ramadanState.suhoorAlarm)
    }
    val suhoorFormatted = TimeFormatters.formatTime(suhoorTime24, settings.use24HourFormat)

    val ringProgress by animateFloatAsState(
        targetValue = ramadanState.progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ramadan_fasting_progress"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val progressColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ramadan_companion_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(
            width = if (schedule.isRamadan) 1.5.dp else 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (schedule.isRamadan) 0.55f else 0.30f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bedtime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (schedule.isRamadan) {
                                "Ramadan Mubarak • Day ${schedule.hijriDay}"
                            } else {
                                stringResource(R.string.ramadan_companion_title)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayCinzelFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${ramadanState.ramadanHijriYear} AH • Suhoor, Fasting Tracker & Iftar Dua",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Fasting Counter Visual Indicator + Quick Log
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .testTag("ramadan_days_fasted_ring"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(74.dp)) {
                        val strokePx = 7.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = progressColor,
                            startAngle = -90f,
                            sweepAngle = 360f * ringProgress,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${ramadanState.fastedCount}/30",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoClockFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${ramadanState.fastedCount} of 30 ${stringResource(R.string.ramadan_days_fasted_label)}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag("ramadan_days_fasted_count")
                    )
                    val isSelectedFasted = ramadanState.fastedDays.contains(selectedDay)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onToggleDayFasted(selectedDay) },
                            modifier = Modifier.testTag("ramadan_log_fast_button")
                        ) {
                            Icon(
                                imageVector = if (isSelectedFasted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSelectedFasted) "Day $selectedDay Fasted" else "Log Day $selectedDay"
                            )
                        }

                        IconButton(
                            onClick = { showTrackerGrid = !showTrackerGrid },
                            modifier = Modifier.testTag("ramadan_expand_tracker_button")
                        ) {
                            Icon(
                                imageVector = if (showTrackerGrid) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle 30-day Ramadan tracker"
                            )
                        }
                    }
                }
            }

            // Expandable 30-Day Ramadan Tracker Grid
            AnimatedVisibility(visible = showTrackerGrid) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tap a Ramadan day (1–30) to toggle fasted status or log reflection",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        (1..30).forEach { day ->
                            val isFasted = ramadanState.fastedDays.contains(day)
                            val isSelected = selectedDay == day
                            Surface(
                                onClick = {
                                    selectedDay = day
                                    onToggleDayFasted(day)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isFasted -> AlignedEmerald.copy(alpha = 0.22f)
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = when {
                                        isFasted -> AlignedEmerald
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                    }
                                ),
                                modifier = Modifier
                                    .size(width = 40.dp, height = 36.dp)
                                    .testTag("ramadan_day_pill_$day")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isFasted) "$day✓" else "$day",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = MonoClockFamily,
                                            fontWeight = if (isFasted || isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isFasted) AlignedEmerald else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f))

            // Dedicated Suhoor Alarm Row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSuhoorDialog = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Alarm,
                                contentDescription = stringResource(R.string.ramadan_suhoor_alarm_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.ramadan_suhoor_alarm_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            val suhoorSubtitle = if (ramadanState.suhoorAlarm.enabled) {
                                val modeText = if (ramadanState.suhoorAlarm.mode == SuhoorAlarmMode.BEFORE_SEHRI) {
                                    "${ramadanState.suhoorAlarm.minutesBeforeSehri}m before Sehri"
                                } else {
                                    "Custom time"
                                }
                                "$suhoorFormatted ($modeText)"
                            } else {
                                "Tap to set wake-up alarm ($suhoorFormatted)"
                            }
                            Text(
                                text = suhoorSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (ramadanState.suhoorAlarm.enabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { showSuhoorDialog = true },
                            modifier = Modifier.testTag("suhoor_alarm_configure_button")
                        ) {
                            Text("Edit")
                        }
                        Switch(
                            checked = ramadanState.suhoorAlarm.enabled,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    onUpdateSuhoorAlarm(ramadanState.suhoorAlarm.copy(enabled = false))
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateSuhoorAlarm(ramadanState.suhoorAlarm.copy(enabled = true))
                                }
                            },
                            modifier = Modifier.testTag("suhoor_alarm_switch")
                        )
                    }
                }
            }

            // Post-Iftar Dua & Reflection Prompt
            val savedNote = ramadanState.reflections[selectedDay]
            Surface(
                onClick = { showReflectionDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = if (isPostIftarWindow || schedule.isRamadan) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    1.dp,
                    if (isPostIftarWindow) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_iftar_reflection_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.ramadan_post_iftar_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (!savedNote.isNullOrBlank()) {
                                    "Day $selectedDay Reflection: \"$savedNote\""
                                } else if (isPostIftarWindow) {
                                    "Maghrib has entered — recite the Sunnah Iftar Dua & log a brief reflection."
                                } else {
                                    "Recite the Iftar Dua & record a brief gratitude note for Day $selectedDay."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (savedNote.isNullOrBlank()) "Reflect" else "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showSuhoorDialog) {
        SuhoorAlarmDialog(
            schedule = schedule,
            settings = settings,
            initial = ramadanState.suhoorAlarm,
            onDismiss = { showSuhoorDialog = false },
            onSave = { updated ->
                if (updated.enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onUpdateSuhoorAlarm(updated)
                showSuhoorDialog = false
            }
        )
    }

    if (showReflectionDialog) {
        PostIftarReflectionDialog(
            ramadanState = ramadanState,
            initialDay = selectedDay,
            onDismiss = { showReflectionDialog = false },
            onSave = { day, note, markFasted, eveningReminder ->
                selectedDay = day
                onSaveReflection(day, note)
                onSetDayFasted(day, markFasted)
                onUpdatePostIftarPromptEnabled(eveningReminder)
                showReflectionDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuhoorAlarmDialog(
    schedule: PrayerDaySchedule,
    settings: UserSettings,
    initial: SuhoorAlarmSettings,
    onDismiss: () -> Unit,
    onSave: (SuhoorAlarmSettings) -> Unit
) {
    val context = LocalContext.current
    val previewer = remember(context) { NotificationSoundPreviewer(context) }
    DisposableEffect(Unit) {
        onDispose { previewer.stop() }
    }

    var enabled by remember { mutableStateOf(initial.enabled) }
    var mode by remember { mutableStateOf(initial.mode) }
    var minutesBefore by remember { mutableIntStateOf(initial.minutesBeforeSehri) }
    val parsedCustom = remember(initial.customTime24) {
        runCatching { LocalTime.parse(initial.customTime24) }.getOrElse { LocalTime.of(4, 15) }
    }
    var customHour by remember { mutableIntStateOf(parsedCustom.hour) }
    var customMinute by remember { mutableIntStateOf(parsedCustom.minute) }
    var selectedSound by remember { mutableStateOf(initial.sound) }

    val draft = SuhoorAlarmSettings(
        enabled = enabled,
        mode = mode,
        minutesBeforeSehri = minutesBefore,
        customTime24 = String.format(Locale.US, "%02d:%02d", customHour, customMinute),
        sound = selectedSound
    )
    val resolvedTime24 = SuhoorTimeCalculator.resolveSuhoorTime24(schedule.imsak24, draft)
    val resolvedFormatted = TimeFormatters.formatTime(resolvedTime24, settings.use24HourFormat)
    val sehriFormatted = TimeFormatters.formatTime(schedule.imsak24, settings.use24HourFormat)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.ramadan_suhoor_alarm_configure),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Suhoor Alarm", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Sehri ends today at $sehriFormatted",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        modifier = Modifier.testTag("suhoor_dialog_enable_switch")
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Wake-Up Time", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = resolvedFormatted,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MonoClockFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text("Schedule Mode", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == SuhoorAlarmMode.BEFORE_SEHRI,
                        onClick = { mode = SuhoorAlarmMode.BEFORE_SEHRI },
                        label = { Text("Before Sehri") },
                        modifier = Modifier.testTag("suhoor_mode_before_sehri")
                    )
                    FilterChip(
                        selected = mode == SuhoorAlarmMode.CUSTOM_TIME,
                        onClick = { mode = SuhoorAlarmMode.CUSTOM_TIME },
                        label = { Text("Custom Time") },
                        modifier = Modifier.testTag("suhoor_mode_custom_time")
                    )
                }

                if (mode == SuhoorAlarmMode.BEFORE_SEHRI) {
                    Text("Minutes before Sehri ends", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15, 30, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = minutesBefore == mins,
                                onClick = { minutesBefore = mins },
                                label = { Text("${mins}m") },
                                modifier = Modifier.testTag("suhoor_offset_${mins}m")
                            )
                        }
                    }
                } else {
                    Text("Set Custom Wake-Up Time", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            OutlinedButton(onClick = { customHour = (customHour + 1) % 24 }) { Text("+Hr") }
                            Text(
                                text = String.format(Locale.US, "%02d", customHour),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoClockFamily),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            OutlinedButton(onClick = { customHour = (customHour + 23) % 24 }) { Text("-Hr") }
                        }
                        Text(":", style = MaterialTheme.typography.headlineMedium)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            OutlinedButton(onClick = { customMinute = (customMinute + 5) % 60 }) { Text("+5m") }
                            Text(
                                text = String.format(Locale.US, "%02d", customMinute),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoClockFamily),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            OutlinedButton(onClick = { customMinute = (customMinute + 55) % 60 }) { Text("-5m") }
                        }
                    }
                }

                Text("Alarm Sound", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrayerNotificationSound.entries.forEach { sound ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedSound = sound
                                    previewer.playPreview(sound)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (selectedSound == sound) Icons.Filled.Check else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (selectedSound == sound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(sound.displayName, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (sound != PrayerNotificationSound.SILENT) {
                                IconButton(
                                    onClick = { previewer.playPreview(sound) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VolumeUp,
                                        contentDescription = "Preview ${sound.displayName}",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier.testTag("suhoor_dialog_save_button")
            ) {
                Text("Save Alarm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PostIftarReflectionDialog(
    ramadanState: RamadanCompanionState,
    initialDay: Int,
    onDismiss: () -> Unit,
    onSave: (day: Int, note: String, markFasted: Boolean, eveningReminder: Boolean) -> Unit
) {
    var day by remember { mutableIntStateOf(initialDay.coerceIn(1, 30)) }
    var noteText by remember(day) { mutableStateOf(ramadanState.reflections[day].orEmpty()) }
    var markFasted by remember(day) {
        mutableStateOf(ramadanState.fastedDays.contains(day) || ramadanState.reflections[day].isNullOrBlank())
    }
    var eveningReminder by remember { mutableStateOf(ramadanState.postIftarPromptEnabled) }

    val promptQuestion = reflectionPrompts[(day - 1) % reflectionPrompts.size]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Post-Iftar Dua & Reflection",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Sunnah Iftar Dua Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Sunnah Dua Upon Breaking Fast",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ArabicAmiriFamily,
                                lineHeight = 32.sp
                            ),
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Dhahaba al-zama'u wabtallatil-'uruqu, wa thabata al-ajru in sha'Allah",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = "\"The thirst has gone, the veins are quenched, and the reward is confirmed, if Allah wills.\" (Abu Dawud 2357)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Ramadan Day selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ramadan Day", style = MaterialTheme.typography.labelLarge)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (day > 1) day -= 1 },
                            enabled = day > 1
                        ) { Text("-") }
                        Text(
                            text = "Day $day",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoClockFamily)
                        )
                        OutlinedButton(
                            onClick = { if (day < 30) day += 1 },
                            enabled = day < 30
                        ) { Text("+") }
                    }
                }

                Text(
                    text = promptQuestion,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Brief gratitude or dua reflection") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_iftar_reflection_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { markFasted = !markFasted },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = markFasted,
                        onCheckedChange = { markFasted = it }
                    )
                    Text("Mark Day $day as Fasted", style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { eveningReminder = !eveningReminder },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = eveningReminder,
                        onCheckedChange = { eveningReminder = it }
                    )
                    Text(
                        text = "Send gentle post-Iftar prompt (15m after Maghrib)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(day, noteText, markFasted, eveningReminder) },
                modifier = Modifier.testTag("save_iftar_reflection_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
