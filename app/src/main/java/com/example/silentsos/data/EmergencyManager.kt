package com.example.silentsos.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.silentsos.MainActivity
import com.example.silentsos.domain.model.EmergencyContact
import com.example.silentsos.domain.model.LocationData
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmergencyManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sosManager: SosManager
) {
    companion object {
        private const val TAG = "EmergencyManager"
        private const val CHANNEL_ID = "sos_emergency_channel"
        private const val NOTIFICATION_ID = 2001
        private const val WHATSAPP_DELAY_MS = 12000L  // 12 seconds
        private const val CALL_DELAY_MS = 12000L       // 12 more seconds
    }

    private val scope = CoroutineScope(Dispatchers.Main)
    private var pipelineJob: Job? = null
    private var isCancelled = false

    // ── Main entry point ──────────────────────────────────────────

    fun startEmergencyPipeline(
        contacts: List<EmergencyContact>,
        location: LocationData?
    ) {
        if (contacts.isEmpty()) {
            Log.e(TAG, "No contacts configured — pipeline aborted")
            return
        }

        isCancelled = false
        Log.d(TAG, "Starting emergency pipeline for ${contacts.size} contacts")

        pipelineJob = scope.launch {

            // ── Stage 1: Send SMS immediately ─────────────────────
            Log.d(TAG, "Stage 1: Sending SMS")
            sosManager.sendSms(contacts, location)
            showCancelNotification()

            // ── Stage 2: Wait — allow cancellation ───────────────
            Log.d(TAG, "Stage 2: Waiting ${WHATSAPP_DELAY_MS}ms for cancellation")
            delay(WHATSAPP_DELAY_MS)

            if (isCancelled) {
                Log.d(TAG, "Pipeline cancelled by user after SMS")
                dismissNotification()
                return@launch
            }

            // ── Stage 3: WhatsApp ─────────────────────────────────
            Log.d(TAG, "Stage 3: Opening WhatsApp")
            contacts.firstOrNull { it.phone.isNotBlank() }?.let {
                sosManager.openWhatsApp(it, location)
            }

            // ── Stage 4: Wait again ───────────────────────────────
            Log.d(TAG, "Stage 4: Waiting ${CALL_DELAY_MS}ms before call")
            delay(CALL_DELAY_MS)

            if (isCancelled) {
                Log.d(TAG, "Pipeline cancelled by user before call")
                dismissNotification()
                return@launch
            }

            // ── Stage 5: Emergency call ───────────────────────────
            Log.d(TAG, "Stage 5: Making emergency call")
            contacts.firstOrNull { it.phone.isNotBlank() }?.let {
                sosManager.makeCall(it)
            }

            dismissNotification()
            Log.d(TAG, "Emergency pipeline complete")
        }
    }

    fun cancelPipeline() {
        isCancelled = true
        pipelineJob?.cancel()
        dismissNotification()
        Log.d(TAG, "Emergency pipeline cancelled")
    }

    // ── High priority cancel notification ────────────────────────

    private fun showCancelNotification() {
        createNotificationChannel()

        val cancelIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("CANCEL_SOS", true)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("🚨 SOS Alert Sent")
            .setContentText("Emergency SMS sent. Tap 'I AM SAFE' to cancel.")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(false)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "I AM SAFE — CANCEL",
                cancelIntent
            )
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun dismissNotification() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(NOTIFICATION_ID)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "SOS Emergency Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Critical emergency notifications"
            enableVibration(true)
            enableLights(true)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}