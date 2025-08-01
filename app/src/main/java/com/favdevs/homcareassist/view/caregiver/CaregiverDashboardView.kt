package com.favdevs.homcareassist.view.caregiver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.google.home.HomeDevice
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Comprehensive Caregiver Dashboard with real working features
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaregiverDashboardView(
    smartHomeViewModel: SmartHomeViewModel,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    val dashboardService = remember { CaregiverDashboardService(context, smartHomeViewModel) }
    val emergencyManager = remember {
        val firebaseRepository = com.favdevs.homcareassist.data.firebase.FirebaseRepository(
            com.google.firebase.firestore.FirebaseFirestore.getInstance(),
            com.google.firebase.auth.FirebaseAuth.getInstance()
        )
        val firebaseManager = com.favdevs.homcareassist.data.firebase.FirebaseManager(context, firebaseRepository)
        val authService = com.favdevs.homcareassist.auth.AuthenticationService(firebaseManager)
        EmergencyManager(context, smartHomeViewModel, authService, firebaseManager)
    }
    
    var dashboardData by remember { mutableStateOf<CaregiverDashboardData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var emergencyStatus by remember { mutableStateOf<EmergencyStatus?>(null) }
    
    // Load dashboard data
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                dashboardData = dashboardService.getDashboardData()
                emergencyStatus = dashboardService.getEmergencyStatus()
                isLoading = false
            } catch (e: Exception) {
                isLoading = false
            }
        }
    }
    
    // Auto-refresh every 30 seconds
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30000) // 30 seconds
            scope.launch {
                dashboardData = dashboardService.getDashboardData()
                emergencyStatus = dashboardService.getEmergencyStatus()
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
                text = "Caregiver Dashboard",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            
            // Emergency button
            IconButton(
                onClick = {
                    scope.launch {
                        emergencyManager.triggerEmergency("Manual emergency triggered from dashboard")
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Emergency,
                    contentDescription = "Emergency",
                    tint = Color.Red
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF4CAF50))
            }
        } else {
            dashboardData?.let { data ->
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Emergency Status
                    item {
                        emergencyStatus?.let { status ->
                            EmergencyStatusCard(
                                status = status,
                                onResolveEmergency = {
                                    scope.launch {
                                        emergencyManager.resolveEmergency("emergency-${System.currentTimeMillis()}")
                                        emergencyStatus = dashboardService.getEmergencyStatus()
                                    }
                                }
                            )
                        }
                    }
                    
                    // Health Overview
                    item {
                        HealthOverviewCard(healthData = data.healthOverview)
                    }
                    
                    // Activity Summary
                    item {
                        ActivitySummaryCard(activityData = data.activitySummary)
                    }
                    
                    // Device Status
                    item {
                        DeviceStatusCard(
                            deviceStatus = data.deviceStatus,
                            onDeviceAction = { device, action ->
                                scope.launch {
                                    dashboardService.performDeviceAction(device, action)
                                    dashboardData = dashboardService.getDashboardData()
                                }
                            }
                        )
                    }
                    
                    // Recent Alerts
                    item {
                        RecentAlertsCard(alerts = data.recentAlerts)
                    }
                    
                    // Medication Reminders
                    item {
                        MedicationCard(
                            medications = data.medications,
                            onMarkTaken = { medication ->
                                scope.launch {
                                    dashboardService.markMedicationTaken(medication)
                                    dashboardData = dashboardService.getDashboardData()
                                }
                            }
                        )
                    }
                    
                    // Quick Actions
                    item {
                        QuickActionsCard(
                            onAction = { action ->
                                scope.launch {
                                    dashboardService.performQuickAction(action)
                                    dashboardData = dashboardService.getDashboardData()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Emergency Status Card
 */
@Composable
private fun EmergencyStatusCard(
    status: EmergencyStatus,
    onResolveEmergency: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (status.isActive) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Red.copy(alpha = 0.2f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Emergency",
                            tint = Color.Red,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "EMERGENCY ACTIVE",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                    }
                    
                    Button(
                        onClick = onResolveEmergency,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Red
                        )
                    ) {
                        Text("Resolve", color = Color.White)
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = status.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                
                Text(
                    text = "Started: ${status.timestamp.format(DateTimeFormatter.ofPattern("MMM dd, HH:mm"))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0B0B0)
                )
            }
        }
    }
}

/**
 * Health Overview Card
 */
@Composable
private fun HealthOverviewCard(
    healthData: HealthOverview,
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Health",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Health Overview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HealthMetric(
                    icon = Icons.Default.MonitorHeart,
                    label = "Heart Rate",
                    value = "${healthData.heartRate} bpm",
                    status = healthData.heartRateStatus
                )
                HealthMetric(
                    icon = Icons.Default.Thermostat,
                    label = "Temperature",
                    value = "${healthData.temperature}°F",
                    status = healthData.temperatureStatus
                )
                HealthMetric(
                    icon = Icons.Default.Bloodtype,
                    label = "Blood Pressure",
                    value = healthData.bloodPressure,
                    status = healthData.bloodPressureStatus
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Last updated: ${healthData.lastUpdated.format(DateTimeFormatter.ofPattern("MMM dd, HH:mm"))}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB0B0B0)
            )
        }
    }
}

/**
 * Health Metric Component
 */
@Composable
private fun HealthMetric(
    icon: ImageVector,
    label: String,
    value: String,
    status: HealthStatus,
    modifier: Modifier = Modifier
) {
    val statusColor = when (status) {
        HealthStatus.NORMAL -> Color(0xFF4CAF50)
        HealthStatus.WARNING -> Color(0xFFFF9800)
        HealthStatus.CRITICAL -> Color(0xFFF44336)
    }
    
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = statusColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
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
 * Activity Summary Card
 */
@Composable
private fun ActivitySummaryCard(
    activityData: ActivitySummary,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsWalk,
                    contentDescription = "Activity",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Today's Activity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ActivityMetric(
                    label = "Steps",
                    value = activityData.steps.toString(),
                    target = activityData.stepTarget.toString()
                )
                ActivityMetric(
                    label = "Sleep",
                    value = "${activityData.sleepHours}h",
                    target = "8h"
                )
                ActivityMetric(
                    label = "Water",
                    value = "${activityData.waterIntake}",
                    target = "8 cups"
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Last movement: ${activityData.lastMovement.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB0B0B0)
            )
        }
    }
}

/**
 * Activity Metric Component
 */
@Composable
private fun ActivityMetric(
    label: String,
    value: String,
    target: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "/ $target",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFB0B0B0)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFB0B0B0)
        )
    }
}

/**
 * Device Status Card
 */
@Composable
private fun DeviceStatusCard(
    deviceStatus: List<DeviceStatus>,
    onDeviceAction: (HomeDevice, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Devices,
                    contentDescription = "Devices",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Smart Home Devices",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            deviceStatus.forEach { device ->
                DeviceStatusItem(
                    deviceStatus = device,
                    onAction = { action -> onDeviceAction(device.device, action) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Device Status Item
 */
@Composable
private fun DeviceStatusItem(
    deviceStatus: DeviceStatus,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = deviceStatus.device.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = "Status: ${deviceStatus.status}",
                style = MaterialTheme.typography.bodySmall,
                color = if (deviceStatus.isOnline) Color(0xFF4CAF50) else Color(0xFFF44336)
            )
        }

        Row {
            if (deviceStatus.device.name.lowercase().contains("light")) {
                IconButton(
                    onClick = { onAction("toggle") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "Toggle Light",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else if (deviceStatus.device.name.lowercase().contains("thermostat")) {
                IconButton(
                    onClick = { onAction("72") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Thermostat,
                        contentDescription = "Adjust Temperature",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Recent Alerts Card
 */
@Composable
private fun RecentAlertsCard(
    alerts: List<CareAlert>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "Alerts",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Recent Alerts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (alerts.isEmpty()) {
                Text(
                    text = "No recent alerts",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB0B0B0),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                alerts.take(3).forEach { alert ->
                    AlertItem(alert = alert)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

/**
 * Alert Item
 */
@Composable
private fun AlertItem(
    alert: CareAlert,
    modifier: Modifier = Modifier
) {
    val alertColor = when (alert.severity) {
        AlertSeverity.INFO -> Color(0xFF2196F3)
        AlertSeverity.NORMAL -> Color(0xFF4CAF50)
        AlertSeverity.WARNING -> Color(0xFFFF9800)
        AlertSeverity.CRITICAL -> Color(0xFFF44336)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = when (alert.severity) {
                AlertSeverity.CRITICAL -> Icons.Default.Error
                AlertSeverity.WARNING -> Icons.Default.Warning
                else -> Icons.Default.Info
            },
            contentDescription = "Alert",
            tint = alertColor,
            modifier = Modifier.size(16.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = alert.message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
            Text(
                text = alert.timestamp.format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB0B0B0)
            )
        }
    }
}

/**
 * Medication Card
 */
@Composable
private fun MedicationCard(
    medications: List<MedicationStatus>,
    onMarkTaken: (MedicationStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Medication,
                    contentDescription = "Medications",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Medications",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            medications.forEach { medication ->
                MedicationItem(
                    medication = medication,
                    onMarkTaken = { onMarkTaken(medication) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Medication Item
 */
@Composable
private fun MedicationItem(
    medication: MedicationStatus,
    onMarkTaken: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = medication.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = "${medication.dosage} at ${medication.timeScheduled}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB0B0B0)
            )
            if (medication.isTaken && medication.takenAt != null) {
                Text(
                    text = "Taken at ${medication.takenAt.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4CAF50)
                )
            }
        }

        if (medication.isTaken) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Taken",
                tint = Color(0xFF4CAF50),
                modifier = Modifier.size(24.dp)
            )
        } else {
            IconButton(
                onClick = onMarkTaken,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Mark as Taken",
                    tint = Color(0xFFB0B0B0),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Quick Actions Card
 */
@Composable
private fun QuickActionsCard(
    onAction: (QuickAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickActions = listOf(
        QuickAction("Emergency Lights", "Turn on all lights", QuickActionType.EMERGENCY_LIGHTS, "lightbulb"),
        QuickAction("Lock Doors", "Secure all smart locks", QuickActionType.LOCK_DOORS, "lock"),
        QuickAction("Comfort Temp", "Set to 72°F", QuickActionType.COMFORT_TEMPERATURE, "thermostat"),
        QuickAction("Good Night", "Dim all lights", QuickActionType.GOOD_NIGHT, "bedtime")
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = "Quick Actions",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(quickActions) { action ->
                    QuickActionButton(
                        action = action,
                        onClick = { onAction(action) }
                    )
                }
            }
        }
    }
}

/**
 * Quick Action Button
 */
@Composable
private fun QuickActionButton(
    action: QuickAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (action.type) {
        QuickActionType.EMERGENCY_LIGHTS -> Icons.Default.Lightbulb
        QuickActionType.LOCK_DOORS -> Icons.Default.Lock
        QuickActionType.COMFORT_TEMPERATURE -> Icons.Default.Thermostat
        QuickActionType.GOOD_NIGHT -> Icons.Default.Bedtime
    }

    Card(
        modifier = modifier.width(120.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF2A2A2A)
        ),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = action.name,
                tint = Color(0xFF4CAF50),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = action.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = action.description,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB0B0B0),
                textAlign = TextAlign.Center,
                fontSize = 10.sp
            )
        }
    }
}
