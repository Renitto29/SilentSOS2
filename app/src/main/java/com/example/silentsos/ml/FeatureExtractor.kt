package com.example.silentsos.ml

import com.example.silentsos.domain.model.SensorData
import kotlin.math.sqrt

data class SensorFeatures(
    val accMean: Float,
    val accVariance: Float,
    val accMax: Float,
    val accSpikeCount: Int,
    val gyroMean: Float,
    val gyroMax: Float,
    val soundMax: Float,
    val windowSize: Int
)

object FeatureExtractor {

    fun extract(window: List<SensorData>, threshold: Float): SensorFeatures {
        if (window.isEmpty()) return SensorFeatures(0f, 0f, 0f, 0, 0f, 0f, 0f, 0)

        val accMagnitudes = window.map { it.accMagnitude }
        val gyroMagnitudes = window.map {
            sqrt(it.gyroX * it.gyroX + it.gyroY * it.gyroY + it.gyroZ * it.gyroZ)
        }
        val soundLevels = window.map { it.soundLevel }

        val accMean = accMagnitudes.average().toFloat()
        val accVariance = accMagnitudes
            .map { (it - accMean) * (it - accMean) }
            .average().toFloat()
        val accMax = accMagnitudes.maxOrNull() ?: 0f
        val accSpikeCount = accMagnitudes.count { it > threshold }

        val gyroMean = gyroMagnitudes.average().toFloat()
        val gyroMax = gyroMagnitudes.maxOrNull() ?: 0f
        val soundMax = soundLevels.maxOrNull() ?: 0f

        return SensorFeatures(
            accMean = accMean,
            accVariance = accVariance,
            accMax = accMax,
            accSpikeCount = accSpikeCount,
            gyroMean = gyroMean,
            gyroMax = gyroMax,
            soundMax = soundMax,
            windowSize = window.size
        )
    }
}