package com.example.silentsos.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager
import android.os.Build
import com.example.silentsos.domain.model.EmergencyContact
import com.example.silentsos.domain.model.LocationData
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SosManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    // ── Build SOS message ─────────────────────────────────────────

    fun buildSosMessage(location: LocationData?): String {
        val locationPart = if (location != null && location.isValid()) {
            "\n📍 My location: ${location.toGoogleMapsLink()}"
        } else {
            "\n📍 Location unavailable"
        }
        return "🚨 SOS ALERT! I may be in danger and need help immediately.$locationPart\n— Sent via SilentSOS"
    }

    // ── SMS ───────────────────────────────────────────────────────

    fun sendSms(contacts: List<EmergencyContact>, location: LocationData?) {
        val message = buildSosMessage(location)
        android.util.Log.d("SosManager", "Attempting SMS to ${contacts.size} contacts")

        if (contacts.isEmpty()) {
            android.util.Log.e("SosManager", "No contacts to send SMS to!")
            return
        }

        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        if (smsManager == null) {
            android.util.Log.e("SosManager", "SmsManager is null!")
            return
        }

        contacts
            .filter { it.phone.isNotBlank() }
            .forEach { contact ->
                try {
                    android.util.Log.d("SosManager", "Sending SMS to ${contact.phone}")
                    val parts = smsManager.divideMessage(message)
                    if (parts.size == 1) {
                        smsManager.sendTextMessage(
                            contact.phone,
                            null,
                            message,
                            null,
                            null
                        )
                    } else {
                        smsManager.sendMultipartTextMessage(
                            contact.phone,
                            null,
                            parts,
                            null,
                            null
                        )
                    }
                    android.util.Log.d("SosManager", "SMS sent successfully to ${contact.phone}")
                } catch (e: Exception) {
                    android.util.Log.e("SosManager", "SMS failed: ${e.message}")
                }
            }
    }

    // ── WhatsApp ──────────────────────────────────────────────────

    fun openWhatsApp(contact: EmergencyContact, location: LocationData?) {
        val message = buildSosMessage(location)
        val phone = contact.phone.replace("+", "").replace(" ", "")
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://wa.me/$phone?text=${Uri.encode(message)}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // WhatsApp not installed — open browser fallback
            val browserIntent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://wa.me/$phone?text=${Uri.encode(message)}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(browserIntent)
        }
    }

    // ── Email ─────────────────────────────────────────────────────

    fun openEmail(contacts: List<EmergencyContact>, location: LocationData?) {
        val message = buildSosMessage(location)
        val emails = contacts
            .filter { it.email.isNotBlank() }
            .map { it.email }
            .toTypedArray()

        if (emails.isEmpty()) return

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, emails)
            putExtra(Intent.EXTRA_SUBJECT, "🚨 SOS ALERT")
            putExtra(Intent.EXTRA_TEXT, message)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ── Phone Call ────────────────────────────────────────────────

    fun makeCall(contact: EmergencyContact) {
        val intent = Intent(Intent.ACTION_CALL).apply {
            data = Uri.parse("tel:${contact.phone}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ── Trigger all at once ───────────────────────────────────────

    fun triggerFullSos(
        contacts: List<EmergencyContact>,
        location: LocationData?
    ) {
        android.util.Log.d("SosManager", "triggerFullSos called with ${contacts.size} contacts")

        if (contacts.isEmpty()) {
            android.util.Log.e("SosManager", "No emergency contacts configured!")
            return
        }

        // Send SMS to all contacts
        sendSms(contacts, location)

        // Open WhatsApp with first contact
        contacts.firstOrNull { it.phone.isNotBlank() }?.let {
            openWhatsApp(it, location)
        }

        // Make call to first contact after short delay
        contacts.firstOrNull { it.phone.isNotBlank() }?.let {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                makeCall(it)
            }, 3000L)
        }
    }
}