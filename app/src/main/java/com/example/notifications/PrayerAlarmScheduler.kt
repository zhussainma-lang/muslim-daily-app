package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.model.PrayerDaySchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.PrayerNotificationSound
import com.example.domain.model.RamadanCompanionState
import com.example.domain.model.SuhoorAlarmMode
import com.example.domain.model.SuhoorAlarmSettings
import com.example.domain.model.UserSettings
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

object SuhoorTimeCalculator {
    fun resolveSuhoorLocalTime(
        imsak24: String,
        suhoor: SuhoorAlarmSettings
    ): LocalTime? {
        return when (suhoor.mode) {
            SuhoorAlarmMode.BEFORE_SEHRI -> {
                val imsak = runCatching { LocalTime.parse(imsak24) }.getOrNull() ?: return null
                imsak.minusMinutes(suhoor.minutesBeforeSehri.coerceIn(5, 120).toLong())
            }
            SuhoorAlarmMode.CUSTOM_TIME -> {
                runCatching { LocalTime.parse(suhoor.customTime24) }.getOrNull()
            }
        }
    }

    fun resolveSuhoorTime24(
        imsak24: String,
        suhoor: SuhoorAlarmSettings
    ): String {
        val time = resolveSuhoorLocalTime(imsak24, suhoor) ?: return suhoor.customTime24
        return String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
    }
}

class PrayerAlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleForToday(
        schedule: PrayerDaySchedule,
        settings: UserSettings,
        ramadanState: RamadanCompanionState = RamadanCompanionState()
    ) {
        cancelAll()

        val now = ZonedDateTime.now()
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()

        // 1. Per-prayer customizable alerts & custom pre-prayer reminder intervals
        if (settings.notificationsEnabled) {
            PrayerName.entries.filter { it.isFard }.forEach { prayer ->
                val config = settings.alertConfigFor(prayer)
                if (!config.enabled) return@forEach

                val timeStr = schedule.timeFor(prayer)
                val localTime = runCatching { LocalTime.parse(timeStr) }.getOrNull() ?: return@forEach
                val triggerAt = ZonedDateTime.of(today, localTime, zone)
                val formattedTime = formatDisplayTime(localTime, settings.use24HourFormat)

                if (triggerAt.isAfter(now)) {
                    scheduleSingle(
                        requestCode = 2000 + prayer.ordinal,
                        triggerMillis = triggerAt.toInstant().toEpochMilli(),
                        prayerName = prayer.displayName,
                        prayerTime = formattedTime,
                        alertType = NotificationConstants.ALERT_TYPE_PRAYER,
                        reminderMinutes = 0,
                        sound = config.sound
                    )
                }

                if (config.preReminderMinutes > 0) {
                    val preTrigger = triggerAt.minusMinutes(config.preReminderMinutes.toLong())
                    if (preTrigger.isAfter(now)) {
                        scheduleSingle(
                            requestCode = 3000 + prayer.ordinal,
                            triggerMillis = preTrigger.toInstant().toEpochMilli(),
                            prayerName = prayer.displayName,
                            prayerTime = formattedTime,
                            alertType = NotificationConstants.ALERT_TYPE_PRE_PRAYER,
                            reminderMinutes = config.preReminderMinutes,
                            sound = config.sound
                        )
                    }
                }
            }
        }

        // 2. Dedicated Suhoor alarm (schedules today or next morning if past)
        val suhoor = ramadanState.suhoorAlarm
        if (suhoor.enabled) {
            val suhoorTime = SuhoorTimeCalculator.resolveSuhoorLocalTime(schedule.imsak24, suhoor)
            if (suhoorTime != null) {
                var suhoorTrigger = ZonedDateTime.of(today, suhoorTime, zone)
                if (!suhoorTrigger.isAfter(now)) {
                    suhoorTrigger = suhoorTrigger.plusDays(1)
                }
                val sehriLocal = runCatching { LocalTime.parse(schedule.imsak24) }.getOrNull()
                val formattedSehri = sehriLocal?.let { formatDisplayTime(it, settings.use24HourFormat) }
                    ?: schedule.imsak24

                scheduleSingle(
                    requestCode = REQUEST_SUHOOR_ALARM,
                    triggerMillis = suhoorTrigger.toInstant().toEpochMilli(),
                    prayerName = "Suhoor",
                    prayerTime = formattedSehri,
                    alertType = NotificationConstants.ALERT_TYPE_SUHOOR,
                    reminderMinutes = suhoor.minutesBeforeSehri,
                    sound = suhoor.sound
                )
            }
        }

        // 3. Gentle Post-Iftar Dua & Reflection prompt (15 min after Maghrib)
        val shouldScheduleIftarPrompt = ramadanState.postIftarPromptEnabled &&
            (schedule.isRamadan || suhoor.enabled || ramadanState.fastedCount > 0)
        if (shouldScheduleIftarPrompt) {
            val maghribTime = runCatching { LocalTime.parse(schedule.maghrib24) }.getOrNull()
            if (maghribTime != null) {
                val iftarReflectionTrigger = ZonedDateTime.of(today, maghribTime, zone).plusMinutes(15)
                if (iftarReflectionTrigger.isAfter(now)) {
                    scheduleSingle(
                        requestCode = REQUEST_IFTAR_REFLECTION,
                        triggerMillis = iftarReflectionTrigger.toInstant().toEpochMilli(),
                        prayerName = "Iftar",
                        prayerTime = formatDisplayTime(maghribTime, settings.use24HourFormat),
                        alertType = NotificationConstants.ALERT_TYPE_IFTAR_REFLECTION,
                        reminderMinutes = 15,
                        sound = PrayerNotificationSound.CRYSTAL_BELL
                    )
                }
            }
        }
    }

    fun cancelAll() {
        PrayerName.entries.forEach { prayer ->
            cancelRequest(2000 + prayer.ordinal)
            cancelRequest(3000 + prayer.ordinal)
        }
        cancelRequest(REQUEST_SUHOOR_ALARM)
        cancelRequest(REQUEST_IFTAR_REFLECTION)
    }

    private fun scheduleSingle(
        requestCode: Int,
        triggerMillis: Long,
        prayerName: String,
        prayerTime: String,
        alertType: String,
        reminderMinutes: Int,
        sound: PrayerNotificationSound
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(NotificationConstants.EXTRA_PRAYER_NAME, prayerName)
            putExtra(NotificationConstants.EXTRA_PRAYER_TIME, prayerTime)
            putExtra(NotificationConstants.EXTRA_IS_PRE_ALERT, alertType == NotificationConstants.ALERT_TYPE_PRE_PRAYER)
            putExtra(NotificationConstants.EXTRA_ALERT_TYPE, alertType)
            putExtra(NotificationConstants.EXTRA_REMINDER_MINUTES, reminderMinutes)
            putExtra(NotificationConstants.EXTRA_SOUND_KEY, sound.key)
            putExtra(NotificationConstants.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }
        }
    }

    private fun cancelRequest(requestCode: Int) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun formatDisplayTime(time: LocalTime, use24h: Boolean): String {
        return if (use24h) {
            String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
        } else {
            val h = if (time.hour % 12 == 0) 12 else time.hour % 12
            val amPm = if (time.hour < 12) "AM" else "PM"
            String.format(Locale.US, "%d:%02d %s", h, time.minute, amPm)
        }
    }

    companion object {
        const val REQUEST_SUHOOR_ALARM = 4001
        const val REQUEST_IFTAR_REFLECTION = 4002
    }
}
