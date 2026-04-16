package com.example.silentsos.ui.screens.distress

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.silentsos.domain.model.DetectionState
import com.example.silentsos.ui.MainViewModel
import com.example.silentsos.ui.theme.DarkBackground
import com.example.silentsos.ui.theme.GreenSafe
import com.example.silentsos.ui.theme.OrangeWarning
import com.example.silentsos.ui.theme.Red500
import com.example.silentsos.ui.theme.Red700
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
@Composable
fun DistressScreen(
    onNavigateBack: () -> Unit,
    viewModel: MainViewModel
) {
    val detectionState by viewModel.detectionState.collectAsState()
    val location by viewModel.location.collectAsState()
    var showPinDialog by remember { mutableStateOf(false) }
    // Navigate back once SOS is sent or cancelled
    LaunchedEffect(detectionState) {
        if (detectionState is DetectionState.Idle ||
            detectionState is DetectionState.Monitoring
        ) {
            onNavigateBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        when (val state = detectionState) {


            // ── Countdown ─────────────────────────────────────────
            is DetectionState.CountingDown -> {
                CountdownContent(
                    secondsRemaining = state.secondsRemaining,
                    confidence = state.event.confidence,
                    onCancel = { showPinDialog = true }  // Changed: show PIN dialog instead of direct cancel
                )
            }

            // ── Distress detected (before countdown) ──────────────
            is DetectionState.DistressDetected -> {
                CountdownContent(
                    secondsRemaining = viewModel.settings.collectAsState().value.countdownSeconds,
                    confidence = state.event.confidence,
                    onCancel = { showPinDialog = true }  // Changed: show PIN dialog instead of direct cancel
                )
            }

            // ── SOS Sent ──────────────────────────────────────────
            is DetectionState.SosSent -> {
                SosSentContent(
                    locationText = if (location != null && location!!.isValid())
                        "%.4f, %.4f".format(location!!.latitude, location!!.longitude)
                    else "Location unavailable",
                    onDone = { onNavigateBack() }
                )
            }

            else -> {
                // Should not normally reach here
            }
        }
        if (showPinDialog) {
            PinCancelDialog(
                onCorrectPin = {
                    showPinDialog = false
                    viewModel.cancelSos()
                },
                onDismiss = {
                    showPinDialog = false
                }
            )
        }
    }
}

// ── Countdown Content ─────────────────────────────────────────────

@Composable
fun CountdownContent(
    secondsRemaining: Int,
    confidence: Float,
    onCancel: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "distressPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "distressPulse"
    )

    val ringScale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        ringScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(400)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        // ── Warning label ─────────────────────────────────────────
        Text(
            text = "⚠ DISTRESS DETECTED",
            color = OrangeWarning,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // ── Pulsing countdown circle ──────────────────────────────
        Box(
            modifier = Modifier
                .size(220.dp)
                .scale(ringScale.value),
            contentAlignment = Alignment.Center
        ) {
            // Outer pulse ring
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .scale(pulse)
                    .background(
                        color = Red700.copy(alpha = 0.15f),
                        shape = CircleShape
                    )
            )

            // Middle ring
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .background(
                        color = Red700.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .border(
                        width = 2.dp,
                        color = Red500.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            )

            // Inner circle with countdown
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .background(
                        color = Red500,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$secondsRemaining",
                        color = Color.White,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 64.sp
                    )
                    Text(
                        text = "sec",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── SOS sending message ───────────────────────────────────
        Text(
            text = "SOS will be sent automatically",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Confidence: ${(confidence * 100).toInt()}%",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(48.dp))

        // ── Cancel button ─────────────────────────────────────────
        Button(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White
            )
        ) {
            Text(
                text = "✕  I'M SAFE — CANCEL SOS",
                color = Red500,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Tap above if this was a false alarm",
            color = Color.White.copy(alpha = 0.3f),
            fontSize = 12.sp
        )
    }
}

// ── SOS Sent Content ──────────────────────────────────────────────

@Composable
fun SosSentContent(
    locationText: String,
    onDone: () -> Unit
) {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(500)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        // ── Success icon ──────────────────────────────────────────
        Box(
            modifier = Modifier
                .size(120.dp)
                .scale(scale.value)
                .background(
                    color = GreenSafe.copy(alpha = 0.15f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = GreenSafe,
                modifier = Modifier.size(72.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "SOS SENT",
            color = GreenSafe,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Emergency contacts have been notified",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ── Location sent card ────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = Red500,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Location shared",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp
                )
                Text(
                    text = locationText,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        // ── Done button ───────────────────────────────────────────
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GreenSafe
            )
        ) {
            Text(
                text = "Done",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}