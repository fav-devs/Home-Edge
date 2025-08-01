package com.favdevs.homcareassist.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Health routine entity for scheduled activities
 */
@Entity(tableName = "health_routines")
data class HealthRoutine(
    @PrimaryKey
    val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val type: RoutineType,
    val scheduledTime: String, // HH:mm format
    val daysOfWeek: List<Int>, // 1-7 (Monday-Sunday)
    val isActive: Boolean = true,
    val reminderMinutesBefore: Int = 5,
    val voicePrompt: String,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
)

/**
 * Types of health routines
 */
enum class RoutineType {
    MEDICATION,
    HYDRATION,
    EXERCISE,
    APPOINTMENT,
    MEAL,
    SLEEP,
    CUSTOM
}

/**
 * Routine completion tracking
 */
@Entity(tableName = "routine_completions")
data class RoutineCompletion(
    @PrimaryKey
    val id: String,
    val routineId: String,
    val userId: String,
    val completedAt: Date,
    val wasOnTime: Boolean,
    val notes: String? = null
)
