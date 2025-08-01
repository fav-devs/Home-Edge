package com.favdevs.homcareassist.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manager for handling onboarding completion status and user preferences
 */
class OnboardingManager(context: Context) {
    
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME, Context.MODE_PRIVATE
    )
    
    private val _isOnboardingCompleted = MutableStateFlow(isOnboardingCompleted())
    val isOnboardingCompleted: StateFlow<Boolean> = _isOnboardingCompleted.asStateFlow()
    
    /**
     * Check if onboarding has been completed
     */
    fun isOnboardingCompleted(): Boolean {
        return sharedPreferences.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    }
    
    /**
     * Mark onboarding as completed
     */
    fun setOnboardingCompleted(completed: Boolean = true) {
        sharedPreferences.edit()
            .putBoolean(KEY_ONBOARDING_COMPLETED, completed)
            .apply()
        _isOnboardingCompleted.value = completed
    }
    
    /**
     * Reset onboarding status (useful for testing or user reset)
     */
    fun resetOnboarding() {
        setOnboardingCompleted(false)
    }
    
    /**
     * Save user profile data from onboarding
     */
    fun saveUserProfile(name: String, emergencyPhrase: String) {
        sharedPreferences.edit()
            .putString(KEY_USER_NAME, name)
            .putString(KEY_EMERGENCY_PHRASE, emergencyPhrase)
            .apply()
    }
    
    /**
     * Get saved user name
     */
    fun getUserName(): String {
        return sharedPreferences.getString(KEY_USER_NAME, "") ?: ""
    }
    
    /**
     * Get saved emergency phrase
     */
    fun getEmergencyPhrase(): String {
        return sharedPreferences.getString(KEY_EMERGENCY_PHRASE, "Help me") ?: "Help me"
    }
    
    /**
     * Save onboarding preferences
     */
    fun saveOnboardingPreferences(
        smartHomeEnabled: Boolean,
        medicationsAdded: Int,
        routinesAdded: Int,
        emergencyContactsAdded: Int = 0
    ) {
        sharedPreferences.edit()
            .putBoolean(KEY_SMART_HOME_ENABLED, smartHomeEnabled)
            .putInt(KEY_MEDICATIONS_COUNT, medicationsAdded)
            .putInt(KEY_ROUTINES_COUNT, routinesAdded)
            .putInt("emergency_contacts_count", emergencyContactsAdded)
            .apply()
    }
    
    /**
     * Check if smart home was enabled during onboarding
     */
    fun isSmartHomeEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_SMART_HOME_ENABLED, false)
    }
    
    /**
     * Get number of medications added during onboarding
     */
    fun getMedicationsCount(): Int {
        return sharedPreferences.getInt(KEY_MEDICATIONS_COUNT, 0)
    }
    
    /**
     * Get number of routines added during onboarding
     */
    fun getRoutinesCount(): Int {
        return sharedPreferences.getInt(KEY_ROUTINES_COUNT, 0)
    }
    
    /**
     * Save emergency contact information
     */
    fun saveEmergencyContacts(
        contact1Name: String, contact1Phone: String,
        contact2Name: String = "", contact2Phone: String = ""
    ) {
        sharedPreferences.edit()
            .putString(KEY_EMERGENCY_CONTACT_1_NAME, contact1Name)
            .putString(KEY_EMERGENCY_CONTACT_1_PHONE, contact1Phone)
            .putString(KEY_EMERGENCY_CONTACT_2_NAME, contact2Name)
            .putString(KEY_EMERGENCY_CONTACT_2_PHONE, contact2Phone)
            .apply()
    }

    /**
     * Get emergency contact 1 name
     */
    fun getEmergencyContact1Name(): String {
        return sharedPreferences.getString(KEY_EMERGENCY_CONTACT_1_NAME, "") ?: ""
    }

    /**
     * Get emergency contact 1 phone
     */
    fun getEmergencyContact1Phone(): String {
        return sharedPreferences.getString(KEY_EMERGENCY_CONTACT_1_PHONE, "") ?: ""
    }

    /**
     * Get emergency contact 2 name
     */
    fun getEmergencyContact2Name(): String {
        return sharedPreferences.getString(KEY_EMERGENCY_CONTACT_2_NAME, "") ?: ""
    }

    /**
     * Get emergency contact 2 phone
     */
    fun getEmergencyContact2Phone(): String {
        return sharedPreferences.getString(KEY_EMERGENCY_CONTACT_2_PHONE, "") ?: ""
    }

    /**
     * Clear all onboarding data (for testing or complete reset)
     */
    fun clearAllData() {
        sharedPreferences.edit().clear().apply()
        _isOnboardingCompleted.value = false
    }
    
    companion object {
        private const val PREFS_NAME = "homecare_onboarding_prefs"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_EMERGENCY_PHRASE = "emergency_phrase"
        private const val KEY_SMART_HOME_ENABLED = "smart_home_enabled"
        private const val KEY_MEDICATIONS_COUNT = "medications_count"
        private const val KEY_ROUTINES_COUNT = "routines_count"
        private const val KEY_EMERGENCY_CONTACT_1_NAME = "emergency_contact_1_name"
        private const val KEY_EMERGENCY_CONTACT_1_PHONE = "emergency_contact_1_phone"
        private const val KEY_EMERGENCY_CONTACT_2_NAME = "emergency_contact_2_name"
        private const val KEY_EMERGENCY_CONTACT_2_PHONE = "emergency_contact_2_phone"
    }
}
