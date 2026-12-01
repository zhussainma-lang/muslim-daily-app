package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AlAdhanApiService {
    @GET("v1/calendar/{year}/{month}")
    suspend fun getMonthlyCalendar(
        @Path("year") year: Int,
        @Path("month") month: Int,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int,
        @Query("school") school: Int
    ): AlAdhanCalendarResponse

    @GET("v1/timings/{timestamp}")
    suspend fun getDailyTimings(
        @Path("timestamp") timestampSeconds: Long,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int,
        @Query("school") school: Int
    ): AlAdhanTimingsResponse
}

@JsonClass(generateAdapter = true)
data class AlAdhanCalendarResponse(
    val code: Int,
    val status: String,
    val data: List<AlAdhanDayData>
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsResponse(
    val code: Int,
    val status: String,
    val data: AlAdhanDayData
)

@JsonClass(generateAdapter = true)
data class AlAdhanDayData(
    val timings: AlAdhanTimings,
    val date: AlAdhanDate,
    val meta: AlAdhanMeta
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimings(
    @Json(name = "Fajr") val fajr: String,
    @Json(name = "Sunrise") val sunrise: String,
    @Json(name = "Dhuhr") val dhuhr: String,
    @Json(name = "Asr") val asr: String,
    @Json(name = "Maghrib") val maghrib: String,
    @Json(name = "Isha") val isha: String,
    @Json(name = "Imsak") val imsak: String
)

@JsonClass(generateAdapter = true)
data class AlAdhanDate(
    val readable: String,
    val gregorian: AlAdhanGregorian,
    val hijri: AlAdhanHijri
)

@JsonClass(generateAdapter = true)
data class AlAdhanGregorian(
    val date: String // dd-MM-yyyy
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijri(
    val day: String,
    val month: AlAdhanHijriMonth,
    val year: String,
    val holidays: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriMonth(
    val number: Int,
    val en: String,
    val ar: String
)

@JsonClass(generateAdapter = true)
data class AlAdhanMeta(
    val timezone: String
)
