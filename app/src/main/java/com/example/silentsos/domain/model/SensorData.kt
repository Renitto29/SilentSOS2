package com.example.silentsos.domain.model

data class SensorData(
    val timestamp: Long = System.currentTimeMillis(),
    val accX: Float = 0f,
    val accY: Float = 0f,
    val accZ: Float = 0f,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val soundLevel: Float = 0f,
    val accMagnitude: Float = 0f
)