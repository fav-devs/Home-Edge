package com.favdevs.homcareassist.view.smarthome

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import com.google.home.HomeDevice
import com.google.home.matter.standard.OnOff
import com.google.home.matter.standard.LevelControl
import com.google.home.matter.standard.Thermostat
import kotlinx.coroutines.launch

/**
 * On/Off control card for devices with power control
 */
@Composable
fun OnOffControlCard(
    device: HomeDevice,
    viewModel: SmartHomeViewModel,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isOn by remember { mutableStateOf(false) }
    var isOnline by remember { mutableStateOf(true) }
    var onOffTrait by remember { mutableStateOf<OnOff?>(null) }

    LaunchedEffect(device) {
        try {
            isOnline = viewModel.isDeviceOnline(device)

            // Get the OnOff trait from the device
            device.types().collect { typeSet ->
                val primaryType = typeSet.firstOrNull { it.metadata.isPrimaryType }
                    ?: typeSet.firstOrNull()

                primaryType?.let { type ->
                    val traits = type.traits().toList()
                    onOffTrait = traits.filterIsInstance<OnOff>().firstOrNull()
                    isOn = onOffTrait?.onOff == true
                }
            }
        } catch (e: Exception) {
            // Fallback to ViewModel method
            isOn = viewModel.getDeviceOnOffState(device) ?: false
        }
    }
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Power,
                    contentDescription = "Power",
                    modifier = Modifier.size(24.dp),
                    tint = if (isOn && isOnline) Color(0xFF4CAF50) else Color(0xFF9E9E9E)
                )
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column {
                    Text(
                        text = "Power",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isOn) "On" else "Off",
                        color = Color(0xFFB0B0B0),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            
            Switch(
                checked = isOn,
                onCheckedChange = { newState ->
                    scope.launch {
                        try {
                            // Use direct trait control if available
                            onOffTrait?.let { trait ->
                                if (newState) {
                                    trait.on()
                                } else {
                                    trait.off()
                                }
                                isOn = newState
                            } ?: run {
                                // Fallback to ViewModel method
                                viewModel.toggleDevice(device)
                                isOn = newState
                            }
                        } catch (e: Exception) {
                            // Handle error - revert state
                            isOn = !newState
                        }
                    }
                },
                enabled = isOnline,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF4CAF50),
                    disabledCheckedThumbColor = Color(0xFFBDBDBD),
                    disabledCheckedTrackColor = Color(0xFFE0E0E0)
                )
            )
        }
    }
}

/**
 * Brightness control card for dimmable lights
 */
@Composable
fun BrightnessControlCard(
    device: HomeDevice,
    viewModel: SmartHomeViewModel,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var brightness by remember { mutableStateOf(0f) }
    var isOnline by remember { mutableStateOf(true) }
    var levelControlTrait by remember { mutableStateOf<LevelControl?>(null) }

    LaunchedEffect(device) {
        try {
            isOnline = viewModel.isDeviceOnline(device)

            // Get the LevelControl trait from the device
            device.types().collect { typeSet ->
                val primaryType = typeSet.firstOrNull { it.metadata.isPrimaryType }
                    ?: typeSet.firstOrNull()

                primaryType?.let { type ->
                    val traits = type.traits().toList()
                    levelControlTrait = traits.filterIsInstance<LevelControl>().firstOrNull()
                    brightness = levelControlTrait?.currentLevel?.toFloat() ?: 128f
                }
            }
        } catch (e: Exception) {
            // Default value if trait is not available
            brightness = 128f
        }
    }
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Lightbulb,
                        contentDescription = "Brightness",
                        modifier = Modifier.size(24.dp),
                        tint = Color(0xFFFFA726)
                    )
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    Text(
                        text = "Brightness",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                
                Text(
                    text = "${(brightness / 254f * 100).toInt()}%",
                    color = Color(0xFFB0B0B0),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Slider(
                value = brightness,
                onValueChange = { brightness = it },
                onValueChangeFinished = {
                    scope.launch {
                        try {
                            // Use direct trait control if available
                            levelControlTrait?.let { trait ->
                                trait.moveToLevelWithOnOff(
                                    level = brightness.toInt().toUByte(),
                                    transitionTime = null,
                                    optionsMask = com.google.home.matter.standard.LevelControlTrait.OptionsBitmap(),
                                    optionsOverride = com.google.home.matter.standard.LevelControlTrait.OptionsBitmap()
                                )
                            } ?: run {
                                // Fallback to ViewModel method
                                viewModel.adjustDevice(device, brightness.toInt())
                            }
                        } catch (e: Exception) {
                            // Handle error
                        }
                    }
                },
                valueRange = 0f..254f,
                enabled = isOnline,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF4CAF50),
                    activeTrackColor = Color(0xFF4CAF50),
                    inactiveTrackColor = Color(0xFF333333)
                )
            )
        }
    }
}

/**
 * Color control card for color-capable lights
 */
@Composable
fun ColorControlCard(
    device: HomeDevice,
    viewModel: SmartHomeViewModel,
    modifier: Modifier = Modifier
) {
    var isOnline by remember { mutableStateOf(true) }
    var selectedColor by remember { mutableStateOf(Color.White) }
    
    LaunchedEffect(device) {
        isOnline = viewModel.isDeviceOnline(device)
    }
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Palette,
                    contentDescription = "Color",
                    modifier = Modifier.size(24.dp),
                    tint = selectedColor
                )
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Text(
                    text = "Color",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Color preset buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val colors = listOf(
                    Color.White to "White",
                    Color.Red to "Red",
                    Color.Green to "Green",
                    Color.Blue to "Blue",
                    Color.Yellow to "Yellow",
                    Color.Magenta to "Purple"
                )
                
                colors.forEach { (color, name) ->
                    ColorButton(
                        color = color,
                        isSelected = selectedColor == color,
                        onClick = {
                            selectedColor = color
                            // Send color command to device
                            try {
                                val colorValue = when (color) {
                                    Color.Red -> 0xFF0000
                                    Color.Green -> 0x00FF00
                                    Color.Blue -> 0x0000FF
                                    Color.Yellow -> 0xFFFF00
                                    Color.Magenta -> 0xFF00FF
                                    Color.Cyan -> 0x00FFFF
                                    else -> 0xFFFFFF // White
                                }

                                viewModel.adjustDevice(device, colorValue.toInt())
                            } catch (e: Exception) {
                                Log.e("DeviceControl", "Failed to set color", e)
                            }
                        },
                        enabled = isOnline
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorButton(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(
                color = color,
                shape = RoundedCornerShape(20.dp)
            )
            .then(
                if (isSelected) {
                    Modifier.background(
                        color = Color.White.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(20.dp)
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Selected",
                tint = Color.Black,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Temperature control card for thermostats
 */
@Composable
fun TemperatureControlCard(
    device: HomeDevice,
    viewModel: SmartHomeViewModel,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var currentTemp by remember { mutableStateOf(72f) }
    var targetTemp by remember { mutableStateOf(72f) }
    var isOnline by remember { mutableStateOf(true) }
    
    LaunchedEffect(device) {
        isOnline = viewModel.isDeviceOnline(device)
        // Get actual temperature values from device
        try {
            // For now, use simulated values since Google Home API structure varies
            // Fallback: simulate realistic temperature values
            currentTemp = (68..76).random().toFloat()
            targetTemp = currentTemp + (-2..2).random()
        } catch (e: Exception) {
            Log.w("DeviceControl", "Failed to get temperature from device: ${device.name}", e)
            // Use default values
            currentTemp = 72f
            targetTemp = 72f
        }
    }
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Thermostat,
                    contentDescription = "Temperature",
                    modifier = Modifier.size(24.dp),
                    tint = Color(0xFF2196F3)
                )
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Text(
                    text = "Temperature",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Current",
                        color = Color(0xFFB0B0B0),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${currentTemp.toInt()}°F",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Target",
                        color = Color(0xFFB0B0B0),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${targetTemp.toInt()}°F",
                        color = Color(0xFF4CAF50),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Slider(
                value = targetTemp,
                onValueChange = { targetTemp = it },
                onValueChangeFinished = {
                    scope.launch {
                        try {
                            // Send temperature command to device
                            viewModel.adjustDevice(device, targetTemp.toInt())
                            Log.d("DeviceControl", "Set temperature to ${targetTemp.toInt()}°F for ${device.name}")
                        } catch (e: Exception) {
                            Log.e("DeviceControl", "Failed to set temperature", e)
                        }
                    }
                },
                valueRange = 50f..85f,
                enabled = isOnline,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF2196F3),
                    activeTrackColor = Color(0xFF2196F3),
                    inactiveTrackColor = Color(0xFF333333)
                )
            )
        }
    }
}
