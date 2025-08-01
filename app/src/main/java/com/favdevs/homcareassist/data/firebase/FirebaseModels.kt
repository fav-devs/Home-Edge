package com.favdevs.homcareassist.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

/**
 * Firebase-optimized data models for HomeCare Assist
 * These models are designed for Firestore and real-time family sharing
 */

// User Profile
data class UserProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val email: String = "",
    val dateOfBirth: Timestamp? = null,
    val profileImageUrl: String = "",
    val fcmToken: String = "", // Firebase Cloud Messaging token
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val familyMembers: List<String> = emptyList(), // User IDs of family members
    val preferences: UserPreferences = UserPreferences(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class UserPreferences(
    val medicationReminders: Boolean = true,
    val routineReminders: Boolean = true,
    val familyNotifications: Boolean = true,
    val voiceAssistant: Boolean = true,
    val emergencyAlerts: Boolean = true,
    val reminderSound: String = "gentle_chime",
    val textSize: String = "large", // small, medium, large, extra_large
    val highContrast: Boolean = false
)

data class EmergencyContact(
    val name: String = "",
    val phone: String = "",
    val relationship: String = "",
    val isPrimary: Boolean = false
)

// Medication Management
data class Medication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val dosage: String = "",
    val instructions: String = "",
    val timesPerDay: Int = 1,
    val scheduleHours: List<Int> = emptyList(), // Hours in 24h format: [8, 14, 20]
    val startDate: Timestamp? = null,
    val endDate: Timestamp? = null,
    val isActive: Boolean = true,
    val color: String = "#2196F3", // For visual identification
    val shape: String = "round", // round, oval, square, capsule
    val sideEffects: List<String> = emptyList(),
    val interactions: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MedicationLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val medicationId: String = "",
    val medicationName: String = "",
    val scheduledTime: Timestamp? = null,
    val takenTime: Timestamp? = null,
    val status: MedicationStatus = MedicationStatus.SCHEDULED,
    val wasOnTime: Boolean = true,
    val notes: String = "",
    val familyNotified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class MedicationStatus {
    SCHEDULED,
    TAKEN,
    MISSED,
    SKIPPED,
    LATE
}

// Health Routines
data class HealthRoutine(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val type: RoutineType = RoutineType.EXERCISE,
    val scheduledTime: String = "", // "08:00" format
    val daysOfWeek: List<Int> = emptyList(), // 1=Monday, 7=Sunday
    val duration: Int = 30, // minutes
    val difficulty: RoutineDifficulty = RoutineDifficulty.EASY,
    val instructions: List<String> = emptyList(),
    val voicePrompt: String = "",
    val isActive: Boolean = true,
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class RoutineType {
    EXERCISE,
    MEDITATION,
    BREATHING,
    STRETCHING,
    WALKING,
    BALANCE,
    STRENGTH,
    CARDIO,
    CUSTOM
}

enum class RoutineDifficulty {
    EASY,
    MODERATE,
    CHALLENGING
}

data class RoutineLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val routineId: String = "",
    val routineName: String = "",
    val scheduledTime: Timestamp? = null,
    val completedTime: Timestamp? = null,
    val duration: Int = 0, // actual duration in minutes
    val status: RoutineStatus = RoutineStatus.SCHEDULED,
    val wasOnTime: Boolean = true,
    val notes: String = "",
    val rating: Int = 0, // 1-5 stars
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class RoutineStatus {
    SCHEDULED,
    COMPLETED,
    MISSED,
    SKIPPED,
    IN_PROGRESS
}

// Smart Home Integration
data class SmartDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: DeviceType = DeviceType.UNKNOWN,
    val room: String = "",
    val isOnline: Boolean = false,
    val isEnabled: Boolean = true,
    val googleHomeDeviceId: String = "", // Google Home API device ID
    val capabilities: List<String> = emptyList(),
    val currentState: Map<String, Any> = emptyMap(),
    @ServerTimestamp val lastSeen: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class DeviceType {
    LIGHT,
    THERMOSTAT,
    LOCK,
    CAMERA,
    SPEAKER,
    SENSOR,
    SWITCH,
    FAN,
    BLINDS,
    DOORBELL,
    SMOKE_DETECTOR,
    MOTION_SENSOR,
    UNKNOWN
}

data class SmartScene(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val icon: String = "",
    val deviceActions: Map<String, Map<String, Any>> = emptyMap(),
    val isHealthFocused: Boolean = false,
    val isEnabled: Boolean = true,
    val triggerType: SceneTriggerType = SceneTriggerType.MANUAL,
    val triggerConditions: Map<String, Any> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class SceneTriggerType {
    MANUAL,
    MEDICATION_TIME,
    ROUTINE_TIME,
    EMERGENCY,
    TIME_BASED,
    SENSOR_BASED
}

// AI Assistant & Health Insights
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val content: String = "",
    val isFromUser: Boolean = true,
    val messageType: MessageType = MessageType.TEXT,
    val metadata: Map<String, Any> = emptyMap(),
    @ServerTimestamp val timestamp: Timestamp? = null
)

enum class MessageType {
    TEXT,
    VOICE,
    HEALTH_INSIGHT,
    MEDICATION_REMINDER,
    ROUTINE_REMINDER,
    EMERGENCY_ALERT,
    FAMILY_UPDATE
}

data class HealthInsight(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: InsightType = InsightType.MEDICATION_ADHERENCE,
    val title: String = "",
    val description: String = "",
    val severity: InsightSeverity = InsightSeverity.INFO,
    val actionRequired: Boolean = false,
    val recommendations: List<String> = emptyList(),
    val dataPoints: Map<String, Any> = emptyMap(),
    val isRead: Boolean = false,
    val familyNotified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class InsightType {
    MEDICATION_ADHERENCE,
    ROUTINE_COMPLETION,
    HEALTH_TREND,
    EMERGENCY_ALERT,
    FAMILY_UPDATE,
    DEVICE_STATUS,
    WELLNESS_SUMMARY
}

enum class InsightSeverity {
    INFO,
    WARNING,
    CRITICAL,
    EMERGENCY
}

// Family & Caregiver Features
data class FamilyMember(
    @DocumentId val id: String = "",
    val userId: String = "", // The elderly user they're caring for
    val memberUserId: String = "", // The family member's user ID
    val name: String = "",
    val email: String = "",
    val relationship: String = "", // daughter, son, spouse, caregiver, etc.
    val permissions: FamilyPermissions = FamilyPermissions(),
    val notificationPreferences: NotificationPreferences = NotificationPreferences(),
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class FamilyPermissions(
    val viewMedications: Boolean = true,
    val viewRoutines: Boolean = true,
    val viewHealthInsights: Boolean = true,
    val receiveEmergencyAlerts: Boolean = true,
    val receiveWeeklyReports: Boolean = true,
    val canModifySettings: Boolean = false
)

data class NotificationPreferences(
    val medicationReminders: Boolean = true,
    val missedMedications: Boolean = true,
    val routineUpdates: Boolean = false,
    val emergencyAlerts: Boolean = true,
    val weeklyReports: Boolean = true,
    val deviceOffline: Boolean = false,
    val preferredTime: String = "09:00", // For non-urgent notifications
    val methods: List<String> = listOf("push", "email") // push, email, sms
)

// Activity & Wellness Tracking
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: ActivityType = ActivityType.MEDICATION_TAKEN,
    val description: String = "",
    val metadata: Map<String, Any> = emptyMap(),
    val location: String = "",
    val deviceUsed: String = "",
    @ServerTimestamp val timestamp: Timestamp? = null
)

enum class ActivityType {
    MEDICATION_TAKEN,
    MEDICATION_MISSED,
    ROUTINE_COMPLETED,
    ROUTINE_MISSED,
    EMERGENCY_ALERT,
    DEVICE_INTERACTION,
    AI_CONVERSATION,
    FAMILY_CONTACT,
    HEALTH_CHECK,
    APP_OPENED,
    VOICE_COMMAND
}
