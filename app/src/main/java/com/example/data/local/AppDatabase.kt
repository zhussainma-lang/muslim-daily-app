package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_prayer_days")
data class CachedPrayerDayEntity(
    @PrimaryKey val cacheKey: String, // "${dateKey}_${methodId}_${schoolId}"
    val dateKey: String,              // "yyyy-MM-dd"
    val yearMonthKey: String,         // "yyyy-MM"
    val gregorianReadable: String,
    val hijriDay: Int,
    val hijriMonthEn: String,
    val hijriMonthAr: String,
    val hijriMonthNumber: Int,
    val hijriYear: Int,
    val hijriHolidaysJoined: String,
    val imsak24: String,
    val fajr24: String,
    val sunrise24: String,
    val dhuhr24: String,
    val asr24: String,
    val maghrib24: String,
    val isha24: String,
    val timezone: String,
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val methodId: Int,
    val schoolId: Int,
    val lastUpdatedMillis: Long
)

@Entity(tableName = "daily_insights")
data class DailyInsightEntity(
    @PrimaryKey val dateKey: String,
    val arabicText: String,
    val englishTranslation: String,
    val reference: String,
    val sourceLabel: String,
    val reflectionNote: String,
    val cachedAtMillis: Long
)

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val englishName: String,
    val englishTranslation: String,
    val ayahCount: Int,
    val revelationType: String
)

@Entity(tableName = "tasbeeh_presets")
data class TasbeehEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val arabicText: String,
    val transliteration: String,
    val meaning: String,
    val targetCount: Int,
    val currentCount: Int,
    val lifetimeCount: Long,
    val completedRounds: Int,
    val isCustom: Boolean = false
)

@Entity(tableName = "cached_mosques")
data class CachedMosqueEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Float,
    val bearingDegrees: Float,
    val searchLat: Double,
    val searchLon: Double,
    val cachedAtMillis: Long
)

@Dao
interface PrayerDao {
    @Query("SELECT * FROM cached_prayer_days WHERE dateKey = :dateKey AND methodId = :methodId AND schoolId = :schoolId LIMIT 1")
    suspend fun getDaySchedule(dateKey: String, methodId: Int, schoolId: Int): CachedPrayerDayEntity?

    @Query("SELECT * FROM cached_prayer_days WHERE dateKey = :dateKey ORDER BY lastUpdatedMillis DESC LIMIT 1")
    suspend fun getAnyDaySchedule(dateKey: String): CachedPrayerDayEntity?

    @Query("SELECT * FROM cached_prayer_days WHERE yearMonthKey = :yearMonthKey AND methodId = :methodId AND schoolId = :schoolId ORDER BY dateKey ASC")
    fun observeMonthSchedule(yearMonthKey: String, methodId: Int, schoolId: Int): Flow<List<CachedPrayerDayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(days: List<CachedPrayerDayEntity>)
}

@Dao
interface InsightDao {
    @Query("SELECT * FROM daily_insights WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getInsightByDate(dateKey: String): DailyInsightEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInsight(insight: DailyInsightEntity)
}

@Dao
interface SurahDao {
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun countSurahs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(surahs: List<SurahEntity>)
}

@Dao
interface TasbeehDao {
    @Query("SELECT * FROM tasbeeh_presets ORDER BY isCustom ASC, id ASC")
    fun observeAllPresets(): Flow<List<TasbeehEntity>>

    @Query("SELECT COUNT(*) FROM tasbeeh_presets")
    suspend fun countPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: TasbeehEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<TasbeehEntity>)

    @Query("UPDATE tasbeeh_presets SET currentCount = :currentCount, lifetimeCount = :lifetimeCount, completedRounds = :completedRounds WHERE id = :id")
    suspend fun updateCounts(id: Long, currentCount: Int, lifetimeCount: Long, completedRounds: Int)

    @Query("UPDATE tasbeeh_presets SET targetCount = :targetCount WHERE id = :id")
    suspend fun updateTarget(id: Long, targetCount: Int)

    @Query("DELETE FROM tasbeeh_presets WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: Long)
}

@Dao
interface MosqueDao {
    @Query("SELECT * FROM cached_mosques ORDER BY distanceMeters ASC")
    fun observeMosques(): Flow<List<CachedMosqueEntity>>

    @Query("DELETE FROM cached_mosques")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(mosques: List<CachedMosqueEntity>)
}

@Database(
    entities = [
        CachedPrayerDayEntity::class,
        DailyInsightEntity::class,
        SurahEntity::class,
        TasbeehEntity::class,
        CachedMosqueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun prayerDao(): PrayerDao
    abstract fun insightDao(): InsightDao
    abstract fun surahDao(): SurahDao
    abstract fun tasbeehDao(): TasbeehDao
    abstract fun mosqueDao(): MosqueDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "namaz_time_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
