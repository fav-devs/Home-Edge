package com.favdevs.homcareassist.viewmodel.homecare

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.models.HealthRoutine
import com.favdevs.homcareassist.data.models.RoutineCompletion
import com.favdevs.homcareassist.data.models.RoutineType
import com.favdevs.homcareassist.service.ReminderService
import com.favdevs.homcareassist.service.GeminiFollowUpService
import com.favdevs.homcareassist.service.SmartLightReminderService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.UUID

/**
 * ViewModel for managing daily health routines and tracking completion
 */
class HealthRoutineViewModel(
    private val database: HomeCareDatabase,
    private val userId: String,
    private val context: Context? = null
) : ViewModel() {

    private val healthRoutineDao = database.healthRoutineDao()
    private val reminderService = context?.let { ReminderService(it, database) }
    private val followUpService = context?.let { GeminiFollowUpService(it, database) }
    private val smartLightService = context?.let { SmartLightReminderService(it) }

    // State flows for UI
    private val _routines = MutableStateFlow<List<HealthRoutine>>(emptyList())
    val routines: StateFlow<List<HealthRoutine>> = _routines.asStateFlow()

    private val _todayCompletions = MutableStateFlow<List<RoutineCompletion>>(emptyList())
    val todayCompletions: StateFlow<List<RoutineCompletion>> = _todayCompletions.asStateFlow()

    private val _upcomingRoutines = MutableStateFlow<List<RoutineReminder>>(emptyList())
    val upcomingRoutines: StateFlow<List<RoutineReminder>> = _upcomingRoutines.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        loadRoutines()
        loadTodayCompletions()
        loadUpcomingRoutines()
    }

    /**
     * Load all active health routines for the user
     */
    private fun loadRoutines() {
        viewModelScope.launch {
            healthRoutineDao.getActiveRoutines(userId).collect { routineList ->
                _routines.value = routineList
                loadUpcomingRoutines() // Refresh upcoming routines when routines change
            }
        }
    }

    /**
     * Load today's routine completions
     */
    private fun loadTodayCompletions() {
        viewModelScope.launch {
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

            healthRoutineDao.getCompletionsInDateRange(userId, startOfDay, endOfDay)
                .collect { completions ->
                    _todayCompletions.value = completions
                }
        }
    }

    /**
     * Load upcoming routine reminders for today
     */
    private fun loadUpcomingRoutines() {
        viewModelScope.launch {
            val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            val reminders = mutableListOf<RoutineReminder>()

            _routines.value.forEach { routine ->
                if (routine.daysOfWeek.contains(today)) {
                    val isCompleted = _todayCompletions.value.any { it.routineId == routine.id }
                    val reminder = createReminderForRoutine(routine, isCompleted)
                    reminders.add(reminder)
                }
            }

            _upcomingRoutines.value = reminders.sortedBy { it.scheduledTime }
        }
    }

    /**
     * Add a new health routine
     */
    fun addRoutine(
        title: String,
        description: String,
        type: RoutineType,
        scheduledTime: String,
        daysOfWeek: List<Int>,
        reminderMinutesBefore: Int = 5,
        voicePrompt: String = ""
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val routine = HealthRoutine(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    title = title,
                    description = description,
                    type = type,
                    scheduledTime = scheduledTime,
                    daysOfWeek = daysOfWeek,
                    isActive = true,
                    reminderMinutesBefore = reminderMinutesBefore,
                    voicePrompt = voicePrompt.ifBlank { getDefaultVoicePrompt(type, title) }
                )
                healthRoutineDao.insertRoutine(routine)

                // Schedule reminders for the new routine
                reminderService?.scheduleRoutineReminder(routine)
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Create a quick hydration routine with default settings
     */
    fun createQuickHydrationRoutine() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Check if user already has a hydration routine today
                val existingHydrationRoutines = healthRoutineDao.getRoutinesByType(userId, RoutineType.HYDRATION).first()

                if (existingHydrationRoutines.isEmpty()) {
                    // Create default hydration routine
                    val hydrationRoutine = HealthRoutine(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        title = "Daily Hydration",
                        description = "Drink water regularly throughout the day",
                        type = RoutineType.HYDRATION,
                        scheduledTime = "09:00", // Start at 9 AM
                        daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7), // Monday to Sunday
                        isActive = true,
                        reminderMinutesBefore = 0,
                        voicePrompt = "Time to drink some water! Staying hydrated is important for your health. Have a nice glass of water now."
                    )

                    healthRoutineDao.insertRoutine(hydrationRoutine)

                    // Schedule reminders every 2 hours from 9 AM to 7 PM
                    reminderService?.scheduleHydrationReminders(hydrationRoutine)

                    // Show success message
                    _statusMessage.value = "✅ Daily hydration routine created! You'll get reminders every 2 hours."
                } else {
                    _statusMessage.value = "💧 You already have a hydration routine set up!"
                }
            } catch (e: Exception) {
                _statusMessage.value = "❌ Failed to create hydration routine. Please try again."
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Create a doctor appointment with reminder
     */
    fun createDoctorAppointment(
        doctorName: String,
        appointmentType: String,
        appointmentDate: String, // Format: "yyyy-MM-dd"
        appointmentTime: String, // Format: "HH:mm"
        location: String = "",
        notes: String = ""
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val appointment = HealthRoutine(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    title = "Dr. $doctorName - $appointmentType",
                    description = "Appointment with Dr. $doctorName for $appointmentType" +
                                 if (location.isNotBlank()) " at $location" else "",
                    type = RoutineType.APPOINTMENT,
                    scheduledTime = appointmentTime,
                    daysOfWeek = listOf(), // One-time appointment
                    isActive = true,
                    reminderMinutesBefore = 30, // Remind 30 minutes before
                    voicePrompt = "You have an appointment with Dr. $doctorName for $appointmentType in 30 minutes. " +
                                 if (location.isNotBlank()) "The appointment is at $location. " else "" +
                                 "Please prepare to leave soon."
                )

                healthRoutineDao.insertRoutine(appointment)

                // Schedule appointment reminder
                reminderService?.scheduleAppointmentReminder(appointment, appointmentDate)

                _statusMessage.value = "✅ Appointment with Dr. $doctorName scheduled for $appointmentDate at $appointmentTime"
            } catch (e: Exception) {
                _statusMessage.value = "❌ Failed to schedule appointment. Please try again."
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Mark a routine as completed
     */
    fun markRoutineCompleted(routineId: String, wasOnTime: Boolean = true, notes: String? = null) {
        viewModelScope.launch {
            val completion = RoutineCompletion(
                id = UUID.randomUUID().toString(),
                routineId = routineId,
                userId = userId,
                completedAt = Date(),
                wasOnTime = wasOnTime,
                notes = notes
            )
            healthRoutineDao.insertCompletion(completion)
            loadTodayCompletions() // Refresh completions
            loadUpcomingRoutines() // Refresh upcoming routines
        }
    }

    /**
     * Get routines by type
     */
    fun getRoutinesByType(type: RoutineType): Flow<List<HealthRoutine>> {
        return healthRoutineDao.getRoutinesByType(userId, type)
    }

    /**
     * Generate and display Gemini follow-up reminders for missed items
     */
    fun generateFollowUpReminders() {
        viewModelScope.launch {
            try {
                followUpService?.let { service ->
                    val followUps = service.checkAndGenerateFollowUps(userId)
                    if (followUps.isNotEmpty()) {
                        // Show the first follow-up message
                        _statusMessage.value = followUps.first()

                        // Send notification for the follow-up
                        service.sendFollowUpNotification(followUps.first())
                    }
                }
            } catch (e: Exception) {
                _statusMessage.value = "I'm checking on your health routine progress..."
            }
        }
    }

    /**
     * Get morning check-in message with follow-ups
     */
    fun getMorningCheckIn(): Flow<String> = flow {
        try {
            followUpService?.let { service ->
                val checkInMessage = service.generateMorningCheckIn(userId)
                emit(checkInMessage)
            } ?: emit("Good morning! Have a wonderful day!")
        } catch (e: Exception) {
            emit("Good morning! I hope you're feeling well today.")
        }
    }

    /**
     * Test smart light system
     */
    fun testSmartLights() {
        viewModelScope.launch {
            try {
                _statusMessage.value = "Testing smart lights..."
                smartLightService?.let { service ->
                    val success = service.testSmartLights()
                    _statusMessage.value = if (success) {
                        "✅ Smart lights test completed! Check your lights for a green flash."
                    } else {
                        "⚠️ No smart lights found. Make sure your lights are connected."
                    }
                } ?: run {
                    _statusMessage.value = "❌ Smart light service not available."
                }
            } catch (e: Exception) {
                _statusMessage.value = "❌ Smart light test failed. Please check your connection."
            }
        }
    }

    /**
     * Get completion rate for the last 7 days
     */
    fun getCompletionRate(): Flow<Float> = flow {
        val sevenDaysAgo = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -7)
        }.timeInMillis

        val now = System.currentTimeMillis()

        combine(
            healthRoutineDao.getActiveRoutines(userId),
            healthRoutineDao.getCompletionsInDateRange(userId, sevenDaysAgo, now)
        ) { routines, completions ->
            // Calculate expected completions for the week
            val expectedCompletions = calculateExpectedCompletions(routines, 7)
            val actualCompletions = completions.size

            if (expectedCompletions > 0) {
                actualCompletions.toFloat() / expectedCompletions
            } else {
                1.0f
            }
        }.collect { rate ->
            emit(rate.coerceAtMost(1.0f))
        }
    }

    /**
     * Get today's routine summary
     */
    fun getTodaySummary(): Flow<RoutineSummary> = flow {
        combine(
            _upcomingRoutines,
            _todayCompletions
        ) { upcoming, completions ->
            val totalScheduled = upcoming.size
            val completed = completions.size
            val remaining = totalScheduled - completed

            RoutineSummary(
                totalScheduled = totalScheduled,
                completed = completed,
                remaining = remaining,
                completionRate = if (totalScheduled > 0) completed.toFloat() / totalScheduled else 1.0f
            )
        }.collect { summary ->
            emit(summary)
        }
    }

    /**
     * Create default health routines for new users
     */
    fun createDefaultRoutines() {
        viewModelScope.launch {
            val defaultRoutines = listOf(
                // Hydration reminders
                HealthRoutine(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    title = "Morning Water",
                    description = "Drink a glass of water to start your day",
                    type = RoutineType.HYDRATION,
                    scheduledTime = "08:00",
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7), // Every day
                    voicePrompt = "Good morning! Time to drink a glass of water to start your day right."
                ),
                HealthRoutine(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    title = "Afternoon Hydration",
                    description = "Stay hydrated with a glass of water",
                    type = RoutineType.HYDRATION,
                    scheduledTime = "14:00",
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    voicePrompt = "Time for your afternoon water break! Stay hydrated."
                ),
                // Light exercise
                HealthRoutine(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    title = "Morning Stretch",
                    description = "5-minute gentle stretching routine",
                    type = RoutineType.EXERCISE,
                    scheduledTime = "09:00",
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    voicePrompt = "Time for your morning stretch! Let's keep those muscles moving."
                ),
                // Evening routine
                HealthRoutine(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    title = "Evening Wind Down",
                    description = "Prepare for a good night's sleep",
                    type = RoutineType.SLEEP,
                    scheduledTime = "21:00",
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    voicePrompt = "Time to wind down for the evening. Let's prepare for a restful night."
                )
            )

            defaultRoutines.forEach { routine ->
                healthRoutineDao.insertRoutine(routine)
            }
        }
    }

    // Helper functions
    private fun createReminderForRoutine(
        routine: HealthRoutine,
        isCompleted: Boolean
    ): RoutineReminder {
        val today = Calendar.getInstance()
        val reminderTime = Calendar.getInstance().apply {
            val timeParts = routine.scheduledTime.split(":")
            set(Calendar.HOUR_OF_DAY, timeParts[0].toInt())
            set(Calendar.MINUTE, timeParts[1].toInt())
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return RoutineReminder(
            routineId = routine.id,
            title = routine.title,
            description = routine.description,
            type = routine.type,
            scheduledTime = reminderTime.time,
            voicePrompt = routine.voicePrompt,
            isCompleted = isCompleted
        )
    }

    private fun getDefaultVoicePrompt(type: RoutineType, title: String): String {
        return when (type) {
            RoutineType.HYDRATION -> "Time to drink some water! Stay hydrated for your health."
            RoutineType.EXERCISE -> "Let's get moving! Time for your $title routine."
            RoutineType.MEDICATION -> "It's time to take your medication as prescribed."
            RoutineType.MEAL -> "Time for a healthy meal! Don't forget to eat well."
            RoutineType.SLEEP -> "Time to prepare for rest. A good night's sleep is important for your health."
            RoutineType.APPOINTMENT -> "You have an appointment coming up. Don't forget!"
            RoutineType.CUSTOM -> "Time for your $title routine."
        }
    }

    private fun calculateExpectedCompletions(routines: List<HealthRoutine>, days: Int): Int {
        var expected = 0
        val calendar = Calendar.getInstance()

        for (i in 0 until days) {
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            expected += routines.count { it.daysOfWeek.contains(dayOfWeek) }
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }

        return expected
    }
}

/**
 * Data classes for routine management
 */
data class RoutineReminder(
    val routineId: String,
    val title: String,
    val description: String,
    val type: RoutineType,
    val scheduledTime: Date,
    val voicePrompt: String,
    val isCompleted: Boolean
)

data class RoutineSummary(
    val totalScheduled: Int,
    val completed: Int,
    val remaining: Int,
    val completionRate: Float
)
