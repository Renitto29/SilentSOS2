package com.example.silentsos.domain.model

data class DistressEvent(
    val timestamp: Long = System.currentTimeMillis(),
    val confidence: Float = 0f,       // 0.0 to 1.0
    val triggerType: TriggerType = TriggerType.SENSOR,
    val sensorSnapshot: SensorData? = null
)

enum class TriggerType {
    SENSOR,      // Accelerometer / gyroscope spike
    SOUND,       // Loud sound detected
    MANUAL,      // User pressed SOS manually
    ML           // ML model classified as distress
}