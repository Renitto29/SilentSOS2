package com.example.silentsos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.silentsos.domain.model.AppSettings
import com.example.silentsos.domain.model.DetectionState
import com.example.silentsos.domain.model.DistressEvent
import com.example.silentsos.domain.model.EmergencyContact
import com.example.silentsos.domain.model.LocationData
import com.example.silentsos.domain.model.SensorData
import com.example.silentsos.domain.model.SensitivityLevel
import com.example.silentsos.domain.usecase.LocationRepository
import com.example.silentsos.domain.usecase.SettingsRepository
import com.example.silentsos.domain.usecase.TriggerSosUseCase
import com.example.silentsos.ml.DistressDetector
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.silentsos.ml.SensorSimulator
@HiltViewModel
class MainViewModel @Inject constructor(
    private val distressDetector: DistressDetector,
    private val settingsRepository: SettingsRepository,
    private val locationRepository: LocationRepository,
    private val triggerSosUseCase: TriggerSosUseCase,
    private val sensorSimulator: SensorSimulator
) : ViewModel() {
    // ── UI State flows ────────────────────────────────────────────

    private val _detectionState = MutableStateFlow<DetectionState>(DetectionState.Idle)
    val detectionState: StateFlow<DetectionState> = _detectionState.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _sensorData = MutableStateFlow(SensorData())
    val sensorData: StateFlow<SensorData> = _sensorData.asStateFlow()

    private val _location = MutableStateFlow<LocationData?>(null)
    val location: StateFlow<LocationData?> = _location.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    // ── Internal ──────────────────────────────────────────────────

    private var countdownJob: Job? = null
    private var distressListenerJob: Job? = null
    private var sensorListenerJob: Job? = null

    init {
        loadSettings()
        fetchLocation()
    }

    // ── Settings ──────────────────────────────────────────────────

    private fun loadSettings() {
        viewModelScope.launch {
            settingsRepository.getSettingsFlow().collect { settings ->
                _settings.value = settings
            }
        }
    }

    fun setSensitivity(level: SensitivityLevel) {
        viewModelScope.launch {
            settingsRepository.setSensitivity(level)
        }
    }

    fun setCountdownSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsRepository.setCountdownSeconds(seconds)
        }
    }

    fun addContact(contact: EmergencyContact) {
        viewModelScope.launch {
            settingsRepository.addContact(contact)
        }
    }

    fun removeContact(id: Int) {
        viewModelScope.launch {
            settingsRepository.removeContact(id)
        }
    }

    fun setSoundDetectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundDetectionEnabled(enabled)
        }
    }

    fun setMlDetectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setMlDetectionEnabled(enabled)
        }
    }

    // ── Location ──────────────────────────────────────────────────

    private fun fetchLocation() {
        viewModelScope.launch {
            _location.value = locationRepository.getLastKnownLocation()
        }
    }

    // ── Monitoring ────────────────────────────────────────────────

    fun startMonitoring() {
        if (_isMonitoring.value) return

        _isMonitoring.value = true
        _detectionState.value = DetectionState.Monitoring

        // Start detector with current settings
        distressDetector.start(_settings.value)

        // Listen for sensor data updates
        sensorListenerJob = viewModelScope.launch {
            distressDetector.currentSensorData.collect { data ->
                _sensorData.value = data
            }
        }

        // Listen for distress events
        distressListenerJob = viewModelScope.launch {
            distressDetector.distressEvent.collect { event ->
                onDistressDetected(event)
            }
        }
    }

    fun stopMonitoring() {
        _isMonitoring.value = false
        _detectionState.value = DetectionState.Idle
        distressDetector.stop()
        sensorListenerJob?.cancel()
        distressListenerJob?.cancel()
        countdownJob?.cancel()
    }

    // ── Distress Flow ─────────────────────────────────────────────

    private fun onDistressDetected(event: DistressEvent) {
        countdownJob?.cancel()
        _detectionState.value = DetectionState.DistressDetected(event)

        // Start countdown after short delay
        countdownJob = viewModelScope.launch {
            delay(1000L)
            startCountdown(event)
        }
    }

    private suspend fun startCountdown(event: DistressEvent) {
        val totalSeconds = _settings.value.countdownSeconds

        for (secondsLeft in totalSeconds downTo 1) {
            _detectionState.value = DetectionState.CountingDown(secondsLeft, event)
            delay(1000L)

            // Check if cancelled
            if (_detectionState.value is DetectionState.Idle ||
                _detectionState.value is DetectionState.Monitoring
            ) return
        }

        // Countdown finished — trigger SOS
        triggerSos()
    }

    fun cancelSos() {
        countdownJob?.cancel()
        triggerSosUseCase.cancelSos()
        _detectionState.value = if (_isMonitoring.value) {
            DetectionState.Monitoring
        } else {
            DetectionState.Idle
        }
    }
    fun simulateDistress() {
        if (!_isMonitoring.value) startMonitoring()
        viewModelScope.launch {
            sensorSimulator.simulateFallEvent().collect { simulatedData ->
                distressDetector.injectTestData(simulatedData)
            }
        }
    }
    fun triggerManualSos() {
        val event = DistressEvent(
            confidence = 1.0f,
            triggerType = com.example.silentsos.domain.model.TriggerType.MANUAL
        )
        onDistressDetected(event)
    }

    private fun triggerSos() {
        viewModelScope.launch {
            val location = locationRepository.getLastKnownLocation()
                ?: _location.value
            _location.value = location
            triggerSosUseCase()
            _detectionState.value = DetectionState.SosSent
        }
    }

    // ── Cleanup ───────────────────────────────────────────────────

    override fun onCleared() {
        super.onCleared()
        distressDetector.stop()
    }
}