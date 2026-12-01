package com.example.data.repository

import com.example.data.local.SurahDao
import com.example.data.local.SurahEntity
import com.example.data.local.TasbeehDao
import com.example.data.local.TasbeehEntity
import com.example.data.remote.AlQuranApiService
import com.example.domain.model.SurahInfo
import com.example.domain.model.TasbeehPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QuranRepository(
    private val alQuranApi: AlQuranApiService,
    private val surahDao: SurahDao,
    private val tasbeehDao: TasbeehDao
) {
    val surahsFlow: Flow<List<SurahInfo>> = surahDao.observeAllSurahs().map { entities ->
        entities.map {
            SurahInfo(
                number = it.number,
                nameArabic = it.nameArabic,
                englishName = it.englishName,
                englishTranslation = it.englishTranslation,
                ayahCount = it.ayahCount,
                revelationType = it.revelationType
            )
        }
    }

    val tasbeehPresetsFlow: Flow<List<TasbeehPreset>> = tasbeehDao.observeAllPresets().map { list ->
        list.map {
            TasbeehPreset(
                id = it.id,
                arabicText = it.arabicText,
                transliteration = it.transliteration,
                meaning = it.meaning,
                targetCount = it.targetCount,
                currentCount = it.currentCount,
                lifetimeCount = it.lifetimeCount,
                completedRounds = it.completedRounds,
                isCustom = it.isCustom
            )
        }
    }

    suspend fun ensureSurahsLoaded() {
        val currentCount = surahDao.countSurahs()
        if (currentCount == 0) {
            surahDao.insertAll(bundledEssentialSurahs)
        }
        if (currentCount < 114) {
            runCatching {
                val remote = alQuranApi.getAllSurahs()
                val entities = remote.data.map {
                    SurahEntity(
                        number = it.number,
                        nameArabic = it.name,
                        englishName = it.englishName,
                        englishTranslation = it.englishNameTranslation,
                        ayahCount = it.numberOfAyahs,
                        revelationType = it.revelationType
                    )
                }
                if (entities.isNotEmpty()) {
                    surahDao.insertAll(entities)
                }
            }
        }
    }

    suspend fun ensureDefaultTasbeehPresets() {
        if (tasbeehDao.countPresets() == 0) {
            tasbeehDao.insertAll(
                listOf(
                    TasbeehEntity(
                        arabicText = "سُبْحَانَ اللَّهِ",
                        transliteration = "SubhanAllah",
                        meaning = "Glory be to Allah",
                        targetCount = 33,
                        currentCount = 0,
                        lifetimeCount = 0,
                        completedRounds = 0
                    ),
                    TasbeehEntity(
                        arabicText = "الْحَمْدُ لِلَّهِ",
                        transliteration = "Alhamdulillah",
                        meaning = "All praise is due to Allah",
                        targetCount = 33,
                        currentCount = 0,
                        lifetimeCount = 0,
                        completedRounds = 0
                    ),
                    TasbeehEntity(
                        arabicText = "اللَّهُ أَكْبَرُ",
                        transliteration = "Allahu Akbar",
                        meaning = "Allah is the Greatest",
                        targetCount = 34,
                        currentCount = 0,
                        lifetimeCount = 0,
                        completedRounds = 0
                    ),
                    TasbeehEntity(
                        arabicText = "أَسْتَغْفِرُ اللَّهَ",
                        transliteration = "Astaghfirullah",
                        meaning = "I seek forgiveness from Allah",
                        targetCount = 100,
                        currentCount = 0,
                        lifetimeCount = 0,
                        completedRounds = 0
                    ),
                    TasbeehEntity(
                        arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ",
                        transliteration = "La ilaha illallah",
                        meaning = "There is no deity worthy of worship except Allah",
                        targetCount = 100,
                        currentCount = 0,
                        lifetimeCount = 0,
                        completedRounds = 0
                    )
                )
            )
        }
    }

    suspend fun incrementTasbeeh(preset: TasbeehPreset) {
        val nextCount = preset.currentCount + 1
        val reachedTarget = preset.targetCount > 0 && nextCount >= preset.targetCount
        val finalCount = if (reachedTarget) 0 else nextCount
        val rounds = if (reachedTarget) preset.completedRounds + 1 else preset.completedRounds
        tasbeehDao.updateCounts(
            id = preset.id,
            currentCount = finalCount,
            lifetimeCount = preset.lifetimeCount + 1,
            completedRounds = rounds
        )
    }

    suspend fun resetTasbeeh(preset: TasbeehPreset) {
        tasbeehDao.updateCounts(
            id = preset.id,
            currentCount = 0,
            lifetimeCount = preset.lifetimeCount,
            completedRounds = preset.completedRounds
        )
    }

    suspend fun updateTasbeehTarget(id: Long, targetCount: Int) {
        tasbeehDao.updateTarget(id, targetCount)
    }

    suspend fun addCustomDhikr(arabic: String, transliteration: String, meaning: String, target: Int) {
        tasbeehDao.insert(
            TasbeehEntity(
                arabicText = arabic.ifBlank { transliteration },
                transliteration = transliteration,
                meaning = meaning,
                targetCount = target,
                currentCount = 0,
                lifetimeCount = 0,
                completedRounds = 0,
                isCustom = true
            )
        )
    }

    suspend fun deleteCustomDhikr(id: Long) {
        tasbeehDao.deleteCustom(id)
    }

    private val bundledEssentialSurahs = listOf(
        SurahEntity(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Faatiha", "The Opening", 7, "Meccan"),
        SurahEntity(2, "سُورَةُ البَقَرَةِ", "Al-Baqara", "The Cow", 286, "Medinan"),
        SurahEntity(18, "سُورَةُ الكَهْفِ", "Al-Kahf", "The Cave", 110, "Meccan"),
        SurahEntity(36, "سُورَةُ يسٓ", "Yaseen", "Yaseen", 83, "Meccan"),
        SurahEntity(55, "سُورَةُ الرَّحْمَٰن", "Ar-Rahmaan", "The Beneficent", 78, "Medinan"),
        SurahEntity(56, "سُورَةُ الوَاقِعَةِ", "Al-Waaqia", "The Inevitable", 96, "Meccan"),
        SurahEntity(67, "سُورَةُ المُلْكِ", "Al-Mulk", "The Sovereignty", 30, "Meccan"),
        SurahEntity(87, "سُورَةُ الأَعْلَىٰ", "Al-A'laa", "The Most High", 19, "Meccan"),
        SurahEntity(93, "سُورَةُ الضُّحَىٰ", "Ad-Dhuhaa", "The Morning Hours", 11, "Meccan"),
        SurahEntity(94, "سُورَةُ الشَّرْحِ", "Ash-Sharh", "The Consolation", 8, "Meccan"),
        SurahEntity(112, "سُورَةُ الإِخْلَاصِ", "Al-Ikhlaas", "Sincerity", 4, "Meccan"),
        SurahEntity(113, "سُورَةُ الفَلَقِ", "Al-Falaq", "The Dawn", 5, "Meccan"),
        SurahEntity(114, "سُورَةُ النَّاسِ", "An-Naas", "Mankind", 6, "Meccan")
    )
}
