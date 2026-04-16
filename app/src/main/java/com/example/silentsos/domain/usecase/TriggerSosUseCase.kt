package com.example.silentsos.domain.usecase

import android.content.Context
import android.util.Log
import com.example.silentsos.domain.model.LocationData
import com.example.silentsos.service.EmergencyService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class TriggerSosUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val locationRepository: LocationRepository
) {
    companion object {
        private const val TAG = "TriggerSosUseCase"
    }

    suspend operator fun invoke(): LocationData? {
        val settings = settingsRepository.getSettings()
        val location = locationRepository.getLastKnownLocation()

        if (settings.contacts.isEmpty()) {
            Log.e(TAG, "No emergency contacts configured!")
            return null
        }

        val primaryContact = settings.contacts.first { it.phone.isNotBlank() }
        val locationLink = location?.toGoogleMapsLink() ?: ""

        val message = "🚨 SOS ALERT! I may be in danger and need help immediately."

        Log.d(TAG, "Starting EmergencyService for ${primaryContact.phone}")

        EmergencyService.start(
            context = context,
            phone = primaryContact.phone,
            message = message,
            locationLink = locationLink
        )

        return location
    }

    fun cancelSos() {
        Log.d(TAG, "Cancelling emergency pipeline")
        EmergencyService.cancel(context)
    }
}