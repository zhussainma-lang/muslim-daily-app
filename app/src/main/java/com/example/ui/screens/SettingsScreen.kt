package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.CalculationMethod
import com.example.domain.model.Madhhab
import com.example.domain.model.PrayerName
import com.example.domain.model.PrayerNotificationSound
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserSettings
import com.example.notifications.NotificationConstants
import com.example.notifications.NotificationSoundPreviewer
import com.example.ui.theme.ArabicAmiriFamily
import com.example.ui.theme.DisplayCinzelFamily
import com.example.ui.theme.MonoClockFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    subscriptionStatus: SubscriptionStatus,
    userEmail: String? = null,
    userDisplayName: String? = null,
    onBack: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSignOut: () -> Unit = {},
    onThemeChange: (ThemeMode) -> Unit,
    onMethodChange: (Int) -> Unit,
    onMadhhabChange: (Int) -> Unit,
    on24HourChange: (Boolean) -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onDefaultSoundChange: (PrayerNotificationSound, Boolean) -> Unit,
    onTogglePrayerNotification: (PrayerName, Boolean) -> Unit,
    onPrayerPreReminderChange: (PrayerName, Int) -> Unit,
    onPrayerSoundChange: (PrayerName, PrayerNotificationSound) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showMethodDialog by remember { mutableStateOf(false) }
    var notifPermissionDenied by remember { mutableStateOf(false) }
    var soundPickerTarget by remember { mutableStateOf<PrayerName?>(null) }
    var showDefaultSoundPicker by remember { mutableStateOf(false) }
    var customIntervalPrayer by remember { mutableStateOf<PrayerName?>(null) }

    val soundPreviewer = remember(context) { NotificationSoundPreviewer(context) }
    DisposableEffect(Unit) {
        onDispose { soundPreviewer.stop() }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notifPermissionDenied = false
            onNotificationsEnabledChange(true)
        } else {
            notifPermissionDenied = true
            onNotificationsEnabledChange(false)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Signed-In Account & Subscription Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSubscription() }
                                .testTag("settings_subscription_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column {
                                    Text(
                                        text = when {
                                            subscriptionStatus.isRechargeReminderDue ->
                                                "${subscriptionStatus.activePlan.title} • ${subscriptionStatus.paidDaysRemaining} Day(s) Left (Recharge)"
                                            subscriptionStatus.hasActivePaidSubscription ->
                                                "${subscriptionStatus.activePlan.title} • ${subscriptionStatus.paidDaysRemaining} Day(s) Remaining"
                                            subscriptionStatus.isInFreeTrial ->
                                                "3-Day Free Trial • ${subscriptionStatus.trialDaysRemaining} Day(s) Left"
                                            subscriptionStatus.isFreeContinuationAfterTrial ->
                                                "Free Access Active (Pre-Production)"
                                            else ->
                                                "Payment Mode • First 3 Days Free"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (subscriptionStatus.isRechargeReminderDue) {
                                            "Ending within 7 days — tap to recharge (${subscriptionStatus.activePlan.priceLabel})"
                                        } else {
                                            "Monthly ₹29 (30d) • Yearly ₹299 (365d) • ${subscriptionStatus.selectedPaymentOption.title}"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Manage subscription",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                        )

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
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Google Account",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (!userEmail.isNullOrBlank()) {
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("settings_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }

            // Appearance Section
            item {
                SettingsSectionCard(title = stringResource(R.string.appearance_section)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onThemeChange(mode) }
                                    .padding(vertical = 4.dp)
                                    .testTag("theme_mode_${mode.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onThemeChange(mode) }
                                )
                                Text(text = mode.label, style = MaterialTheme.typography.bodyLarge)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.time_format_24h),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Switch(
                                checked = settings.use24HourFormat,
                                onCheckedChange = on24HourChange,
                                modifier = Modifier.testTag("time_format_24h_switch")
                            )
                        }
                    }
                }
            }

            // Calculation Section
            item {
                val activeMethod = CalculationMethod.fromId(settings.calculationMethodId)
                SettingsSectionCard(title = stringResource(R.string.calculation_section)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMethodDialog = true }
                                .padding(vertical = 6.dp)
                                .testTag("calculation_method_picker"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Calculation Method",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = activeMethod.displayName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = activeMethod.regionHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Select calculation method")
                        }

                        Text(
                            text = "Asr Juristic Method (Madhhab)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Madhhab.entries.forEach { madhhab ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMadhhabChange(madhhab.schoolId) }
                                    .padding(vertical = 4.dp)
                                    .testTag("madhhab_${madhhab.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = settings.madhhabId == madhhab.schoolId,
                                    onClick = { onMadhhabChange(madhhab.schoolId) }
                                )
                                Column {
                                    Text(text = madhhab.displayName, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = madhhab.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Notifications Section
            item {
                SettingsSectionCard(title = stringResource(R.string.notifications_section)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.enable_notifications),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "Customize notification sounds & intervals per prayer",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.notificationsEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (!wantEnable) {
                                        onNotificationsEnabledChange(false)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            onNotificationsEnabledChange(true)
                                        } else {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        onNotificationsEnabledChange(true)
                                    }
                                },
                                modifier = Modifier.testTag("notifications_master_switch")
                            )
                        }

                        if (notifPermissionDenied) {
                            Text(
                                text = "Notification permission was denied. Enable notifications in Android Settings to receive Adhan alerts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (settings.notificationsEnabled) {
                            // Default sound picker + Test alert
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showDefaultSoundPicker = true }
                                    .testTag("default_notification_sound_picker")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MusicNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = stringResource(R.string.notification_sound_label),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = settings.defaultNotificationSound.displayName,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(
                                            onClick = {
                                                soundPreviewer.playPreview(settings.defaultNotificationSound)
                                                NotificationConstants.showTestNotification(
                                                    context,
                                                    settings.defaultNotificationSound
                                                )
                                            },
                                            modifier = Modifier.testTag("test_notification_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Test")
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f))

                            Text(
                                text = stringResource(R.string.per_prayer_alerts_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrayerName.entries.filter { it.isFard }.forEach { prayer ->
                                    val config = settings.alertConfigFor(prayer)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (config.enabled) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("prayer_config_card_${prayer.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = prayer.displayName,
                                                            style = MaterialTheme.typography.titleMedium
                                                        )
                                                        Text(
                                                            text = prayer.arabicName,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontFamily = ArabicAmiriFamily
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    val statusSummary = if (!config.enabled) {
                                                        "Notifications muted"
                                                    } else if (config.preReminderMinutes > 0) {
                                                        "${config.preReminderMinutes} min before & at Adhan • ${config.sound.displayName}"
                                                    } else {
                                                        "At Adhan time • ${config.sound.displayName}"
                                                    }
                                                    Text(
                                                        text = statusSummary,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (config.enabled) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                                Switch(
                                                    checked = config.enabled,
                                                    onCheckedChange = { enabled ->
                                                        onTogglePrayerNotification(prayer, enabled)
                                                    },
                                                    modifier = Modifier.testTag("prayer_notif_switch_${prayer.name.lowercase()}")
                                                )
                                            }

                                            if (config.enabled) {
                                                Text(
                                                    text = "Pre-prayer reminder before ${prayer.displayName}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    listOf(0, 5, 10, 15, 20, 30).forEach { mins ->
                                                        FilterChip(
                                                            selected = config.preReminderMinutes == mins,
                                                            onClick = { onPrayerPreReminderChange(prayer, mins) },
                                                            label = {
                                                                Text(if (mins == 0) "Off" else "${mins}m")
                                                            },
                                                            modifier = Modifier.testTag(
                                                                "prayer_${prayer.name.lowercase()}_interval_${mins}"
                                                            )
                                                        )
                                                    }
                                                    val isCustomVal = config.preReminderMinutes !in listOf(0, 5, 10, 15, 20, 30)
                                                    FilterChip(
                                                        selected = isCustomVal,
                                                        onClick = { customIntervalPrayer = prayer },
                                                        label = {
                                                            Text(
                                                                if (isCustomVal) "${config.preReminderMinutes}m" else "Custom"
                                                            )
                                                        },
                                                        modifier = Modifier.testTag(
                                                            "prayer_${prayer.name.lowercase()}_interval_custom"
                                                        )
                                                    )
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Sound: ${config.sound.displayName}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    TextButton(
                                                        onClick = { soundPickerTarget = prayer },
                                                        modifier = Modifier.testTag("prayer_sound_button_${prayer.name.lowercase()}")
                                                    ) {
                                                        Text("Change Sound")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // About Medical2Wellness Section
            item {
                SettingsSectionCard(title = stringResource(R.string.about_title)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("about_medical2wellness_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_medical2wellness_logo),
                                    contentDescription = "Medical2Wellness Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Version ${BuildConfig.VERSION_NAME} • Spiritual & Daily Prayer Companion",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Business,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.about_org_name),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.about_org_location),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Mail: ${stringResource(R.string.about_suggestion_email)}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Web: ${stringResource(R.string.about_org_mail)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val webIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://medicalwellness.co.in")
                                    )
                                    runCatching { context.startActivity(webIntent) }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Visit Website")
                            }
                            Button(
                                onClick = {
                                    val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:medical2wellness@gmail.com")
                                        putExtra(Intent.EXTRA_SUBJECT, "Muslim Daily App Suggestion")
                                    }
                                    runCatching { context.startActivity(mailIntent) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("about_send_suggestion_button")
                            ) {
                                Text("Send Suggestion")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showMethodDialog) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            title = { Text("Calculation Method") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(CalculationMethod.entries) { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMethodChange(method.id)
                                    showMethodDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(
                                selected = settings.calculationMethodId == method.id,
                                onClick = {
                                    onMethodChange(method.id)
                                    showMethodDialog = false
                                }
                            )
                            Column {
                                Text(text = method.displayName, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = method.regionHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMethodDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showDefaultSoundPicker) {
        NotificationSoundPickerDialog(
            title = "Default Notification Sound",
            selectedSound = settings.defaultNotificationSound,
            onPreview = { soundPreviewer.playPreview(it) },
            onSelect = { sound ->
                soundPreviewer.stop()
                onDefaultSoundChange(sound, true)
                showDefaultSoundPicker = false
            },
            onDismiss = {
                soundPreviewer.stop()
                showDefaultSoundPicker = false
            }
        )
    }

    soundPickerTarget?.let { targetPrayer ->
        val currentSound = settings.alertConfigFor(targetPrayer).sound
        NotificationSoundPickerDialog(
            title = "${targetPrayer.displayName} Sound",
            selectedSound = currentSound,
            onPreview = { soundPreviewer.playPreview(it) },
            onSelect = { sound ->
                soundPreviewer.stop()
                onPrayerSoundChange(targetPrayer, sound)
                soundPickerTarget = null
            },
            onDismiss = {
                soundPreviewer.stop()
                soundPickerTarget = null
            }
        )
    }

    customIntervalPrayer?.let { targetPrayer ->
        val initialMinutes = settings.alertConfigFor(targetPrayer).preReminderMinutes
        CustomIntervalDialog(
            prayerName = targetPrayer.displayName,
            initialMinutes = initialMinutes,
            onConfirm = { mins ->
                onPrayerPreReminderChange(targetPrayer, mins)
                customIntervalPrayer = null
            },
            onDismiss = { customIntervalPrayer = null }
        )
    }
}

@Composable
private fun NotificationSoundPickerDialog(
    title: String,
    selectedSound: PrayerNotificationSound,
    onPreview: (PrayerNotificationSound) -> Unit,
    onSelect: (PrayerNotificationSound) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrayerNotificationSound.entries.forEach { sound ->
                    val isSelected = selectedSound == sound
                    Surface(
                        onClick = { onSelect(sound) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sound_option_${sound.key}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.Check else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(sound.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = sound.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (sound != PrayerNotificationSound.SILENT) {
                                IconButton(onClick = { onPreview(sound) }) {
                                    Icon(
                                        imageVector = Icons.Filled.VolumeUp,
                                        contentDescription = "Preview ${sound.displayName}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun CustomIntervalDialog(
    prayerName: String,
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var minutes by remember { mutableIntStateOf(initialMinutes.coerceIn(0, 60)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Reminder Before $prayerName",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (minutes == 0) "At Adhan time only" else "$minutes minutes before $prayerName",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoClockFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { minutes = (minutes - 5).coerceAtLeast(0) },
                        enabled = minutes > 0
                    ) { Text("-5") }
                    OutlinedButton(
                        onClick = { minutes = (minutes - 1).coerceAtLeast(0) },
                        enabled = minutes > 0
                    ) { Text("-1") }
                    OutlinedButton(
                        onClick = { minutes = (minutes + 1).coerceAtMost(60) },
                        enabled = minutes < 60
                    ) { Text("+1") }
                    OutlinedButton(
                        onClick = { minutes = (minutes + 5).coerceAtMost(60) },
                        enabled = minutes < 60
                    ) { Text("+5") }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(minutes) },
                modifier = Modifier.testTag("custom_interval_save_button")
            ) {
                Text("Apply")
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
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayCinzelFamily),
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
