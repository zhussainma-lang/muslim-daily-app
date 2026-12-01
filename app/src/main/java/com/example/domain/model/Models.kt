package com.example.domain.model

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    DARK("Twilight Sanctuary (Dark)"),
    LIGHT("Warm Parchment (Light)")
}

enum class CalculationMethod(val id: Int, val displayName: String, val regionHint: String) {
    ISNA(2, "ISNA", "North America"),
    MWL(3, "Muslim World League", "Europe, Far East, Global"),
    MAKKAH(4, "Umm Al-Qura, Makkah", "Arabian Peninsula"),
    EGYPT(5, "Egyptian General Authority", "Africa, Syria, Lebanon"),
    KARACHI(1, "Univ. of Islamic Sciences, Karachi", "Pakistan, India, Bangladesh"),
    DIYANET(13, "Diyanet İşleri Başkanlığı", "Turkey"),
    SINGAPORE(11, "MUIS Singapore", "Singapore, Malaysia, Indonesia"),
    GULF(8, "Gulf Region", "UAE, Oman"),
    KUWAIT(9, "Kuwait", "Kuwait"),
    QATAR(10, "Qatar", "Qatar"),
    TEHRAN(7, "Inst. of Geophysics, Tehran", "Iran"),
    FRANCE(12, "UOIF France", "France");

    companion object {
        fun fromId(id: Int): CalculationMethod =
            entries.find { it.id == id } ?: ISNA
    }
}

enum class Madhhab(val schoolId: Int, val displayName: String, val description: String) {
    STANDARD(0, "Standard (Shafi, Maliki, Hanbali)", "Asr starts when shadow equals object length"),
    HANAFI(1, "Hanafi", "Asr starts when shadow equals twice object length");

    companion object {
        fun fromId(id: Int): Madhhab =
            entries.find { it.schoolId == id } ?: STANDARD
    }
}

enum class PrayerName(val displayName: String, val arabicName: String, val isFard: Boolean) {
    FAJR("Fajr", "الفجر", true),
    SUNRISE("Sunrise", "الشروق", false),
    DHUHR("Dhuhr", "الظهر", true),
    ASR("Asr", "العصر", true),
    MAGHRIB("Maghrib", "المغرب", true),
    ISHA("Isha", "العشاء", true)
}

data class PrayerEntry(
    val name: PrayerName,
    val time24: String, // "HH:mm"
    val isNext: Boolean = false,
    val isPassed: Boolean = false
)

data class PrayerDaySchedule(
    val dateKey: String, // "yyyy-MM-dd"
    val gregorianReadable: String,
    val hijriDay: Int,
    val hijriMonthEn: String,
    val hijriMonthAr: String,
    val hijriMonthNumber: Int,
    val hijriYear: Int,
    val hijriHolidays: List<String>,
    val imsak24: String,   // Sehri Ends
    val fajr24: String,
    val sunrise24: String,
    val dhuhr24: String,
    val asr24: String,
    val maghrib24: String, // Iftar Starts
    val isha24: String,
    val timezone: String,
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val methodId: Int,
    val schoolId: Int,
    val lastUpdatedMillis: Long
) {
    val isRamadan: Boolean get() = hijriMonthNumber == 9
    val hijriFormatted: String get() = "$hijriDay $hijriMonthEn $hijriYear AH"

    fun timeFor(prayer: PrayerName): String = when (prayer) {
        PrayerName.FAJR -> fajr24
        PrayerName.SUNRISE -> sunrise24
        PrayerName.DHUHR -> dhuhr24
        PrayerName.ASR -> asr24
        PrayerName.MAGHRIB -> maghrib24
        PrayerName.ISHA -> isha24
    }
}

data class NextPrayerCountdown(
    val nextPrayer: PrayerName,
    val targetTime24: String,
    val remainingSeconds: Long,
    val progressFraction: Float,
    val isTomorrow: Boolean
)

data class DailyInsight(
    val dateKey: String,
    val arabicText: String,
    val englishTranslation: String,
    val reference: String,
    val sourceLabel: String,
    val reflectionNote: String
)

data class SurahInfo(
    val number: Int,
    val nameArabic: String,
    val englishName: String,
    val englishTranslation: String,
    val ayahCount: Int,
    val revelationType: String
) {
    val audioUrl: String
        get() = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/$number.mp3"
}

data class TasbeehPreset(
    val id: Long = 0,
    val arabicText: String,
    val transliteration: String,
    val meaning: String,
    val targetCount: Int,
    val currentCount: Int,
    val lifetimeCount: Long,
    val completedRounds: Int,
    val isCustom: Boolean = false
)

data class NearbyMosque(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Float,
    val bearingDegrees: Float
)

data class CitySearchResult(
    val displayName: String,
    val city: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

enum class PrayerNotificationSound(
    val key: String,
    val displayName: String,
    val description: String
) {
    ADHAN_CHIME("adhan_chime", "Adhan Hijaz Chime", "Melodic Hijaz-maqam chime"),
    CRYSTAL_BELL("crystal_bell", "Crystal Soft Bell", "Gentle harmonic chime"),
    SUHOOR_WAKE("suhoor_wake", "Suhoor Dawn Chime", "Warm ascending wake-up chime"),
    SYSTEM_DEFAULT("system_default", "Device Default", "Uses Android system notification tone"),
    SILENT("silent", "Silent (Visual Only)", "Visual alert without audio");

    companion object {
        fun fromKey(key: String?): PrayerNotificationSound =
            entries.find { it.key == key } ?: ADHAN_CHIME
    }
}

data class PrayerAlertConfig(
    val enabled: Boolean = true,
    val preReminderMinutes: Int = 0,
    val sound: PrayerNotificationSound = PrayerNotificationSound.ADHAN_CHIME
)

fun defaultPrayerAlertConfigs(): Map<PrayerName, PrayerAlertConfig> =
    PrayerName.entries
        .filter { it.isFard }
        .associateWith { PrayerAlertConfig(enabled = true, preReminderMinutes = 0, sound = PrayerNotificationSound.ADHAN_CHIME) }

enum class SuhoorAlarmMode {
    BEFORE_SEHRI,
    CUSTOM_TIME
}

data class SuhoorAlarmSettings(
    val enabled: Boolean = false,
    val mode: SuhoorAlarmMode = SuhoorAlarmMode.BEFORE_SEHRI,
    val minutesBeforeSehri: Int = 30,
    val customTime24: String = "04:15",
    val sound: PrayerNotificationSound = PrayerNotificationSound.SUHOOR_WAKE
)

data class RamadanCompanionState(
    val ramadanHijriYear: Int = 1448,
    val fastedDays: Set<Int> = emptySet(),
    val reflections: Map<Int, String> = emptyMap(),
    val postIftarPromptEnabled: Boolean = true,
    val suhoorAlarm: SuhoorAlarmSettings = SuhoorAlarmSettings()
) {
    val fastedCount: Int get() = fastedDays.count { it in 1..30 }
    val progressFraction: Float get() = (fastedCount / 30f).coerceIn(0f, 1f)
}

data class UserSettings(
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val cityName: String = "Makkah",
    val countryName: String = "Saudi Arabia",
    val isAutoGps: Boolean = false,
    val calculationMethodId: Int = CalculationMethod.ISNA.id,
    val madhhabId: Int = Madhhab.STANDARD.schoolId,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val use24HourFormat: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val prePrayerReminder10m: Boolean = false,
    val defaultNotificationSound: PrayerNotificationSound = PrayerNotificationSound.ADHAN_CHIME,
    val prayerAlertConfigs: Map<PrayerName, PrayerAlertConfig> = defaultPrayerAlertConfigs(),
    val qiblaCalibrationOffsetDeg: Float = 0f
) {
    val enabledNotificationPrayers: Set<PrayerName>
        get() = prayerAlertConfigs.filterValues { it.enabled }.keys

    val locationLabel: String
        get() = if (countryName.isNotBlank() && !cityName.contains(countryName)) {
            "$cityName, $countryName"
        } else {
            cityName
        }

    fun alertConfigFor(prayer: PrayerName): PrayerAlertConfig =
        prayerAlertConfigs[prayer] ?: PrayerAlertConfig(enabled = false, preReminderMinutes = 0, sound = defaultNotificationSound)
}

enum class PaymentOption(
    val title: String,
    val subtitle: String
) {
    UPI("UPI (GPay / PhonePe / Paytm)", "Instant UPI mandate via Google Play"),
    CARD("Credit / Debit Card", "Visa, Mastercard, RuPay"),
    NETBANKING_PLAY("NetBanking / Play Balance", "All major Indian banks & Play gift balance")
}

enum class SubscriptionPlan(
    val title: String,
    val priceLabel: String,
    val billingCycle: String,
    val trialNote: String
) {
    FREE("Trial Ended", "₹0", "Expired", "Upgrade to Monthly ₹19 or Yearly ₹199 to continue"),
    TRIAL("3-Day Free Trial", "₹0", "First 3 days free", "Full access for 3 days • then ₹19/mo or ₹199/yr"),
    MONTHLY_19("Monthly Pro", "₹19", "per month", "After 3-day free trial • ₹19/month"),
    YEARLY_199("Yearly Pro", "₹199", "per year", "After 3-day free trial • ₹199/year (Save ₹29)")
}

data class SubscriptionStatus(
    val activePlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val trialStartedAtMillis: Long = 0L,
    val isSubscriptionPaid: Boolean = false,
    val selectedPaymentOption: PaymentOption = PaymentOption.UPI,
    val isCloudSynced: Boolean = false
) {
    val isPro: Boolean
        get() = activePlan == SubscriptionPlan.MONTHLY_19 ||
            activePlan == SubscriptionPlan.YEARLY_199 ||
            isSubscriptionPaid

    val trialDaysRemaining: Int
        get() {
            if (isSubscriptionPaid || activePlan == SubscriptionPlan.FREE || trialStartedAtMillis <= 0L) return 0
            val elapsedMs = (System.currentTimeMillis() - trialStartedAtMillis).coerceAtLeast(0L)
            val threeDaysMs = 3L * 24L * 60L * 60L * 1000L
            val remainingMs = (threeDaysMs - elapsedMs).coerceAtLeast(0L)
            return ((remainingMs + (24L * 60L * 60L * 1000L - 1)) / (24L * 60L * 60L * 1000L)).toInt()
        }

    val trialHoursRemaining: Int
        get() {
            if (isSubscriptionPaid || activePlan == SubscriptionPlan.FREE || trialStartedAtMillis <= 0L) return 0
            val elapsedMs = (System.currentTimeMillis() - trialStartedAtMillis).coerceAtLeast(0L)
            val threeDaysMs = 3L * 24L * 60L * 60L * 1000L
            val remainingMs = (threeDaysMs - elapsedMs).coerceAtLeast(0L)
            return ((remainingMs + (60L * 60L * 1000L - 1)) / (60L * 60L * 1000L)).toInt()
        }

    val isInFreeTrial: Boolean
        get() = !isSubscriptionPaid && activePlan != SubscriptionPlan.FREE && trialDaysRemaining > 0

    val isTrialExpired: Boolean
        get() = !isSubscriptionPaid && (
            activePlan == SubscriptionPlan.FREE ||
                (trialStartedAtMillis > 0L && trialDaysRemaining == 0)
            )

    val hasActiveAccess: Boolean
        get() = isSubscriptionPaid || isInFreeTrial
}


