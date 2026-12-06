package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.CalculationMethod
import com.example.domain.model.Madhhab
import com.example.domain.model.PrayerAlertConfig
import com.example.domain.model.PrayerName
import com.example.domain.model.PrayerNotificationSound
import com.example.domain.model.RamadanCompanionState
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.SuhoorAlarmMode
import com.example.domain.model.SuhoorAlarmSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "namaz_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val CITY_NAME = stringPreferencesKey("city_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val IS_AUTO_GPS = booleanPreferencesKey("is_auto_gps")
        val CALCULATION_METHOD_ID = intPreferencesKey("calculation_method_id")
        val MADHHAB_ID = intPreferencesKey("madhhab_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_24H_FORMAT = booleanPreferencesKey("use_24h_format")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val PRE_PRAYER_REMINDER = booleanPreferencesKey("pre_prayer_reminder_10m")
        val DEFAULT_NOTIFICATION_SOUND = stringPreferencesKey("default_notification_sound")
        val ENABLED_PRAYERS = stringSetPreferencesKey("enabled_notification_prayers")
        val QIBLA_CALIBRATION_OFFSET = floatPreferencesKey("qibla_calibration_offset")
        val SUBSCRIPTION_PLAN = stringPreferencesKey("subscription_plan")
        val TRIAL_STARTED_MILLIS = longPreferencesKey("trial_started_millis")

        // Suhoor Alarm
        val SUHOOR_ENABLED = booleanPreferencesKey("suhoor_alarm_enabled")
        val SUHOOR_MODE = stringPreferencesKey("suhoor_alarm_mode")
        val SUHOOR_MINUTES_BEFORE = intPreferencesKey("suhoor_minutes_before")
        val SUHOOR_CUSTOM_TIME = stringPreferencesKey("suhoor_custom_time_24")
        val SUHOOR_SOUND = stringPreferencesKey("suhoor_alarm_sound")

        // Ramadan Companion
        val RAMADAN_YEAR = intPreferencesKey("ramadan_hijri_year")
        val RAMADAN_FASTED_ENTRIES = stringSetPreferencesKey("ramadan_fasted_entries")
        val RAMADAN_POST_IFTAR_PROMPT = booleanPreferencesKey("ramadan_post_iftar_prompt_enabled")

        fun prayerEnabledKey(prayer: PrayerName) = booleanPreferencesKey("prayer_notif_enabled_${prayer.name}")
        fun prayerPreMinutesKey(prayer: PrayerName) = intPreferencesKey("prayer_pre_min_${prayer.name}")
        fun prayerSoundKey(prayer: PrayerName) = stringPreferencesKey("prayer_sound_${prayer.name}")
        fun ramadanReflectionKey(year: Int, day: Int) = stringPreferencesKey("ramadan_reflection_${year}_$day")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)

        val defaultSound = PrayerNotificationSound.fromKey(prefs[Keys.DEFAULT_NOTIFICATION_SOUND])
        val legacyPre10m = prefs[Keys.PRE_PRAYER_REMINDER] ?: false
        val legacyEnabledNames = prefs[Keys.ENABLED_PRAYERS] ?: setOf(
            PrayerName.FAJR.name,
            PrayerName.DHUHR.name,
            PrayerName.ASR.name,
            PrayerName.MAGHRIB.name,
            PrayerName.ISHA.name
        )

        val perPrayerConfigs = PrayerName.entries
            .filter { it.isFard }
            .associateWith { prayer ->
                val enabled = prefs[Keys.prayerEnabledKey(prayer)]
                    ?: legacyEnabledNames.contains(prayer.name)
                val preMinutes = prefs[Keys.prayerPreMinutesKey(prayer)]
                    ?: if (legacyPre10m) 10 else 0
                val soundKey = prefs[Keys.prayerSoundKey(prayer)]
                val sound = if (soundKey != null) PrayerNotificationSound.fromKey(soundKey) else defaultSound
                PrayerAlertConfig(
                    enabled = enabled,
                    preReminderMinutes = preMinutes.coerceIn(0, 60),
                    sound = sound
                )
            }

        UserSettings(
            latitude = prefs[Keys.LATITUDE] ?: 21.4225,
            longitude = prefs[Keys.LONGITUDE] ?: 39.8262,
            cityName = prefs[Keys.CITY_NAME] ?: "Makkah",
            countryName = prefs[Keys.COUNTRY_NAME] ?: "Saudi Arabia",
            isAutoGps = prefs[Keys.IS_AUTO_GPS] ?: false,
            calculationMethodId = prefs[Keys.CALCULATION_METHOD_ID] ?: CalculationMethod.ISNA.id,
            madhhabId = prefs[Keys.MADHHAB_ID] ?: Madhhab.STANDARD.schoolId,
            themeMode = theme,
            use24HourFormat = prefs[Keys.USE_24H_FORMAT] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            prePrayerReminder10m = legacyPre10m,
            defaultNotificationSound = defaultSound,
            prayerAlertConfigs = perPrayerConfigs,
            qiblaCalibrationOffsetDeg = prefs[Keys.QIBLA_CALIBRATION_OFFSET] ?: 0f
        )
    }

    val ramadanFlow: Flow<RamadanCompanionState> = context.settingsDataStore.data.map { prefs ->
        val year = prefs[Keys.RAMADAN_YEAR] ?: 1448
        val rawFasted = prefs[Keys.RAMADAN_FASTED_ENTRIES] ?: emptySet()
        val yearPrefix = "$year:"
        val fastedDays = rawFasted.mapNotNull { entry ->
            if (entry.startsWith(yearPrefix)) {
                entry.removePrefix(yearPrefix).toIntOrNull()?.takeIf { it in 1..30 }
            } else null
        }.toSet()

        val reflections = buildMap<Int, String> {
            for (day in 1..30) {
                val note = prefs[Keys.ramadanReflectionKey(year, day)]
                if (!note.isNullOrBlank()) {
                    put(day, note)
                }
            }
        }

        val suhoorModeStr = prefs[Keys.SUHOOR_MODE] ?: SuhoorAlarmMode.BEFORE_SEHRI.name
        val suhoorMode = runCatching { SuhoorAlarmMode.valueOf(suhoorModeStr) }
            .getOrDefault(SuhoorAlarmMode.BEFORE_SEHRI)
        val suhoorSound = prefs[Keys.SUHOOR_SOUND]?.let { PrayerNotificationSound.fromKey(it) }
            ?: PrayerNotificationSound.SUHOOR_WAKE

        RamadanCompanionState(
            ramadanHijriYear = year,
            fastedDays = fastedDays,
            reflections = reflections,
            postIftarPromptEnabled = prefs[Keys.RAMADAN_POST_IFTAR_PROMPT] ?: true,
            suhoorAlarm = SuhoorAlarmSettings(
                enabled = prefs[Keys.SUHOOR_ENABLED] ?: false,
                mode = suhoorMode,
                minutesBeforeSehri = (prefs[Keys.SUHOOR_MINUTES_BEFORE] ?: 30).coerceIn(5, 120),
                customTime24 = prefs[Keys.SUHOOR_CUSTOM_TIME] ?: "04:15",
                sound = suhoorSound
            )
        )
    }

    suspend fun updateLocation(
        latitude: Double,
        longitude: Double,
        cityName: String,
        countryName: String,
        isAutoGps: Boolean
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LATITUDE] = latitude
            prefs[Keys.LONGITUDE] = longitude
            prefs[Keys.CITY_NAME] = cityName
            prefs[Keys.COUNTRY_NAME] = countryName
            prefs[Keys.IS_AUTO_GPS] = isAutoGps
        }
    }

    suspend fun updateCalculationMethod(methodId: Int) {
        context.settingsDataStore.edit { it[Keys.CALCULATION_METHOD_ID] = methodId }
    }

    suspend fun updateMadhhab(schoolId: Int) {
        context.settingsDataStore.edit { it[Keys.MADHHAB_ID] = schoolId }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun update24HourFormat(use24h: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_24H_FORMAT] = use24h }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun updatePrePrayerReminder(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PRE_PRAYER_REMINDER] = enabled
            PrayerName.entries.filter { it.isFard }.forEach { prayer ->
                prefs[Keys.prayerPreMinutesKey(prayer)] = if (enabled) 10 else 0
            }
        }
    }

    suspend fun updateDefaultNotificationSound(sound: PrayerNotificationSound) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_NOTIFICATION_SOUND] = sound.key
            PrayerName.entries.filter { it.isFard }.forEach { prayer ->
                if (prefs[Keys.prayerSoundKey(prayer)] == null) {
                    prefs[Keys.prayerSoundKey(prayer)] = sound.key
                }
            }
        }
    }

    suspend fun applyDefaultSoundToAllPrayers(sound: PrayerNotificationSound) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_NOTIFICATION_SOUND] = sound.key
            PrayerName.entries.filter { it.isFard }.forEach { prayer ->
                prefs[Keys.prayerSoundKey(prayer)] = sound.key
            }
        }
    }

    suspend fun togglePrayerNotification(prayer: PrayerName, enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.prayerEnabledKey(prayer)] = enabled
            val current = prefs[Keys.ENABLED_PRAYERS]?.toMutableSet() ?: mutableSetOf(
                PrayerName.FAJR.name,
                PrayerName.DHUHR.name,
                PrayerName.ASR.name,
                PrayerName.MAGHRIB.name,
                PrayerName.ISHA.name
            )
            if (enabled) current.add(prayer.name) else current.remove(prayer.name)
            prefs[Keys.ENABLED_PRAYERS] = current
        }
    }

    suspend fun updatePrayerPreReminderMinutes(prayer: PrayerName, minutes: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.prayerPreMinutesKey(prayer)] = minutes.coerceIn(0, 60)
        }
    }

    suspend fun updatePrayerSound(prayer: PrayerName, sound: PrayerNotificationSound) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.prayerSoundKey(prayer)] = sound.key
        }
    }

    suspend fun updateQiblaOffset(offsetDeg: Float) {
        context.settingsDataStore.edit { it[Keys.QIBLA_CALIBRATION_OFFSET] = offsetDeg }
    }

    // Ramadan Companion mutations
    suspend fun updateRamadanYearIfNeeded(year: Int) {
        context.settingsDataStore.edit { prefs ->
            if ((prefs[Keys.RAMADAN_YEAR] ?: 0) != year) {
                prefs[Keys.RAMADAN_YEAR] = year
            }
        }
    }

    suspend fun setRamadanDayFasted(hijriYear: Int, day: Int, fasted: Boolean) {
        if (day !in 1..30) return
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.RAMADAN_YEAR] = hijriYear
            val entries = prefs[Keys.RAMADAN_FASTED_ENTRIES]?.toMutableSet() ?: mutableSetOf()
            val key = "$hijriYear:$day"
            if (fasted) entries.add(key) else entries.remove(key)
            prefs[Keys.RAMADAN_FASTED_ENTRIES] = entries
        }
    }

    suspend fun saveRamadanReflection(hijriYear: Int, day: Int, reflectionText: String) {
        if (day !in 1..30) return
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.RAMADAN_YEAR] = hijriYear
            val key = Keys.ramadanReflectionKey(hijriYear, day)
            if (reflectionText.isBlank()) {
                prefs.remove(key)
            } else {
                prefs[key] = reflectionText.trim()
            }
        }
    }

    suspend fun updatePostIftarPromptEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.RAMADAN_POST_IFTAR_PROMPT] = enabled
        }
    }

    suspend fun updateSuhoorAlarm(suhoor: SuhoorAlarmSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SUHOOR_ENABLED] = suhoor.enabled
            prefs[Keys.SUHOOR_MODE] = suhoor.mode.name
            prefs[Keys.SUHOOR_MINUTES_BEFORE] = suhoor.minutesBeforeSehri.coerceIn(5, 120)
            prefs[Keys.SUHOOR_CUSTOM_TIME] = suhoor.customTime24
            prefs[Keys.SUHOOR_SOUND] = suhoor.sound.key
        }
    }

    val subscriptionFlow: Flow<SubscriptionStatus> = context.settingsDataStore.data.map { prefs ->
        val planStr = prefs[Keys.SUBSCRIPTION_PLAN] ?: SubscriptionPlan.FREE.name
        val plan = when (planStr) {
            "MONTHLY_9", "MONTHLY_19", SubscriptionPlan.MONTHLY_29.name -> SubscriptionPlan.MONTHLY_29
            "YEARLY_99", "YEARLY_199", SubscriptionPlan.YEARLY_299.name -> SubscriptionPlan.YEARLY_299
            else -> runCatching { SubscriptionPlan.valueOf(planStr) }.getOrDefault(SubscriptionPlan.FREE)
        }
        val started = prefs[Keys.TRIAL_STARTED_MILLIS] ?: 0L
        SubscriptionStatus(activePlan = plan, trialStartedAtMillis = started)
    }

    suspend fun activateSubscription(plan: SubscriptionPlan, startTrialIfNew: Boolean = true) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SUBSCRIPTION_PLAN] = plan.name
            if (plan == SubscriptionPlan.FREE) {
                prefs[Keys.TRIAL_STARTED_MILLIS] = 0L
            } else if (startTrialIfNew && (prefs[Keys.TRIAL_STARTED_MILLIS] ?: 0L) == 0L) {
                prefs[Keys.TRIAL_STARTED_MILLIS] = System.currentTimeMillis()
            }
        }
    }
}
