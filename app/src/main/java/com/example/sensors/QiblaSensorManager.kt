package com.example.sensors

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object QiblaMath {
    const val KAABA_LAT = 21.422487
    const val KAABA_LON = 39.826206

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val latRad = Math.toRadians(latitude)
        val kaabaLatRad = Math.toRadians(KAABA_LAT)
        val deltaLonRad = Math.toRadians(KAABA_LON - longitude)

        val y = sin(deltaLonRad) * cos(kaabaLatRad)
        val x = cos(latRad) * sin(kaabaLatRad) - sin(latRad) * cos(kaabaLatRad) * cos(deltaLonRad)
        val bearing = Math.toDegrees(atan2(y, x))
        return ((bearing + 360.0) % 360.0).toFloat()
    }

    fun distanceToMakkahKm(latitude: Double, longitude: Double): Int {
        val results = FloatArray(1)
        Location.distanceBetween(latitude, longitude, KAABA_LAT, KAABA_LON, results)
        return (results[0] / 1000f).toInt()
    }
}

class QiblaSensorManager(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val isCompassSupported: Boolean
        get() = rotationSensor != null || (accelSensor != null && magSensor != null)

    fun observeTrueAzimuth(latitude: Double, longitude: Double): Flow<Float> = callbackFlow {
        val declination = runCatching {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)

        var smoothedAzimuth: Float? = null
        val alpha = 0.16f

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasAccel = false
        var hasMag = false

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        fun emitSmoothed(rawDegrees: Float) {
            val trueNorth = ((rawDegrees + declination + 360f) % 360f)
            val prev = smoothedAzimuth
            val next = if (prev == null) {
                trueNorth
            } else {
                var diff = trueNorth - prev
                while (diff > 180f) diff -= 360f
                while (diff < -180f) diff += 360f
                ((prev + alpha * diff) + 360f) % 360f
            }
            smoothedAzimuth = next
            trySend(next)
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                        emitSmoothed(deg)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasAccel = true
                        if (hasMag && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                            emitSmoothed(deg)
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMag = true
                        if (hasAccel && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                            emitSmoothed(deg)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (accelSensor != null && magSensor != null) {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
