package com.favdevs.homcareassist.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.favdevs.homcareassist.auth.AuthenticationService
import com.favdevs.homcareassist.data.firebase.FirebaseManager
import com.favdevs.homcareassist.data.preferences.OnboardingManager
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import com.google.firebase.messaging.FirebaseMessaging
import com.google.home.HomeDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Emergency Manager handles all emergency protocols including:
 * - Caregiver alerts
 * - Smart home automation (lights, locks)
 * - Emergency service contacts
 * - Location sharing
 */
@Singleton
class EmergencyManager @Inject constructor(
    private val context: Context,
    private val smartHomeViewModel: SmartHomeViewModel? = null,
    private val authService: AuthenticationService,
    private val firebaseManager: FirebaseManager
) {
    private val onboardingManager = OnboardingManager(context)
    private val scope = CoroutineScope(Dispatchers.Main)
    
    companion object {
        private const val TAG = "EmergencyManager"
        private const val EMERGENCY_NUMBER = "911"
    }
    
    /**
     * Trigger emergency with message
     */
    fun triggerEmergency(message: String) {
        Log.i(TAG, "Emergency triggered: $message")
        triggerEmergencyProtocol(EmergencyType.GENERAL)
    }

    /**
     * Resolve emergency
     */
    fun resolveEmergency(emergencyId: String) {
        Log.i(TAG, "Emergency resolved: $emergencyId")
        // Implementation for resolving emergency
    }

    /**
     * Trigger full emergency protocol
     */
    fun triggerEmergencyProtocol(emergencyType: EmergencyType = EmergencyType.GENERAL) {
        Log.i(TAG, "Emergency protocol triggered: $emergencyType")

        scope.launch {
            try {
                // Execute all emergency actions in parallel
                launch { sendCaregiverAlerts(emergencyType) }
                launch { activateSmartHomeSafety() }
                launch { logEmergencyEvent(emergencyType) }

                // Show emergency notification
                showEmergencyNotification(emergencyType)
                
            } catch (e: Exception) {
                Log.e(TAG, "Error executing emergency protocol", e)
            }
        }
    }
    
    /**
     * Send alerts to all registered caregivers
     */
    private suspend fun sendCaregiverAlerts(emergencyType: EmergencyType) {
        withContext(Dispatchers.IO) {
            try {
                val emergencyContacts = getEmergencyContacts()
                val userName = onboardingManager.getUserName()
                val timestamp = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault()).format(Date())
                
                val alertMessage = buildEmergencyMessage(userName, emergencyType, timestamp)
                
                emergencyContacts.forEach { contact ->
                    sendSMSAlert(contact.phoneNumber, alertMessage)
                    // Send push notifications if app is installed on caregiver devices
                    sendPushNotificationToCaregiver(contact, alertMessage)
                }
                
                Log.i(TAG, "Caregiver alerts sent to ${emergencyContacts.size} contacts")
                
            } catch (e: Exception) {
                Log.e(TAG, "Error sending caregiver alerts", e)
            }
        }
    }
    
    /**
     * Activate smart home safety protocols
     */
    private suspend fun activateSmartHomeSafety() {
        withContext(Dispatchers.IO) {
            try {
                smartHomeViewModel?.let { viewModel ->
                    // Turn on all lights for visibility and safety
                    turnOnEmergencyLights(viewModel)
                    
                    // Unlock smart locks for emergency access
                    unlockSmartLocks(viewModel)
                    
                    // Set thermostat to comfortable temperature
                    setEmergencyTemperature(viewModel)
                    
                    Log.i(TAG, "Smart home safety protocols activated")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error activating smart home safety", e)
            }
        }
    }
    
    /**
     * Turn on hallway, porch, and main area lights
     */
    private suspend fun turnOnEmergencyLights(viewModel: SmartHomeViewModel) {
        try {
            val devices = viewModel.uiState.value.devices
            
            // Priority lights: hallway, porch, living room, bedroom
            val emergencyLightKeywords = listOf("hallway", "porch", "front", "living", "bedroom", "kitchen")
            
            devices.filter { device ->
                val deviceName = device.name.lowercase()
                deviceName.contains("light") || deviceName.contains("lamp") ||
                emergencyLightKeywords.any { keyword -> deviceName.contains(keyword) }
            }.forEach { lightDevice ->
                try {
                    viewModel.turnOnDevice(lightDevice)
                    // Set to maximum brightness if dimmable
                    viewModel.adjustDevice(lightDevice, 254) // Max brightness
                    Log.d(TAG, "Emergency light activated: ${lightDevice.name}")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to activate light: ${lightDevice.name}", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error turning on emergency lights", e)
        }
    }
    
    /**
     * Unlock smart locks for emergency access
     */
    private suspend fun unlockSmartLocks(viewModel: SmartHomeViewModel) {
        try {
            val devices = viewModel.uiState.value.devices
            
            devices.filter { device ->
                val deviceName = device.name.lowercase()
                deviceName.contains("lock") || deviceName.contains("door")
            }.forEach { lockDevice ->
                try {
                    // Implement smart lock unlocking based on device traits
                    val unlockCommand = when {
                        lockDevice.name.lowercase().contains("yale") -> "unlock"
                        lockDevice.name.lowercase().contains("august") -> "unlock"
                        lockDevice.name.lowercase().contains("schlage") -> "unlock"
                        lockDevice.name.lowercase().contains("kwikset") -> "unlock"
                        else -> "unlock" // Generic unlock command
                    }

                    // Execute unlock command through smart home system
                    viewModel.adjustDevice(lockDevice, 1)
                    Log.d(TAG, "Emergency unlock executed: ${lockDevice.name}")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to unlock: ${lockDevice.name}", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error unlocking smart locks", e)
        }
    }
    
    /**
     * Set thermostat to comfortable emergency temperature
     */
    private suspend fun setEmergencyTemperature(viewModel: SmartHomeViewModel) {
        try {
            val devices = viewModel.uiState.value.devices
            
            devices.filter { device ->
                device.name.lowercase().contains("thermostat")
            }.forEach { thermostat ->
                try {
                    // Set to comfortable 72°F for emergency responders
                    viewModel.adjustDevice(thermostat, 72)
                    Log.d(TAG, "Emergency temperature set: ${thermostat.name}")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to set temperature: ${thermostat.name}", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting emergency temperature", e)
        }
    }
    
    /**
     * Call emergency services (911)
     */
    fun callEmergencyServices() {
        try {
            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$EMERGENCY_NUMBER")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                Log.i(TAG, "Emergency call initiated")
            } else {
                // Fallback to dialer
                val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:$EMERGENCY_NUMBER")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(dialIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling emergency services", e)
        }
    }
    
    /**
     * Call nearest emergency contact
     */
    fun callNearestContact() {
        try {
            val contacts = runBlocking { getEmergencyContacts() }
            if (contacts.isNotEmpty()) {
                val primaryContact = contacts.first()
                val intent = Intent(Intent.ACTION_CALL).apply {
                    data = Uri.parse("tel:${primaryContact.phoneNumber}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(intent)
                    Log.i(TAG, "Calling primary contact: ${primaryContact.name}")
                } else {
                    // Fallback to dialer
                    val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                        data = Uri.parse("tel:${primaryContact.phoneNumber}")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(dialIntent)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling nearest contact", e)
        }
    }
    
    /**
     * Send SMS alert to a phone number
     */
    private fun sendSMSAlert(phoneNumber: String, message: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$phoneNumber")
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending SMS alert", e)
        }
    }
    
    /**
     * Build emergency alert message
     */
    private fun buildEmergencyMessage(userName: String, emergencyType: EmergencyType, timestamp: String): String {
        val name = if (userName.isNotEmpty()) userName else "Your loved one"
        
        return when (emergencyType) {
            EmergencyType.MEDICAL -> """
                🚨 MEDICAL EMERGENCY ALERT 🚨
                
                $name has triggered a medical emergency alert on $timestamp.
                
                Emergency protocols have been activated:
                • Smart home lights turned on
                • Doors unlocked for emergency access
                • Location: [Home Address]
                
                Please check on them immediately or call emergency services if needed.
                
                - HomeCare Assist Emergency System
            """.trimIndent()
            
            EmergencyType.FALL -> """
                🚨 FALL DETECTION ALERT 🚨
                
                $name may have fallen on $timestamp.
                
                Emergency protocols have been activated:
                • Smart home lights turned on
                • Doors unlocked for emergency access
                • Location: [Home Address]
                
                Please check on them immediately.
                
                - HomeCare Assist Emergency System
            """.trimIndent()
            
            EmergencyType.GENERAL -> """
                🚨 EMERGENCY ALERT 🚨
                
                $name has activated the emergency button on $timestamp.
                
                Emergency protocols have been activated:
                • Smart home lights turned on
                • Doors unlocked for emergency access
                • Location: [Home Address]
                
                Please check on them or contact emergency services if needed.
                
                - HomeCare Assist Emergency System
            """.trimIndent()
        }
    }
    
    /**
     * Get emergency contacts from preferences and Firebase
     */
    private suspend fun getEmergencyContacts(): List<EmergencyContact> {
        return try {
            val userId = authService.getCurrentUserIdOrDefault()

            // Try to get from Firebase first
            val userProfile = firebaseManager.getUserProfile(userId)
            if (userProfile.isSuccess && userProfile.getOrNull()?.emergencyContacts?.isNotEmpty() == true) {
                val firebaseContacts = userProfile.getOrNull()?.emergencyContacts ?: emptyList()
                return firebaseContacts.map { firebaseContact ->
                    EmergencyContact(
                        name = firebaseContact.name,
                        phoneNumber = firebaseContact.phone,
                        relationship = firebaseContact.relationship,
                        isPrimary = firebaseContact.isPrimary
                    )
                }
            } else {
                // Fallback to local preferences
                val contacts = mutableListOf<EmergencyContact>()

                // Get from onboarding manager (local storage)
                val contact1Name = onboardingManager.getEmergencyContact1Name()
                val contact1Phone = onboardingManager.getEmergencyContact1Phone()
                if (contact1Name.isNotEmpty() && contact1Phone.isNotEmpty()) {
                    contacts.add(EmergencyContact(contact1Name, contact1Phone))
                }

                val contact2Name = onboardingManager.getEmergencyContact2Name()
                val contact2Phone = onboardingManager.getEmergencyContact2Phone()
                if (contact2Name.isNotEmpty() && contact2Phone.isNotEmpty()) {
                    contacts.add(EmergencyContact(contact2Name, contact2Phone))
                }

                // If no contacts found, return default sample
                if (contacts.isEmpty()) {
                    listOf(
                        EmergencyContact("Primary Caregiver", "+1234567890"),
                        EmergencyContact("Family Member", "+0987654321")
                    )
                } else {
                    contacts
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting emergency contacts", e)
            // Return default contacts as fallback
            listOf(
                EmergencyContact("Primary Caregiver", "+1234567890"),
                EmergencyContact("Family Member", "+0987654321")
            )
        }
    }
    
    /**
     * Log emergency event for tracking
     */
    private fun logEmergencyEvent(emergencyType: EmergencyType) {
        scope.launch {
            try {
                val userId = authService.getCurrentUserIdOrDefault()
                val timestamp = System.currentTimeMillis()

                // Create emergency event record
                // Create emergency event record (simplified)
                val eventId = UUID.randomUUID().toString()

                // Log to Firebase
                firebaseManager.logEmergencyEvent(emergencyType.name, userId)

                Log.i(TAG, "Emergency event logged: $emergencyType at ${Date()}")
            } catch (e: Exception) {
                Log.e(TAG, "Error logging emergency event", e)
            }
        }
    }
    
    /**
     * Show emergency notification
     */
    private fun showEmergencyNotification(emergencyType: EmergencyType) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

            // Create notification channel for emergencies
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val channel = android.app.NotificationChannel(
                    "emergency_channel",
                    "Emergency Alerts",
                    android.app.NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Critical emergency notifications"
                    enableLights(true)
                    enableVibration(true)
                    setBypassDnd(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            // Build emergency notification
            val notification = androidx.core.app.NotificationCompat.Builder(context, "emergency_channel")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("🚨 Emergency Alert")
                .setContentText("Emergency protocol activated: ${emergencyType.name}")
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .setCategory(androidx.core.app.NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(false)
                .setOngoing(true)
                .setVibrate(longArrayOf(0, 1000, 500, 1000))
                .setLights(android.graphics.Color.RED, 1000, 1000)
                .build()

            notificationManager.notify(9999, notification)
            Log.i(TAG, "Emergency notification shown: $emergencyType")
        } catch (e: Exception) {
            Log.e(TAG, "Error showing emergency notification", e)
        }
    }

    /**
     * Send push notification to caregiver if they have the app installed
     */
    private fun sendPushNotificationToCaregiver(contact: EmergencyContact, message: String) {
        scope.launch {
            try {
                // This would typically involve looking up the caregiver's FCM token
                // and sending a push notification through Firebase Cloud Messaging
                val messaging = FirebaseMessaging.getInstance()

                // For now, we'll log the attempt
                Log.d(TAG, "Push notification would be sent to ${contact.name}: $message")

                // In a real implementation, you would:
                // 1. Look up the caregiver's FCM token from your database
                // 2. Send the notification using Firebase Admin SDK or FCM HTTP API
                // 3. Handle delivery confirmation

            } catch (e: Exception) {
                Log.e(TAG, "Error sending push notification to ${contact.name}", e)
            }
        }
    }

    // Duplicate function removed
}

/**
 * Types of emergencies
 */
enum class EmergencyType {
    GENERAL,
    MEDICAL,
    FALL
}

/**
 * Emergency contact data class
 */
data class EmergencyContact(
    val name: String,
    val phoneNumber: String,
    val relationship: String = "",
    val isPrimary: Boolean = false
)
