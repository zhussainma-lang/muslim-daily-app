package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.PrayerNotificationSound

object NotificationConstants {
    const val ALERT_TYPE_PRAYER = "PRAYER"
    const val ALERT_TYPE_PRE_PRAYER = "PRE_PRAYER"
    const val ALERT_TYPE_SUHOOR = "SUHOOR"
    const val ALERT_TYPE_IFTAR_REFLECTION = "IFTAR_REFLECTION"

    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_IS_PRE_ALERT = "extra_is_pre_alert"
    const val EXTRA_REMINDER_MINUTES = "extra_reminder_minutes"
    const val EXTRA_SOUND_KEY = "extra_sound_key"
    const val EXTRA_ALERT_TYPE = "extra_alert_type"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_OPEN_IFTAR_REFLECTION = "extra_open_iftar_reflection"

    fun resolveSoundUri(context: Context, sound: PrayerNotificationSound): Uri? {
        return when (sound) {
            PrayerNotificationSound.ADHAN_CHIME ->
                Uri.parse("android.resource://${context.packageName}/${R.raw.sound_adhan_chime}")
            PrayerNotificationSound.CRYSTAL_BELL ->
                Uri.parse("android.resource://${context.packageName}/${R.raw.sound_crystal_bell}")
            PrayerNotificationSound.SUHOOR_WAKE ->
                Uri.parse("android.resource://${context.packageName}/${R.raw.sound_suhoor_wake}")
            PrayerNotificationSound.SYSTEM_DEFAULT ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            PrayerNotificationSound.SILENT -> null
        }
    }

    fun channelIdFor(sound: PrayerNotificationSound, isSuhoor: Boolean = false): String {
        val kind = if (isSuhoor) "suhoor" else "prayer"
        return "muslim_daily_${kind}_${sound.key}"
    }

    fun createChannel(context: Context) {
        getOrCreateChannel(context, PrayerNotificationSound.ADHAN_CHIME, isSuhoor = false)
        getOrCreateChannel(context, PrayerNotificationSound.SUHOOR_WAKE, isSuhoor = true)
    }

    fun getOrCreateChannel(
        context: Context,
        sound: PrayerNotificationSound,
        isSuhoor: Boolean = false
    ): String {
        val channelId = channelIdFor(sound, isSuhoor)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val labelPrefix = if (isSuhoor) "Suhoor Alarm" else "Prayer Alerts"
            val channel = NotificationChannel(
                channelId,
                "$labelPrefix • ${sound.displayName}",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = if (isSuhoor) {
                    "Dedicated Ramadan Suhoor wake-up reminders"
                } else {
                    "Customizable Adhan and pre-prayer alerts (${sound.displayName})"
                }
                enableVibration(true)
                val uri = resolveSoundUri(context, sound)
                if (uri != null) {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(
                            if (isSuhoor) AudioAttributes.USAGE_ALARM
                            else AudioAttributes.USAGE_NOTIFICATION
                        )
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setSound(uri, attrs)
                } else {
                    setSound(null, null)
                }
            }
            manager.createNotificationChannel(channel)
        }
        return channelId
    }

    fun showTestNotification(context: Context, sound: PrayerNotificationSound) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val channelId = getOrCreateChannel(context, sound, isSuhoor = false)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            9901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Muslim Daily • Test Alert")
            .setContentText("Sound active: ${sound.displayName}")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)

        val uri = resolveSoundUri(context, sound)
        if (uri != null) {
            builder.setSound(uri)
        } else {
            builder.setSilent(true)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(9901, builder.build())
        }
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alertType = intent.getStringExtra(NotificationConstants.EXTRA_ALERT_TYPE)
            ?: if (intent.getBooleanExtra(NotificationConstants.EXTRA_IS_PRE_ALERT, false)) {
                NotificationConstants.ALERT_TYPE_PRE_PRAYER
            } else {
                NotificationConstants.ALERT_TYPE_PRAYER
            }

        val sound = PrayerNotificationSound.fromKey(
            intent.getStringExtra(NotificationConstants.EXTRA_SOUND_KEY)
        )
        val isSuhoor = alertType == NotificationConstants.ALERT_TYPE_SUHOOR
        val channelId = NotificationConstants.getOrCreateChannel(context, sound, isSuhoor = isSuhoor)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val prayerName = intent.getStringExtra(NotificationConstants.EXTRA_PRAYER_NAME) ?: "Prayer"
        val prayerTime = intent.getStringExtra(NotificationConstants.EXTRA_PRAYER_TIME) ?: ""
        val reminderMinutes = intent.getIntExtra(NotificationConstants.EXTRA_REMINDER_MINUTES, 10)
        val notificationId = intent.getIntExtra(NotificationConstants.EXTRA_NOTIFICATION_ID, 1001)

        val (title, body) = when (alertType) {
            NotificationConstants.ALERT_TYPE_PRE_PRAYER -> {
                "$prayerName in $reminderMinutes minutes" to
                    "Prepare for $prayerName Adhan at $prayerTime"
            }
            NotificationConstants.ALERT_TYPE_SUHOOR -> {
                "Suhoor Wake-Up Reminder" to
                    "Wake up for Suhoor • Sehri ends at $prayerTime"
            }
            NotificationConstants.ALERT_TYPE_IFTAR_REFLECTION -> {
                "Post-Iftar Dua & Reflection" to
                    "May your fast be accepted. Tap to recite the Iftar Dua & log a brief reflection."
            }
            else -> {
                "It is time for $prayerName" to
                    "Adhan time ($prayerTime) • Hayya 'ala-s-Salah"
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (alertType == NotificationConstants.ALERT_TYPE_IFTAR_REFLECTION) {
                putExtra(NotificationConstants.EXTRA_OPEN_IFTAR_REFLECTION, true)
            }
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(
                if (isSuhoor) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER
            )
            .setAutoCancel(true)
            .setContentIntent(contentPending)

        val uri = NotificationConstants.resolveSoundUri(context, sound)
        if (uri != null) {
            builder.setSound(uri)
        } else {
            builder.setSilent(true)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }
}
