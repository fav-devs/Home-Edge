package com.favdevs.homcareassist.view.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.favdevs.homcareassist.data.preferences.OnboardingManager

/**
 * Settings screen with profile and app settings
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToTheme: () -> Unit = {},
    onNavigateToLanguage: () -> Unit = {},
    onNavigateToEmergencyContacts: () -> Unit = {},
    onNavigateToHelp: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {},
    onEditEmergencyPhrase: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val onboardingManager = remember { OnboardingManager(context) }
    
    var userName by remember { mutableStateOf(onboardingManager.getUserName()) }
    var emergencyPhrase by remember { mutableStateOf(onboardingManager.getEmergencyPhrase()) }
    var showEditProfile by remember { mutableStateOf(false) }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp)
    ) {
        // Header
        SettingsHeader(onNavigateBack = onNavigateBack)
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Scrollable content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Section
            ProfileSection(
                userName = userName,
                onEditProfile = { showEditProfile = true }
            )
            
            // App Settings Section
            AppSettingsSection(
                onNavigateToNotifications = onNavigateToNotifications,
                onNavigateToTheme = onNavigateToTheme,
                onNavigateToLanguage = onNavigateToLanguage
            )

            // Emergency Settings Section
            EmergencySettingsSection(
                emergencyPhrase = emergencyPhrase,
                onNavigateToEmergencyContacts = onNavigateToEmergencyContacts,
                onEditEmergencyPhrase = onEditEmergencyPhrase
            )
            
            // About Section
            AboutSection(
                onNavigateToHelp = onNavigateToHelp,
                onNavigateToPrivacy = onNavigateToPrivacy
            )
        }
    }
    
    // Edit Profile Dialog
    if (showEditProfile) {
        EditProfileDialog(
            currentName = userName,
            currentEmergencyPhrase = emergencyPhrase,
            onSave = { newName, newPhrase ->
                userName = newName
                emergencyPhrase = newPhrase
                onboardingManager.saveUserProfile(newName, newPhrase)
                showEditProfile = false
            },
            onDismiss = { showEditProfile = false }
        )
    }
}

@Composable
private fun SettingsHeader(onNavigateBack: () -> Unit) {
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
            text = "Settings",
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ProfileSection(
    userName: String,
    onEditProfile: () -> Unit
) {
    SettingsCard(
        title = "Profile",
        icon = Icons.Default.Person
    ) {
        Column {
            SettingsItem(
                icon = Icons.Default.AccountCircle,
                title = "Name",
                subtitle = if (userName.isNotEmpty()) userName else "Not set",
                onClick = onEditProfile
            )
            
            HorizontalDivider(
                color = Color(0xFF333333),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            SettingsItem(
                icon = Icons.Default.Edit,
                title = "Edit Profile",
                subtitle = "Update your personal information",
                onClick = onEditProfile
            )
        }
    }
}

@Composable
private fun AppSettingsSection(
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToTheme: () -> Unit = {},
    onNavigateToLanguage: () -> Unit = {}
) {
    SettingsCard(
        title = "App Settings",
        icon = Icons.Default.Settings
    ) {
        Column {
            SettingsItem(
                icon = Icons.Default.Notifications,
                title = "Notifications",
                subtitle = "Manage medication and routine reminders",
                onClick = onNavigateToNotifications
            )
            
            HorizontalDivider(
                color = Color(0xFF333333),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            SettingsItem(
                icon = Icons.Default.Palette,
                title = "Theme",
                subtitle = "Dark theme (default)",
                onClick = onNavigateToTheme
            )

            HorizontalDivider(
                color = Color(0xFF333333),
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            SettingsItem(
                icon = Icons.Default.Language,
                title = "Language",
                subtitle = "English (US)",
                onClick = onNavigateToLanguage
            )
        }
    }
}

@Composable
private fun EmergencySettingsSection(
    emergencyPhrase: String,
    onNavigateToEmergencyContacts: () -> Unit = {},
    onEditEmergencyPhrase: (String) -> Unit = {}
) {
    SettingsCard(
        title = "Emergency Settings",
        icon = Icons.Default.Warning
    ) {
        Column {
            SettingsItem(
                icon = Icons.Default.RecordVoiceOver,
                title = "Emergency Phrase",
                subtitle = "\"$emergencyPhrase\"",
                onClick = { onEditEmergencyPhrase(emergencyPhrase) }
            )
            
            HorizontalDivider(
                color = Color(0xFF333333),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            SettingsItem(
                icon = Icons.Default.ContactPhone,
                title = "Emergency Contacts",
                subtitle = "Manage emergency contact list",
                onClick = onNavigateToEmergencyContacts
            )
        }
    }
}

@Composable
private fun AboutSection(
    onNavigateToHelp: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {}
) {
    SettingsCard(
        title = "About",
        icon = Icons.Default.Info
    ) {
        Column {
            SettingsItem(
                icon = Icons.Default.AppRegistration,
                title = "App Version",
                subtitle = "HomeCare Assist v1.0.0",
                onClick = { }
            )
            
            HorizontalDivider(
                color = Color(0xFF333333),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            SettingsItem(
                icon = Icons.Default.Help,
                title = "Help & Support",
                subtitle = "Get help and contact support",
                onClick = onNavigateToHelp
            )

            HorizontalDivider(
                color = Color(0xFF333333),
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            SettingsItem(
                icon = Icons.Default.PrivacyTip,
                title = "Privacy Policy",
                subtitle = "View our privacy policy",
                onClick = onNavigateToPrivacy
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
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
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            content()
        }
    }
}

@Composable
private fun EditProfileDialog(
    currentName: String,
    currentEmergencyPhrase: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var emergencyPhrase by remember { mutableStateOf(currentEmergencyPhrase) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = {
            Text(
                text = "Edit Profile",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name", color = Color(0xFFB0B0B0)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF4CAF50),
                        unfocusedBorderColor = Color(0xFF666666)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = emergencyPhrase,
                    onValueChange = { emergencyPhrase = it },
                    label = { Text("Emergency Phrase", color = Color(0xFFB0B0B0)) },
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
                    if (name.isNotBlank() && emergencyPhrase.isNotBlank()) {
                        onSave(name.trim(), emergencyPhrase.trim())
                    }
                }
            ) {
                Text(
                    text = "Save",
                    color = Color(0xFF4CAF50)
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

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color(0xFFB0B0B0),
            modifier = Modifier.size(20.dp)
        )
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = Color(0xFFB0B0B0),
                style = MaterialTheme.typography.bodySmall
            )
        }
        
        IconButton(onClick = onClick) {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "Open",
                tint = Color(0xFFB0B0B0),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
