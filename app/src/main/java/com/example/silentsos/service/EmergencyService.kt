package com.example.silentsos.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.silentsos.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class EmergencyService : Service() {

    companion object {
        private const val TAG = "EmergencyService"
        const val CHANNEL_ID = "emergency_channel"
        const val NOTIFICATION_ID = 3001
        const val COUNTDOWN_MS = 12000L
        const val COUNTDOWN_INTERVAL_MS = 1000L

        // Intent actions
        const val ACTION_START = "ACTION_START_EMERGENCY"
        const val ACTION_CANCEL = "ACTION_CANCEL_EMERGENCY"

        // Intent extras
        const val EXTRA_PHONE = "EXTRA_PHONE"
        const val EXTRA_MESSAGE = "EXTRA_MESSAGE"
        const val EXTRA_LOCATION = "EXTRA_LOCATION"

        // Helper to start this service
        fun start(
            context: Context,
            phone: String,
            message: String,
            locationLink: String
        ) {
            val intent = Intent(context, EmergencyService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PHONE, phone)
                putExtra(EXTRA_MESSAGE, message)
                putExtra(EXTRA_LOCATION, locationLink)
            }
            context.startForegroundService(intent)
        }

        fun cancel(context: Context) {
            val intent = Intent(context, EmergencyService::class.java).apply {
                action = ACTION_CANCEL
            }
            context.startService(intent)
        }
    }

    private var countDownTimer: CountDownTimer? = null
    private var phone = ""
    private var message = ""
    private var locationLink = ""
    private var isCancelled = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        Log.d(TAG, "EmergencyService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {

            ACTION_START -> {
                phone = intent.getStringExtra(EXTRA_PHONE) ?: ""
                message = intent.getStringExtra(EXTRA_MESSAGE) ?: ""
                locationLink = intent.getStringExtra(EXTRA_LOCATION) ?: ""

                if (phone.isBlank()) {
                    Log.e(TAG, "No phone number provided — aborting")
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForeground(NOTIFICATION_ID, buildCountdownNotification(COUNTDOWN_MS / 1000))
                sendSmsNow()
                startCountdown()
            }

            ACTION_CANCEL -> {
                Log.d(TAG, "USER CANCELLED — stopping emergency pipeline")
                isCancelled = true
                countDownTimer?.cancel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    // ── Stage 1: Send SMS ─────────────────────────────────────────

    private fun sendSmsNow() {
        val fullMessage = "$message $locationLink".trim()
        Log.d(TAG, "SMS SENT to $phone")

        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val parts = smsManager.divideMessage(fullMessage)
            if (parts.size == 1) {
                smsManager.sendTextMessage(phone, null, fullMessage, null, null)
            } else {
                smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
            }
            Log.d(TAG, "SMS SENT successfully")
        } catch (e: Exception) {
            Log.e(TAG, "SMS FAILED: ${e.message}")
        }
    }

    // ── Stage 2: Countdown ────────────────────────────────────────

    private fun startCountdown() {
        isCancelled = false
        Log.d(TAG, "COUNTDOWN STARTED — ${COUNTDOWN_MS / 1000}s")

        countDownTimer = object : CountDownTimer(COUNTDOWN_MS, COUNTDOWN_INTERVAL_MS) {

            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = millisUntilFinished / 1000
                Log.d(TAG, "Countdown: $secondsLeft seconds remaining")

                // Update notification with live countdown
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildCountdownNotification(secondsLeft))
            }

            override fun onFinish() {
                if (!isCancelled) {
                    Log.d(TAG, "TIMEOUT REACHED — triggering call")
                    triggerCall()
                } else {
                    Log.d(TAG, "Timer finished but was cancelled")
                }
            }
        }.start()
    }

    // ── Stage 3: Trigger Call ─────────────────────────────────────

    private fun triggerCall() {
        Log.d(TAG, "CALL INITIATED to $phone")

        try {
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$phone")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(callIntent)
            Log.d(TAG, "CALL started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "CALL FAILED: ${e.message}")
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // ── Notifications ─────────────────────────────────────────────

    private fun buildCountdownNotification(secondsLeft: Long): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this, 0,
            Intent(this, EmergencyService::class.java).apply {
                action = ACTION_CANCEL
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🚨 SOS Alert Sent")
            .setContentText("Calling in ${secondsLeft}s — Tap 'I AM SAFE' to cancel")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "I AM SAFE — CANCEL",
                cancelIntent
            )
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "SOS Emergency",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Emergency SOS alerts"
            enableVibration(true)
        }
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
        Log.d(TAG, "EmergencyService destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}