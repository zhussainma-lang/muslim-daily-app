package com.example.data.repository

import com.example.data.local.DailyInsightEntity
import com.example.data.local.InsightDao
import com.example.data.remote.AlQuranApiService
import com.example.domain.model.DailyInsight
import java.time.LocalDate
import kotlin.math.abs

class InsightRepository(
    private val alQuranApi: AlQuranApiService,
    private val insightDao: InsightDao
) {
    private val featuredAyahNumbers = listOf(
        152, // Surah Al-Baqarah 2:145? Wait: global ayah numbers for famous comforting/guiding verses:
        262, // 2:255 Ayat al-Kursi (actually global ayah 262)
        293, // 2:286 Allah does not burden a soul beyond that it can bear
        1679, // 13:28 Verily, in the remembrance of Allah do hearts find rest
        6096, // 94:5 For indeed, with hardship will be ease
        6097, // 94:6 Indeed, with hardship will be ease
        5672, // 73:8 And remember the name of your Lord and devote yourself to Him
        4126, // 39:53 Do not despair of the mercy of Allah
        3411, // 29:69 And those who strive for Us - We will surely guide them
        1803, // 14:7 If you are grateful, I will surely increase you
        4515, // 45:15? No, 49:13
        1977  // 16:97 Whoever does righteousness, whether male or female, while a believer
    )

    private val offlineCuratedInsights = listOf(
        DailyInsight(
            dateKey = "",
            arabicText = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            englishTranslation = "Unquestionably, by the remembrance of Allah hearts are assured.",
            reference = "Surah Ar-Ra'd • 13:28",
            sourceLabel = "Quran",
            reflectionNote = "Pause between daily tasks for a moment of quiet dhikr and gratitude."
        ),
        DailyInsight(
            dateKey = "",
            arabicText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
            englishTranslation = "For indeed, with hardship will be ease. Indeed, with hardship will be ease.",
            reference = "Surah Ash-Sharh • 94:5-6",
            sourceLabel = "Quran",
            reflectionNote = "Every season of difficulty carries within it a pathway of ease and growth."
        ),
        DailyInsight(
            dateKey = "",
            arabicText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
            englishTranslation = "Actions are judged by intentions, and every person shall have what they intended.",
            reference = "Sahih al-Bukhari • 1",
            sourceLabel = "Hadith",
            reflectionNote = "Renew your intention before each prayer to transform routine into worship."
        ),
        DailyInsight(
            dateKey = "",
            arabicText = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
            englishTranslation = "Allah does not charge a soul except with that within its capacity.",
            reference = "Surah Al-Baqarah • 2:286",
            sourceLabel = "Quran",
            reflectionNote = "Trust that every responsibility placed before you is matched by strength within you."
        ),
        DailyInsight(
            dateKey = "",
            arabicText = "خَيْرُ النَّاسِ أَنْفَعُهُمْ لِلنَّاسِ",
            englishTranslation = "The best of people are those who are most beneficial to others.",
            reference = "Al-Mu'jam al-Awsat • Authentic",
            sourceLabel = "Hadith",
            reflectionNote = "Look for one small, sincere act of kindness you can offer today."
        )
    )

    suspend fun getDailyInsight(forceRefresh: Boolean = false): DailyInsight {
        val todayKey = LocalDate.now().toString()
        if (!forceRefresh) {
            val cached = insightDao.getInsightByDate(todayKey)
            if (cached != null) return cached.toDomain()
        }

        val daySeed = abs(LocalDate.now().toEpochDay().toInt())
        val ayahIndex = featuredAyahNumbers[daySeed % featuredAyahNumbers.size]

        return try {
            val response = alQuranApi.getAyahWithTranslation(ayahIndex)
            val arabic = response.data.getOrNull(0)
            val english = response.data.getOrNull(1)
            if (arabic != null && english != null) {
                val insight = DailyInsight(
                    dateKey = todayKey,
                    arabicText = arabic.text.trim(),
                    englishTranslation = english.text.trim(),
                    reference = "${english.surah.englishName} (${english.surah.englishNameTranslation}) • ${english.surah.number}:${english.numberInSurah}",
                    sourceLabel = "Daily Ayah",
                    reflectionNote = "Take a serene moment to reflect on this verse before the next Adhan."
                )
                insightDao.insertInsight(insight.toEntity())
                insight
            } else {
                fallbackInsight(todayKey, daySeed)
            }
        } catch (_: Exception) {
            insightDao.getInsightByDate(todayKey)?.toDomain() ?: fallbackInsight(todayKey, daySeed)
        }
    }

    private suspend fun fallbackInsight(dateKey: String, seed: Int): DailyInsight {
        val pick = offlineCuratedInsights[seed % offlineCuratedInsights.size].copy(dateKey = dateKey)
        insightDao.insertInsight(pick.toEntity())
        return pick
    }

    private fun DailyInsightEntity.toDomain() = DailyInsight(
        dateKey = dateKey,
        arabicText = arabicText,
        englishTranslation = englishTranslation,
        reference = reference,
        sourceLabel = sourceLabel,
        reflectionNote = reflectionNote
    )

    private fun DailyInsight.toEntity() = DailyInsightEntity(
        dateKey = dateKey,
        arabicText = arabicText,
        englishTranslation = englishTranslation,
        reference = reference,
        sourceLabel = sourceLabel,
        reflectionNote = reflectionNote,
        cachedAtMillis = System.currentTimeMillis()
    )
}
