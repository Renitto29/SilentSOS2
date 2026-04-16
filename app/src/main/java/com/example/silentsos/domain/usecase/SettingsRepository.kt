package com.example.silentsos.domain.usecase

import com.example.silentsos.domain.model.AppSettings
import com.example.silentsos.domain.model.EmergencyContact
import com.example.silentsos.domain.model.SensitivityLevel
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getSettingsFlow(): Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun setSensitivity(level: SensitivityLevel)
    suspend fun setCountdownSeconds(seconds: Int)
    suspend fun addContact(contact: EmergencyContact)
    suspend fun removeContact(id: Int)
    suspend fun setSoundDetectionEnabled(enabled: Boolean)
    suspend fun setMlDetectionEnabled(enabled: Boolean)
}