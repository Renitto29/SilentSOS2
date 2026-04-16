package com.example.silentsos.domain.model

sealed class DetectionState {
    object Idle : DetectionState()
    object Monitoring : DetectionState()
    data class DistressDetected(val event: DistressEvent) : DetectionState()
    data class CountingDown(val secondsRemaining: Int, val event: DistressEvent) : DetectionState()
    object SosSent : DetectionState()
}
