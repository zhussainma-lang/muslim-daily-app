package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

interface AlQuranApiService {
    @GET("v1/surah")
    suspend fun getAllSurahs(): AlQuranSurahListResponse

    @GET("v1/ayah/{ayahReference}/editions/quran-uthmani,en.sahih")
    suspend fun getAyahWithTranslation(
        @Path("ayahReference") ayahNumber: Int
    ): AlQuranAyahEditionResponse
}

@JsonClass(generateAdapter = true)
data class AlQuranSurahListResponse(
    val code: Int,
    val status: String,
    val data: List<AlQuranSurahDto>
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahDto(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val numberOfAyahs: Int,
    val revelationType: String
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahEditionResponse(
    val code: Int,
    val status: String,
    val data: List<AlQuranAyahEditionDto>
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahEditionDto(
    val number: Int,
    val text: String,
    val surah: AlQuranAyahSurahDto,
    val numberInSurah: Int
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahSurahDto(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String
)
