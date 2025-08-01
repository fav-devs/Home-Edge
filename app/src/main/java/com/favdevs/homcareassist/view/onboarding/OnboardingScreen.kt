package com.favdevs.homcareassist.view.onboarding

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.favdevs.homcareassist.viewmodel.onboarding.OnboardingViewModel

/**
 * Interactive onboarding screen for HomeCare Assist
 * Guides users through essential setup steps in a friendly, elderly-focused way
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onOnboardingComplete: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .imePadding() // Add keyboard avoidance
    ) {
        // Progress Header
        OnboardingHeader(
            currentStep = uiState.currentStep,
            totalSteps = uiState.totalSteps,
            stepTitle = uiState.currentStepData.title
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Step Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (uiState.currentStep) {
                1 -> WelcomeStep(
                    onNext = { viewModel.nextStep() }
                )
                2 -> ProfileSetupStep(
                    profile = uiState.userProfile,
                    onProfileUpdate = { profile -> viewModel.updateProfile(profile) },
                    onNext = { viewModel.nextStep() },
                    onBack = { viewModel.previousStep() }
                )
                3 -> EmergencyContactSetupStep(
                    emergencyContacts = uiState.emergencyContacts,
                    onAddContact = { contact -> viewModel.addEmergencyContact(contact) },
                    onRemoveContact = { contactId -> viewModel.removeEmergencyContact(contactId) },
                    onSkip = { viewModel.skipEmergencyContacts() },
                    onNext = { viewModel.nextStep() },
                    onBack = { viewModel.previousStep() }
                )
                4 -> SmartHomeSetupStep(
                    isConnected = uiState.isSmartHomeConnected,
                    isConnecting = uiState.isSmartHomeConnecting,
                    connectionError = uiState.smartHomeConnectionError,
                    onConnect = { viewModel.connectSmartHome() },
                    onSkip = { viewModel.skipSmartHome() },
                    onNext = { viewModel.nextStep() },
                    onBack = { viewModel.previousStep() }
                )
                5 -> MedicationSetupStep(
                    medications = uiState.medications,
                    onAddMedication = { medication -> viewModel.addMedication(medication) },
                    onSkip = { viewModel.skipMedications() },
                    onNext = { viewModel.nextStep() },
                    onBack = { viewModel.previousStep() }
                )
                6 -> HealthRoutineSetupStep(
                    routines = uiState.healthRoutines,
                    onAddRoutine = { routine -> viewModel.addRoutine(routine) },
                    onSkip = { viewModel.skipRoutines() },
                    onNext = { viewModel.nextStep() },
                    onBack = { viewModel.previousStep() }
                )
                7 -> CompletionStep(
                    userName = uiState.userProfile.name,
                    onComplete = {
                        viewModel.completeOnboarding()
                        onOnboardingComplete()
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingHeader(
    currentStep: Int,
    totalSteps: Int,
    stepTitle: String
) {
    Column {
        // Progress Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(totalSteps) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            color = if (index < currentStep) 
                                MaterialTheme.colorScheme.primary 
                            else 
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(2.dp)
                        )
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Step Info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stepTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "$currentStep of $totalSteps",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Welcome Icon
        Card(
            modifier = Modifier.size(120.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            shape = RoundedCornerShape(60.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Welcome",
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = "Welcome to HomeCare Assist!",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Let's set up your personal health and smart home assistant. This will only take a few minutes.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFB0B0B0),
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        // Features Preview
        FeaturePreviewCard(
            icon = Icons.Default.Medication,
            title = "Medication Reminders",
            description = "Never miss your medications with smart reminders"
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        FeaturePreviewCard(
            icon = Icons.Default.Home,
            title = "Smart Home Control",
            description = "Control your lights, thermostat, and devices with voice"
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        FeaturePreviewCard(
            icon = Icons.Default.HealthAndSafety,
            title = "Health Monitoring",
            description = "Track your daily wellness and health routines"
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Get Started",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = "Continue"
            )
        }
    }
}

@Composable
private fun FeaturePreviewCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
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
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB0B0B0)
                )
            }
        }
    }
}

@Composable
fun OnboardingNavigationButtons(
    showBack: Boolean = true,
    showNext: Boolean = true,
    showSkip: Boolean = false,
    nextText: String = "Continue",
    nextEnabled: Boolean = true,
    onBack: () -> Unit = {},
    onNext: () -> Unit = {},
    onSkip: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showBack) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(if (showSkip) 1f else 1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Back",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        
        if (showSkip) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) {
                Text(
                    text = "Skip for now",
                    fontSize = 16.sp
                )
            }
        }
        
        if (showNext) {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .weight(2f)
                    .height(56.dp),
                enabled = nextEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = nextText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "Continue"
                )
            }
        }
    }
}