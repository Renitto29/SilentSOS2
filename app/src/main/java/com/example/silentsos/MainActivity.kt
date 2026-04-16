package com.example.silentsos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.silentsos.service.SosMonitoringService
import com.example.silentsos.ui.navigation.AppNavigation
import com.example.silentsos.ui.theme.SilentSOSTheme
import dagger.hilt.android.AndroidEntryPoint
import android.content.Intent
import android.util.Log
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Handle cancel from notification
        intent?.getBooleanExtra("CANCEL_SOS", false)?.let { shouldCancel ->
            if (shouldCancel) {
                // Will be handled by ViewModel when it's ready
            }
        }
        setContent {
            SilentSOSTheme {
                AppNavigation()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasLocationPermission()) {
            startForegroundService()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopService(Intent(this, SosMonitoringService::class.java))
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("CANCEL_SOS", false)) {
            Log.d("MainActivity", "Cancel SOS from notification")
        }
    }
    private fun startForegroundService() {
        val intent = Intent(this, SosMonitoringService::class.java)
        startForegroundService(intent)
    }

    private fun hasLocationPermission(): Boolean {
        return checkSelfPermission(
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
                checkSelfPermission(
                    android.Manifest.permission.RECORD_AUDIO
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
}