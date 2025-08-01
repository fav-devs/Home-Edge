package com.favdevs.homcareassist.viewmodel.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.models.HealthRoutine
import com.favdevs.homcareassist.data.models.Medication
import com.favdevs.homcareassist.data.models.User
import com.favdevs.homcareassist.data.models.EmergencyContact
import com.favdevs.homcareassist.data.models.ContactMethod
import com.favdevs.homcareassist.data.preferences.OnboardingManager
import com.favdevs.homcareassist.auth.GoogleHomeAuthManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date

/**
 * ViewModel for managing the onboarding flow
 */
class OnboardingViewModel(
    private val onboardingManager: OnboardingManager,
    private val database: HomeCareDatabase,
    private val userId: String = "default_user",
    private val googleHomeAuthManager: GoogleHomeAuthManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()
    
    fun nextStep() {
        val currentState = _uiState.value
        if (currentState.currentStep < currentState.totalSteps) {
            _uiState.value = currentState.copy(
                currentStep = currentState.currentStep + 1,
                currentStepData = getStepData(currentState.currentStep + 1)
            )
        }
    }
    
    fun previousStep() {
        val currentState = _uiState.value
        if (currentState.currentStep > 1) {
            _uiState.value = currentState.copy(
                currentStep = currentState.currentStep - 1,
                currentStepData = getStepData(currentState.currentStep - 1)
            )
        }
    }
    
    fun updateProfile(profile: UserProfile) {
        _uiState.value = _uiState.value.copy(userProfile = profile)
    }
    
    fun connectSmartHome() {
        viewModelScope.launch {
            try {
                // Set connecting state
                _uiState.value = _uiState.value.copy(
                    isSmartHomeConnecting = true,
                    smartHomeConnectionError = null
                )

                if (googleHomeAuthManager != null) {
                    // Initialize the auth manager first
                    googleHomeAuthManager.initialize()

                    // Attempt to connect to Google Home
                    val result = googleHomeAuthManager.signIn()

                    when (result) {
                        is com.favdevs.homcareassist.auth.GoogleHomeAuthResult.Success -> {
                            _uiState.value = _uiState.value.copy(
                                isSmartHomeConnected = true,
                                isSmartHomeConnecting = false,
                                smartHomeConnectionError = null
                            )
                        }
                        is com.favdevs.homcareassist.auth.GoogleHomeAuthResult.Error -> {
                            _uiState.value = _uiState.value.copy(
                                isSmartHomeConnected = false,
                                isSmartHomeConnecting = false,
                                smartHomeConnectionError = result.message
                            )
                        }
                        is com.favdevs.homcareassist.auth.GoogleHomeAuthResult.PermissionFlowStarted -> {
                            // Keep connecting state until permission flow completes
                            // The result will be handled by the auth manager's state flow
                        }
                    }
                } else {
                    // Fallback for testing - simulate connection
                    kotlinx.coroutines.delay(2000) // Simulate connection time
                    _uiState.value = _uiState.value.copy(
                        isSmartHomeConnected = true,
                        isSmartHomeConnecting = false,
                        smartHomeConnectionError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSmartHomeConnected = false,
                    isSmartHomeConnecting = false,
                    smartHomeConnectionError = e.message ?: "Connection failed"
                )
            }
        }
    }
    
    fun skipSmartHome() {
        _uiState.value = _uiState.value.copy(isSmartHomeConnected = false)
        nextStep()
    }
    
    fun addMedication(medication: Medication) {
        val currentMedications = _uiState.value.medications.toMutableList()
        currentMedications.add(medication)
        _uiState.value = _uiState.value.copy(medications = currentMedications)
    }
    
    fun skipMedications() {
        nextStep()
    }
    
    fun addRoutine(routine: HealthRoutine) {
        val currentRoutines = _uiState.value.healthRoutines.toMutableList()
        currentRoutines.add(routine)
        _uiState.value = _uiState.value.copy(healthRoutines = currentRoutines)
    }
    
    fun skipRoutines() {
        nextStep()
    }

    fun addEmergencyContact(contact: EmergencyContact) {
        val currentContacts = _uiState.value.emergencyContacts.toMutableList()
        currentContacts.add(contact)
        _uiState.value = _uiState.value.copy(emergencyContacts = currentContacts)
    }

    fun removeEmergencyContact(contactId: String) {
        val currentContacts = _uiState.value.emergencyContacts.toMutableList()
        currentContacts.removeAll { it.id == contactId }
        _uiState.value = _uiState.value.copy(emergencyContacts = currentContacts)
    }

    fun skipEmergencyContacts() {
        nextStep()
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            val currentState = _uiState.value

            try {
                // Save medications to database
                currentState.medications.forEach { medication ->
                    database.medicationDao().insertMedication(medication)
                }

                // Save health routines to database
                currentState.healthRoutines.forEach { routine ->
                    database.healthRoutineDao().insertRoutine(routine)
                }

                // Save emergency contacts to database
                currentState.emergencyContacts.forEach { contact ->
                    database.emergencyDao().insertContact(contact)
                }

                // Save user profile data to preferences
                onboardingManager.saveUserProfile(
                    name = currentState.userProfile.name,
                    emergencyPhrase = currentState.userProfile.emergencyPhrase
                )

                // Save onboarding preferences
                onboardingManager.saveOnboardingPreferences(
                    smartHomeEnabled = currentState.isSmartHomeConnected,
                    medicationsAdded = currentState.medications.size,
                    routinesAdded = currentState.healthRoutines.size,
                    emergencyContactsAdded = currentState.emergencyContacts.size
                )

                // Mark onboarding as completed
                onboardingManager.setOnboardingCompleted(true)

                _uiState.value = currentState.copy(isCompleted = true)
            } catch (e: Exception) {
                // Handle error - for now just log it
                // In a real app, you'd want to show an error message to the user
                e.printStackTrace()
            }
        }
    }
    
    private fun getStepData(step: Int): OnboardingStepData {
        return when (step) {
            1 -> OnboardingStepData("Welcome", "Welcome to HomeCare Assist")
            2 -> OnboardingStepData("Profile Setup", "Tell us about yourself")
            3 -> OnboardingStepData("Emergency Contacts", "Add your emergency contacts")
            4 -> OnboardingStepData("Smart Home", "Connect your devices")
            5 -> OnboardingStepData("Medications", "Add your medications")
            6 -> OnboardingStepData("Health Routines", "Set up your routines")
            7 -> OnboardingStepData("Complete", "You're all set!")
            else -> OnboardingStepData("Unknown", "Unknown step")
        }
    }
}

/**
 * UI state for the onboarding flow
 */
data class OnboardingUiState(
    val currentStep: Int = 1,
    val totalSteps: Int = 7,
    val currentStepData: OnboardingStepData = OnboardingStepData("Welcome", "Welcome to HomeCare Assist"),
    val userProfile: UserProfile = UserProfile(),
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val isSmartHomeConnected: Boolean = false,
    val isSmartHomeConnecting: Boolean = false,
    val smartHomeConnectionError: String? = null,
    val medications: List<Medication> = emptyList(),
    val healthRoutines: List<HealthRoutine> = emptyList(),
    val isCompleted: Boolean = false
)

/**
 * Data for each onboarding step
 */
data class OnboardingStepData(
    val title: String,
    val description: String
)

/**
 * User profile data for onboarding
 */
data class UserProfile(
    val name: String = "",
    val dateOfBirth: Date? = null,
    val emergencyPhrase: String = "Help me",
    val preferredLanguage: String = "en"
)
