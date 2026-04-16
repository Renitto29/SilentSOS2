package com.example.silentsos.ui.screens.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.silentsos.domain.model.EmergencyContact
import com.example.silentsos.domain.model.SensitivityLevel
import com.example.silentsos.ui.MainViewModel
import com.example.silentsos.ui.theme.DarkBackground
import com.example.silentsos.ui.theme.DarkSurface
import com.example.silentsos.ui.theme.GreenSafe
import com.example.silentsos.ui.theme.OrangeWarning
import com.example.silentsos.ui.theme.Red500
import com.example.silentsos.ui.theme.Red700
import com.example.silentsos.BuildConfig
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: MainViewModel
) {
    val settings by viewModel.settings.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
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
                .verticalScroll(rememberScrollState())
        ) {

            Spacer(modifier = Modifier.height(8.dp))

            // ── Section: Detection ────────────────────────────────
            SectionHeader(title = "Detection")

            // Sensitivity selector
            SensitivityCard(
                current = settings.sensitivity,
                onSelect = { viewModel.setSensitivity(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Countdown slider
            CountdownCard(
                seconds = settings.countdownSeconds,
                onValueChange = { viewModel.setCountdownSeconds(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Toggle switches
            ToggleCard(
                soundEnabled = settings.soundDetectionEnabled,
                mlEnabled = settings.mlDetectionEnabled,
                onSoundToggle = { viewModel.setSoundDetectionEnabled(it) },
                onMlToggle = { viewModel.setMlDetectionEnabled(it) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ── Section: Emergency Contacts ───────────────────────
            SectionHeader(title = "Emergency Contacts")

            // Add contact form
            AddContactCard(
                onAdd = { contact -> viewModel.addContact(contact) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Contact list
            if (settings.contacts.isEmpty()) {
                EmptyContactsCard()
            } else {
                settings.contacts.forEach { contact ->
                    ContactCard(
                        contact = contact,
                        onRemove = { viewModel.removeContact(contact.id) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            // ── Debug: Simulate distress (remove before release) ──────
            if (BuildConfig.DEBUG) {
                Spacer(modifier = Modifier.height(20.dp))
                SectionHeader(title = "Debug Tools")
                Button(
                    onClick = { viewModel.simulateDistress() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrangeWarning
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "🧪 Simulate Distress Event",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ── Section Header ────────────────────────────────────────────────

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = Red500,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

// ── Sensitivity Card ──────────────────────────────────────────────

@Composable
fun SensitivityCard(
    current: SensitivityLevel,
    onSelect: (SensitivityLevel) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Detection Sensitivity",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = "Higher sensitivity triggers alerts more easily",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensitivityLevel.entries.forEach { level ->
                    val isSelected = current == level
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelect(level) },
                        label = {
                            Text(
                                text = level.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold
                                else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Red500,
                            selectedLabelColor = Color.White,
                            containerColor = DarkBackground,
                            labelColor = Color.White.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// ── Countdown Card ────────────────────────────────────────────────

@Composable
fun CountdownCard(
    seconds: Int,
    onValueChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Countdown Duration",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "$seconds sec",
                    color = Red500,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Text(
                text = "Time to cancel before SOS is sent",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Slider(
                value = seconds.toFloat(),
                onValueChange = { onValueChange(it.toInt()) },
                valueRange = 5f..30f,
                steps = 4,
                colors = SliderDefaults.colors(
                    thumbColor = Red500,
                    activeTrackColor = Red500,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "5s", color = Color.White.copy(alpha = 0.3f), fontSize = 11.sp)
                Text(text = "30s", color = Color.White.copy(alpha = 0.3f), fontSize = 11.sp)
            }
        }
    }
}

// ── Toggle Card ───────────────────────────────────────────────────

@Composable
fun ToggleCard(
    soundEnabled: Boolean,
    mlEnabled: Boolean,
    onSoundToggle: (Boolean) -> Unit,
    onMlToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            ToggleRow(
                title = "Sound Detection",
                subtitle = "Detect screams and loud impacts",
                enabled = soundEnabled,
                onToggle = onSoundToggle
            )
            Spacer(modifier = Modifier.height(12.dp))
            ToggleRow(
                title = "AI Detection",
                subtitle = "ML-based distress pattern analysis",
                enabled = mlEnabled,
                onToggle = onMlToggle
            )
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GreenSafe,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}

// ── Add Contact Card ──────────────────────────────────────────────

@Composable
fun AddContactCard(onAdd: (EmergencyContact) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Add New Contact",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
                colors = outlinedTextFieldColors(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone (with country code)") },
                modifier = Modifier.fillMaxWidth(),
                colors = outlinedTextFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email (optional)") },
                modifier = Modifier.fillMaxWidth(),
                colors = outlinedTextFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onAdd(
                            EmergencyContact(
                                name = name.trim(),
                                phone = phone.trim(),
                                email = email.trim()
                            )
                        )
                        name = ""
                        phone = ""
                        email = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Red500),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add Contact",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ── Contact Card ──────────────────────────────────────────────────

@Composable
fun ContactCard(
    contact: EmergencyContact,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = Red700.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = Red500,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = contact.phone,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
                if (contact.email.isNotBlank()) {
                    Text(
                        text = contact.email,
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.sp
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Remove",
                    tint = OrangeWarning
                )
            }
        }
    }
}

// ── Empty Contacts Card ───────────────────────────────────────────

@Composable
fun EmptyContactsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = DarkSurface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No contacts added yet",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 13.sp
            )
            Text(
                text = "Add at least one contact to receive SOS alerts",
                color = OrangeWarning.copy(alpha = 0.7f),
                fontSize = 11.sp
            )
        }
    }
}

// ── TextField Colors Helper ───────────────────────────────────────

@Composable
fun outlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Red500,
    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
    focusedLabelColor = Red500,
    unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
    cursorColor = Red500
)
