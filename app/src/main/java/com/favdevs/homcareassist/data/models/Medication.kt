package com.favdevs.homcareassist.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Medication entity for tracking prescriptions
 */
@Entity(tableName = "medications")
data class Medication(
    @PrimaryKey
    val id: String,
    val userId: String,
    val name: String,
    val dosage: String,
    val instructions: String,
    val prescribedBy: String? = null,
    val startDate: Date,
    val endDate: Date? = null,
    val timesPerDay: Int,
    val scheduleHours: List<String>, // List of HH:mm times
    val sideEffects: List<String> = emptyList(),
    val isActive: Boolean = true,
    val pillsRemaining: Int? = null,
    val refillReminderDays: Int = 7,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
)

/**
 * Medication intake tracking
 */
@Entity(tableName = "medication_intakes")
data class MedicationIntake(
    @PrimaryKey
    val id: String,
    val medicationId: String,
    val userId: String,
    val scheduledTime: Date,
    val actualTime: Date? = null,
    val status: IntakeStatus,
    val notes: String? = null
)

/**
 * Status of medication intake
 */
enum class IntakeStatus {
    PENDING,
    TAKEN,
    MISSED,
    SKIPPED
}
