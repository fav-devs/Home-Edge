package com.favdevs.homcareassist.service

import android.content.Context
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.models.HealthRoutine
import com.favdevs.homcareassist.data.models.Medication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Service to coordinate all reminder functionality for medications and routines
 */
class ReminderService(
    private val context: Context,
    private val database: HomeCareDatabase
) {
    private val alarmScheduler = AlarmScheduler(context)
    private val notificationManager = HomeCareNotificationManager(context)

    /**
     * Schedule all reminders for a user
     */
    fun scheduleAllReminders(userId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            // Schedule medication reminders
            scheduleMedicationReminders(userId)

            // Schedule routine reminders
            scheduleRoutineReminders(userId)
        }
    }

    /**
     * Schedule reminders for all active medications
     */
    private suspend fun scheduleMedicationReminders(userId: String) {
        val medications = database.medicationDao().getActiveMedications(userId).first()

        medications.forEach { medication ->
            scheduleMedicationReminder(medication)
        }
    }

    /**
     * Schedule reminders for a specific medication
     */
    fun scheduleMedicationReminder(medication: Medication) {
        alarmScheduler.scheduleDailyMedicationReminders(
            medicationId = medication.id,
            medicationName = medication.name,
            dosage = medication.dosage,
            scheduleHours = medication.scheduleHours,
            reminderMinutesBefore = 5 // Default 5 minutes before
        )
    }

    /**
     * Schedule reminders for all active routines
     */
    private suspend fun scheduleRoutineReminders(userId: String) {
        val routines = database.healthRoutineDao().getActiveRoutines(userId).first()

        routines.forEach { routine ->
            scheduleRoutineReminder(routine)
        }
    }

    /**
     * Schedule reminders for a specific routine
     */
    fun scheduleRoutineReminder(routine: HealthRoutine) {
        alarmScheduler.scheduleDailyRoutineReminders(
            routineId = routine.id,
            routineTitle = routine.title,
            description = routine.description,
            voicePrompt = routine.voicePrompt,
            scheduledTime = routine.scheduledTime,
            daysOfWeek = routine.daysOfWeek,
            reminderMinutesBefore = routine.reminderMinutesBefore
        )
    }

    /**
     * Show immediate reminder for testing purposes
     */
    fun showTestMedicationReminder() {
        notificationManager.showMedicationReminder(
            medicationName = "Test Medication",
            dosage = "10mg",
            scheduledTime = "Now"
        )
    }

    /**
     * Show immediate routine reminder for testing purposes
     */
    fun showTestRoutineReminder() {
        notificationManager.showRoutineReminder(
            routineTitle = "Test Routine",
            description = "This is a test routine reminder",
            voicePrompt = "Time for your test routine! This is just a demonstration."
        )
    }

    /**
     * Schedule a one-time medication reminder (for snoozing)
     */
    fun snoozeMediation(medicationName: String, dosage: String, minutes: Int = 5) {
        alarmScheduler.scheduleMedicationReminder(
            medicationName = medicationName,
            dosage = dosage,
            delayMinutes = minutes
        )
    }

    /**
     * Schedule a one-time routine reminder (for "remind later")
     */
    fun remindRoutineLater(
        routineTitle: String,
        description: String,
        voicePrompt: String,
        minutes: Int = 30
    ) {
        alarmScheduler.scheduleRoutineReminder(
            routineTitle = routineTitle,
            description = description,
            voicePrompt = voicePrompt,
            delayMinutes = minutes
        )
    }

    /**
     * Schedule hydration reminders throughout the day (every 2 hours)
     */
    fun scheduleHydrationReminders(routine: HealthRoutine) {
        // Schedule reminders every 2 hours from 9 AM to 7 PM
        val reminderTimes = listOf("09:00", "11:00", "13:00", "15:00", "17:00", "19:00")

        reminderTimes.forEach { timeStr ->
            alarmScheduler.scheduleDailyRoutineReminders(
                routineId = routine.id,
                routineTitle = "💧 ${routine.title}",
                description = "Time for a glass of water! Stay hydrated for better health.",
                voicePrompt = routine.voicePrompt,
                scheduledTime = timeStr,
                daysOfWeek = routine.daysOfWeek,
                reminderMinutesBefore = 0
            )
        }
    }

    /**
     * Schedule a doctor appointment reminder
     */
    fun scheduleAppointmentReminder(routine: HealthRoutine, appointmentDate: String) {
        try {
            // Parse the appointment date and time
            val dateParts = appointmentDate.split("-")
            val year = dateParts[0].toInt()
            val month = dateParts[1].toInt() - 1 // Calendar months are 0-based
            val day = dateParts[2].toInt()

            val timeParts = routine.scheduledTime.split(":")
            val hour = timeParts[0].toInt()
            val minute = timeParts[1].toInt()

            val appointmentCalendar = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.YEAR, year)
                set(java.util.Calendar.MONTH, month)
                set(java.util.Calendar.DAY_OF_MONTH, day)
                set(java.util.Calendar.HOUR_OF_DAY, hour)
                set(java.util.Calendar.MINUTE, minute)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }

            // Only schedule if the appointment is in the future
            if (appointmentCalendar.timeInMillis > System.currentTimeMillis()) {
                alarmScheduler.scheduleRoutineReminder(
                    routineId = routine.id,
                    routineTitle = "🩺 ${routine.title}",
                    description = routine.description,
                    voicePrompt = routine.voicePrompt,
                    scheduledTime = appointmentCalendar,
                    reminderMinutesBefore = routine.reminderMinutesBefore
                )
            }
        } catch (e: Exception) {
            // Log error but don't crash - appointment was still created
            e.printStackTrace()
        }
    }

    /**
     * Cancel all scheduled reminders
     */
    fun cancelAllReminders() {
        // This would require keeping track of all scheduled alarm request codes
        // For now, we'll just cancel notifications
        notificationManager.cancelAllNotifications()
    }

    /**
     * Show daily wellness summary
     */
    fun showDailyWellnessSummary(userId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Get today's completion data
                val startOfDay = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val endOfDay = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis

                // Get medication compliance
                val medicationIntakes = database.medicationDao()
                    .getIntakesInDateRange(userId, startOfDay, endOfDay).first()
                val medicationCompletions = medicationIntakes.size

                // Get routine completions
                val routineCompletions = database.healthRoutineDao()
                    .getCompletionsInDateRange(userId, startOfDay, endOfDay).first()
                val routineCompletionCount = routineCompletions.size

                // Calculate overall completion rate
                val totalExpected = 8 // Rough estimate - could be calculated more precisely
                val totalCompleted = medicationCompletions + routineCompletionCount
                val completionRate = if (totalExpected > 0) {
                    (totalCompleted.toFloat() / totalExpected).coerceAtMost(1.0f)
                } else {
                    1.0f
                }

                // Generate summary message
                val summary = buildString {
                    append("Today's Health Summary:\n\n")
                    append("✅ Medications: $medicationCompletions taken\n")
                    append("🔔 Routines: $routineCompletionCount completed\n\n")

                    when {
                        completionRate >= 0.8f -> append("Excellent work! You're staying on top of your health goals.")
                        completionRate >= 0.6f -> append("Good progress! Keep up the healthy habits.")
                        completionRate >= 0.4f -> append("You're making progress. Try to complete a few more routines.")
                        else -> append("Let's focus on your health goals tomorrow. Every step counts!")
                    }
                }

                // Show notification
                notificationManager.showWellnessSummary(
                    completionRate = completionRate,
                    summary = summary
                )

            } catch (e: Exception) {
                // Fallback summary
                notificationManager.showWellnessSummary(
                    completionRate = 0.7f,
                    summary = "Check your HomeCare Assist app for today's health summary!"
                )
            }
        }
    }

    /**
     * Schedule daily wellness summary notification
     */
    fun scheduleDailyWellnessSummary(userId: String) {
        // Schedule for 8 PM every day
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            // If 8 PM has passed today, schedule for tomorrow
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // For now, just show the summary immediately for testing
        // In a real implementation, this would be scheduled as a recurring alarm
        showDailyWellnessSummary(userId)
    }
}
