package com.favdevs.homcareassist.view.homecare

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.favdevs.homcareassist.view.components.*
import com.favdevs.homcareassist.data.preferences.OnboardingManager

/**
 * Modern main screen inspired by Google Home design
 */
@Composable
fun ModernHomeCareMainView(
    onMedicationClick: () -> Unit = {},
    onRoutinesClick: () -> Unit = {},
    onAIAssistantClick: () -> Unit = {},
    onVoiceControlClick: () -> Unit = {},
    onSmartHomeClick: () -> Unit = {},
    onFamilyClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onEmergencyClick: () -> Unit = {},
    onLocationClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121212)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            ModernTopHeader(
                currentLocation = "Home",
                onLocationClick = onLocationClick,
                onNotificationClick = onNotificationClick,
                onProfileClick = onSettingsClick
            )
        }
        
        // Greeting Section
        item {
            val context = LocalContext.current
            val onboardingManager = remember { OnboardingManager(context) }
            val userName = remember { onboardingManager.getUserName() }

            GreetingSection(userName = if (userName.isNotEmpty()) userName else "User")
        }
        
        // Emergency Card
        item {
            EmergencyCard(
                onClick = onEmergencyClick
            )
        }
        
        // Quick Actions Section
        item {
            Text(
                text = "Quick Actions",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge, // Larger section title
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
            )
        }

        item {
            val quickActions = remember(onFamilyClick, onEmergencyClick, onSmartHomeClick) {
                listOf(
                    QuickAction("Call Family", Icons.Default.Phone) { onFamilyClick() },
                    QuickAction("Emergency", Icons.Default.Emergency) { onEmergencyClick() },
                    QuickAction("Lights", Icons.Default.Lightbulb) { onSmartHomeClick() },
                    QuickAction("Music", Icons.Default.MusicNote) { onSmartHomeClick() }
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp), // Increased spacing
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                items(quickActions) { action ->
                    QuickActionCard(
                        title = action.title,
                        icon = action.icon,
                        onClick = action.onClick,
                        modifier = Modifier.width(110.dp) // Increased width to prevent text cutoff
                    )
                }
            }
        }
        
        // Health Section
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
            ) {
                Text(
                    text = "🏥",
                    fontSize = 24.sp
                )
                Text(
                    text = "Health & Wellness",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        
        item {
            ModernFeatureCard(
                title = "Medications",
                subtitle = "Manage your daily medications",
                icon = Icons.Default.Medication,
                onClick = onMedicationClick
            )
        }
        
        item {
            ModernFeatureCard(
                title = "Health Routines",
                subtitle = "Track your daily health activities",
                icon = Icons.Default.FitnessCenter,
                onClick = onRoutinesClick
            )
        }
        
        // Smart Home Section
        item {
            Text(
                text = "Smart Home",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
            )
        }
        
        item {
            ModernFeatureCard(
                title = "Smart Home Control",
                subtitle = "Control your connected devices",
                icon = Icons.Default.Home,
                onClick = onSmartHomeClick,
                iconColor = Color(0xFF34A853)
            )
        }
        
        // AI Assistant Section
        item {
            Text(
                text = "AI Assistant",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
            )
        }
        
        item {
            ModernFeatureCard(
                title = "AI Health Assistant",
                subtitle = "Get personalized health advice",
                icon = Icons.Default.Psychology,
                onClick = onAIAssistantClick,
                iconColor = Color(0xFFFF9800)
            )
        }
        
        item {
            ModernFeatureCard(
                title = "Voice Control",
                subtitle = "Control your app with voice commands",
                icon = Icons.Default.Mic,
                onClick = onVoiceControlClick,
                iconColor = Color(0xFF9C27B0)
            )
        }
        
        // Status Cards
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
            ) {
                Text(
                    text = "📊",
                    fontSize = 24.sp
                )
                Text(
                    text = "Today's Summary",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusCard(
                    title = "Medications",
                    value = "3",
                    unit = "taken",
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
                
                StatusCard(
                    title = "Steps",
                    value = "2.5K",
                    unit = "today",
                    icon = Icons.Default.DirectionsWalk,
                    modifier = Modifier.weight(1f),
                    statusColor = Color(0xFF4285F4)
                )
            }
        }
        
        // Bottom padding for navigation
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// Quick actions data
private data class QuickAction(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val onClick: () -> Unit
)
