package com.example.ui.viewmodel

import android.app.Activity
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.NamazTimeApp
import com.example.ai.GeneratedAudioTrack
import com.example.ai.LyriaModelOption
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioPlayer
import com.example.billing.PlayBillingState
import com.example.billing.SubscriptionBillingManager
import com.example.data.repository.UserAccount
import com.example.data.repository.UserAccountRepository
import com.example.domain.model.CitySearchResult
import com.example.domain.model.DailyInsight
import com.example.domain.model.NearbyMosque
import com.example.domain.model.NextPrayerCountdown
import com.example.domain.model.PaymentOption
import com.example.domain.model.PrayerDaySchedule
import com.example.domain.model.PrayerEntry
import com.example.domain.model.PrayerName
import com.example.domain.model.PrayerNotificationSound
import com.example.domain.model.RamadanCompanionState
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.SuhoorAlarmSettings
import com.example.domain.model.SurahInfo
import com.example.domain.model.TasbeehPreset
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserSettings
import com.example.sensors.QiblaMath
import com.example.ui.util.TimeFormatters
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.time.LocalDate
import java.time.YearMonth

private const val VM_TAG = "MainViewModel"

sealed interface AccountUiState {
    data object Loading : AccountUiState
    data class Ready(val account: UserAccount?) : AccountUiState
    data class Error(val message: String) : AccountUiState
}

data class BoardUiState(
    val isLoading: Boolean = true,
    val isOfflineOrCached: Boolean = false,
    val schedule: PrayerDaySchedule? = null,
    val countdown: NextPrayerCountdown? = null,
    val prayerEntries: List<PrayerEntry> = emptyList(),
    val dailyInsight: DailyInsight? = null,
    val statusMessage: String? = null
)

data class CalendarUiState(
    val displayedMonth: YearMonth = YearMonth.now(),
    val monthSchedules: List<PrayerDaySchedule> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val isSyncing: Boolean = false
)

data class QiblaUiState(
    val azimuthDegrees: Float = 0f,
    val qiblaBearingDegrees: Float = 0f,
    val distanceToMakkahKm: Int = 0,
    val isCompassSupported: Boolean = true
)

data class LocationSearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val isDetectingGps: Boolean = false,
    val results: List<CitySearchResult> = emptyList(),
    val errorMessage: String? = null
)

data class MosquesUiState(
    val isLoading: Boolean = false,
    val mosques: List<NearbyMosque> = emptyList(),
    val radiusMeters: Int = 10000,
    val errorMessage: String? = null
)

sealed interface ImageStudioUiState {
    data object Idle : ImageStudioUiState
    data object Loading : ImageStudioUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : ImageStudioUiState
    data class Error(val message: String) : ImageStudioUiState
}

sealed interface MusicStudioUiState {
    data object Idle : MusicStudioUiState
    data object Loading : MusicStudioUiState
    data class Success(val track: GeneratedAudioTrack) : MusicStudioUiState
    data class Error(val message: String) : MusicStudioUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val app: NamazTimeApp,
    private val userAccountRepository: UserAccountRepository,
    val currentUserId: String
) : ViewModel() {

    private val prayerRepo = app.prayerRepository
    private val insightRepo = app.insightRepository
    private val quranRepo = app.quranRepository
    private val mosqueRepo = app.mosqueRepository
    private val citySearchRepo = app.citySearchRepository
    private val aiStudioRepo = app.aiStudioRepository
    private val settingsStore = app.settingsDataStore
    private val locationHelper = app.locationHelper
    private val sensorManager = app.qiblaSensorManager
    private val alarmScheduler = app.alarmScheduler

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val ramadanState: StateFlow<RamadanCompanionState> = settingsStore.ramadanFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, RamadanCompanionState())

    private val _accountActionError = MutableStateFlow<String?>(null)
    val accountActionError: StateFlow<String?> = _accountActionError.asStateFlow()

    private val _selectedPaymentOption = MutableStateFlow(PaymentOption.UPI)

    val accountState: StateFlow<AccountUiState> = userAccountRepository.observeAccount(currentUserId)
        .map<UserAccount?, AccountUiState> { account -> AccountUiState.Ready(account) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(VM_TAG, "Error observing user account", rootError)
            emit(AccountUiState.Error(rootError.localizedMessage ?: "Unable to load account subscription status."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AccountUiState.Loading
        )

    private val clockMillisFlow = flow {
        while (currentCoroutineContext().isActive) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    val subscriptionStatus: StateFlow<SubscriptionStatus> = combine(
        accountState,
        clockMillisFlow
    ) { state, nowMillis ->
        when (state) {
            is AccountUiState.Ready -> state.account?.toSubscriptionStatus(nowMillis) ?: SubscriptionStatus(referenceNowMillis = nowMillis)
            else -> SubscriptionStatus(referenceNowMillis = nowMillis)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SubscriptionStatus())

    private val billingManager: SubscriptionBillingManager by lazy {
        SubscriptionBillingManager(app) { confirmedPlan ->
            viewModelScope.launch {
                val result = userAccountRepository.activatePaidSubscription(
                    userId = currentUserId,
                    plan = confirmedPlan,
                    paymentOption = _selectedPaymentOption.value,
                    currentPaidUntilMillis = subscriptionStatus.value.paidExpiresAtMillis
                )
                result.onFailure { err ->
                    _accountActionError.value = err.localizedMessage ?: "Failed to record subscription."
                }
            }
        }
    }
    val playBillingState: StateFlow<PlayBillingState> by lazy { billingManager.billingState }

    private val _boardState = MutableStateFlow(BoardUiState())
    val boardState: StateFlow<BoardUiState> = _boardState.asStateFlow()

    private val _displayedMonth = MutableStateFlow(YearMonth.now())
    private val _selectedCalendarDate = MutableStateFlow(LocalDate.now())
    private val _isCalendarSyncing = MutableStateFlow(false)

    val calendarState: StateFlow<CalendarUiState> = combine(
        _displayedMonth,
        _selectedCalendarDate,
        _isCalendarSyncing,
        combine(_displayedMonth, settings) { ym, s -> ym to s }
            .flatMapLatest { (ym, s) -> prayerRepo.observeMonthSchedule(ym, s) }
    ) { ym, selected, syncing, days ->
        CalendarUiState(
            displayedMonth = ym,
            monthSchedules = days,
            selectedDate = selected,
            isSyncing = syncing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    private val _qiblaState = MutableStateFlow(
        QiblaUiState(isCompassSupported = sensorManager.isCompassSupported)
    )
    val qiblaState: StateFlow<QiblaUiState> = _qiblaState.asStateFlow()

    val surahs: StateFlow<List<SurahInfo>> = quranRepo.surahsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasbeehPresets: StateFlow<List<TasbeehPreset>> = quranRepo.tasbeehPresetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val audioPlayer: QuranAudioPlayer by lazy {
        QuranAudioPlayer(viewModelScope) { completedSurah ->
            val all = surahs.value
            val next = all.firstOrNull { it.number == completedSurah.number + 1 }
            if (next != null) {
                playSurah(next)
            }
        }
    }
    val audioState: StateFlow<AudioPlaybackState> by lazy { audioPlayer.state }

    private val _imageStudioState = MutableStateFlow<ImageStudioUiState>(ImageStudioUiState.Idle)
    val imageStudioState: StateFlow<ImageStudioUiState> = _imageStudioState.asStateFlow()

    private val _musicStudioState = MutableStateFlow<MusicStudioUiState>(MusicStudioUiState.Idle)
    val musicStudioState: StateFlow<MusicStudioUiState> = _musicStudioState.asStateFlow()

    private val _locationSearchState = MutableStateFlow(LocationSearchUiState())
    val locationSearchState: StateFlow<LocationSearchUiState> = _locationSearchState.asStateFlow()

    private val _mosquesLoading = MutableStateFlow(false)
    private val _mosquesError = MutableStateFlow<String?>(null)
    private val _mosqueRadius = MutableStateFlow(10000)

    val mosquesState: StateFlow<MosquesUiState> = combine(
        _mosquesLoading,
        mosqueRepo.mosquesFlow,
        _mosqueRadius,
        _mosquesError
    ) { loading, list, radius, error ->
        MosquesUiState(
            isLoading = loading,
            mosques = list.filter { it.distanceMeters <= radius },
            radiusMeters = radius,
            errorMessage = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MosquesUiState())

    init {
        ensureCloudAccount()
        billingManager.startConnection()

        viewModelScope.launch {
            quranRepo.ensureDefaultTasbeehPresets()
            quranRepo.ensureSurahsLoaded()
            val insight = insightRepo.getDailyInsight()
            _boardState.update { it.copy(dailyInsight = insight) }
        }

        // React to location/method/madhhab changes
        viewModelScope.launch {
            settings
                .map { Triple(it.latitude to it.longitude, it.calculationMethodId, it.madhhabId) }
                .distinctUntilChanged()
                .collectLatest {
                    refreshPrayerSchedule(forceRefresh = false)
                    refreshCalendarMonth(_displayedMonth.value)
                    refreshNearbyMosques()
                }
        }

        // Reschedule alarms when schedule, notification preferences, or Suhoor alarm change
        viewModelScope.launch {
            combine(
                _boardState.map { it.schedule },
                settings,
                ramadanState
            ) { schedule, userSettings, ramadan ->
                Triple(schedule, userSettings, ramadan)
            }.collectLatest { (schedule, userSettings, ramadan) ->
                if (schedule != null) {
                    val targetYear = if (schedule.hijriMonthNumber > 9) {
                        schedule.hijriYear + 1
                    } else {
                        schedule.hijriYear
                    }
                    if (ramadan.ramadanHijriYear != targetYear) {
                        settingsStore.updateRamadanYearIfNeeded(targetYear)
                    }
                    alarmScheduler.scheduleForToday(schedule, userSettings, ramadan)
                }
            }
        }

        // Qibla sensor & bearing observer
        viewModelScope.launch {
            settings
                .map { it.latitude to it.longitude }
                .distinctUntilChanged()
                .flatMapLatest { (lat, lon) ->
                    val bearing = QiblaMath.calculateQiblaBearing(lat, lon)
                    val dist = QiblaMath.distanceToMakkahKm(lat, lon)
                    _qiblaState.update {
                        it.copy(
                            qiblaBearingDegrees = bearing,
                            distanceToMakkahKm = dist
                        )
                    }
                    if (sensorManager.isCompassSupported) {
                        sensorManager.observeTrueAzimuth(lat, lon)
                    } else {
                        flowOf(0f)
                    }
                }
                .collect { azimuth ->
                    _qiblaState.update { it.copy(azimuthDegrees = azimuth) }
                }
        }

        // Live 1-second countdown ticker
        viewModelScope.launch {
            while (isActive) {
                val currentSchedule = _boardState.value.schedule
                if (currentSchedule != null) {
                    val todayKey = LocalDate.now().toString()
                    if (currentSchedule.dateKey != todayKey) {
                        refreshPrayerSchedule(forceRefresh = false)
                    } else {
                        val (countdown, entries) = TimeFormatters.computeCountdownAndEntries(currentSchedule)
                        _boardState.update {
                            it.copy(countdown = countdown, prayerEntries = entries)
                        }
                    }
                }
                delay(1000L)
            }
        }
    }

    fun ensureCloudAccount() {
        viewModelScope.launch {
            _accountActionError.value = null
            userAccountRepository.ensureUserAccount(currentUserId)
                .onSuccess { account ->
                    val parsedOption = enumValues<PaymentOption>()
                        .firstOrNull { it.name == account.paymentOption } ?: PaymentOption.UPI
                    _selectedPaymentOption.value = parsedOption
                }
                .onFailure { err ->
                    _accountActionError.value = err.localizedMessage ?: "Failed to sync account trial status."
                }
        }
    }

    fun refreshPrayerSchedule(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _boardState.update { it.copy(isLoading = it.schedule == null, statusMessage = null) }
            val result = prayerRepo.getTodaySchedule(settings.value, forceRefresh = forceRefresh)
            val (countdown, entries) = TimeFormatters.computeCountdownAndEntries(result.schedule)
            _boardState.update {
                it.copy(
                    isLoading = false,
                    isOfflineOrCached = result.isFromCacheOrOffline,
                    schedule = result.schedule,
                    countdown = countdown,
                    prayerEntries = entries
                )
            }
        }
    }

    fun refreshDailyInsight() {
        viewModelScope.launch {
            val insight = insightRepo.getDailyInsight(forceRefresh = true)
            _boardState.update { it.copy(dailyInsight = insight) }
        }
    }

    fun changeCalendarMonth(deltaMonths: Long) {
        val nextMonth = _displayedMonth.value.plusMonths(deltaMonths)
        _displayedMonth.value = nextMonth
        refreshCalendarMonth(nextMonth)
    }

    fun selectCalendarDate(date: LocalDate) {
        _selectedCalendarDate.value = date
    }

    private fun refreshCalendarMonth(yearMonth: YearMonth) {
        viewModelScope.launch {
            _isCalendarSyncing.value = true
            prayerRepo.syncMonthCalendar(yearMonth, settings.value)
            _isCalendarSyncing.value = false
        }
    }

    // Location & City Search
    fun updateCityQuery(query: String) {
        _locationSearchState.update { it.copy(query = query, errorMessage = null) }
    }

    fun searchCities() {
        val q = _locationSearchState.value.query
        if (q.trim().length < 2) return
        viewModelScope.launch {
            _locationSearchState.update { it.copy(isSearching = true, errorMessage = null) }
            val result = citySearchRepo.searchCities(q)
            result.onSuccess { list ->
                _locationSearchState.update {
                    it.copy(isSearching = false, results = list)
                }
            }.onFailure { err ->
                _locationSearchState.update {
                    it.copy(isSearching = false, errorMessage = err.localizedMessage ?: "Search failed")
                }
            }
        }
    }

    fun selectCity(city: CitySearchResult) {
        viewModelScope.launch {
            settingsStore.updateLocation(
                latitude = city.latitude,
                longitude = city.longitude,
                cityName = city.city,
                countryName = city.country,
                isAutoGps = false
            )
            _locationSearchState.update { LocationSearchUiState() }
        }
    }

    fun detectGpsLocation(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _locationSearchState.update { it.copy(isDetectingGps = true, errorMessage = null) }
            val result = locationHelper.detectCurrentLocation()
            result.onSuccess { detected ->
                settingsStore.updateLocation(
                    latitude = detected.latitude,
                    longitude = detected.longitude,
                    cityName = detected.cityName,
                    countryName = detected.countryName,
                    isAutoGps = true
                )
                _locationSearchState.update { LocationSearchUiState() }
                onSuccess()
            }.onFailure { err ->
                _locationSearchState.update {
                    it.copy(
                        isDetectingGps = false,
                        errorMessage = err.localizedMessage ?: "Unable to detect GPS location"
                    )
                }
            }
        }
    }

    // Quran Audio Player
    fun playSurah(surah: SurahInfo) {
        audioPlayer.playSurah(surah)
    }

    fun playGeneratedTrack(track: GeneratedAudioTrack) {
        audioPlayer.playLocalFile(track.file, track.title)
    }

    fun toggleAudioPlayPause() {
        audioPlayer.togglePlayPause()
    }

    fun seekAudio(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
    }

    fun playNextSurah() {
        val cur = audioState.value.currentSurah ?: return
        val next = surahs.value.firstOrNull { it.number == cur.number + 1 } ?: return
        audioPlayer.playSurah(next)
    }

    fun playPreviousSurah() {
        val cur = audioState.value.currentSurah ?: return
        val prev = surahs.value.firstOrNull { it.number == cur.number - 1 } ?: return
        audioPlayer.playSurah(prev)
    }

    // AI Islamic Art Studio (gemini-nano-banana-2.1)
    fun generateIslamicArt(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _imageStudioState.value = ImageStudioUiState.Loading
            try {
                val bitmap = withTimeout(60_000L) {
                    aiStudioRepo.generateImage(prompt.trim())
                }
                _imageStudioState.value = ImageStudioUiState.Success(bitmap, prompt.trim())
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Image generation timed out", e)
                _imageStudioState.value = ImageStudioUiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Image generation failed", e)
                _imageStudioState.value = ImageStudioUiState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun editIslamicArt(inputBitmap: Bitmap, editPrompt: String) {
        if (editPrompt.isBlank()) return
        viewModelScope.launch {
            _imageStudioState.value = ImageStudioUiState.Loading
            try {
                val bitmap = withTimeout(60_000L) {
                    aiStudioRepo.editImage(inputBitmap, editPrompt.trim())
                }
                _imageStudioState.value = ImageStudioUiState.Success(bitmap, editPrompt.trim())
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Image edit timed out", e)
                _imageStudioState.value = ImageStudioUiState.Error("Image editing timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Image edit failed", e)
                _imageStudioState.value = ImageStudioUiState.Error(e.localizedMessage ?: "Image editing failed.")
            }
        }
    }

    // AI Soundscape Studio (lyria-3-clip-preview / lyria-3-pro-preview)
    fun generateSoundscape(prompt: String, option: LyriaModelOption) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _musicStudioState.value = MusicStudioUiState.Loading
            try {
                val track = withTimeout(60_000L) {
                    aiStudioRepo.generateMusic(prompt.trim(), option)
                }
                _musicStudioState.value = MusicStudioUiState.Success(track)
                audioPlayer.playLocalFile(track.file, track.title)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Music generation timed out", e)
                _musicStudioState.value = MusicStudioUiState.Error("Music generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Music generation failed", e)
                _musicStudioState.value = MusicStudioUiState.Error(e.localizedMessage ?: "Music generation failed.")
            }
        }
    }

    // Account-Backed 3-Day Free Trial & Post-Trial Play Billing Charge
    fun selectPaymentOption(option: PaymentOption) {
        _selectedPaymentOption.value = option
        viewModelScope.launch {
            _accountActionError.value = null
            userAccountRepository.updatePaymentOption(currentUserId, option)
                .onFailure { err ->
                    _accountActionError.value = err.localizedMessage ?: "Unable to save payment preference."
                }
        }
    }

    fun subscribeOrPay(activity: Activity?, plan: SubscriptionPlan, paymentOption: PaymentOption) {
        if (plan != SubscriptionPlan.MONTHLY_29 && plan != SubscriptionPlan.YEARLY_299) return
        _selectedPaymentOption.value = paymentOption
        _accountActionError.value = null

        if (activity != null) {
            val launchedPlaySheet = billingManager.launchPlayBilling(activity, plan)
            if (launchedPlaySheet) return
        }

        // Pre-production: if no Play Billing SKU/payment link is active yet, record paid days preview in Firestore
        viewModelScope.launch {
            userAccountRepository.activatePaidSubscription(
                userId = currentUserId,
                plan = plan,
                paymentOption = paymentOption,
                currentPaidUntilMillis = subscriptionStatus.value.paidExpiresAtMillis
            ).onFailure { err ->
                _accountActionError.value = err.localizedMessage ?: "Unable to complete payment update."
            }
        }
    }

    fun restorePurchases() {
        billingManager.queryActivePurchases()
    }

    fun cancelSubscriptionPreview() {
        viewModelScope.launch {
            _accountActionError.value = null
            userAccountRepository.revertToUnpaidTrial(currentUserId)
                .onFailure { err ->
                    _accountActionError.value = err.localizedMessage ?: "Unable to update subscription."
                }
        }
    }

    // Tasbeeh Counter
    fun incrementTasbeeh(preset: TasbeehPreset) {
        viewModelScope.launch { quranRepo.incrementTasbeeh(preset) }
    }

    fun resetTasbeeh(preset: TasbeehPreset) {
        viewModelScope.launch { quranRepo.resetTasbeeh(preset) }
    }

    fun updateTasbeehTarget(id: Long, targetCount: Int) {
        viewModelScope.launch { quranRepo.updateTasbeehTarget(id, targetCount) }
    }

    fun addCustomDhikr(arabic: String, transliteration: String, meaning: String, target: Int) {
        viewModelScope.launch { quranRepo.addCustomDhikr(arabic, transliteration, meaning, target) }
    }

    fun deleteCustomDhikr(id: Long) {
        viewModelScope.launch { quranRepo.deleteCustomDhikr(id) }
    }

    // Nearby Mosques
    fun setMosqueRadius(radiusMeters: Int) {
        _mosqueRadius.value = radiusMeters
        refreshNearbyMosques()
    }

    fun refreshNearbyMosques() {
        viewModelScope.launch {
            _mosquesLoading.value = true
            _mosquesError.value = null
            val s = settings.value
            val result = mosqueRepo.refreshNearbyMosques(s.latitude, s.longitude, _mosqueRadius.value)
            result.onFailure { err ->
                _mosquesError.value = err.localizedMessage ?: "Unable to fetch nearby mosques offline"
            }
            _mosquesLoading.value = false
        }
    }

    // Settings & Calibration
    fun updateQiblaCalibrationOffset(offsetDeg: Float) {
        viewModelScope.launch { settingsStore.updateQiblaOffset(offsetDeg) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.updateThemeMode(mode) }
    }

    fun updateCalculationMethod(methodId: Int) {
        viewModelScope.launch { settingsStore.updateCalculationMethod(methodId) }
    }

    fun updateMadhhab(schoolId: Int) {
        viewModelScope.launch { settingsStore.updateMadhhab(schoolId) }
    }

    fun update24HourFormat(use24h: Boolean) {
        viewModelScope.launch { settingsStore.update24HourFormat(use24h) }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.updateNotificationsEnabled(enabled) }
    }

    fun updatePrePrayerReminder(enabled: Boolean) {
        viewModelScope.launch { settingsStore.updatePrePrayerReminder(enabled) }
    }

    fun togglePrayerNotification(prayer: PrayerName, enabled: Boolean) {
        viewModelScope.launch { settingsStore.togglePrayerNotification(prayer, enabled) }
    }

    fun updatePrayerPreReminderMinutes(prayer: PrayerName, minutes: Int) {
        viewModelScope.launch { settingsStore.updatePrayerPreReminderMinutes(prayer, minutes) }
    }

    fun updatePrayerSound(prayer: PrayerName, sound: PrayerNotificationSound) {
        viewModelScope.launch { settingsStore.updatePrayerSound(prayer, sound) }
    }

    fun updateDefaultNotificationSound(sound: PrayerNotificationSound, applyToAll: Boolean = true) {
        viewModelScope.launch {
            if (applyToAll) {
                settingsStore.applyDefaultSoundToAllPrayers(sound)
            } else {
                settingsStore.updateDefaultNotificationSound(sound)
            }
        }
    }

    // Ramadan Companion & Suhoor Alarm
    fun toggleRamadanDayFasted(day: Int) {
        val current = ramadanState.value
        val year = current.ramadanHijriYear
        val currentlyFasted = current.fastedDays.contains(day)
        viewModelScope.launch {
            settingsStore.setRamadanDayFasted(year, day, !currentlyFasted)
        }
    }

    fun setRamadanDayFasted(day: Int, fasted: Boolean) {
        val year = ramadanState.value.ramadanHijriYear
        viewModelScope.launch {
            settingsStore.setRamadanDayFasted(year, day, fasted)
        }
    }

    fun saveRamadanReflection(day: Int, reflectionText: String) {
        val year = ramadanState.value.ramadanHijriYear
        viewModelScope.launch {
            settingsStore.saveRamadanReflection(year, day, reflectionText)
        }
    }

    fun updatePostIftarPromptEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.updatePostIftarPromptEnabled(enabled)
        }
    }

    fun updateSuhoorAlarm(suhoor: SuhoorAlarmSettings) {
        viewModelScope.launch {
            settingsStore.updateSuhoorAlarm(suhoor)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.releasePlayer()
        billingManager.endConnection()
    }
}
