package com.favdevs.homcareassist.view.smarthome

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeviceUnknown
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Doorbell
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.favdevs.homcareassist.auth.AuthenticationService
import com.favdevs.homcareassist.data.firebase.FirebaseManager
import com.favdevs.homcareassist.data.models.EmergencyType
import com.favdevs.homcareassist.service.EmergencyManager
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.google.home.Room
import com.google.home.HomeDevice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartHomeControlScreen(
    viewModel: SmartHomeViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onAddDevice: () -> Unit = {},
    onNavigateToDeviceDetail: (HomeDevice) -> Unit = {},
    onEmergencyActivated: () -> Unit = {},
    onNavigateToScenes: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var showEmergencyDialog by remember { mutableStateOf(false) }

    // Get context and services for emergency functionality
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = remember { CoroutineScope(Dispatchers.Main) }
    val firebaseRepository = remember {
        com.favdevs.homcareassist.data.firebase.FirebaseRepository(
            com.google.firebase.firestore.FirebaseFirestore.getInstance(),
            com.google.firebase.auth.FirebaseAuth.getInstance()
        )
    }
    val firebaseManager = remember { FirebaseManager(context, firebaseRepository) }
    val authService = remember { AuthenticationService(firebaseManager) }
    val smartHomeViewModel = viewModel

    LaunchedEffect(Unit) {
        // Devices and rooms are loaded automatically when authenticated
        try {
            viewModel.refreshDevices()
        } catch (e: Exception) {
            // Handle Google Play Services errors gracefully
            // The UI will show the "no devices found" state
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212)) // Dark background like dashboard
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            SmartHomeHeader(
                onNavigateBack = onNavigateBack,
                deviceCount = uiState.devices.size,
                onAddDevice = onAddDevice,
                onNavigateToScenes = onNavigateToScenes
            )
        }

        if (uiState.isLoading) {
            item {
                LoadingIndicator()
            }
        } else {
            // Welcome Message
            item {
                WelcomeSection()
            }

            // Quick Actions
            item {
                QuickActionsSection(
                    onSceneActivated = { sceneName ->
                        if (sceneName == "Emergency") {
                            showEmergencyDialog = true
                        } else {
                            viewModel.activateScene(sceneName)
                        }
                    }
                )
            }

            // Rooms and Devices
            item {
                RoomsAndDevicesSection(
                    rooms = uiState.rooms,
                    devices = uiState.devices,
                    viewModel = viewModel,
                    onDeviceToggle = { device ->
                        viewModel.toggleDevice(device)
                    },
                    onDeviceAdjust = { device, value ->
                        viewModel.adjustDevice(device, value)
                    },
                    onDeviceClick = { device ->
                        onNavigateToDeviceDetail(device)
                    }
                )
            }

            // Error handling
            uiState.error?.let { error ->
                item {
                    ErrorMessage(
                        message = error,
                        onDismiss = { viewModel.clearError() }
                    )
                }
            }
        }
    }

    // Emergency Dialog
    if (showEmergencyDialog) {
        EmergencyDialog(
            onDismiss = { showEmergencyDialog = false },
            onCallEmergency = {
                showEmergencyDialog = false
                // Implement emergency calling
                val intent = Intent(Intent.ACTION_CALL).apply {
                    data = Uri.parse("tel:911")
                }
                try {
                    context.startActivity(intent)
                } catch (e: Exception) {
                    // Fallback to dialer if direct calling fails
                    val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                        data = Uri.parse("tel:911")
                    }
                    context.startActivity(dialIntent)
                }
            },
            onContactFamily = {
                showEmergencyDialog = false
                // Implement family contact
                scope.launch {
                    try {
                        val emergencyManager = EmergencyManager(context, smartHomeViewModel, authService, firebaseManager)
                        emergencyManager.triggerEmergency("GENERAL_HELP")
                    } catch (e: Exception) {
                        Log.e("SmartHomeControl", "Error contacting family", e)
                    }
                }
            },
            onGetAIHelp = {
                showEmergencyDialog = false
                onEmergencyActivated()
            }
        )
    }
}

@Composable
private fun SmartHomeHeader(
    onNavigateBack: () -> Unit,
    deviceCount: Int,
    onAddDevice: () -> Unit = {},
    onNavigateToScenes: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                modifier = Modifier.size(32.dp),
                tint = Color.White
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Smart Home",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "$deviceCount devices connected",
                fontSize = 16.sp,
                color = Color(0xFFB0B0B0)
            )
        }

        Row {
            IconButton(
                onClick = onNavigateToScenes,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = "Smart Scenes",
                    modifier = Modifier.size(28.dp),
                    tint = Color(0xFF4CAF50)
                )
            }

            IconButton(
                onClick = onAddDevice,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Device",
                    modifier = Modifier.size(32.dp),
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun WelcomeSection() {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Good ${getTimeOfDay()}!",
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Control your smart home devices",
            color = Color(0xFFB0B0B0),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun QuickActionsSection(
    onSceneActivated: (String) -> Unit
) {
    Column {
        Text(
            text = "Smart Scenes",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionButton(
                icon = Icons.Default.WbSunny,
                label = "Good Morning",
                color = Color(0xFFFFA726),
                modifier = Modifier.weight(1f),
                onClick = { onSceneActivated("Good Morning") }
            )

            QuickActionButton(
                icon = Icons.Default.LocalPharmacy,
                label = "Medication Time",
                color = Color(0xFF66BB6A),
                modifier = Modifier.weight(1f),
                onClick = { onSceneActivated("Medication Time") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionButton(
                icon = Icons.Default.Bedtime,
                label = "Bedtime",
                color = Color(0xFF7986CB),
                modifier = Modifier.weight(1f),
                onClick = { onSceneActivated("Bedtime") }
            )

            QuickActionButton(
                icon = Icons.Default.Warning,
                label = "Emergency",
                color = Color(0xFFEF5350),
                modifier = Modifier.weight(1f),
                onClick = { onSceneActivated("Emergency") }
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(100.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(32.dp),
                tint = color
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun RoomsAndDevicesSection(
    rooms: List<Room>,
    devices: List<HomeDevice>,
    viewModel: SmartHomeViewModel,
    onDeviceToggle: (HomeDevice) -> Unit,
    onDeviceAdjust: (HomeDevice, Int) -> Unit,
    onDeviceClick: (HomeDevice) -> Unit
) {
    Column {
        Text(
            text = "Rooms & Devices",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Use regular Column instead of LazyColumn to avoid nesting
        if (rooms.isNotEmpty()) {
            rooms.forEach { room ->
                RoomCard(
                    room = room,
                    devices = viewModel.getDevicesInRoom(room),
                    viewModel = viewModel,
                    onDeviceToggle = onDeviceToggle,
                    onDeviceAdjust = onDeviceAdjust,
                    onDeviceClick = onDeviceClick
                )

                if (room != rooms.last()) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        } else {
            // Show placeholder when no rooms are available
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Home,
                        contentDescription = "No devices",
                        modifier = Modifier.size(48.dp),
                        tint = Color(0xFFB0B0B0)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No smart home devices found",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Connect your Google Home devices to get started",
                        color = Color(0xFFB0B0B0),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomCard(
    room: Room,
    devices: List<HomeDevice>,
    viewModel: SmartHomeViewModel,
    onDeviceToggle: (HomeDevice) -> Unit,
    onDeviceAdjust: (HomeDevice, Int) -> Unit,
    onDeviceClick: (HomeDevice) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = room.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                Text(
                    text = "${devices.size} devices",
                    fontSize = 14.sp,
                    color = Color(0xFFB0B0B0)
                )
            }

            if (devices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))

                devices.forEach { device ->
                    DeviceControlItem(
                        device = device,
                        viewModel = viewModel,
                        onToggle = { onDeviceToggle(device) },
                        onAdjust = { value -> onDeviceAdjust(device, value) },
                        onClick = { onDeviceClick(device) }
                    )

                    if (device != devices.last()) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceControlItem(
    device: HomeDevice,
    viewModel: SmartHomeViewModel,
    onToggle: () -> Unit,
    onAdjust: (Int) -> Unit,
    onClick: () -> Unit
) {
    var isOnline by remember { mutableStateOf(true) }
    var isOn by remember { mutableStateOf(false) }

    // Get device state
    LaunchedEffect(device) {
        isOnline = viewModel.isDeviceOnline(device)
        isOn = viewModel.getDeviceOnOffState(device) ?: false
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.Lightbulb, // Default device icon
                contentDescription = device.name,
                modifier = Modifier.size(24.dp),
                tint = if (isOn && isOnline) Color(0xFF4CAF50) else Color(0xFF9E9E9E)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = device.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = if (isOnline) "Online" else "Offline",
                    fontSize = 12.sp,
                    color = if (isOnline) Color(0xFF4CAF50) else Color(0xFFFF5722)
                )
            }
        }

        // Device controls with real state
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "More controls",
                    tint = Color(0xFFB0B0B0),
                    modifier = Modifier.size(20.dp)
                )
            }

            Switch(
                checked = isOn,
                onCheckedChange = { onToggle() },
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



@Composable
private fun LoadingIndicator() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = Color(0xFF4CAF50)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading smart home devices...",
                fontSize = 16.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ErrorMessage(
    message: String,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                color = Color(0xFFD32F2F),
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = Color(0xFFD32F2F)
                )
            }
        }
    }
}

@Composable
fun EmergencyDialog(
    onDismiss: () -> Unit,
    onCallEmergency: () -> Unit,
    onContactFamily: () -> Unit,
    onGetAIHelp: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = "Emergency",
                    tint = Color(0xFFEF5350),
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Emergency Assistance",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column {
                Text(
                    text = "What type of help do you need?",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Emergency options
                EmergencyOption(
                    icon = Icons.Default.Phone,
                    title = "Call 911",
                    description = "Immediate emergency services + full protocol",
                    color = Color(0xFFEF5350),
                    onClick = onCallEmergency
                )

                Spacer(modifier = Modifier.height(12.dp))

                EmergencyOption(
                    icon = Icons.Default.People,
                    title = "Contact Family",
                    description = "Alert caregivers + activate smart home safety",
                    color = Color(0xFF2196F3),
                    onClick = onContactFamily
                )

                Spacer(modifier = Modifier.height(12.dp))

                EmergencyOption(
                    icon = Icons.Default.Psychology,
                    title = "AI Assistant Help",
                    description = "Get guidance and support",
                    color = Color(0xFF4CAF50),
                    onClick = onGetAIHelp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Emergency protocol info
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Emergency Protocol Includes:",
                            color = Color(0xFF4CAF50),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Caregiver SMS alerts\n• Smart lights turned on\n• Door locks unlocked\n• Location sharing",
                            color = Color(0xFFB0B0B0),
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text = "Cancel",
                    color = Color(0xFFB0B0B0)
                )
            }
        }
    )
}

@Composable
private fun EmergencyOption(
    icon: ImageVector,
    title: String,
    description: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2A2A)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = color,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    color = Color(0xFFB0B0B0),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Icon(
                Icons.Default.ArrowForward,
                contentDescription = "Go",
                tint = Color(0xFFB0B0B0),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Helper function to get time of day greeting
 */
private fun getTimeOfDay(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Morning"
        in 12..16 -> "Afternoon"
        in 17..20 -> "Evening"
        else -> "Night"
    }
}
