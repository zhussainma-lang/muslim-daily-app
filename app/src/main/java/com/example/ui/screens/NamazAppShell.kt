package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.theme.DisplayCinzelFamily
import com.example.ui.viewmodel.AccountUiState
import com.example.ui.viewmodel.MainViewModel

object NavRoutes {
    const val ROUTE_BOARD = "board"
    const val ROUTE_CALENDAR = "calendar"
    const val ROUTE_QIBLA = "qibla"
    const val ROUTE_WORSHIP = "worship"
    const val ROUTE_MOSQUES = "mosques"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_SUBSCRIPTION = "subscription"
}

private data class TopTabItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topTabs = listOf(
    TopTabItem(NavRoutes.ROUTE_BOARD, R.string.nav_board, Icons.Filled.Home, Icons.Outlined.Home),
    TopTabItem(NavRoutes.ROUTE_CALENDAR, R.string.nav_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    TopTabItem(NavRoutes.ROUTE_QIBLA, R.string.nav_qibla, Icons.Filled.Explore, Icons.Outlined.Explore),
    TopTabItem(NavRoutes.ROUTE_WORSHIP, R.string.nav_worship, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    TopTabItem(NavRoutes.ROUTE_MOSQUES, R.string.nav_mosques, Icons.Filled.Mosque, Icons.Outlined.Mosque)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NamazAppShell(
    viewModel: MainViewModel,
    userEmail: String? = null,
    userDisplayName: String? = null,
    onSignOut: () -> Unit = {},
    openIftarReflectionInitially: Boolean = false,
    onConsumeOpenIftarReflection: () -> Unit = {}
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val subscriptionStatus by viewModel.subscriptionStatus.collectAsStateWithLifecycle()
    val playBillingState by viewModel.playBillingState.collectAsStateWithLifecycle()
    val accountActionError by viewModel.accountActionError.collectAsStateWithLifecycle()

    when (val state = accountState) {
        AccountUiState.Loading -> {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Verifying your 3-day free trial & account...",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            return
        }

        is AccountUiState.Error -> {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 420.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Account Verification Issue",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DisplayCinzelFamily)
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { viewModel.ensureCloudAccount() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Retry Sync")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sign Out")
                        }
                    }
                }
            }
            return
        }

        is AccountUiState.Ready -> {
            if (state.account != null && !subscriptionStatus.hasActiveAccess) {
                // 3-Day Free Trial has expired and subscriptionActive == false -> Enforce Paywall Charge Gate
                SubscriptionScreen(
                    subscriptionStatus = subscriptionStatus,
                    billingState = playBillingState,
                    isPaywallLocked = true,
                    userEmail = userEmail,
                    actionErrorMessage = accountActionError,
                    onBack = {},
                    onSubscribe = { activity, plan, option ->
                        viewModel.subscribeOrPay(activity, plan, option)
                    },
                    onPaymentOptionSelected = { option ->
                        viewModel.selectPaymentOption(option)
                    },
                    onRestorePurchases = { viewModel.restorePurchases() },
                    onCancelPreview = { viewModel.cancelSubscriptionPreview() },
                    onSignOut = onSignOut
                )
                return
            }
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isFullScreenSubRoute = currentDestination?.route in setOf(
        NavRoutes.ROUTE_SETTINGS,
        NavRoutes.ROUTE_SUBSCRIPTION
    )

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val ramadanState by viewModel.ramadanState.collectAsStateWithLifecycle()
    val boardState by viewModel.boardState.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarState.collectAsStateWithLifecycle()
    val qiblaState by viewModel.qiblaState.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val tasbeehPresets by viewModel.tasbeehPresets.collectAsStateWithLifecycle()
    val imageStudioState by viewModel.imageStudioState.collectAsStateWithLifecycle()
    val musicStudioState by viewModel.musicStudioState.collectAsStateWithLifecycle()
    val mosquesState by viewModel.mosquesState.collectAsStateWithLifecycle()
    val locationSearchState by viewModel.locationSearchState.collectAsStateWithLifecycle()

    var showLocationSheet by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                if (!isFullScreenSubRoute) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayCinzelFamily),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            Surface(
                                onClick = { navController.navigate(NavRoutes.ROUTE_SUBSCRIPTION) },
                                shape = MaterialTheme.shapes.small,
                                color = if (subscriptionStatus.isSubscriptionPaid) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                },
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("topbar_pro_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = "Muslim Daily Pro",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = when {
                                            subscriptionStatus.isSubscriptionPaid -> "PRO"
                                            subscriptionStatus.isInFreeTrial -> "TRIAL ${subscriptionStatus.trialDaysRemaining}D"
                                            else -> "UPGRADE"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Surface(
                                onClick = { showLocationSheet = true },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .padding(end = 2.dp)
                                    .widthIn(max = 130.dp)
                                    .testTag("topbar_location_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = "Change city",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = settings.cityName,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(
                                onClick = { navController.navigate(NavRoutes.ROUTE_SETTINGS) },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.settings_title)
                                )
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useRail && !isFullScreenSubRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !isFullScreenSubRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            topTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                val label = stringResource(tab.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.ROUTE_BOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(NavRoutes.ROUTE_BOARD) {
                        PrayerBoardScreen(
                            boardState = boardState,
                            settings = settings,
                            ramadanState = ramadanState,
                            openReflectionInitially = openIftarReflectionInitially,
                            onConsumeOpenReflection = onConsumeOpenIftarReflection,
                            onRefreshClick = {
                                viewModel.refreshPrayerSchedule(forceRefresh = true)
                                viewModel.refreshDailyInsight()
                            },
                            onOpenLocationPicker = { showLocationSheet = true },
                            onTogglePrayerNotification = { prayer, enabled ->
                                viewModel.togglePrayerNotification(prayer, enabled)
                            },
                            onToggleRamadanDayFasted = { day ->
                                viewModel.toggleRamadanDayFasted(day)
                            },
                            onSetRamadanDayFasted = { day, fasted ->
                                viewModel.setRamadanDayFasted(day, fasted)
                            },
                            onSaveRamadanReflection = { day, note ->
                                viewModel.saveRamadanReflection(day, note)
                            },
                            onUpdatePostIftarPromptEnabled = { enabled ->
                                viewModel.updatePostIftarPromptEnabled(enabled)
                            },
                            onUpdateSuhoorAlarm = { suhoor ->
                                viewModel.updateSuhoorAlarm(suhoor)
                            }
                        )
                    }

                    composable(NavRoutes.ROUTE_CALENDAR) {
                        HijriCalendarScreen(
                            calendarState = calendarState,
                            settings = settings,
                            onPrevMonth = { viewModel.changeCalendarMonth(-1) },
                            onNextMonth = { viewModel.changeCalendarMonth(1) },
                            onSelectDate = { viewModel.selectCalendarDate(it) }
                        )
                    }

                    composable(NavRoutes.ROUTE_QIBLA) {
                        QiblaCompassScreen(
                            qiblaState = qiblaState,
                            settings = settings,
                            onCalibrationChange = { viewModel.updateQiblaCalibrationOffset(it) }
                        )
                    }

                    composable(NavRoutes.ROUTE_WORSHIP) {
                        WorshipScreen(
                            surahs = surahs,
                            audioState = audioState,
                            tasbeehPresets = tasbeehPresets,
                            imageStudioState = imageStudioState,
                            musicStudioState = musicStudioState,
                            onPlaySurah = { viewModel.playSurah(it) },
                            onTogglePlayPause = { viewModel.toggleAudioPlayPause() },
                            onSeekAudio = { viewModel.seekAudio(it) },
                            onNextSurah = { viewModel.playNextSurah() },
                            onPrevSurah = { viewModel.playPreviousSurah() },
                            onIncrementTasbeeh = { viewModel.incrementTasbeeh(it) },
                            onResetTasbeeh = { viewModel.resetTasbeeh(it) },
                            onUpdateTasbeehTarget = { id, target -> viewModel.updateTasbeehTarget(id, target) },
                            onAddCustomDhikr = { a, t, m, target -> viewModel.addCustomDhikr(a, t, m, target) },
                            onDeleteCustomDhikr = { viewModel.deleteCustomDhikr(it) },
                            onGenerateImage = { viewModel.generateIslamicArt(it) },
                            onEditImage = { bmp, prompt -> viewModel.editIslamicArt(bmp, prompt) },
                            onGenerateMusic = { prompt, option -> viewModel.generateSoundscape(prompt, option) },
                            onPlayGeneratedTrack = { viewModel.playGeneratedTrack(it) }
                        )
                    }

                    composable(NavRoutes.ROUTE_MOSQUES) {
                        NearbyMosquesScreen(
                            mosquesState = mosquesState,
                            settings = settings,
                            onRefresh = { viewModel.refreshNearbyMosques() },
                            onRadiusChange = { viewModel.setMosqueRadius(it) }
                        )
                    }

                    composable(NavRoutes.ROUTE_SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            subscriptionStatus = subscriptionStatus,
                            userEmail = userEmail,
                            userDisplayName = userDisplayName,
                            onBack = { navController.popBackStack() },
                            onOpenSubscription = { navController.navigate(NavRoutes.ROUTE_SUBSCRIPTION) },
                            onSignOut = onSignOut,
                            onThemeChange = { viewModel.updateThemeMode(it) },
                            onMethodChange = { viewModel.updateCalculationMethod(it) },
                            onMadhhabChange = { viewModel.updateMadhhab(it) },
                            on24HourChange = { viewModel.update24HourFormat(it) },
                            onNotificationsEnabledChange = { viewModel.updateNotificationsEnabled(it) },
                            onDefaultSoundChange = { sound, applyToAll ->
                                viewModel.updateDefaultNotificationSound(sound, applyToAll)
                            },
                            onTogglePrayerNotification = { prayer, enabled ->
                                viewModel.togglePrayerNotification(prayer, enabled)
                            },
                            onPrayerPreReminderChange = { prayer, mins ->
                                viewModel.updatePrayerPreReminderMinutes(prayer, mins)
                            },
                            onPrayerSoundChange = { prayer, sound ->
                                viewModel.updatePrayerSound(prayer, sound)
                            }
                        )
                    }

                    composable(NavRoutes.ROUTE_SUBSCRIPTION) {
                        SubscriptionScreen(
                            subscriptionStatus = subscriptionStatus,
                            billingState = playBillingState,
                            isPaywallLocked = false,
                            userEmail = userEmail,
                            actionErrorMessage = accountActionError,
                            onBack = { navController.popBackStack() },
                            onSubscribe = { activity, plan, option ->
                                viewModel.subscribeOrPay(activity, plan, option)
                            },
                            onPaymentOptionSelected = { option ->
                                viewModel.selectPaymentOption(option)
                            },
                            onRestorePurchases = { viewModel.restorePurchases() },
                            onCancelPreview = { viewModel.cancelSubscriptionPreview() },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }

    if (showLocationSheet) {
        LocationSearchSheet(
            searchState = locationSearchState,
            onQueryChange = { viewModel.updateCityQuery(it) },
            onSearchClick = { viewModel.searchCities() },
            onDetectGps = {
                viewModel.detectGpsLocation {
                    showLocationSheet = false
                }
            },
            onSelectCity = { viewModel.selectCity(it) },
            onDismiss = { showLocationSheet = false }
        )
    }
}
