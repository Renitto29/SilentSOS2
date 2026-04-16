package com.example.silentsos.data

import android.content.Context
import android.content.SharedPreferences
import com.example.silentsos.domain.model.AppSettings
import com.example.silentsos.domain.model.EmergencyContact
import com.example.silentsos.domain.model.SensitivityLevel
import com.example.silentsos.domain.usecase.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("silentsos_prefs", Context.MODE_PRIVATE)

    private val _settingsFlow = MutableStateFlow(loadSettings())

    override fun getSettingsFlow(): Flow<AppSettings> = _settingsFlow.asStateFlow()

    override suspend fun getSettings(): AppSettings = loadSettings()

    override suspend fun setSensitivity(level: SensitivityLevel) {
        prefs.edit().putString(KEY_SENSITIVITY, level.name).apply()
        refreshFlow()
    }

    override suspend fun setCountdownSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_COUNTDOWN, seconds).apply()
        refreshFlow()
    }

    override suspend fun addContact(contact: EmergencyContact) {
        val contacts = loadContacts().toMutableList()
        val newContact = contact.copy(id = System.currentTimeMillis().toInt())
        contacts.add(newContact)
        saveContacts(contacts)
        refreshFlow()
    }

    override suspend fun removeContact(id: Int) {
        val contacts = loadContacts().filter { it.id != id }
        saveContacts(contacts)
        refreshFlow()
    }

    override suspend fun setSoundDetectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
        refreshFlow()
    }

    override suspend fun setMlDetectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ML, enabled).apply()
        refreshFlow()
    }

    // ── Private helpers ──────────────────────────────────────────

    private fun loadSettings(): AppSettings {
        val sensitivityName = prefs.getString(KEY_SENSITIVITY, SensitivityLevel.MEDIUM.name)
        val sensitivity = try {
            SensitivityLevel.valueOf(sensitivityName ?: SensitivityLevel.MEDIUM.name)
        } catch (e: IllegalArgumentException) {
            SensitivityLevel.MEDIUM
        }
        return AppSettings(
            sensitivity = sensitivity,
            countdownSeconds = prefs.getInt(KEY_COUNTDOWN, 10),
            contacts = loadContacts(),
            soundDetectionEnabled = prefs.getBoolean(KEY_SOUND, true),
            mlDetectionEnabled = prefs.getBoolean(KEY_ML, true)
        )
    }

    private fun loadContacts(): List<EmergencyContact> {
        val count = prefs.getInt(KEY_CONTACT_COUNT, 0)
        return (0 until count).map { i ->
            EmergencyContact(
                id = prefs.getInt("${KEY_CONTACT_ID}_$i", i),
                name = prefs.getString("${KEY_CONTACT_NAME}_$i", "") ?: "",
                phone = prefs.getString("${KEY_CONTACT_PHONE}_$i", "") ?: "",
                email = prefs.getString("${KEY_CONTACT_EMAIL}_$i", "") ?: ""
            )
        }
    }

    private fun saveContacts(contacts: List<EmergencyContact>) {
        val editor = prefs.edit()
        editor.putInt(KEY_CONTACT_COUNT, contacts.size)
        contacts.forEachIndexed { i, contact ->
            editor.putInt("${KEY_CONTACT_ID}_$i", contact.id)
            editor.putString("${KEY_CONTACT_NAME}_$i", contact.name)
            editor.putString("${KEY_CONTACT_PHONE}_$i", contact.phone)
            editor.putString("${KEY_CONTACT_EMAIL}_$i", contact.email)
        }
        editor.apply()
    }

    private fun refreshFlow() {
        _settingsFlow.value = loadSettings()
    }

    companion object {
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_COUNTDOWN = "countdown"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_ML = "ml_enabled"
        private const val KEY_CONTACT_COUNT = "contact_count"
        private const val KEY_CONTACT_ID = "contact_id"
        private const val KEY_CONTACT_NAME = "contact_name"
        private const val KEY_CONTACT_PHONE = "contact_phone"
        private const val KEY_CONTACT_EMAIL = "contact_email"
    }
}