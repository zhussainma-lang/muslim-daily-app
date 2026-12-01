package com.example.data.repository

import android.location.Location
import com.example.data.local.CachedMosqueEntity
import com.example.data.local.MosqueDao
import com.example.data.remote.OverpassApiService
import com.example.domain.model.NearbyMosque
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class MosqueRepository(
    private val overpassApi: OverpassApiService,
    private val mosqueDao: MosqueDao
) {
    val mosquesFlow: Flow<List<NearbyMosque>> = mosqueDao.observeMosques().map { list ->
        list.map {
            NearbyMosque(
                id = it.id,
                name = it.name,
                address = it.address,
                latitude = it.latitude,
                longitude = it.longitude,
                distanceMeters = it.distanceMeters,
                bearingDegrees = it.bearingDegrees
            )
        }
    }

    suspend fun refreshNearbyMosques(latitude: Double, longitude: Double, radiusMeters: Int = 10000): Result<Int> {
        return try {
            val query = """
                [out:json][timeout:20];
                (
                  node["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$latitude,$longitude);
                  way["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$latitude,$longitude);
                  relation["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$latitude,$longitude);
                );
                out center tags;
            """.trimIndent()

            val response = overpassApi.queryNearbyMosques(query)
            val now = System.currentTimeMillis()

            val entities = response.elements.mapNotNull { el ->
                val elLat = el.lat ?: el.center?.lat ?: return@mapNotNull null
                val elLon = el.lon ?: el.center?.lon ?: return@mapNotNull null
                val tags = el.tags.orEmpty()
                val name = tags["name"]
                    ?: tags["name:en"]
                    ?: tags["alt_name"]
                    ?: "Mosque / Masjid"
                val streetParts = listOfNotNull(
                    tags["addr:housenumber"],
                    tags["addr:street"],
                    tags["addr:suburb"] ?: tags["addr:city"]
                ).filter { it.isNotBlank() }
                val address = if (streetParts.isNotEmpty()) {
                    streetParts.joinToString(", ")
                } else {
                    String.format(java.util.Locale.US, "%.4f, %.4f", elLat, elLon)
                }

                val results = FloatArray(2)
                Location.distanceBetween(latitude, longitude, elLat, elLon, results)
                val distance = results[0]
                val bearing = calculateBearing(latitude, longitude, elLat, elLon)

                CachedMosqueEntity(
                    id = "${el.type}_${el.id}",
                    name = name,
                    address = address,
                    latitude = elLat,
                    longitude = elLon,
                    distanceMeters = distance,
                    bearingDegrees = bearing,
                    searchLat = latitude,
                    searchLon = longitude,
                    cachedAtMillis = now
                )
            }.sortedBy { it.distanceMeters }

            mosqueDao.clearAll()
            if (entities.isNotEmpty()) {
                mosqueDao.insertAll(entities)
            }
            Result.success(entities.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val deltaLon = Math.toRadians(lon2 - lon1)
        val y = sin(deltaLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLon)
        val theta = Math.toDegrees(atan2(y, x))
        return ((theta + 360.0) % 360.0).toFloat()
    }
}
