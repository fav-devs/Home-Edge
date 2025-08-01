package com.favdevs.homcareassist.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Emergency contact entity for caregiver information
 */
@Entity(tableName = "emergency_contacts")
data class EmergencyContact(
    @PrimaryKey
    val id: String,
    val userId: String,
    val name: String,
    val relationship: String, // e.g., "Daughter", "Son", "Caregiver", "Doctor"
    val phoneNumber: String,
    val email: String? = null,
    val address: String? = null,
    val isPrimary: Boolean = false,
    val canReceiveAlerts: Boolean = true,
    val preferredContactMethod: ContactMethod = ContactMethod.PHONE,
    val availabilityHours: String? = null, // e.g., "9:00-17:00"
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
) {
    // Simple constructor for basic emergency contacts
    constructor(name: String, phoneNumber: String) : this(
        id = java.util.UUID.randomUUID().toString(),
        userId = "",
        name = name,
        relationship = "Emergency Contact",
        phoneNumber = phoneNumber
    )
}

/**
 * Preferred contact methods
 */
enum class ContactMethod {
    PHONE,
    SMS,
    EMAIL,
    APP_NOTIFICATION
}

/**
 * Emergency alert entity for tracking emergency situations
 */
@Entity(tableName = "emergency_alerts")
data class EmergencyAlert(
    @PrimaryKey
    val id: String,
    val userId: String,
    val type: AlertType,
    val severity: AlertSeverity,
    val message: String,
    val triggeredAt: Date,
    val resolvedAt: Date? = null,
    val contactsNotified: List<String> = emptyList(), // List of contact IDs
    val responseReceived: Boolean = false,
    val notes: String? = null
)

/**
 * Types of emergency alerts
 */
enum class AlertType {
    FALL_DETECTED,
    INACTIVITY,
    EMERGENCY_PHRASE,
    MEDICATION_MISSED,
    HEALTH_ANOMALY,
    MANUAL_TRIGGER
}

/**
 * Severity levels for alerts
 */
enum class AlertSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

/**
 * Emergency event entity for logging emergency incidents
 */
@Entity(tableName = "emergency_events")
data class EmergencyEvent(
    @PrimaryKey
    val id: String,
    val userId: String,
    val type: EmergencyType,
    val timestamp: Long,
    val location: String = "",
    val resolved: Boolean = false,
    val resolvedAt: Long? = null,
    val notes: String = "",
    val contactsNotified: List<String> = emptyList(), // Contact IDs
    val createdAt: Date = Date()
)

/**
 * Types of emergency events
 */
enum class EmergencyType {
    MEDICAL,
    FALL,
    PANIC,
    MEDICATION_MISSED,
    GENERAL_HELP,
    FIRE,
    SECURITY,
    TECHNICAL_ISSUE
}
