package com.favdevs.homcareassist.service

import android.content.Context
import android.util.Log
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.models.IntakeStatus
import com.favdevs.homcareassist.data.models.RoutineType
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.Date

/**
 * Service for generating Gemini-powered follow-up reminders for missed medications and routines
 */
class GeminiFollowUpService(
    private val context: Context,
    private val database: HomeCareDatabase
) {
    companion object {
        private const val TAG = "GeminiFollowUpService"
    }

    private val medicationDao = database.medicationDao()
    private val healthRoutineDao = database.healthRoutineDao()
    private val notificationManager = HomeCareNotificationManager(context)

    /**
     * Check for missed medications and routines, then generate follow-up reminders
     */
    suspend fun checkAndGenerateFollowUps(userId: String): List<String> {
        val followUpMessages = mutableListOf<String>()

        try {
            // Check missed medications from yesterday
            val yesterdayMissedMeds = getYesterdayMissedMedications(userId)
            if (yesterdayMissedMeds.isNotEmpty()) {
                followUpMessages.addAll(generateMedicationFollowUps(yesterdayMissedMeds))
            }

            // Check missed routines from yesterday
            val yesterdayMissedRoutines = getYesterdayMissedRoutines(userId)
            if (yesterdayMissedRoutines.isNotEmpty()) {
                followUpMessages.addAll(generateRoutineFollowUps(yesterdayMissedRoutines))
            }

            // Check for patterns (multiple days missed)
            val patternMessages = checkForPatterns(userId)
            followUpMessages.addAll(patternMessages)

        } catch (e: Exception) {
            Log.e(TAG, "Error generating follow-ups", e)
        }

        return followUpMessages
    }

    /**
     * Get medications that were missed yesterday
     */
    private suspend fun getYesterdayMissedMedications(userId: String): List<String> {
        val yesterday = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val endOfYesterday = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
            set(java.util.Calendar.MILLISECOND, 999)
        }.timeInMillis

        val missedIntakes = medicationDao.getIntakesInDateRange(userId, yesterday, endOfYesterday).first()
            .filter { it.status == IntakeStatus.MISSED }

        val medications = medicationDao.getActiveMedications(userId).first()
        
        return missedIntakes.mapNotNull { intake ->
            medications.find { it.id == intake.medicationId }?.name
        }.distinct()
    }

    /**
     * Get routines that were missed yesterday
     */
    private suspend fun getYesterdayMissedRoutines(userId: String): List<String> {
        val yesterday = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val endOfYesterday = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
            set(java.util.Calendar.MILLISECOND, 999)
        }.timeInMillis

        val allRoutines = healthRoutineDao.getActiveRoutines(userId).first()
        val completedRoutines = healthRoutineDao.getCompletionsInDateRange(userId, yesterday, endOfYesterday).first()
        val completedRoutineIds = completedRoutines.map { it.routineId }.toSet()

        // Find routines that should have been completed yesterday but weren't
        return allRoutines.filter { routine ->
            routine.id !in completedRoutineIds && shouldHaveBeenCompletedYesterday(routine)
        }.map { it.title }
    }

    /**
     * Check if a routine should have been completed yesterday based on its schedule
     */
    private fun shouldHaveBeenCompletedYesterday(routine: com.favdevs.homcareassist.data.models.HealthRoutine): Boolean {
        val yesterday = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        val dayOfWeekInt = when (yesterday.get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.SUNDAY -> 7
            java.util.Calendar.MONDAY -> 1
            java.util.Calendar.TUESDAY -> 2
            java.util.Calendar.WEDNESDAY -> 3
            java.util.Calendar.THURSDAY -> 4
            java.util.Calendar.FRIDAY -> 5
            java.util.Calendar.SATURDAY -> 6
            else -> 1
        }

        return routine.daysOfWeek.contains(dayOfWeekInt) || routine.daysOfWeek.isEmpty()
    }

    /**
     * Generate contextual follow-up messages for missed medications
     */
    private fun generateMedicationFollowUps(missedMedications: List<String>): List<String> {
        return missedMedications.map { medicationName ->
            when {
                medicationName.contains("blood pressure", ignoreCase = true) -> 
                    "I noticed you missed your blood pressure medication yesterday. Your heart health is so important! Would you like to take it now and set a reminder for today?"
                
                medicationName.contains("diabetes", ignoreCase = true) || medicationName.contains("insulin", ignoreCase = true) ->
                    "You skipped your diabetes medication yesterday. Managing your blood sugar is crucial for your health. Let's make sure you take today's dose on time."
                
                medicationName.contains("pain", ignoreCase = true) ->
                    "I see you missed your pain medication yesterday. Are you feeling okay today? If you need it, don't hesitate to take it as prescribed."
                
                else ->
                    "You skipped your $medicationName yesterday. Would you like to take it now? I'm here to help you stay on track with your medications."
            }
        }
    }

    /**
     * Generate contextual follow-up messages for missed routines
     */
    private fun generateRoutineFollowUps(missedRoutines: List<String>): List<String> {
        return missedRoutines.map { routineName ->
            when {
                routineName.contains("hydration", ignoreCase = true) ->
                    "You missed your hydration routine yesterday. Staying hydrated is so important for your energy and health! Let's start today with a nice glass of water."
                
                routineName.contains("exercise", ignoreCase = true) || routineName.contains("walk", ignoreCase = true) ->
                    "I noticed you skipped your exercise routine yesterday. Even a little movement helps keep you strong and healthy. Would you like to try some gentle stretches today?"
                
                routineName.contains("medication", ignoreCase = true) ->
                    "You missed taking your medications as scheduled yesterday. Let's make sure you're caught up today. Your health is so important!"
                
                else ->
                    "You missed your $routineName routine yesterday. No worries - today is a fresh start! Would you like to try it now?"
            }
        }
    }

    /**
     * Check for concerning patterns (multiple consecutive missed days)
     */
    private suspend fun checkForPatterns(userId: String): List<String> {
        val patterns = mutableListOf<String>()
        
        try {
            // Check for 3+ consecutive days of missed medications
            val threeDaysAgo = java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.DAY_OF_YEAR, -3)
            }.timeInMillis
            
            val recentIntakes = medicationDao.getIntakesInDateRange(userId, threeDaysAgo, System.currentTimeMillis()).first()
            val missedCount = recentIntakes.count { it.status == IntakeStatus.MISSED }
            
            if (missedCount >= 3) {
                patterns.add("I've noticed you've missed several medications over the past few days. Is everything okay? Remember, I'm here to help you stay healthy and on track.")
            }
            
            // Check for missed hydration routines
            val hydrationRoutines = healthRoutineDao.getRoutinesByType(userId, RoutineType.HYDRATION).first()
            if (hydrationRoutines.isNotEmpty()) {
                val recentCompletions = healthRoutineDao.getCompletionsInDateRange(userId, threeDaysAgo, System.currentTimeMillis()).first()
                val hydrationCompletions = recentCompletions.filter { completion ->
                    hydrationRoutines.any { it.id == completion.routineId }
                }
                
                if (hydrationCompletions.isEmpty()) {
                    patterns.add("I haven't seen you complete your hydration routine in a few days. Staying hydrated is so important for your health and energy. Let's get back on track!")
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error checking patterns", e)
        }
        
        return patterns
    }

    /**
     * Send a gentle follow-up notification
     */
    fun sendFollowUpNotification(message: String) {
        notificationManager.showWellnessSummary(
            summary = message,
            completionRate = 0.8f // Default completion rate for follow-ups
        )
    }

    /**
     * Generate a morning check-in with follow-ups
     */
    suspend fun generateMorningCheckIn(userId: String): String {
        val followUps = checkAndGenerateFollowUps(userId)
        
        return if (followUps.isNotEmpty()) {
            "Good morning! I hope you're feeling well today. " + followUps.first() + 
            " Remember, I'm here to support you in staying healthy and independent."
        } else {
            "Good morning! You're doing wonderfully with your health routine. Keep up the great work!"
        }
    }
}
