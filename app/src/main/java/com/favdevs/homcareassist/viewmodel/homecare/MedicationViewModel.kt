package com.favdevs.homcareassist.viewmodel.homecare

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.models.IntakeStatus
import com.favdevs.homcareassist.data.models.Medication
import com.favdevs.homcareassist.data.models.MedicationIntake
import com.favdevs.homcareassist.service.ReminderService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.UUID

/**
 * ViewModel for managing medications and medication intake tracking
 */
class MedicationViewModel(
    private val database: HomeCareDatabase,
    private val userId: String,
    private val context: Context? = null
) : ViewModel() {

    private val medicationDao = database.medicationDao()
    private val reminderService = context?.let { ReminderService(it, database) }

    // State flows for UI
    private val _medications = MutableStateFlow<List<Medication>>(emptyList())
    val medications: StateFlow<List<Medication>> = _medications.asStateFlow()

    private val _todayIntakes = MutableStateFlow<List<MedicationIntake>>(emptyList())
    val todayIntakes: StateFlow<List<MedicationIntake>> = _todayIntakes.asStateFlow()

    private val _upcomingReminders = MutableStateFlow<List<MedicationReminder>>(emptyList())
    val upcomingReminders: StateFlow<List<MedicationReminder>> = _upcomingReminders.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadMedications()
        loadTodayIntakes()
        loadUpcomingReminders()
    }

    override fun onCleared() {
        super.onCleared()
        // Clear any heavy objects to prevent memory leaks
        _medications.value = emptyList()
        _todayIntakes.value = emptyList()
        _upcomingReminders.value = emptyList()
    }

    /**
     * Load all active medications for the user
     */
    private fun loadMedications() {
        viewModelScope.launch {
            medicationDao.getActiveMedications(userId).collect { medicationList ->
                _medications.value = medicationList
            }
        }
    }

    /**
     * Load today's medication intakes
     */
    private fun loadTodayIntakes() {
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

            medicationDao.getIntakesInDateRange(userId, startOfDay, endOfDay).collect { intakes ->
                _todayIntakes.value = intakes
            }
        }
    }

    /**
     * Load upcoming medication reminders
     */
    private fun loadUpcomingReminders() {
        viewModelScope.launch {
            // Generate reminders based on medication schedules
            val reminders = mutableListOf<MedicationReminder>()
            _medications.value.forEach { medication ->
                medication.scheduleHours.forEach { timeStr ->
                    val reminder = createReminderForMedication(medication, timeStr)
                    reminders.add(reminder)
                }
            }
            _upcomingReminders.value = reminders.sortedBy { it.scheduledTime }
        }
    }

    /**
     * Add a new medication
     */
    fun addMedication(
        name: String,
        dosage: String,
        instructions: String,
        timesPerDay: Int,
        scheduleHours: List<String>,
        prescribedBy: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val medication = Medication(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    name = name,
                    dosage = dosage,
                    instructions = instructions,
                    prescribedBy = prescribedBy,
                    startDate = Date(),
                    timesPerDay = timesPerDay,
                    scheduleHours = scheduleHours,
                    isActive = true
                )
                medicationDao.insertMedication(medication)

                // Schedule reminders for the new medication
                reminderService?.scheduleMedicationReminder(medication)
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Mark medication as taken
     */
    fun markMedicationTaken(medicationId: String, scheduledTime: Date) {
        viewModelScope.launch {
            val intake = MedicationIntake(
                id = UUID.randomUUID().toString(),
                medicationId = medicationId,
                userId = userId,
                scheduledTime = scheduledTime,
                actualTime = Date(),
                status = IntakeStatus.TAKEN
            )
            medicationDao.insertIntake(intake)
            loadTodayIntakes() // Refresh the list
        }
    }

    /**
     * Mark medication as missed
     */
    fun markMedicationMissed(medicationId: String, scheduledTime: Date) {
        viewModelScope.launch {
            val intake = MedicationIntake(
                id = UUID.randomUUID().toString(),
                medicationId = medicationId,
                userId = userId,
                scheduledTime = scheduledTime,
                actualTime = null,
                status = IntakeStatus.MISSED
            )
            medicationDao.insertIntake(intake)
            loadTodayIntakes() // Refresh the list
        }
    }

    /**
     * Get medication compliance rate for the last 7 days
     */
    fun getMedicationComplianceRate(): Flow<Float> = flow {
        val sevenDaysAgo = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -7)
        }.timeInMillis

        val now = System.currentTimeMillis()

        medicationDao.getIntakesInDateRange(userId, sevenDaysAgo, now).collect { intakes ->
            val totalScheduled = intakes.size
            val taken = intakes.count { it.status == IntakeStatus.TAKEN }
            val rate = if (totalScheduled > 0) taken.toFloat() / totalScheduled else 1.0f
            emit(rate)
        }
    }

    /**
     * Create a reminder for a specific medication and time
     */
    private fun createReminderForMedication(
        medication: Medication,
        timeStr: String
    ): MedicationReminder {
        val today = Calendar.getInstance()
        val reminderTime = Calendar.getInstance().apply {
            val timeParts = timeStr.split(":")
            set(Calendar.HOUR_OF_DAY, timeParts[0].toInt())
            set(Calendar.MINUTE, timeParts[1].toInt())
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return MedicationReminder(
            medicationId = medication.id,
            medicationName = medication.name,
            dosage = medication.dosage,
            scheduledTime = reminderTime.time,
            isCompleted = false
        )
    }
}

/**
 * Data class for medication reminders
 */
data class MedicationReminder(
    val medicationId: String,
    val medicationName: String,
    val dosage: String,
    val scheduledTime: Date,
    val isCompleted: Boolean
)
