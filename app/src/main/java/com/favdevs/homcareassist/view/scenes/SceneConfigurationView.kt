package com.favdevs.homcareassist.view.scenes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.favdevs.homcareassist.data.models.*
import com.favdevs.homcareassist.service.SceneIntent
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneConfigurationView(
    sceneIntent: SceneIntent,
    availableDevices: List<SmartDevice>,
    onDeviceSelectionComplete: (List<SmartDevice>) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Scene configuration data
    val sceneConfig = getSceneConfiguration(sceneIntent)
    
    // Device selection state
    var selectedDevices by remember { mutableStateOf<Set<String>>(emptySet()) }
    
    // Filter devices by compatibility
    val compatibleDevices = remember(availableDevices, sceneIntent) {
        availableDevices.map { device ->
            val compatibility = SceneDeviceCompatibility.getCompatibilityForScene(
                sceneIntent.name, 
                device.type
            )
            SceneDeviceSelection(
                device = device,
                isSelected = selectedDevices.contains(device.id),
                compatibility = compatibility,
                suggestedAction = if (compatibility.isCompatible) 
                    compatibility.supportedActions.firstOrNull() else null
            )
        }.filter { it.compatibility.isCompatible }
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            
            Text(
                text = "Configure ${sceneConfig.sceneName}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Scene description
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sceneConfig.icon,
                        fontSize = 32.sp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = sceneConfig.sceneName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = sceneConfig.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB0B0B0)
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Instructions
        Text(
            text = "Select devices to include in this scene:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        if (compatibleDevices.isEmpty()) {
            // No compatible devices
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.DevicesOther,
                        contentDescription = "No devices",
                        tint = Color(0xFF666666),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Compatible Devices",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "You don't have any devices that are compatible with this scene. Add compatible devices to your home first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB0B0B0),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        } else {
            // Device selection list
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(compatibleDevices) { deviceSelection ->
                    DeviceSelectionCard(
                        deviceSelection = deviceSelection,
                        isSelected = selectedDevices.contains(deviceSelection.device.id),
                        onSelectionChanged = { isSelected ->
                            selectedDevices = if (isSelected) {
                                selectedDevices + deviceSelection.device.id
                            } else {
                                selectedDevices - deviceSelection.device.id
                            }
                        }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Save button
            Button(
                onClick = {
                    scope.launch {
                        val selected = compatibleDevices
                            .filter { selectedDevices.contains(it.device.id) }
                            .map { it.device }
                        onDeviceSelectionComplete(selected)
                    }
                },
                enabled = selectedDevices.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50),
                    disabledContainerColor = Color(0xFF333333)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = "Save",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save Configuration (${selectedDevices.size} devices)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DeviceSelectionCard(
    deviceSelection: SceneDeviceSelection,
    isSelected: Boolean,
    onSelectionChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) Color(0xFF4CAF50) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF1B5E20) else Color(0xFF2D2D2D)
        ),
        shape = RoundedCornerShape(12.dp),
        onClick = { onSelectionChanged(!isSelected) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Device icon
            Text(
                text = deviceSelection.device.type.icon,
                fontSize = 24.sp
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Device info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = deviceSelection.device.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = "${deviceSelection.device.type.displayName} • ${deviceSelection.device.room}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0B0B0)
                )
                if (deviceSelection.compatibility.description.isNotEmpty()) {
                    Text(
                        text = deviceSelection.compatibility.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF81C784),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            
            // Selection checkbox
            Checkbox(
                checked = isSelected,
                onCheckedChange = onSelectionChanged,
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(0xFF4CAF50),
                    uncheckedColor = Color(0xFF666666)
                )
            )
        }
    }
}

private fun getSceneConfiguration(sceneIntent: SceneIntent): SceneConfiguration {
    return when (sceneIntent) {
        SceneIntent.IM_COLD -> SceneConfiguration(
            sceneType = sceneIntent.name,
            sceneName = "I'm Cold",
            description = "Warm up your space with heating, lighting, and comfort adjustments",
            icon = "🔥",
            compatibleDeviceTypes = listOf(DeviceType.THERMOSTAT, DeviceType.LIGHT, DeviceType.BLINDS, DeviceType.FAN)
        )
        SceneIntent.IM_TIRED -> SceneConfiguration(
            sceneType = sceneIntent.name,
            sceneName = "I'm Tired",
            description = "Prepare your environment for rest and relaxation",
            icon = "😴",
            compatibleDeviceTypes = listOf(DeviceType.LIGHT, DeviceType.THERMOSTAT, DeviceType.BLINDS, DeviceType.SPEAKER)
        )
        SceneIntent.GOOD_MORNING -> SceneConfiguration(
            sceneType = sceneIntent.name,
            sceneName = "Good Morning",
            description = "Start your day with optimal lighting and temperature",
            icon = "🌅",
            compatibleDeviceTypes = listOf(DeviceType.LIGHT, DeviceType.BLINDS, DeviceType.THERMOSTAT, DeviceType.SPEAKER)
        )
        SceneIntent.GOOD_NIGHT -> SceneConfiguration(
            sceneType = sceneIntent.name,
            sceneName = "Good Night",
            description = "Secure your home and prepare for sleep",
            icon = "🌙",
            compatibleDeviceTypes = listOf(DeviceType.LIGHT, DeviceType.LOCK, DeviceType.THERMOSTAT, DeviceType.BLINDS)
        )
        SceneIntent.IM_HUNGRY -> SceneConfiguration(
            sceneType = sceneIntent.name,
            sceneName = "I'm Hungry",
            description = "Prepare your kitchen area for cooking",
            icon = "🍽️",
            compatibleDeviceTypes = listOf(DeviceType.LIGHT)
        )
        SceneIntent.EMERGENCY -> SceneConfiguration(
            sceneType = sceneIntent.name,
            sceneName = "Emergency",
            description = "Activate emergency protocols for safety",
            icon = "🚨",
            compatibleDeviceTypes = listOf(DeviceType.LIGHT, DeviceType.LOCK)
        )
        else -> SceneConfiguration(
            sceneType = sceneIntent.name,
            sceneName = "Custom Scene",
            description = "Custom automation scene",
            icon = "⚙️",
            compatibleDeviceTypes = emptyList()
        )
    }
}
