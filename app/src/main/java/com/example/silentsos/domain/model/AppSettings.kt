package com.example.silentsos.domain.model

data class AppSettings(
    val sensitivity: SensitivityLevel = SensitivityLevel.MEDIUM,
    val countdownSeconds: Int = 10,
    val contacts: List<EmergencyContact> = emptyList(),
    val soundDetectionEnabled: Boolean = true,
    val mlDetectionEnabled: Boolean = true
)

enum class SensitivityLevel(val label: String, val threshold: Float) {
    LOW("Low", 18f),
    MEDIUM("Medium", 13f),
    HIGH("High", 8f)
}