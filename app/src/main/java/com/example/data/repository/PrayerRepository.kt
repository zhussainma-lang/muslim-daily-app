package com.example.data.repository

import com.example.data.local.AstronomicalPrayerCalculator
import com.example.data.local.CachedPrayerDayEntity
import com.example.data.local.PrayerDao
import com.example.data.remote.AlAdhanApiService
import com.example.data.remote.AlAdhanDayData
import com.example.domain.model.PrayerDaySchedule
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class ScheduleResult(
    val schedule: PrayerDaySchedule,
    val isFromCacheOrOffline: Boolean
)

class PrayerRepository(
    private val alAdhanApi: AlAdhanApiService,
    private val prayerDao: PrayerDao
) {
    private val apiDateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US)

    suspend fun getTodaySchedule(settings: UserSettings, forceRefresh: Boolean = false): ScheduleResult {
        val today = LocalDate.now()
        val dateKey = today.toString()

        if (!forceRefresh) {
            val cached = prayerDao.getDaySchedule(dateKey, settings.calculationMethodId, settings.madhhabId)
            if (cached != null && isSameLocation(cached, settings)) {
                return ScheduleResult(cached.toDomain(), isFromCacheOrOffline = false)
            }
        }

        return try {
            val ym = YearMonth.from(today)
            val response = alAdhanApi.getMonthlyCalendar(
                year = ym.year,
                month = ym.monthValue,
                latitude = settings.latitude,
                longitude = settings.longitude,
                method = settings.calculationMethodId,
                school = settings.madhhabId
            )
            val entities = response.data.map { it.toEntity(settings) }
            prayerDao.insertAll(entities)
            val matched = entities.find { it.dateKey == dateKey }?.toDomain()
                ?: AstronomicalPrayerCalculator.calculateDay(
                    today, settings.latitude, settings.longitude, settings.locationLabel,
                    settings.calculationMethodId, settings.madhhabId
                )
            ScheduleResult(matched, isFromCacheOrOffline = false)
        } catch (_: Exception) {
            val cachedExact = prayerDao.getDaySchedule(dateKey, settings.calculationMethodId, settings.madhhabId)
                ?: prayerDao.getAnyDaySchedule(dateKey)
            if (cachedExact != null && isSameLocation(cachedExact, settings)) {
                ScheduleResult(cachedExact.toDomain(), isFromCacheOrOffline = true)
            } else {
                val calculated = AstronomicalPrayerCalculator.calculateDay(
                    today, settings.latitude, settings.longitude, settings.locationLabel,
                    settings.calculationMethodId, settings.madhhabId
                )
                ScheduleResult(calculated, isFromCacheOrOffline = true)
            }
        }
    }

    fun observeMonthSchedule(yearMonth: YearMonth, settings: UserSettings): Flow<List<PrayerDaySchedule>> {
        val ymKey = String.format(Locale.US, "%04d-%02d", yearMonth.year, yearMonth.monthValue)
        return prayerDao.observeMonthSchedule(ymKey, settings.calculationMethodId, settings.madhhabId)
            .map { list -> list.map { it.toDomain() } }
    }

    suspend fun syncMonthCalendar(yearMonth: YearMonth, settings: UserSettings): Boolean {
        return try {
            val response = alAdhanApi.getMonthlyCalendar(
                year = yearMonth.year,
                month = yearMonth.monthValue,
                latitude = settings.latitude,
                longitude = settings.longitude,
                method = settings.calculationMethodId,
                school = settings.madhhabId
            )
            val entities = response.data.map { it.toEntity(settings) }
            prayerDao.insertAll(entities)
            true
        } catch (_: Exception) {
            // Populate astronomical fallback if month is empty in cache
            val fallbackDays = (1..yearMonth.lengthOfMonth()).map { day ->
                val date = yearMonth.atDay(day)
                AstronomicalPrayerCalculator.calculateDay(
                    date, settings.latitude, settings.longitude, settings.locationLabel,
                    settings.calculationMethodId, settings.madhhabId
                ).toEntity()
            }
            prayerDao.insertAll(fallbackDays)
            false
        }
    }

    private fun isSameLocation(cached: CachedPrayerDayEntity, settings: UserSettings): Boolean {
        return abs(cached.latitude - settings.latitude) < 0.05 &&
            abs(cached.longitude - settings.longitude) < 0.05
    }

    private fun AlAdhanDayData.toEntity(settings: UserSettings): CachedPrayerDayEntity {
        val localDate = runCatching { LocalDate.parse(date.gregorian.date, apiDateFormatter) }
            .getOrElse { LocalDate.now() }
        val dateKey = localDate.toString()
        val ymKey = dateKey.substring(0, 7)
        return CachedPrayerDayEntity(
            cacheKey = "${dateKey}_${settings.calculationMethodId}_${settings.madhhabId}",
            dateKey = dateKey,
            yearMonthKey = ymKey,
            gregorianReadable = date.readable,
            hijriDay = date.hijri.day.toIntOrNull() ?: 1,
            hijriMonthEn = date.hijri.month.en,
            hijriMonthAr = date.hijri.month.ar,
            hijriMonthNumber = date.hijri.month.number,
            hijriYear = date.hijri.year.toIntOrNull() ?: 1448,
            hijriHolidaysJoined = date.hijri.holidays?.joinToString("|").orEmpty(),
            imsak24 = cleanTime(timings.imsak),
            fajr24 = cleanTime(timings.fajr),
            sunrise24 = cleanTime(timings.sunrise),
            dhuhr24 = cleanTime(timings.dhuhr),
            asr24 = cleanTime(timings.asr),
            maghrib24 = cleanTime(timings.maghrib),
            isha24 = cleanTime(timings.isha),
            timezone = meta.timezone,
            locationLabel = settings.locationLabel,
            latitude = settings.latitude,
            longitude = settings.longitude,
            methodId = settings.calculationMethodId,
            schoolId = settings.madhhabId,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    private fun cleanTime(raw: String): String {
        return raw.substringBefore(" ").trim().take(5)
    }

    private fun CachedPrayerDayEntity.toDomain(): PrayerDaySchedule {
        return PrayerDaySchedule(
            dateKey = dateKey,
            gregorianReadable = gregorianReadable,
            hijriDay = hijriDay,
            hijriMonthEn = hijriMonthEn,
            hijriMonthAr = hijriMonthAr,
            hijriMonthNumber = hijriMonthNumber,
            hijriYear = hijriYear,
            hijriHolidays = if (hijriHolidaysJoined.isBlank()) emptyList() else hijriHolidaysJoined.split("|"),
            imsak24 = imsak24,
            fajr24 = fajr24,
            sunrise24 = sunrise24,
            dhuhr24 = dhuhr24,
            asr24 = asr24,
            maghrib24 = maghrib24,
            isha24 = isha24,
            timezone = timezone,
            locationLabel = locationLabel,
            latitude = latitude,
            longitude = longitude,
            methodId = methodId,
            schoolId = schoolId,
            lastUpdatedMillis = lastUpdatedMillis
        )
    }

    private fun PrayerDaySchedule.toEntity(): CachedPrayerDayEntity {
        return CachedPrayerDayEntity(
            cacheKey = "${dateKey}_${methodId}_${schoolId}",
            dateKey = dateKey,
            yearMonthKey = dateKey.substring(0, 7),
            gregorianReadable = gregorianReadable,
            hijriDay = hijriDay,
            hijriMonthEn = hijriMonthEn,
            hijriMonthAr = hijriMonthAr,
            hijriMonthNumber = hijriMonthNumber,
            hijriYear = hijriYear,
            hijriHolidaysJoined = hijriHolidays.joinToString("|"),
            imsak24 = imsak24,
            fajr24 = fajr24,
            sunrise24 = sunrise24,
            dhuhr24 = dhuhr24,
            asr24 = asr24,
            maghrib24 = maghrib24,
            isha24 = isha24,
            timezone = timezone,
            locationLabel = locationLabel,
            latitude = latitude,
            longitude = longitude,
            methodId = methodId,
            schoolId = schoolId,
            lastUpdatedMillis = lastUpdatedMillis
        )
    }
}
