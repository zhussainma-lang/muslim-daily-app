package com.example.data.local

import com.example.domain.model.PrayerDaySchedule
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure astronomical fallback calculator used ONLY when the device is completely offline
 * and has no cached AlAdhan API data yet for the selected date/method/location.
 */
object AstronomicalPrayerCalculator {

    private data class MethodAngles(val fajrAngle: Double, val ishaAngle: Double?, val ishaMinutesAfterMaghrib: Int?)

    private fun anglesForMethod(methodId: Int): MethodAngles = when (methodId) {
        1 -> MethodAngles(18.0, 18.0, null)       // Karachi
        2 -> MethodAngles(15.0, 15.0, null)       // ISNA
        3 -> MethodAngles(18.0, 17.0, null)       // MWL
        4 -> MethodAngles(18.5, null, 90)         // Makkah
        5 -> MethodAngles(19.5, 17.5, null)       // Egypt
        7 -> MethodAngles(17.7, 14.0, null)       // Tehran
        8 -> MethodAngles(19.5, null, 90)         // Gulf
        9 -> MethodAngles(18.0, 17.5, null)       // Kuwait
        10 -> MethodAngles(18.0, null, 90)        // Qatar
        11 -> MethodAngles(20.0, 18.0, null)      // Singapore
        12 -> MethodAngles(12.0, 12.0, null)      // France
        13 -> MethodAngles(18.0, 17.0, null)      // Diyanet
        else -> MethodAngles(15.0, 15.0, null)
    }

    fun calculateDay(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        locationLabel: String,
        methodId: Int,
        schoolId: Int
    ): PrayerDaySchedule {
        val zone = ZoneId.systemDefault()
        val offsetHours = zone.rules.getOffset(date.atStartOfDay(zone).toInstant()).totalSeconds / 3600.0
        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        val (declination, eqTime) = sunPosition(jd)
        val dhuhrHours = fixHour(12.0 + offsetHours - longitude / 15.0 - eqTime)

        val angles = anglesForMethod(methodId)
        val sunriseAngle = 0.8333
        val fajrHours = sunAngleTime(dhuhrHours, latitude, declination, angles.fajrAngle, ccw = true)
        val sunriseHours = sunAngleTime(dhuhrHours, latitude, declination, sunriseAngle, ccw = true)
        val maghribHours = sunAngleTime(dhuhrHours, latitude, declination, sunriseAngle, ccw = false)
        val asrFactor = if (schoolId == 1) 2.0 else 1.0
        val asrHours = asrTime(dhuhrHours, latitude, declination, asrFactor)
        val ishaHours = if (angles.ishaMinutesAfterMaghrib != null) {
            maghribHours + angles.ishaMinutesAfterMaghrib / 60.0
        } else {
            sunAngleTime(dhuhrHours, latitude, declination, angles.ishaAngle ?: 15.0, ccw = false)
        }
        val imsakHours = fajrHours - (10.0 / 60.0)

        val hijri = approximateHijri(date)
        val readable = date.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))

        return PrayerDaySchedule(
            dateKey = date.toString(),
            gregorianReadable = readable,
            hijriDay = hijri.day,
            hijriMonthEn = hijri.monthEn,
            hijriMonthAr = hijri.monthAr,
            hijriMonthNumber = hijri.monthNum,
            hijriYear = hijri.year,
            hijriHolidays = emptyList(),
            imsak24 = formatHours(imsakHours),
            fajr24 = formatHours(fajrHours),
            sunrise24 = formatHours(sunriseHours),
            dhuhr24 = formatHours(dhuhrHours),
            asr24 = formatHours(asrHours),
            maghrib24 = formatHours(maghribHours),
            isha24 = formatHours(ishaHours),
            timezone = zone.id,
            locationLabel = locationLabel,
            latitude = latitude,
            longitude = longitude,
            methodId = methodId,
            schoolId = schoolId,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        return decl to eqTime
    }

    private fun sunAngleTime(midDay: Double, lat: Double, decl: Double, angle: Double, ccw: Boolean): Double {
        val term = (-sinDeg(angle) - sinDeg(decl) * sinDeg(lat)) / (cosDeg(decl) * cosDeg(lat))
        val clamped = term.coerceIn(-0.9999, 0.9999)
        val t = acosDeg(clamped) / 15.0
        return midDay + if (ccw) -t else t
    }

    private fun asrTime(midDay: Double, lat: Double, decl: Double, factor: Double): Double {
        val angle = -atanDeg(1.0 / (factor + tanDeg(kotlin.math.abs(lat - decl))))
        return sunAngleTime(midDay, lat, decl, angle, ccw = false)
    }

    private fun formatHours(hours: Double): String {
        val hNorm = fixHour(hours + 0.5 / 60.0)
        val h = floor(hNorm).toInt() % 24
        val m = floor((hNorm - floor(hNorm)) * 60.0).toInt() % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(h: Double): Double = h - 24.0 * floor(h / 24.0)
    private fun sinDeg(d: Double): Double = sin(Math.toRadians(d))
    private fun cosDeg(d: Double): Double = cos(Math.toRadians(d))
    private fun tanDeg(d: Double): Double = tan(Math.toRadians(d))
    private fun asinDeg(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun acosDeg(x: Double): Double = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun atanDeg(x: Double): Double = Math.toDegrees(atan(x))
    private fun atan2Deg(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))

    private data class HijriDateSimple(val day: Int, val monthNum: Int, val monthEn: String, val monthAr: String, val year: Int)

    private val hijriMonths = listOf(
        "Muharram" to "مُحَرَّم",
        "Safar" to "صَفَر",
        "Rabi al-Awwal" to "رَبِيع الأَوَّل",
        "Rabi al-Thani" to "رَبِيع الثَّانِي",
        "Jumada al-Ula" to "جُمَادَى الأُولَى",
        "Jumada al-Akhirah" to "جُمَادَى الآخِرَة",
        "Rajab" to "رَجَب",
        "Sha'ban" to "شَعْبَان",
        "Ramadan" to "رَمَضَان",
        "Shawwal" to "شَوَّال",
        "Dhu al-Qi'dah" to "ذُو القَعْدَة",
        "Dhu al-Hijjah" to "ذُو الحِجَّة"
    )

    private fun approximateHijri(date: LocalDate): HijriDateSimple {
        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) + 0.5
        val l0 = floor(jd) - 1948440 + 10632
        val n = floor((l0 - 1) / 10631.0)
        val l1 = l0 - 10631 * n + 354
        val j = floor((10985 - l1) / 5316.0) * floor((50 * l1) / 17719.0) +
            floor(l1 / 5670.0) * floor((43 * l1) / 15238.0)
        val l2 = l1 - floor((30 - j) / 15.0) * floor((17719 * j) / 50.0) -
            floor(j / 16.0) * floor((15238 * j) / 43.0) + 29
        val month = floor((24 * l2) / 709.0).toInt().coerceIn(1, 12)
        val day = (l2 - floor((709 * month) / 24.0)).toInt().coerceIn(1, 30)
        val year = (30 * n + j - 30).toInt()
        val pair = hijriMonths[month - 1]
        return HijriDateSimple(day, month, pair.first, pair.second, year)
    }
}
