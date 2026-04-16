package com.example.silentsos.ml

import com.example.silentsos.domain.model.SensorData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sin
import kotlin.random.Random

@Singleton
class SensorSimulator @Inject constructor() {

    // Simulate a sudden fall/attack event
    fun simulateFallEvent(): Flow<SensorData> = flow {
        // Phase 1: Normal movement (5 readings)
        repeat(5) {
            emit(normalReading())
            delay(200)
        }

        // Phase 2: Sudden impact spike
        emit(SensorData(
            accX = 18f, accY = -15f, accZ = 22f,
            accMagnitude = 32f,
            gyroX = 4.5f, gyroY = -3.2f, gyroZ = 5.1f,
            soundLevel = 7500f
        ))
        delay(200)

        // Phase 3: Erratic movement after impact
        repeat(5) { i ->
            emit(SensorData(
                accX = Random.nextFloat() * 20 - 10,
                accY = Random.nextFloat() * 20 - 10,
                accZ = Random.nextFloat() * 20 - 10,
                accMagnitude = 15f + Random.nextFloat() * 10,
                gyroX = Random.nextFloat() * 6 - 3,
                gyroY = Random.nextFloat() * 6 - 3,
                gyroZ = Random.nextFloat() * 6 - 3,
                soundLevel = 5000f + Random.nextFloat() * 3000
            ))
            delay(200)
        }

        // Phase 4: Stillness (victim not moving)
        repeat(5) {
            emit(SensorData(
                accX = 0.1f, accY = 0.1f, accZ = 9.8f,
                accMagnitude = 9.81f
            ))
            delay(200)
        }
    }

    // Simulate walking/running (should NOT trigger SOS)
    fun simulateNormalActivity(): Flow<SensorData> = flow {
        repeat(20) { i ->
            val t = i * 0.3f
            emit(SensorData(
                accX = sin(t) * 3f,
                accY = sin(t + 1f) * 2f,
                accZ = 9.8f + sin(t * 2) * 1f,
                accMagnitude = 9.8f + sin(t) * 2f,
                gyroX = sin(t) * 0.5f,
                gyroY = 0.2f,
                gyroZ = 0.1f
            ))
            delay(200)
        }
    }

    private fun normalReading() = SensorData(
        accX = Random.nextFloat() * 2 - 1,
        accY = Random.nextFloat() * 2 - 1,
        accZ = 9.8f + Random.nextFloat() * 0.5f,
        accMagnitude = 9.8f + Random.nextFloat() * 1f,
        gyroX = Random.nextFloat() * 0.3f,
        gyroY = Random.nextFloat() * 0.3f,
        gyroZ = Random.nextFloat() * 0.3f
    )
}