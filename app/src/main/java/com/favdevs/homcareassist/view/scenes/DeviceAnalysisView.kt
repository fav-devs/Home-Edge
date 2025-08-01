package com.favdevs.homcareassist.view.scenes

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.favdevs.homcareassist.service.*
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import kotlinx.coroutines.launch

/**
 * Device Analysis View - Shows user's devices and automation possibilities
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceAnalysisView(
    smartHomeViewModel: SmartHomeViewModel,
    onBackClick: () -> Unit = {},
    onCreateAutomation: (AutomationSuggestion) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sceneManager = remember {
        val firebaseRepository = com.favdevs.homcareassist.data.firebase.FirebaseRepository(
            com.google.firebase.firestore.FirebaseFirestore.getInstance(),
            com.google.firebase.auth.FirebaseAuth.getInstance()
        )
        val firebaseManager = com.favdevs.homcareassist.data.firebase.FirebaseManager(context, firebaseRepository)
        val authService = com.favdevs.homcareassist.auth.AuthenticationService(firebaseManager)
        val database = com.favdevs.homcareassist.data.database.HomeCareDatabase.getDatabase(context)
        SmartSceneManager(context, smartHomeViewModel, authService, database, firebaseManager)
    }
    
    var analysisResult by remember { mutableStateOf<DeviceAnalysisResult?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var deviceSummary by remember { mutableStateOf<DeviceSummary?>(null) }
    
    // Load device analysis on first composition
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val result = sceneManager.getDeviceAnalysis()
                analysisResult = result
                
                val analysisService = DeviceAnalysisService(context, smartHomeViewModel)
                deviceSummary = analysisService.getDeviceSummary(result.deviceCapabilities)
                
                isLoading = false
            } catch (e: Exception) {
                isLoading = false
            }
        }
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
                text = "Device Analysis",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            
            IconButton(
                onClick = {
                    scope.launch {
                        sceneManager.initializeDeviceAutomations()
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Initialize Automations",
                    tint = Color(0xFF4CAF50)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF4CAF50))
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Device Summary Card
                item {
                    deviceSummary?.let { summary ->
                        DeviceSummaryCard(summary = summary)
                    }
                }
                
                // Automation Suggestions
                analysisResult?.let { result ->
                    if (result.automationSuggestions.isNotEmpty()) {
                        item {
                            Text(
                                text = "Recommended Automations",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        
                        items(result.automationSuggestions) { suggestion ->
                            AutomationSuggestionCard(
                                suggestion = suggestion,
                                onCreateClick = { onCreateAutomation(suggestion) }
                            )
                        }
                    }
                    
                    // Device Capabilities
                    if (result.deviceCapabilities.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Device Capabilities",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        
                        items(result.deviceCapabilities) { capability ->
                            DeviceCapabilityCard(capability = capability)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Device summary overview card
 */
@Composable
private fun DeviceSummaryCard(
    summary: DeviceSummary,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Devices,
                    contentDescription = "Devices",
                    modifier = Modifier.size(28.dp),
                    tint = Color(0xFF4CAF50)
                )
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Text(
                    text = "Your Smart Home",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DeviceTypeCount(
                    icon = Icons.Default.Lightbulb,
                    count = summary.lightingDevices,
                    label = "Lighting"
                )
                DeviceTypeCount(
                    icon = Icons.Default.Thermostat,
                    count = summary.climateDevices,
                    label = "Climate"
                )
                DeviceTypeCount(
                    icon = Icons.Default.Security,
                    count = summary.securityDevices,
                    label = "Security"
                )
                DeviceTypeCount(
                    icon = Icons.Default.Speaker,
                    count = summary.entertainmentDevices,
                    label = "Media"
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${summary.totalDevices} Total Devices",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFB0B0B0)
                )
                
                Text(
                    text = "${summary.highAutomationPotential} High Automation Potential",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Device type count display
 */
@Composable
private fun DeviceTypeCount(
    icon: ImageVector,
    count: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(24.dp),
            tint = Color(0xFF4CAF50)
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFB0B0B0)
        )
    }
}

/**
 * Automation suggestion card
 */
@Composable
private fun AutomationSuggestionCard(
    suggestion: AutomationSuggestion,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = suggestion.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = suggestion.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB0B0B0)
                    )
                }
                
                FeasibilityBadge(feasibility = suggestion.feasibility)
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = suggestion.sceneType.name.replace("_", " "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4CAF50)
                )
                
                if (suggestion.feasibility == AutomationFeasibility.FULLY_SUPPORTED) {
                    Button(
                        onClick = onCreateClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4CAF50)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Create",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Feasibility badge
 */
@Composable
private fun FeasibilityBadge(
    feasibility: AutomationFeasibility,
    modifier: Modifier = Modifier
) {
    val (color, text) = when (feasibility) {
        AutomationFeasibility.FULLY_SUPPORTED -> Color(0xFF4CAF50) to "Ready"
        AutomationFeasibility.PARTIALLY_SUPPORTED -> Color(0xFFFF9800) to "Partial"
        AutomationFeasibility.NOT_SUPPORTED -> Color(0xFFF44336) to "Not Ready"
    }
    
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.2f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Device capability card
 */
@Composable
private fun DeviceCapabilityCard(
    capability: DeviceCapability,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A1A1A)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = capability.device.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                
                Text(
                    text = capability.deviceType.name.replace("_", " "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4CAF50)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "${capability.supportedCommands.size} commands, ${capability.supportedEvents.size} events",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB0B0B0)
            )
        }
    }
}
