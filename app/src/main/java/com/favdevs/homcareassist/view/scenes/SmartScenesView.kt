package com.favdevs.homcareassist.view.scenes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.favdevs.homcareassist.service.*
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import com.favdevs.homcareassist.data.models.SmartDevice
import com.favdevs.homcareassist.view.scenes.SceneConfigurationView
import kotlinx.coroutines.launch

/**
 * Smart Scenes View - Interface for managing and triggering automated scenes
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartScenesView(
    smartHomeViewModel: SmartHomeViewModel,
    onBackClick: () -> Unit = {},
    onNavigateToDeviceAnalysis: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Initialize managers
    val database = remember { com.favdevs.homcareassist.data.database.HomeCareDatabase.getDatabase(context) }
    val automationManager = remember { AutomationManager(context, smartHomeViewModel, database) }

    // State management
    var selectedScene by remember { mutableStateOf<SceneIntent?>(null) }
    var showCustomSceneDialog by remember { mutableStateOf(false) }
    var showConfigurationView by remember { mutableStateOf(false) }
    var sceneToConfig by remember { mutableStateOf<SceneIntent?>(null) }
    var availableDevices by remember { mutableStateOf<List<SmartDevice>>(emptyList()) }
    var configuredScenes by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Get current user ID (you'll need to implement this based on your auth system)
    val currentUserId = "current_user" // Replace with actual user ID

    // Get UI state from SmartHomeViewModel
    val smartHomeUiState by smartHomeViewModel.uiState.collectAsState()

    // Load available devices and configured scenes
    LaunchedEffect(Unit) {
        // Load configured scenes
        automationManager.getConfiguredScenes(currentUserId).collect { configs ->
            configuredScenes = configs.map { it.sceneType }.toSet()
        }
    }

    // Convert Google Home devices to SmartDevice format for compatibility
    LaunchedEffect(smartHomeUiState.devices) {
        val convertedDevices = try {
            smartHomeUiState.devices.map { homeDevice ->
                convertHomeDeviceToSmartDevice(homeDevice, currentUserId)
            }
        } catch (e: Exception) {
            emptyList()
        }

        // If no devices from Google Home, add some mock devices for testing
        availableDevices = if (convertedDevices.isEmpty()) {
            getMockDevicesForTesting(currentUserId)
        } else {
            convertedDevices
        }
    }
    
    // Show configuration view if needed
    if (showConfigurationView && sceneToConfig != null) {
        SceneConfigurationView(
            sceneIntent = sceneToConfig!!,
            availableDevices = availableDevices,
            onDeviceSelectionComplete = { selectedDevices ->
                scope.launch {
                    val success = automationManager.saveSceneConfiguration(
                        currentUserId,
                        sceneToConfig!!,
                        selectedDevices
                    )
                    if (success) {
                        showConfigurationView = false
                        sceneToConfig = null
                        // Refresh configured scenes
                        automationManager.getConfiguredScenes(currentUserId).collect { configs ->
                            configuredScenes = configs.map { it.sceneType }.toSet()
                        }
                    }
                }
            },
            onBackClick = {
                showConfigurationView = false
                sceneToConfig = null
            }
        )
        return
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
                text = "Smart Scenes",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            
            Row {
                IconButton(onClick = {
                    // Navigate to device analysis
                    onNavigateToDeviceAnalysis()
                }) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = "Device Analysis",
                        tint = Color(0xFF4CAF50)
                    )
                }

                IconButton(onClick = { showCustomSceneDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Custom Scene",
                        tint = Color.White
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Quick Access Scenes
            item {
                Text(
                    text = "Quick Access",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    items(getQuickAccessScenes()) { scene ->
                        QuickSceneCard(
                            scene = scene,
                            isConfigured = configuredScenes.contains(scene.intent.name),
                            onClick = {
                                if (configuredScenes.contains(scene.intent.name)) {
                                    // Execute the configured scene
                                    scope.launch {
                                        automationManager.executeScene(currentUserId, scene.intent)
                                    }
                                } else {
                                    // Show configuration view
                                    sceneToConfig = scene.intent
                                    showConfigurationView = true
                                }
                            }
                        )
                    }
                }
            }
            
            // Contextual Suggestions
            item {
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Suggested for Now",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            
            // For now, we'll remove the suggestions section
            // You can add time-based suggestions later if needed
            
            // Adaptive Scenes Info
            item {
                Spacer(modifier = Modifier.height(16.dp))
                
                AdaptiveScenesInfoCard()
            }
        }
    }
    
    // Custom Scene Dialog
    if (showCustomSceneDialog) {
        CustomSceneDialog(
            onDismiss = { showCustomSceneDialog = false },
            onExecute = { input ->
                // For now, just close the dialog
                // You can implement custom scene processing later
                showCustomSceneDialog = false
            }
        )
    }
    
    // Scene Execution Feedback
    selectedScene?.let { scene ->
        LaunchedEffect(scene) {
            // Reset selection after a delay
            kotlinx.coroutines.delay(2000)
            selectedScene = null
        }
    }
}

/**
 * Quick scene card for immediate access
 */
@Composable
private fun QuickSceneCard(
    scene: QuickScene,
    isConfigured: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isConfigured) scene.color else Color(0xFF2D2D2D)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Configuration status indicator
            if (isConfigured) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Configured",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Needs configuration",
                    tint = Color(0xFFFF9800),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                )
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
            Icon(
                imageVector = scene.icon,
                contentDescription = scene.title,
                modifier = Modifier.size(32.dp),
                tint = Color.White
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = scene.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            
            Text(
                text = if (isConfigured) scene.subtitle else "Tap to configure",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                lineHeight = 14.sp
            )
            }
        }
    }
}

/**
 * Suggestion card for contextual recommendations
 */
@Composable
private fun SuggestionCard(
    suggestion: SceneSuggestion,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = getSceneIcon(suggestion.intent),
                contentDescription = suggestion.title,
                modifier = Modifier.size(24.dp),
                tint = Color(0xFF4CAF50)
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = suggestion.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                
                Text(
                    text = suggestion.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB0B0B0)
                )
            }
            
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Execute",
                modifier = Modifier.size(20.dp),
                tint = Color(0xFF4CAF50)
            )
        }
    }
}

/**
 * Information card about adaptive scenes
 */
@Composable
private fun AdaptiveScenesInfoCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1A2E)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = "AI",
                    modifier = Modifier.size(24.dp),
                    tint = Color(0xFF4CAF50)
                )
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Text(
                    text = "Adaptive Smart Scenes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "Your scenes adapt to your needs! Try saying:",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB0B0B0)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            val examples = listOf(
                "\"I'm cold\" → Increases heat, dims lights warmly",
                "\"I'm tired\" → Dims lights, turns off TV, sets sleep temp",
                "\"I'm hungry\" → Lights up kitchen, suggests meals"
            )
            
            examples.forEach { example ->
                Text(
                    text = "• $example",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Custom scene input dialog
 */
@Composable
private fun CustomSceneDialog(
    onDismiss: () -> Unit,
    onExecute: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = {
            Text(
                text = "Custom Scene",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Describe what you'd like your smart home to do:",
                    color = Color(0xFFB0B0B0),
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { 
                        Text(
                            text = "e.g., \"Turn on living room lights and make it warmer\"",
                            color = Color(0xFF666666)
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF4CAF50),
                        unfocusedBorderColor = Color(0xFF666666)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { 
                    if (inputText.isNotBlank()) {
                        onExecute(inputText)
                    }
                },
                enabled = inputText.isNotBlank()
            ) {
                Text(
                    text = "Execute",
                    color = if (inputText.isNotBlank()) Color(0xFF4CAF50) else Color(0xFF666666)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    color = Color(0xFFB0B0B0)
                )
            }
        }
    )
}

/**
 * Get quick access scenes
 */
private fun getQuickAccessScenes(): List<QuickScene> {
    return listOf(
        QuickScene("I'm Cold", "Warm & cozy", Icons.Default.Thermostat, Color(0xFFFF5722), SceneIntent.IM_COLD),
        QuickScene("I'm Tired", "Rest mode", Icons.Default.Bedtime, Color(0xFF3F51B5), SceneIntent.IM_TIRED),
        QuickScene("I'm Hungry", "Kitchen ready", Icons.Default.Restaurant, Color(0xFF4CAF50), SceneIntent.IM_HUNGRY),
        QuickScene("Good Morning", "Start the day", Icons.Default.WbSunny, Color(0xFFFF9800), SceneIntent.GOOD_MORNING),
        QuickScene("Good Night", "Sleep well", Icons.Default.NightlightRound, Color(0xFF9C27B0), SceneIntent.GOOD_NIGHT),
        QuickScene("Emergency", "Safety first", Icons.Default.Emergency, Color(0xFFF44336), SceneIntent.EMERGENCY)
    )
}

/**
 * Get icon for scene intent
 */
private fun getSceneIcon(intent: SceneIntent): ImageVector {
    return when (intent) {
        SceneIntent.IM_COLD -> Icons.Default.Thermostat
        SceneIntent.IM_TIRED -> Icons.Default.Bedtime
        SceneIntent.IM_HUNGRY -> Icons.Default.Restaurant
        SceneIntent.GOOD_MORNING -> Icons.Default.WbSunny
        SceneIntent.GOOD_NIGHT -> Icons.Default.NightlightRound
        SceneIntent.MEDICATION_TIME -> Icons.Default.Medication
        SceneIntent.EMERGENCY -> Icons.Default.Emergency
        SceneIntent.LEAVING_HOME -> Icons.Default.ExitToApp
        SceneIntent.COMING_HOME -> Icons.Default.Home
        SceneIntent.RELAXATION -> Icons.Default.Spa
        SceneIntent.CUSTOM -> Icons.Default.Settings
    }
}

/**
 * Convert Google Home HomeDevice to SmartDevice for compatibility
 */
private suspend fun convertHomeDeviceToSmartDevice(homeDevice: com.google.home.HomeDevice, userId: String): SmartDevice {
    // Determine device type based on Google Home device type
    val deviceName = homeDevice.name.lowercase()
    val deviceType = when {
        deviceName.contains("light") -> com.favdevs.homcareassist.data.models.DeviceType.LIGHT
        deviceName.contains("thermostat") -> com.favdevs.homcareassist.data.models.DeviceType.THERMOSTAT
        deviceName.contains("lock") -> com.favdevs.homcareassist.data.models.DeviceType.LOCK
        deviceName.contains("camera") -> com.favdevs.homcareassist.data.models.DeviceType.CAMERA
        deviceName.contains("speaker") -> com.favdevs.homcareassist.data.models.DeviceType.SPEAKER
        deviceName.contains("sensor") -> com.favdevs.homcareassist.data.models.DeviceType.SENSOR
        deviceName.contains("switch") -> com.favdevs.homcareassist.data.models.DeviceType.SWITCH
        deviceName.contains("fan") -> com.favdevs.homcareassist.data.models.DeviceType.FAN
        deviceName.contains("blind") || deviceName.contains("shade") -> com.favdevs.homcareassist.data.models.DeviceType.BLINDS
        deviceName.contains("doorbell") -> com.favdevs.homcareassist.data.models.DeviceType.DOORBELL
        deviceName.contains("smoke") -> com.favdevs.homcareassist.data.models.DeviceType.SMOKE_DETECTOR
        deviceName.contains("motion") -> com.favdevs.homcareassist.data.models.DeviceType.MOTION_SENSOR
        else -> com.favdevs.homcareassist.data.models.DeviceType.UNKNOWN
    }

    // Get room name safely
    val room = try {
        homeDevice.room()?.name ?: "Unknown Room"
    } catch (e: Exception) {
        "Unknown Room"
    }

    return SmartDevice(
        id = homeDevice.id.toString(),
        name = homeDevice.name,
        type = deviceType,
        room = room,
        isOnline = true, // You can check actual connectivity status
        isEnabled = true,
        lastSeen = System.currentTimeMillis(),
        deviceInfo = "", // You can add more device info if needed
        userId = userId
    )
}

/**
 * Get mock devices for testing when no real devices are available
 */
private fun getMockDevicesForTesting(userId: String): List<SmartDevice> {
    return listOf(
        SmartDevice(
            id = "mock_living_room_light",
            name = "Living Room Light",
            type = com.favdevs.homcareassist.data.models.DeviceType.LIGHT,
            room = "Living Room",
            isOnline = true,
            isEnabled = true,
            userId = userId
        ),
        SmartDevice(
            id = "mock_bedroom_light",
            name = "Bedroom Light",
            type = com.favdevs.homcareassist.data.models.DeviceType.LIGHT,
            room = "Bedroom",
            isOnline = true,
            isEnabled = true,
            userId = userId
        ),
        SmartDevice(
            id = "mock_kitchen_light",
            name = "Kitchen Light",
            type = com.favdevs.homcareassist.data.models.DeviceType.LIGHT,
            room = "Kitchen",
            isOnline = true,
            isEnabled = true,
            userId = userId
        ),
        SmartDevice(
            id = "mock_thermostat",
            name = "Main Thermostat",
            type = com.favdevs.homcareassist.data.models.DeviceType.THERMOSTAT,
            room = "Hallway",
            isOnline = true,
            isEnabled = true,
            userId = userId
        ),
        SmartDevice(
            id = "mock_front_door_lock",
            name = "Front Door Lock",
            type = com.favdevs.homcareassist.data.models.DeviceType.LOCK,
            room = "Entrance",
            isOnline = true,
            isEnabled = true,
            userId = userId
        ),
        SmartDevice(
            id = "mock_living_room_blinds",
            name = "Living Room Blinds",
            type = com.favdevs.homcareassist.data.models.DeviceType.BLINDS,
            room = "Living Room",
            isOnline = true,
            isEnabled = true,
            userId = userId
        ),
        SmartDevice(
            id = "mock_bedroom_fan",
            name = "Bedroom Fan",
            type = com.favdevs.homcareassist.data.models.DeviceType.FAN,
            room = "Bedroom",
            isOnline = true,
            isEnabled = true,
            userId = userId
        ),
        SmartDevice(
            id = "mock_living_room_speaker",
            name = "Living Room Speaker",
            type = com.favdevs.homcareassist.data.models.DeviceType.SPEAKER,
            room = "Living Room",
            isOnline = true,
            isEnabled = true,
            userId = userId
        )
    )
}

/**
 * Quick scene data class
 */
data class QuickScene(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val intent: SceneIntent
)
