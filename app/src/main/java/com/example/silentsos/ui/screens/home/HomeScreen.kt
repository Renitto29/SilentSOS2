package com.example.silentsos.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.silentsos.domain.model.DetectionState
import com.example.silentsos.ui.MainViewModel
import com.example.silentsos.ui.theme.DarkBackground
import com.example.silentsos.ui.theme.DarkSurface
import com.example.silentsos.ui.theme.GreenSafe
import com.example.silentsos.ui.theme.OrangeWarning
import com.example.silentsos.ui.theme.Red500

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToDistress: () -> Unit,
    onNavigateToLiveLocation: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val detectionState by viewModel.detectionState.collectAsState()
    val sensorData by viewModel.sensorData.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val isMonitoring by viewModel.isMonitoring.collectAsState()
    val location by viewModel.location.collectAsState()

    // Navigate to distress screen when distress detected
    LaunchedEffect(detectionState) {
        if (detectionState is DetectionState.DistressDetected ||
            detectionState is DetectionState.CountingDown
        ) {
            onNavigateToDistress()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = Red500,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SilentSOS",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground
                )
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            // ── Status indicator ──────────────────────────────────
            StatusIndicator(isMonitoring = isMonitoring)

            Spacer(modifier = Modifier.height(24.dp))

            // ── Monitor toggle button ─────────────────────────────
            if (!isMonitoring) {
                Button(
                    onClick = { viewModel.startMonitoring() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GreenSafe
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "▶  Start Monitoring",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.stopMonitoring() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = OrangeWarning
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "⏹  Stop Monitoring",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Sensor data cards ─────────────────────────────────
            if (isMonitoring) {
                SensorDataCard(
                    accMagnitude = sensorData.accMagnitude,
                    threshold = settings.sensitivity.threshold,
                    gyroX = sensorData.gyroX,
                    gyroY = sensorData.gyroY,
                    gyroZ = sensorData.gyroZ
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // ── Location card ─────────────────────────────────────
            LocationCard(
                latitude = location?.latitude,
                longitude = location?.longitude
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Settings summary card ─────────────────────────────
            SettingsSummaryCard(
                sensitivity = settings.sensitivity.label,
                countdown = settings.countdownSeconds,
                contactCount = settings.contacts.size
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Live Location Button ──────────────────────────────
            Button(
                onClick = onNavigateToLiveLocation,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View Live Location",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ── Status Indicator ──────────────────────────────────────────────

@Composable
fun StatusIndicator(isMonitoring: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val statusColor by animateColorAsState(
        targetValue = if (isMonitoring) GreenSafe else Color.Gray,
        animationSpec = tween(500),
        label = "statusColor"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(if (isMonitoring) 100.dp else 100.dp)
                .scale(if (isMonitoring) pulse else 1f)
                .background(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(statusColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (isMonitoring) "MONITORING ACTIVE" else "MONITORING INACTIVE",
            color = statusColor,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 2.sp
        )
    }
}

// ── Sensor Data Card ──────────────────────────────────────────────

@Composable
fun SensorDataCard(
    accMagnitude: Float,
    threshold: Float,
    gyroX: Float,
    gyroY: Float,
    gyroZ: Float
) {
    val accColor = when {
        accMagnitude > threshold -> Red500
        accMagnitude > threshold * 0.7f -> OrangeWarning
        else -> GreenSafe
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Live Sensor Data",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            SensorRow(
                label = "Acceleration",
                value = String.format("%.1f m/s²", accMagnitude),
                valueColor = accColor
            )
            SensorRow(
                label = "Gyro X/Y/Z",
                value = String.format("%.1f / %.1f / %.1f", gyroX, gyroY, gyroZ),
                valueColor = Color.White.copy(alpha = 0.8f)
            )
            SensorRow(
                label = "Threshold",
                value = String.format("%.1f m/s²", threshold),
                valueColor = Color.White.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
fun SensorRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 13.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ── Location Card ─────────────────────────────────────────────────

@Composable
fun LocationCard(latitude: Double?, longitude: Double?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = Red500,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Last Known Location",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = if (latitude != null && longitude != null)
                        "%.4f, %.4f".format(latitude, longitude)
                    else
                        "Location not available",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

// ── Settings Summary Card ─────────────────────────────────────────

@Composable
fun SettingsSummaryCard(
    sensitivity: String,
    countdown: Int,
    contactCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Current Settings",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            SensorRow(
                label = "Sensitivity",
                value = sensitivity,
                valueColor = Color.White
            )
            SensorRow(
                label = "Countdown",
                value = "$countdown seconds",
                valueColor = Color.White
            )
            SensorRow(
                label = "Emergency Contacts",
                value = "$contactCount added",
                valueColor = if (contactCount == 0) OrangeWarning else GreenSafe
            )
        }
    }
}