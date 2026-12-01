package com.example.data.repository

import com.example.data.remote.NominatimApiService
import com.example.domain.model.CitySearchResult

class CitySearchRepository(
    private val nominatimApi: NominatimApiService
) {
    suspend fun searchCities(query: String): Result<List<CitySearchResult>> {
        if (query.trim().length < 2) return Result.success(emptyList())
        return try {
            val results = nominatimApi.searchCities(query.trim())
            val mapped = results.mapNotNull { place ->
                val lat = place.lat.toDoubleOrNull() ?: return@mapNotNull null
                val lon = place.lon.toDoubleOrNull() ?: return@mapNotNull null
                val addr = place.address
                val city = addr?.city ?: addr?.town ?: addr?.village
                    ?: place.displayName.substringBefore(",").trim()
                val country = addr?.country ?: place.displayName.substringAfterLast(",").trim()
                CitySearchResult(
                    displayName = place.displayName,
                    city = city,
                    country = country,
                    latitude = lat,
                    longitude = lon
                )
            }
            Result.success(mapped)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
