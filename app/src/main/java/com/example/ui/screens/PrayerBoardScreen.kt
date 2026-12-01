package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CalculationMethod
import com.example.domain.model.DailyInsight
import com.example.domain.model.Madhhab
import com.example.domain.model.NextPrayerCountdown
import com.example.domain.model.PrayerDaySchedule
import com.example.domain.model.PrayerEntry
import com.example.domain.model.PrayerName
import com.example.domain.model.RamadanCompanionState
import com.example.domain.model.SuhoorAlarmSettings
import com.example.domain.model.UserSettings
import com.example.ui.theme.ArabicAmiriFamily
import com.example.ui.theme.DisplayCinzelFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMidnight
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MonoClockFamily
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldSoft
import com.example.ui.util.TimeFormatters

@Composable
fun PrayerBoardScreen(
    boardState: com.example.ui.viewmodel.BoardUiState,
    settings: UserSettings,
    ramadanState: RamadanCompanionState,
    openReflectionInitially: Boolean = false,
    onConsumeOpenReflection: () -> Unit = {},
    onRefreshClick: () -> Unit,
    onOpenLocationPicker: () -> Unit,
    onTogglePrayerNotification: (PrayerName, Boolean) -> Unit,
    onToggleRamadanDayFasted: (Int) -> Unit,
    onSetRamadanDayFasted: (Int, Boolean) -> Unit,
    onSaveRamadanReflection: (Int, String) -> Unit,
    onUpdatePostIftarPromptEnabled: (Boolean) -> Unit,
    onUpdateSuhoorAlarm: (SuhoorAlarmSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val schedule = boardState.schedule

    if (boardState.isLoading && schedule == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (schedule != null) {
                                HeroCountdownCard(
                                    schedule = schedule,
                                    countdown = boardState.countdown,
                                    use24h = settings.use24HourFormat,
                                    isOfflineOrCached = boardState.isOfflineOrCached,
                                    onRefreshClick = onRefreshClick,
                                    onLocationClick = onOpenLocationPicker
                                )
                                FastingTimingRow(
                                    imsak24 = schedule.imsak24,
                                    maghrib24 = schedule.maghrib24,
                                    use24h = settings.use24HourFormat
                                )
                                RamadanCompanionCard(
                                    schedule = schedule,
                                    settings = settings,
                                    ramadanState = ramadanState,
                                    openReflectionInitially = openReflectionInitially,
                                    onConsumeOpenReflection = onConsumeOpenReflection,
                                    onToggleDayFasted = onToggleRamadanDayFasted,
                                    onSetDayFasted = onSetRamadanDayFasted,
                                    onSaveReflection = onSaveRamadanReflection,
                                    onUpdatePostIftarPromptEnabled = onUpdatePostIftarPromptEnabled,
                                    onUpdateSuhoorAlarm = onUpdateSuhoorAlarm
                                )
                            }
                            boardState.dailyInsight?.let { insight ->
                                DailyInsightCard(insight = insight)
                            }
                        }

                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (schedule != null && schedule.isRamadan) {
                                RamadanCompactBanner()
                            }
                            PrayerScheduleSection(
                                entries = boardState.prayerEntries,
                                settings = settings,
                                onTogglePrayerNotification = onTogglePrayerNotification
                            )
                        }
                    }
                }
            } else {
                if (schedule != null) {
                    item {
                        HeroCountdownCard(
                            schedule = schedule,
                            countdown = boardState.countdown,
                            use24h = settings.use24HourFormat,
                            isOfflineOrCached = boardState.isOfflineOrCached,
                            onRefreshClick = onRefreshClick,
                            onLocationClick = onOpenLocationPicker
                        )
                    }

                    if (schedule.isRamadan) {
                        item { RamadanCompactBanner() }
                    }

                    item {
                        FastingTimingRow(
                            imsak24 = schedule.imsak24,
                            maghrib24 = schedule.maghrib24,
                            use24h = settings.use24HourFormat
                        )
                    }

                    item {
                        RamadanCompanionCard(
                            schedule = schedule,
                            settings = settings,
                            ramadanState = ramadanState,
                            openReflectionInitially = openReflectionInitially,
                            onConsumeOpenReflection = onConsumeOpenReflection,
                            onToggleDayFasted = onToggleRamadanDayFasted,
                            onSetDayFasted = onSetRamadanDayFasted,
                            onSaveReflection = onSaveRamadanReflection,
                            onUpdatePostIftarPromptEnabled = onUpdatePostIftarPromptEnabled,
                            onUpdateSuhoorAlarm = onUpdateSuhoorAlarm
                        )
                    }

                    item {
                        PrayerScheduleSection(
                            entries = boardState.prayerEntries,
                            settings = settings,
                            onTogglePrayerNotification = onTogglePrayerNotification
                        )
                    }
                }

                boardState.dailyInsight?.let { insight ->
                    item {
                        DailyInsightCard(insight = insight)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroCountdownCard(
    schedule: PrayerDaySchedule,
    countdown: NextPrayerCountdown?,
    use24h: Boolean,
    isOfflineOrCached: Boolean,
    onRefreshClick: () -> Unit,
    onLocationClick: () -> Unit
) {
    val progressAnim by animateFloatAsState(
        targetValue = countdown?.progressFraction ?: 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "countdown_progress"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_countdown_card"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, WarmGold.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_mosque_board),
                contentDescription = "Atmospheric mosque arch twilight backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                EmeraldMidnight.copy(alpha = 0.80f),
                                EmeraldDeep.copy(alpha = 0.72f),
                                EmeraldMidnight.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = schedule.hijriFormatted,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DisplayCinzelFamily,
                                color = WarmGoldSoft
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = schedule.gregorianReadable,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = IvoryText.copy(alpha = 0.78f)
                            )
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedVisibility(visible = isOfflineOrCached) {
                            Surface(
                                color = WarmGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, WarmGold.copy(alpha = 0.5f)),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudOff,
                                        contentDescription = "Offline cached data",
                                        tint = WarmGoldSoft,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.offline_cached_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmGoldSoft
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onRefreshClick,
                            modifier = Modifier.testTag("refresh_board_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh prayer times",
                                tint = WarmGoldSoft
                            )
                        }
                    }
                }

                if (countdown != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.next_prayer_label),
                            style = MaterialTheme.typography.labelMedium.copy(
                                letterSpacing = 2.sp,
                                color = WarmGold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = countdown.nextPrayer.displayName,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    color = IvoryText
                                )
                            )
                            Text(
                                text = countdown.nextPrayer.arabicName,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = ArabicAmiriFamily,
                                    color = WarmGoldSoft
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = TimeFormatters.formatCountdown(countdown.remainingSeconds),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = MonoClockFamily,
                                color = WarmGoldSoft
                            ),
                            modifier = Modifier.testTag("countdown_timer_text")
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        val targetFormatted = TimeFormatters.formatTime(countdown.targetTime24, use24h)
                        Text(
                            text = if (countdown.isTomorrow) "Tomorrow at $targetFormatted" else "Adhan at $targetFormatted",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = IvoryText.copy(alpha = 0.85f)
                            )
                        )
                    }

                    LinearProgressIndicator(
                        progress = { progressAnim },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = WarmGold,
                        trackColor = IvoryText.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round
                    )
                }

                Surface(
                    onClick = onLocationClick,
                    color = IvoryText.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("board_location_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = schedule.locationLabel,
                            style = MaterialTheme.typography.labelLarge.copy(color = IvoryText),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium.copy(color = WarmGoldSoft)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RamadanCompactBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Bedtime,
                contentDescription = "Ramadan Crescent",
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ramadan_mubarak_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayCinzelFamily),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.ramadan_mubarak_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun FastingTimingRow(
    imsak24: String,
    maghrib24: String,
    use24h: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FastingPillCard(
            label = stringResource(R.string.sehri_ends),
            timeFormatted = TimeFormatters.formatTime(imsak24, use24h),
            icon = Icons.Filled.WbTwilight,
            modifier = Modifier
                .weight(1f)
                .testTag("sehri_card")
        )
        FastingPillCard(
            label = stringResource(R.string.iftar_starts),
            timeFormatted = TimeFormatters.formatTime(maghrib24, use24h),
            icon = Icons.Filled.Bedtime,
            modifier = Modifier
                .weight(1f)
                .testTag("iftar_card")
        )
    }
}

@Composable
private fun FastingPillCard(
    label: String,
    timeFormatted: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = timeFormatted,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoClockFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun PrayerScheduleSection(
    entries: List<PrayerEntry>,
    settings: UserSettings,
    onTogglePrayerNotification: (PrayerName, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.todays_schedule),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily),
                color = MaterialTheme.colorScheme.onBackground
            )
            val methodLabel = CalculationMethod.fromId(settings.calculationMethodId).name
            val madhhabLabel = if (settings.madhhabId == Madhhab.HANAFI.schoolId) "Hanafi" else "Standard"
            Text(
                text = "$methodLabel • $madhhabLabel",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        entries.forEach { entry ->
            val alertConfig = settings.alertConfigFor(entry.name)
            PrayerScheduleRow(
                entry = entry,
                formattedTime = TimeFormatters.formatTime(entry.time24, settings.use24HourFormat),
                notifActive = settings.notificationsEnabled && entry.name.isFard && alertConfig.enabled,
                preReminderMinutes = if (settings.notificationsEnabled && alertConfig.enabled) alertConfig.preReminderMinutes else 0,
                onToggleNotif = if (entry.name.isFard) {
                    { onTogglePrayerNotification(entry.name, !alertConfig.enabled) }
                } else null
            )
        }
    }
}

@Composable
private fun PrayerScheduleRow(
    entry: PrayerEntry,
    formattedTime: String,
    notifActive: Boolean,
    preReminderMinutes: Int,
    onToggleNotif: (() -> Unit)?
) {
    val isNext = entry.isNext
    val containerColor = if (isNext) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderStroke = if (isNext) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_row_${entry.name.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = borderStroke
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = when (entry.name) {
                        PrayerName.FAJR, PrayerName.ISHA -> Icons.Filled.Bedtime
                        PrayerName.SUNRISE -> Icons.Filled.WbTwilight
                        else -> Icons.Filled.WbSunny
                    },
                    contentDescription = entry.name.displayName,
                    tint = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entry.name.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = entry.name.arabicName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = ArabicAmiriFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isNext) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "NEXT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (preReminderMinutes > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "-${preReminderMinutes}m",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoClockFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoClockFamily,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                if (entry.name.isFard && onToggleNotif != null) {
                    IconButton(
                        onClick = onToggleNotif,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (notifActive) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsOff,
                            contentDescription = if (notifActive) "Prayer notification enabled" else "Prayer notification muted",
                            tint = if (notifActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyInsightCard(insight: DailyInsight) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_insight_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.daily_insight),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayCinzelFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                AssistChip(
                    onClick = {
                        val shareText = "${insight.arabicText}\n\n\"${insight.englishTranslation}\"\n— ${insight.reference}\n\nShared via Muslim Daily"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Daily Insight"))
                    },
                    label = { Text(stringResource(R.string.share_insight)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Daily Spiritual Insight",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("share_insight_button")
                )
            }

            Text(
                text = insight.arabicText,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = ArabicAmiriFamily,
                    lineHeight = 38.sp
                ),
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "\"${insight.englishTranslation}\"",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = insight.reference,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = insight.reflectionNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
