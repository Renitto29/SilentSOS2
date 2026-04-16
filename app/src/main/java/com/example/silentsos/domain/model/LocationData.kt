package com.example.silentsos.domain.model

data class LocationData(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toGoogleMapsLink(): String {
        return "https://maps.google.com/?q=$latitude,$longitude"
    }

    fun isValid(): Boolean {
        return latitude != 0.0 && longitude != 0.0
    }
}