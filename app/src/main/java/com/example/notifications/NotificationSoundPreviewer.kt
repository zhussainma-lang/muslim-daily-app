package com.example.notifications

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import com.example.domain.model.PrayerNotificationSound

class NotificationSoundPreviewer(private val context: Context) {
    private var activeRingtone: Ringtone? = null

    fun playPreview(sound: PrayerNotificationSound) {
        stop()
        val uri = NotificationConstants.resolveSoundUri(context, sound) ?: return
        runCatching {
            val ringtone = RingtoneManager.getRingtone(context, uri)
            activeRingtone = ringtone
            ringtone?.play()
        }
    }

    fun stop() {
        runCatching {
            activeRingtone?.stop()
        }
        activeRingtone = null
    }
}
