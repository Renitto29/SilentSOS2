package com.example.silentsos.ml

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TFLiteModelBridge @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val MODEL_FILE = "distress_model.tflite"
        private const val TAG = "TFLiteModelBridge"

        // Input: [accMag, accVariance, accMax, accSpikes, gyroMax, soundMax]
        private const val INPUT_SIZE = 6
    }

    private var interpreter: Interpreter? = null
    val isModelAvailable: Boolean get() = interpreter != null

    init {
        loadModel()
    }

    private fun loadModel() {
        try {
            val model = loadModelFile()
            interpreter = Interpreter(model)
            Log.d(TAG, "TFLite model loaded successfully")
        } catch (e: Exception) {
            // Model file not present yet — fallback to rule-based
            Log.w(TAG, "TFLite model not found. Using rule-based detection. ${e.message}")
            interpreter = null
        }
    }

    private fun loadModelFile(): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(MODEL_FILE)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            fileDescriptor.startOffset,
            fileDescriptor.declaredLength
        )
    }

    // Returns confidence 0.0-1.0 or null if model unavailable
    fun predict(features: SensorFeatures): Float? {
        val interpreter = interpreter ?: return null

        return try {
            val input = Array(1) {
                floatArrayOf(
                    features.accMean,
                    features.accVariance,
                    features.accMax,
                    features.accSpikeCount.toFloat(),
                    features.gyroMax,
                    features.soundMax
                )
            }
            val output = Array(1) { floatArrayOf(0f) }
            interpreter.run(input, output)
            output[0][0]
        } catch (e: Exception) {
            Log.e(TAG, "TFLite inference error: ${e.message}")
            null
        }
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}