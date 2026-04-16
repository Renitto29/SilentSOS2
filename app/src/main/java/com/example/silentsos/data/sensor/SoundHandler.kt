package com.example.silentsos.data.sensor

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class SoundHandler @Inject constructor() {

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        const val DISTRESS_SOUND_THRESHOLD = 8000f
    }

    fun observe(): Flow<Float> = flow {
        val bufferSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT
        )

        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )

        val buffer = ShortArray(bufferSize)

        try {
            audioRecord.startRecording()
            while (true) {
                val read = audioRecord.read(buffer, 0, bufferSize)
                if (read > 0) {
                    var sum = 0L
                    for (i in 0 until read) {
                        sum += abs(buffer[i].toInt())
                    }
                    val amplitude = sum.toFloat() / read
                    emit(amplitude)
                }
                delay(200)
            }
        } finally {
            audioRecord.stop()
            audioRecord.release()
        }
    }.flowOn(Dispatchers.IO)
}
