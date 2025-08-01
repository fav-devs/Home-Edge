package com.favdevs.homcareassist.view.homecare

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.favdevs.homcareassist.auth.AuthenticationService
import com.favdevs.homcareassist.auth.GoogleHomeAuthManager
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.firebase.FirebaseManager
import com.favdevs.homcareassist.service.SmartHomeControlService
import com.favdevs.homcareassist.service.SmartHomeDiscoveryService
import com.favdevs.homcareassist.view.auth.GoogleHomeAuthScreen
import com.favdevs.homcareassist.view.smarthome.GoogleHomeDeviceSetup
import com.favdevs.homcareassist.view.smarthome.SmartHomeControlScreen
import com.favdevs.homcareassist.view.components.ModernBottomNavigation
import com.favdevs.homcareassist.view.components.BottomNavTab
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import com.favdevs.homcareassist.viewmodel.homecare.HealthRoutineViewModel

import com.favdevs.homcareassist.view.onboarding.OnboardingScreen
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import com.favdevs.homcareassist.viewmodel.homecare.MedicationViewModel
import com.favdevs.homcareassist.viewmodel.homecare.VoiceControlViewModel
import com.favdevs.homcareassist.viewmodel.onboarding.OnboardingViewModel
import com.favdevs.homcareassist.data.preferences.OnboardingManager
import com.favdevs.homcareassist.HomeApp
import com.favdevs.homcareassist.test.GeminiLiveTestScreen


/**
 * Simple navigation system for HomeCare Assist
 */
enum class HomeCareScreen {
    ONBOARDING,
    MAIN,
    MEDICATIONS,
    ADD_MEDICATION,
    ROUTINES,
    ADD_ROUTINE,
    AI_ASSISTANT,
    VOICE_CONTROL,
    SMART_HOME,
    SMART_SCENES,
    DEVICE_DETAIL,
    DEVICE_SETUP,
    SETTINGS,
    FAMILY,
    CAREGIVER_DASHBOARD
}

/**
 * Main navigation composable for HomeCare Assist
 * Handles all screen navigation and state management
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCareNavigation(
    homeApp: HomeApp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    
    // Onboarding state
    val onboardingManager = remember { OnboardingManager(context) }
    val isOnboardingCompleted by onboardingManager.isOnboardingCompleted.collectAsState()

    // Navigation state - start with MAIN for now to avoid blank screen
    var currentScreen by remember { mutableStateOf(HomeCareScreen.MAIN) }
    var selectedBottomTab by remember { mutableStateOf(BottomNavTab.HOME) }
    var selectedDevice by remember { mutableStateOf<com.google.home.HomeDevice?>(null) }
    var showEmergencyDialog by remember { mutableStateOf(false) }

    // Handle initial navigation based on onboarding status
    LaunchedEffect(isOnboardingCompleted) {
        if (!isOnboardingCompleted && currentScreen == HomeCareScreen.MAIN) {
            // Only show onboarding if it's not completed and we're on main screen
            currentScreen = HomeCareScreen.ONBOARDING
        }
    }
    
    // ViewModels
    val database = HomeCareDatabase.getDatabase(context)
    val firebaseRepository = remember {
        com.favdevs.homcareassist.data.firebase.FirebaseRepository(
            com.google.firebase.firestore.FirebaseFirestore.getInstance(),
            com.google.firebase.auth.FirebaseAuth.getInstance()
        )
    }
    val firebaseManager = remember { FirebaseManager(context, firebaseRepository) }
    val authService = remember { AuthenticationService(firebaseManager) }
    val userId = authService.getCurrentUserIdOrDefault()

    // Google Home Auth Manager
    val googleHomeAuthManager = remember { GoogleHomeAuthManager(homeApp, firebaseManager) }
    val authState by googleHomeAuthManager.authState.collectAsState()

    val onboardingViewModel = remember { OnboardingViewModel(onboardingManager, database, userId, googleHomeAuthManager) }

    // Initialize ViewModels
    val medicationViewModel = remember { MedicationViewModel(database, userId, context) }
    val healthRoutineViewModel = remember { HealthRoutineViewModel(database, userId, context) }
    val voiceControlViewModel = remember { VoiceControlViewModel(context, null, authService) }

    // Navigation functions
    fun navigateToScreen(screen: HomeCareScreen) {
        currentScreen = screen
    }

    // Emergency handler
    fun handleEmergency() {
        showEmergencyDialog = true
    }
    
    // Handle back button
    BackHandler(enabled = currentScreen != HomeCareScreen.MAIN && isOnboardingCompleted) {
        when (currentScreen) {
            HomeCareScreen.ADD_MEDICATION -> navigateToScreen(HomeCareScreen.MEDICATIONS)
            HomeCareScreen.ADD_ROUTINE -> navigateToScreen(HomeCareScreen.ROUTINES)
            HomeCareScreen.DEVICE_SETUP -> navigateToScreen(HomeCareScreen.SMART_HOME)
            HomeCareScreen.CAREGIVER_DASHBOARD -> navigateToScreen(HomeCareScreen.FAMILY)
            else -> navigateToScreen(HomeCareScreen.MAIN)
        }
    }
    
    // Main layout with bottom navigation
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121212)) // Dark background like Google Home
            .statusBarsPadding() // Add padding for status bar
    ) {
        // Main content area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Handle onboarding first
            if (!isOnboardingCompleted) {
                OnboardingScreen(
                    viewModel = onboardingViewModel,
                    onOnboardingComplete = {
                        // After onboarding completion, navigate to main screen
                        currentScreen = HomeCareScreen.MAIN
                        selectedBottomTab = BottomNavTab.HOME
                    }
                )
            } else {
                // Main app content with smart slide transitions
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        // Smart slide transitions based on navigation direction
                        val isGoingBack = isNavigatingBack(initialState, targetState)
                        
                        if (isGoingBack) {
                            slideInHorizontally(
                                initialOffsetX = { -it },
                                animationSpec = tween(300)
                            ) togetherWith slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(300)
                            )
                        } else {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(300)
                            ) togetherWith slideOutHorizontally(
                                targetOffsetX = { -it },
                                animationSpec = tween(300)
                            )
                        }
                    },
                    label = "screen_transition"
                ) { screen ->
                    when (screen) {
                        HomeCareScreen.MAIN -> {
                            ModernHomeCareMainView(
                                onMedicationClick = {
                                    selectedBottomTab = BottomNavTab.HEALTH
                                    navigateToScreen(HomeCareScreen.MEDICATIONS)
                                },
                                onRoutinesClick = {
                                    selectedBottomTab = BottomNavTab.HEALTH
                                    navigateToScreen(HomeCareScreen.ROUTINES)
                                },
                                onAIAssistantClick = {
                                    selectedBottomTab = BottomNavTab.AI_ASSISTANT
                                    navigateToScreen(HomeCareScreen.AI_ASSISTANT)
                                },
                                onVoiceControlClick = { navigateToScreen(HomeCareScreen.VOICE_CONTROL) },
                                onSmartHomeClick = {
                                    selectedBottomTab = BottomNavTab.SMART_HOME
                                    navigateToScreen(HomeCareScreen.SMART_HOME)
                                },
                                onFamilyClick = {
                                    selectedBottomTab = BottomNavTab.PROFILE
                                    navigateToScreen(HomeCareScreen.FAMILY)
                                },
                                onSettingsClick = { navigateToScreen(HomeCareScreen.SETTINGS) },
                                onEmergencyClick = { handleEmergency() }
                            )
                        }
                        
                        HomeCareScreen.MEDICATIONS -> {
                            MedicationView(
                                medicationViewModel = medicationViewModel,
                                onBackClick = { navigateToScreen(HomeCareScreen.MAIN) },
                                onAddMedicationClick = { navigateToScreen(HomeCareScreen.ADD_MEDICATION) }
                            )
                        }
                        
                        HomeCareScreen.ADD_MEDICATION -> {
                            AddMedicationView(
                                medicationViewModel = medicationViewModel,
                                onBackClick = { navigateToScreen(HomeCareScreen.MEDICATIONS) },
                                onMedicationAdded = { navigateToScreen(HomeCareScreen.MEDICATIONS) }
                            )
                        }
                        
                        HomeCareScreen.ROUTINES -> {
                            RoutinesView(
                                healthRoutineViewModel = healthRoutineViewModel,
                                onBackClick = { navigateToScreen(HomeCareScreen.MAIN) },
                                onAddRoutineClick = { navigateToScreen(HomeCareScreen.ADD_ROUTINE) }
                            )
                        }
                        
                        HomeCareScreen.ADD_ROUTINE -> {
                            AddRoutineView(
                                healthRoutineViewModel = healthRoutineViewModel,
                                onBackClick = { navigateToScreen(HomeCareScreen.ROUTINES) },
                                onRoutineAdded = { navigateToScreen(HomeCareScreen.ROUTINES) }
                            )
                        }
                        
                        HomeCareScreen.AI_ASSISTANT -> {
                            GeminiLiveTestScreen(context = context)
                        }
                        
                        HomeCareScreen.VOICE_CONTROL -> {
                            VoiceControlView(
                                voiceViewModel = voiceControlViewModel,
                                onBackClick = { navigateToScreen(HomeCareScreen.MAIN) }
                            )
                        }
                        
                        HomeCareScreen.SMART_HOME -> {
                            if (authState == com.favdevs.homcareassist.auth.GoogleHomeAuthState.AUTHENTICATED) {
                                // Show smart home control screen when authenticated
                                val smartHomeViewModel = remember {
                                    SmartHomeViewModel(homeApp = homeApp)
                                }

                                SmartHomeControlScreen(
                                    viewModel = smartHomeViewModel,
                                    onNavigateBack = { navigateToScreen(HomeCareScreen.MAIN) },
                                    onAddDevice = { navigateToScreen(HomeCareScreen.DEVICE_SETUP) },
                                    onNavigateToDeviceDetail = { device ->
                                        selectedDevice = device
                                        navigateToScreen(HomeCareScreen.DEVICE_DETAIL)
                                    },
                                    onEmergencyActivated = {
                                        // Navigate to AI Assistant for emergency help
                                        navigateToScreen(HomeCareScreen.AI_ASSISTANT)
                                    },
                                    onNavigateToScenes = { navigateToScreen(HomeCareScreen.SMART_SCENES) }
                                )
                            } else {
                                // Show authentication screen when not authenticated
                                GoogleHomeAuthScreen(
                                    authManager = googleHomeAuthManager,
                                    onAuthSuccess = {
                                        // Stay on smart home screen after successful auth
                                        // The state change will automatically show the control screen
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        HomeCareScreen.SMART_SCENES -> {
                            val smartHomeViewModel = remember {
                                SmartHomeViewModel(homeApp = homeApp)
                            }
                            com.favdevs.homcareassist.view.scenes.SmartScenesView(
                                smartHomeViewModel = smartHomeViewModel,
                                onBackClick = { navigateToScreen(HomeCareScreen.SMART_HOME) }
                            )
                        }

                        HomeCareScreen.DEVICE_DETAIL -> {
                            selectedDevice?.let { device ->
                                val smartHomeViewModel = remember {
                                    SmartHomeViewModel(homeApp = homeApp)
                                }
                                com.favdevs.homcareassist.view.smarthome.DeviceDetailView(
                                    device = device,
                                    viewModel = smartHomeViewModel,
                                    onNavigateBack = { navigateToScreen(HomeCareScreen.SMART_HOME) }
                                )
                            }
                        }

                        HomeCareScreen.DEVICE_SETUP -> {
                            val smartHomeViewModel = remember {
                                SmartHomeViewModel(homeApp = homeApp)
                            }
                            GoogleHomeDeviceSetup(
                                viewModel = smartHomeViewModel,
                                onNavigateBack = { navigateToScreen(HomeCareScreen.SMART_HOME) },
                                onDeviceAdded = { navigateToScreen(HomeCareScreen.SMART_HOME) }
                            )
                        }

                        HomeCareScreen.SETTINGS -> {
                            com.favdevs.homcareassist.view.settings.SettingsScreen(
                                onNavigateBack = { navigateToScreen(HomeCareScreen.MAIN) }
                            )
                        }

                        HomeCareScreen.FAMILY -> {
                            // Family/Profile screen with caregiver dashboard access
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.People,
                                    contentDescription = "Family",
                                    modifier = Modifier.size(64.dp),
                                    tint = Color(0xFF4CAF50)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "Family & Caregivers",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Manage family members and caregiver access",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFB0B0B0),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(32.dp))

                                // Caregiver Dashboard Button
                                Button(
                                    onClick = { navigateToScreen(HomeCareScreen.CAREGIVER_DASHBOARD) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF4CAF50)
                                    ),
                                    modifier = Modifier.fillMaxWidth(0.8f)
                                ) {
                                    Icon(
                                        Icons.Default.Dashboard,
                                        contentDescription = "Dashboard",
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Open Caregiver Dashboard",
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }

                        HomeCareScreen.CAREGIVER_DASHBOARD -> {
                            val smartHomeViewModel = remember {
                                SmartHomeViewModel(homeApp = homeApp)
                            }

                            com.favdevs.homcareassist.view.caregiver.CaregiverDashboardView(
                                smartHomeViewModel = smartHomeViewModel,
                                onBackClick = { navigateToScreen(HomeCareScreen.FAMILY) }
                            )
                        }
                        
                        else -> {
                            // Fallback to main screen
                            navigateToScreen(HomeCareScreen.MAIN)
                        }
                    }
                }
            }
        }

        // Bottom Navigation (only show when onboarding is complete)
        if (isOnboardingCompleted) {
            ModernBottomNavigation(
                selectedTab = selectedBottomTab,
                onTabSelected = { tab ->
                    selectedBottomTab = tab
                    // Map bottom nav tabs to screens
                    when (tab) {
                        BottomNavTab.HOME -> navigateToScreen(HomeCareScreen.MAIN)
                        BottomNavTab.HEALTH -> navigateToScreen(HomeCareScreen.MEDICATIONS)
                        BottomNavTab.SMART_HOME -> navigateToScreen(HomeCareScreen.SMART_HOME)
                        BottomNavTab.AI_ASSISTANT -> navigateToScreen(HomeCareScreen.AI_ASSISTANT)
                        BottomNavTab.PROFILE -> navigateToScreen(HomeCareScreen.FAMILY)
                    }
                }
            )
        }
    }

    // Emergency Dialog
    if (showEmergencyDialog) {
        val smartHomeViewModel = remember {
            SmartHomeViewModel(homeApp = homeApp)
        }
        val emergencyManager = remember {
            val authService = com.favdevs.homcareassist.auth.AuthenticationService(firebaseManager)
            com.favdevs.homcareassist.service.EmergencyManager(context, smartHomeViewModel, authService, firebaseManager)
        }

        com.favdevs.homcareassist.view.smarthome.EmergencyDialog(
            onDismiss = { showEmergencyDialog = false },
            onCallEmergency = {
                showEmergencyDialog = false
                // Trigger full emergency protocol + call 911
                emergencyManager.triggerEmergencyProtocol(
                    com.favdevs.homcareassist.service.EmergencyType.MEDICAL
                )
                emergencyManager.callEmergencyServices()
            },
            onContactFamily = {
                showEmergencyDialog = false
                // Trigger emergency protocol + call primary contact
                emergencyManager.triggerEmergencyProtocol(
                    com.favdevs.homcareassist.service.EmergencyType.GENERAL
                )
                emergencyManager.callNearestContact()
            },
            onGetAIHelp = {
                showEmergencyDialog = false
                selectedBottomTab = BottomNavTab.AI_ASSISTANT
                navigateToScreen(HomeCareScreen.AI_ASSISTANT)
            }
        )
    }
}

/**
 * Helper function to determine navigation direction for animations
 */
private fun isNavigatingBack(from: HomeCareScreen, to: HomeCareScreen): Boolean {
    // Define screen hierarchy for non-bottom-nav screens - lower index = higher in hierarchy
    val screenHierarchy = listOf(
        HomeCareScreen.MAIN,           // 0 - Root
        HomeCareScreen.ONBOARDING,     // 1 - Special case
        HomeCareScreen.MEDICATIONS,    // 2
        HomeCareScreen.ADD_MEDICATION, // 3
        HomeCareScreen.ROUTINES,       // 4
        HomeCareScreen.ADD_ROUTINE,    // 5
        HomeCareScreen.AI_ASSISTANT,   // 6
        HomeCareScreen.VOICE_CONTROL,  // 7
        HomeCareScreen.SMART_HOME,     // 8
        HomeCareScreen.DEVICE_SETUP,   // 9
        HomeCareScreen.FAMILY          // 10
    )

    val fromIndex = screenHierarchy.indexOf(from)
    val toIndex = screenHierarchy.indexOf(to)

    // If either screen is not in hierarchy, assume forward navigation
    if (fromIndex == -1 || toIndex == -1) return false

    // Going back means going to a screen with lower index (higher in hierarchy)
    return toIndex < fromIndex
}
