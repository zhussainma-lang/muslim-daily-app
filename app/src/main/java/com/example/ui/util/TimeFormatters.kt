package com.example.ui.util

import com.example.domain.model.NextPrayerCountdown
import com.example.domain.model.PrayerDaySchedule
import com.example.domain.model.PrayerEntry
import com.example.domain.model.PrayerName
import java.time.Duration
import java.time.LocalTime
import java.util.Locale

object TimeFormatters {

    fun formatTime(time24: String, use24Hour: Boolean): String {
        val parsed = runCatching { LocalTime.parse(time24.take(5)) }.getOrNull() ?: return time24
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", parsed.hour, parsed.minute)
        } else {
            val h = if (parsed.hour % 12 == 0) 12 else parsed.hour % 12
            val amPm = if (parsed.hour < 12) "AM" else "PM"
            String.format(Locale.US, "%d:%02d %s", h, parsed.minute, amPm)
        }
    }

    fun formatCountdown(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatAudioDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatDistance(meters: Float): String {
        return if (meters < 1000f) {
            "${meters.toInt()} m"
        } else {
            String.format(Locale.US, "%.1f km", meters / 1000f)
        }
    }

    fun cardinalDirection(degrees: Float): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = (((degrees % 360f) + 360f) % 360f / 45f + 0.5f).toInt() % 8
        return dirs[index]
    }

    fun computeCountdownAndEntries(
        schedule: PrayerDaySchedule,
        now: LocalTime = LocalTime.now()
    ): Pair<NextPrayerCountdown, List<PrayerEntry>> {
        val allTimes = PrayerName.entries.map { prayer ->
            prayer to (runCatching { LocalTime.parse(schedule.timeFor(prayer).take(5)) }.getOrNull() ?: LocalTime.NOON)
        }

        val nextPair = allTimes.firstOrNull { (_, t) -> t.isAfter(now) }
        val isTomorrow = nextPair == null
        val nextPrayer = nextPair?.first ?: PrayerName.FAJR
        val targetTime = nextPair?.second ?: allTimes.first().second

        val remainingSeconds = if (!isTomorrow) {
            Duration.between(now, targetTime).seconds.coerceAtLeast(0L)
        } else {
            val untilMidnight = Duration.between(now, LocalTime.MAX).seconds + 1
            val afterMidnight = Duration.between(LocalTime.MIN, targetTime).seconds
            (untilMidnight + afterMidnight).coerceAtLeast(0L)
        }

        val prevTime = if (!isTomorrow) {
            val idx = allTimes.indexOfFirst { it.first == nextPrayer }
            if (idx > 0) allTimes[idx - 1].second else allTimes.last().second
        } else {
            allTimes.last().second
        }

        val totalWindowSeconds = if (!isTomorrow && targetTime.isAfter(prevTime)) {
            Duration.between(prevTime, targetTime).seconds.coerceAtLeast(1L)
        } else {
            val a = Duration.between(prevTime, LocalTime.MAX).seconds + 1
            val b = Duration.between(LocalTime.MIN, targetTime).seconds
            (a + b).coerceAtLeast(1L)
        }

        val elapsed = (totalWindowSeconds - remainingSeconds).coerceAtLeast(0L)
        val progress = (elapsed.toFloat() / totalWindowSeconds.toFloat()).coerceIn(0f, 1f)

        val entries = allTimes.map { (prayer, time) ->
            PrayerEntry(
                name = prayer,
                time24 = schedule.timeFor(prayer),
                isNext = !isTomorrow && prayer == nextPrayer,
                isPassed = isTomorrow || !time.isAfter(now)
            )
        }

        val countdown = NextPrayerCountdown(
            nextPrayer = nextPrayer,
            targetTime24 = schedule.timeFor(nextPrayer),
            remainingSeconds = remainingSeconds,
            progressFraction = progress,
            isTomorrow = isTomorrow
        )
        return countdown to entries
    }
}
