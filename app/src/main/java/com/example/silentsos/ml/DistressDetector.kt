package com.example.silentsos.ml

import com.example.silentsos.data.sensor.AccelerometerHandler
import com.example.silentsos.data.sensor.GyroData
import com.example.silentsos.data.sensor.GyroscopeHandler
import com.example.silentsos.data.sensor.SoundHandler
import com.example.silentsos.domain.model.AppSettings
import com.example.silentsos.domain.model.DistressEvent
import com.example.silentsos.domain.model.SensorData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DistressDetector @Inject constructor(
    private val accHandler: AccelerometerHandler,
    private val gyroHandler: GyroscopeHandler,
    private val soundHandler: SoundHandler,
    private val classifier: DistressClassifier
) {
    companion object {
        private const val WINDOW_SIZE = 20
        private const val COOLDOWN_MS = 5000L
    }

    private val scope = CoroutineScope(Dispatchers.Default)
    private var accJob: Job? = null
    private var gyroJob: Job? = null
    private var soundJob: Job? = null

    // Sliding window of sensor readings
    private val sensorWindow = ArrayDeque<SensorData>(WINDOW_SIZE)

    // Latest individual readings
    private var latestGyroX = 0f
    private var latestGyroY = 0f
    private var latestGyroZ = 0f
    private var latestSound = 0f

    // Cooldown to prevent repeated triggers
    private var lastDistressTime = 0L

    // Exposed flows
    private val _currentSensorData = MutableStateFlow(SensorData())
    val currentSensorData: StateFlow<SensorData> = _currentSensorData.asStateFlow()

    private val _distressEvent = MutableSharedFlow<DistressEvent>(
        replay = 1,
        extraBufferCapacity = 5
    )
    val distressEvent: SharedFlow<DistressEvent> = _distressEvent.asSharedFlow()

    fun start(settings: AppSettings) {
        stop()

        // Collect accelerometer
        accJob = scope.launch {
            accHandler.observe().collect { acc ->
                val sensorData = SensorData(
                    accX = acc.x,
                    accY = acc.y,
                    accZ = acc.z,
                    gyroX = latestGyroX,
                    gyroY = latestGyroY,
                    gyroZ = latestGyroZ,
                    soundLevel = latestSound,
                    accMagnitude = acc.magnitude
                )

                // Update sliding window
                if (sensorWindow.size >= WINDOW_SIZE) sensorWindow.removeFirst()
                sensorWindow.addLast(sensorData)

                // Update UI state
                _currentSensorData.value = sensorData

                // Run classification
                analyzeWindow(settings)
            }
        }

        // Collect gyroscope
        gyroJob = scope.launch {
            gyroHandler.observe().collect { gyro: GyroData ->
                latestGyroX = gyro.x
                latestGyroY = gyro.y
                latestGyroZ = gyro.z
            }
        }

        // Collect sound if enabled
        if (settings.soundDetectionEnabled) {
            soundJob = scope.launch {
                soundHandler.observe().collect { amplitude ->
                    latestSound = amplitude
                }
            }
        }
    }

    fun stop() {
        accJob?.cancel()
        gyroJob?.cancel()
        soundJob?.cancel()
        sensorWindow.clear()
    }
    suspend fun injectTestData(data: SensorData) {
        if (sensorWindow.size >= WINDOW_SIZE) sensorWindow.removeFirst()
        sensorWindow.addLast(data)
        _currentSensorData.value = data
        val settings = com.example.silentsos.domain.model.AppSettings()
        analyzeWindow(settings)
    }
    // For testing only — inject simulated sensor data

    private suspend fun analyzeWindow(settings: AppSettings) {
        if (sensorWindow.size < 5) return

        val now = System.currentTimeMillis()
        if (now - lastDistressTime < COOLDOWN_MS) return

        val features = FeatureExtractor.extract(
            sensorWindow.toList(),
            settings.sensitivity.threshold
        )

        val result = classifier.classify(
            features = features,
            sensitivity = settings.sensitivity,
            soundEnabled = settings.soundDetectionEnabled
        )

        if (result.isDistress) {
            lastDistressTime = now
            _distressEvent.emit(
                DistressEvent(
                    confidence = result.confidence,
                    triggerType = result.triggerType,
                    sensorSnapshot = _currentSensorData.value
                )
            )
        }
    }
}
