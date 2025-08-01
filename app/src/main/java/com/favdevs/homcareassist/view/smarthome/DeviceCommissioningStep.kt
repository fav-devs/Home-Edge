package com.favdevs.homcareassist.view.smarthome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.favdevs.homcareassist.data.models.DeviceType
import com.favdevs.homcareassist.data.models.DiscoveredDevice

/**
 * Device commissioning step for Matter/Google Home device setup
 * Handles the actual device pairing and configuration process
 */
@Composable
fun DeviceCommissioningStep(
    device: DiscoveredDevice,
    isCommissioning: Boolean,
    commissioningProgress: Float,
    onStartCommissioning: () -> Unit,
    onCommissioningComplete: () -> Unit,
    onBack: () -> Unit
) {
    var commissioningStep by remember { mutableStateOf(CommissioningStep.READY) }

    // Auto-advance commissioning steps when commissioning is active
    LaunchedEffect(isCommissioning, commissioningProgress) {
        if (isCommissioning) {
            when {
                commissioningProgress < 0.3f -> commissioningStep = CommissioningStep.CONNECTING
                commissioningProgress < 0.6f -> commissioningStep = CommissioningStep.AUTHENTICATING
                commissioningProgress < 0.9f -> commissioningStep = CommissioningStep.CONFIGURING
                commissioningProgress >= 1.0f -> {
                    commissioningStep = CommissioningStep.COMPLETE
                    kotlinx.coroutines.delay(1000) // Show completion briefly
                    onCommissioningComplete()
                }
            }
        }
    }

    Column {
        // Device Info Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Settings, // Default device icon
                    contentDescription = device.name,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    Text(
                        text = "${device.manufacturer} ${device.model}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    if (device.room.isNotEmpty()) {
                        Text(
                            text = "Room: ${device.room}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Commissioning Status
        CommissioningStatusCard(
            step = commissioningStep,
            progress = commissioningProgress,
            isActive = isCommissioning
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Instructions
        InstructionsCard(device = device, step = commissioningStep)

        Spacer(modifier = Modifier.height(32.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                enabled = !isCommissioning,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Back",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = onStartCommissioning,
                modifier = Modifier
                    .weight(2f)
                    .height(56.dp),
                enabled = !isCommissioning && commissioningStep == CommissioningStep.READY,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isCommissioning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Connecting...",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = "Connect",
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Connect Device",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun CommissioningStatusCard(
    step: CommissioningStep,
    progress: Float,
    isActive: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when (step) {
                CommissioningStep.COMPLETE -> Color(0xFFE8F5E8)
                CommissioningStep.ERROR -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.primaryContainer
            }
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Status Icon
            val (icon, iconColor) = when (step) {
                CommissioningStep.READY -> Icons.Default.PlayCircle to MaterialTheme.colorScheme.primary
                CommissioningStep.CONNECTING -> Icons.Default.Wifi to MaterialTheme.colorScheme.primary
                CommissioningStep.AUTHENTICATING -> Icons.Default.Security to MaterialTheme.colorScheme.primary
                CommissioningStep.CONFIGURING -> Icons.Default.Settings to MaterialTheme.colorScheme.primary
                CommissioningStep.COMPLETE -> Icons.Default.CheckCircle to Color(0xFF4CAF50)
                CommissioningStep.ERROR -> Icons.Default.Error to MaterialTheme.colorScheme.error
            }

            Icon(
                imageVector = icon,
                contentDescription = step.title,
                modifier = Modifier.size(64.dp),
                tint = iconColor
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = step.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = when (step) {
                    CommissioningStep.COMPLETE -> Color(0xFF2E7D32)
                    CommissioningStep.ERROR -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = step.description,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = when (step) {
                    CommissioningStep.COMPLETE -> Color(0xFF2E7D32)
                    CommissioningStep.ERROR -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                },
                lineHeight = 24.sp
            )

            // Progress indicator for active steps
            if (isActive && step != CommissioningStep.READY && step != CommissioningStep.COMPLETE) {
                Spacer(modifier = Modifier.height(16.dp))

                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun InstructionsCard(
    device: DiscoveredDevice,
    step: CommissioningStep
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Instructions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            val instructions = getDeviceInstructions(device.type, step)
            instructions.forEachIndexed { index, instruction ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${index + 1}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(24.dp)
                    )

                    Text(
                        text = instruction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun getDeviceInstructions(deviceType: DeviceType, step: CommissioningStep): List<String> {
    return when (step) {
        CommissioningStep.READY -> when (deviceType) {
            DeviceType.LIGHT -> listOf(
                "Make sure the light is plugged in and powered on",
                "Put the light in pairing mode (usually by turning it on/off 3 times)",
                "The light should be blinking or showing a different color when ready"
            )

            DeviceType.THERMOSTAT -> listOf(
                "Ensure the thermostat is installed and powered",
                "Press and hold the setup button for 3 seconds",
                "The display should show a pairing indicator"
            )

            DeviceType.LOCK -> listOf(
                "Make sure the lock is installed and has fresh batteries",
                "Press the setup button inside the lock",
                "The lock should beep or flash when in pairing mode"
            )

            else -> listOf(
                "Put your device in pairing or setup mode",
                "Refer to your device manual for specific instructions",
                "The device should indicate it's ready to pair"
            )
        }

        CommissioningStep.CONNECTING -> listOf(
            "Connecting to your device...",
            "This may take up to 2 minutes",
            "Keep your device powered on during this process"
        )

        CommissioningStep.AUTHENTICATING -> listOf(
            "Authenticating with Google Home...",
            "Securing the connection",
            "Please wait while we verify the device"
        )

        CommissioningStep.CONFIGURING -> listOf(
            "Configuring device settings...",
            "Setting up smart home integration",
            "Almost done!"
        )

        CommissioningStep.COMPLETE -> listOf(
            "Device successfully connected!",
            "You can now control it through the app",
            "Next, choose which room to add it to"
        )

        CommissioningStep.ERROR -> listOf(
            "Connection failed - please try again",
            "Make sure your device is still in pairing mode",
            "Check that your WiFi connection is stable"
        )
    }
}

enum class CommissioningStep(val title: String, val description: String) {
    READY("Ready to Connect", "Make sure your device is in pairing mode"),
    CONNECTING("Connecting", "Establishing connection with your device"),
    AUTHENTICATING("Authenticating", "Securing the connection with Google Home"),
    CONFIGURING("Configuring", "Setting up device preferences"),
    COMPLETE("Connected Successfully!", "Your device is ready to use"),
    ERROR("Connection Failed", "Unable to connect to your device")
}