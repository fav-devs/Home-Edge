package com.favdevs.homcareassist.view.smarthome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Power
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import com.google.home.HomeDevice
import com.google.home.Trait
import com.google.home.matter.standard.*
import kotlinx.coroutines.launch

/**
 * Detailed device control view with comprehensive controls for different device types
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailView(
    device: HomeDevice,
    viewModel: SmartHomeViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp)
    ) {
        // Header with back button and device name
        DeviceDetailHeader(
            deviceName = device.name,
            onNavigateBack = onNavigateBack
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Device status card
        DeviceStatusCard(
            device = device,
            viewModel = viewModel
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Scrollable controls section
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Device Controls",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Device trait-based controls will be shown automatically
            // The DeviceControlsSection handles trait detection
            
            // Device control components
            DeviceControlsSection(
                device = device,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun DeviceDetailHeader(
    deviceName: String,
    onNavigateBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(
                Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Text(
            text = deviceName,
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DeviceStatusCard(
    device: HomeDevice,
    viewModel: SmartHomeViewModel
) {
    var isOnline by remember { mutableStateOf(true) }
    var deviceIcon by remember { mutableStateOf(Icons.Default.Power) }
    
    LaunchedEffect(device) {
        isOnline = viewModel.isDeviceOnline(device)
        deviceIcon = getDeviceIcon(device)
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = deviceIcon,
                contentDescription = device.name,
                modifier = Modifier.size(48.dp),
                tint = if (isOnline) Color(0xFF4CAF50) else Color(0xFF9E9E9E)
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = if (isOnline) "Online" else "Offline",
                    color = if (isOnline) Color(0xFF4CAF50) else Color(0xFFFF5722),
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Text(
                    text = "Device ID: ${device.id.id.take(8)}...",
                    color = Color(0xFFB0B0B0),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            
            // Status indicator
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(
                        color = if (isOnline) Color(0xFF4CAF50) else Color(0xFF9E9E9E),
                        shape = RoundedCornerShape(6.dp)
                    )
            )
        }
    }
}

@Composable
private fun DeviceControlsSection(
    device: HomeDevice,
    viewModel: SmartHomeViewModel
) {
    var deviceTraits by remember { mutableStateOf<List<Trait>>(emptyList()) }
    var isOnline by remember { mutableStateOf(true) }

    LaunchedEffect(device) {
        try {
            isOnline = viewModel.isDeviceOnline(device)

            // Get device types and extract traits
            device.types().collect { typeSet ->
                val primaryType = typeSet.firstOrNull { it.metadata.isPrimaryType }
                    ?: typeSet.firstOrNull()

                primaryType?.let { type ->
                    deviceTraits = type.traits().toList()
                }
            }
        } catch (e: Exception) {
            // Handle errors gracefully
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (deviceTraits.isEmpty()) {
            // Show basic controls when traits are not available
            OnOffControlCard(
                device = device,
                viewModel = viewModel
            )
        } else {
            // Show trait-specific controls
            deviceTraits.forEach { trait ->
                when (trait) {
                    is OnOff -> {
                        OnOffControlCard(
                            device = device,
                            viewModel = viewModel
                        )
                    }
                    is LevelControl -> {
                        BrightnessControlCard(
                            device = device,
                            viewModel = viewModel
                        )
                    }
                    is Thermostat -> {
                        TemperatureControlCard(
                            device = device,
                            viewModel = viewModel
                        )
                    }
                    // Add more trait types as needed
                    else -> {
                        // Generic trait display
                        GenericTraitCard(
                            trait = trait,
                            device = device,
                            isOnline = isOnline
                        )
                    }
                }
            }
        }

        // Always show device info card
        DeviceInfoCard(
            device = device,
            traits = deviceTraits,
            isOnline = isOnline
        )
    }
}

@Composable
private fun GenericTraitCard(
    trait: Trait,
    device: HomeDevice,
    isOnline: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = trait.factory.toString(),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (isOnline) "Available" else "Offline",
                color = if (isOnline) Color(0xFF4CAF50) else Color(0xFF9E9E9E),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun DeviceInfoCard(
    device: HomeDevice,
    traits: List<Trait>,
    isOnline: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Device Information",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(16.dp))

            InfoRow("Device ID", device.id.id.take(12) + "...")
            InfoRow("Status", if (isOnline) "Online" else "Offline")
            InfoRow("Supported Traits", "${traits.size} traits")

            if (traits.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Traits: ${traits.joinToString(", ") { it.factory.toString().substringAfterLast(".") }}",
                    color = Color(0xFFB0B0B0),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color(0xFFB0B0B0),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/**
 * Helper function to get appropriate icon for device type
 */
private fun getDeviceIcon(device: HomeDevice): ImageVector {
    return when {
        device.name.contains("light", ignoreCase = true) -> Icons.Default.Lightbulb
        device.name.contains("thermostat", ignoreCase = true) -> Icons.Default.Thermostat
        else -> Icons.Default.Power
    }
}
