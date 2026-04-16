package com.example.silentsos.ml

import android.util.Log
import com.example.silentsos.domain.model.SensitivityLevel
import com.example.silentsos.domain.model.TriggerType
import javax.inject.Inject
import javax.inject.Singleton

data class ClassificationResult(
    val isDistress: Boolean,
    val confidence: Float,
    val triggerType: TriggerType
)

@Singleton
class DistressClassifier @Inject constructor(
    private val tfliteBridge: TFLiteModelBridge
) {
    companion object {
        private const val TAG = "DistressClassifier"
    }

    fun classify(
        features: SensorFeatures,
        sensitivity: SensitivityLevel,
        soundEnabled: Boolean
    ): ClassificationResult {

        // ── Try TFLite first ──────────────────────────────────────
        if (tfliteBridge.isModelAvailable) {
            val mlConfidence = tfliteBridge.predict(features)
            if (mlConfidence != null) {
                Log.d(TAG, "TFLite confidence: $mlConfidence")
                val threshold = getConfidenceThreshold(sensitivity)
                return ClassificationResult(
                    isDistress = mlConfidence >= threshold,
                    confidence = mlConfidence,
                    triggerType = TriggerType.ML
                )
            }
        }

        // ── Fallback: Rule-based classifier ───────────────────────
        Log.d(TAG, "Using rule-based classifier")
        return ruleBasedClassify(features, sensitivity, soundEnabled)
    }

    private fun ruleBasedClassify(
        features: SensorFeatures,
        sensitivity: SensitivityLevel,
        soundEnabled: Boolean
    ): ClassificationResult {
        var score = 0f
        var dominantTrigger = TriggerType.SENSOR

        // Rule 1: High acceleration spike (weight 0.35)
        if (features.accMax > sensitivity.threshold) {
            val spikeIntensity = (features.accMax - sensitivity.threshold) /
                    sensitivity.threshold
            score += 0.35f * spikeIntensity.coerceAtMost(1f)
        }

        // Rule 2: Multiple spikes (weight 0.25)
        if (features.accSpikeCount >= 2) {
            score += 0.25f * (features.accSpikeCount / 5f).coerceAtMost(1f)
        }

        // Rule 3: High variance (weight 0.20)
        if (features.accVariance > 10f) {
            score += 0.20f * (features.accVariance / 50f).coerceAtMost(1f)
        }

        // Rule 4: Gyroscope rotation (weight 0.15)
        if (features.gyroMax > 3.0f) {
            score += 0.15f * (features.gyroMax / 10f).coerceAtMost(1f)
        }

        // Rule 5: Sound spike (weight 0.05 bonus)
        if (soundEnabled && features.soundMax > 6000f) {
            score += 0.05f
            if (score > 0.6f) dominantTrigger = TriggerType.SOUND
        }

        if (score > 0.5f) dominantTrigger = TriggerType.ML

        val confidence = score.coerceIn(0f, 1f)
        return ClassificationResult(
            isDistress = confidence >= getConfidenceThreshold(sensitivity),
            confidence = confidence,
            triggerType = dominantTrigger
        )
    }

    private fun getConfidenceThreshold(sensitivity: SensitivityLevel) =
        when (sensitivity) {
            SensitivityLevel.HIGH -> 0.35f
            SensitivityLevel.MEDIUM -> 0.50f
            SensitivityLevel.LOW -> 0.65f
        }
}