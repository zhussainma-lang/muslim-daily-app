package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.NetworkClient
import com.example.data.repository.CitySearchRepository
import com.example.data.repository.InsightRepository
import com.example.data.repository.MosqueRepository
import com.example.data.repository.PrayerRepository
import com.example.data.repository.QuranRepository
import com.example.notifications.NotificationConstants
import com.example.notifications.PrayerAlarmScheduler
import com.example.ai.AiStudioRepository
import com.example.sensors.LocationHelper
import com.example.sensors.QiblaSensorManager

class NamazTimeApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }

    val prayerRepository: PrayerRepository by lazy {
        PrayerRepository(NetworkClient.alAdhanApi, database.prayerDao())
    }
    val insightRepository: InsightRepository by lazy {
        InsightRepository(NetworkClient.alQuranApi, database.insightDao())
    }
    val quranRepository: QuranRepository by lazy {
        QuranRepository(NetworkClient.alQuranApi, database.surahDao(), database.tasbeehDao())
    }
    val mosqueRepository: MosqueRepository by lazy {
        MosqueRepository(NetworkClient.overpassApi, database.mosqueDao())
    }
    val citySearchRepository: CitySearchRepository by lazy {
        CitySearchRepository(NetworkClient.nominatimApi)
    }
    val aiStudioRepository: AiStudioRepository by lazy {
        AiStudioRepository(this)
    }

    val locationHelper: LocationHelper by lazy { LocationHelper(this) }
    val qiblaSensorManager: QiblaSensorManager by lazy { QiblaSensorManager(this) }
    val alarmScheduler: PrayerAlarmScheduler by lazy { PrayerAlarmScheduler(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationConstants.createChannel(this)
    }
}
