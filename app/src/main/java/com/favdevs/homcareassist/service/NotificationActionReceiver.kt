package com.favdevs.homcareassist.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.favdevs.homcareassist.auth.AuthenticationService
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.firebase.FirebaseManager
import com.favdevs.homcareassist.data.firebase.FirebaseRepository
import com.favdevs.homcareassist.data.models.IntakeStatus
import com.favdevs.homcareassist.data.models.MedicationIntake
import com.favdevs.homcareassist.data.models.RoutineCompletion
import com.favdevs.homcareassist.service.HomeCareNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

/**
 * Handles actions from notification buttons (Mark Taken, Snooze, etc.)
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra("action") ?: return
        val type = intent.getStringExtra("type") ?: return

        when (type) {
            "medication" -> handleMedicationAction(context, action, intent)
            "routine" -> handleRoutineAction(context, action, intent)
        }
    }

    private fun handleMedicationAction(context: Context, action: String, intent: Intent) {
        val medicationName = intent.getStringExtra("medication_name") ?: "medication"

        when (action) {
            "taken" -> {
                // Mark medication as taken
                Toast.makeText(context, "$medicationName marked as taken", Toast.LENGTH_SHORT)
                    .show()

                // Cancel the notification
                val notificationManager = HomeCareNotificationManager(context)
                notificationManager.cancelNotification(HomeCareNotificationManager.MEDICATION_NOTIFICATION_ID)

                // Update database to mark medication as taken
                val medicationId = intent.getStringExtra("medicationId")
                if (medicationId != null) {
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val database = HomeCareDatabase.getDatabase(context)
                            val firebaseRepository = FirebaseRepository(
                                com.google.firebase.firestore.FirebaseFirestore.getInstance(),
                                com.google.firebase.auth.FirebaseAuth.getInstance()
                            )
                            val firebaseManager = FirebaseManager(context, firebaseRepository)
                            val authService = AuthenticationService(firebaseManager)
                            val userId = authService.getCurrentUserIdOrDefault()

                            // Create medication intake record
                            val intake = MedicationIntake(
                                id = UUID.randomUUID().toString(),
                                medicationId = medicationId,
                                userId = userId,
                                scheduledTime = Date(System.currentTimeMillis()),
                                actualTime = Date(System.currentTimeMillis()),
                                status = IntakeStatus.TAKEN,
                                notes = "Marked via notification"
                            )

                            database.medicationDao().insertIntake(intake)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }

            "snooze" -> {
                // Snooze for 5 minutes
                Toast.makeText(
                    context,
                    "⏰ $medicationName reminder snoozed for 5 minutes",
                    Toast.LENGTH_SHORT
                ).show()

                // Cancel current notification
                val notificationManager = HomeCareNotificationManager(context)
                notificationManager.cancelNotification(HomeCareNotificationManager.MEDICATION_NOTIFICATION_ID)

                // Schedule new notification in 5 minutes
                val alarmScheduler = AlarmScheduler(context)
                alarmScheduler.scheduleMedicationReminder(
                    medicationName = medicationName,
                    dosage = "Check app for dosage", // We don't have dosage in the intent
                    delayMinutes = 5
                )
            }
        }
    }

    private fun handleRoutineAction(context: Context, action: String, intent: Intent) {
        val routineTitle = intent.getStringExtra("routine_title") ?: "routine"

        when (action) {
            "complete" -> {
                // Mark routine as complete
                Toast.makeText(context, "$routineTitle marked as complete", Toast.LENGTH_SHORT)
                    .show()

                // Cancel the notification
                val notificationManager = HomeCareNotificationManager(context)
                notificationManager.cancelNotification(HomeCareNotificationManager.ROUTINE_NOTIFICATION_ID)

                // Update database to mark routine as complete
                val routineId = intent.getStringExtra("routineId")
                if (routineId != null) {
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val database = HomeCareDatabase.getDatabase(context)
                            val firebaseRepository = FirebaseRepository(
                                com.google.firebase.firestore.FirebaseFirestore.getInstance(),
                                com.google.firebase.auth.FirebaseAuth.getInstance()
                            )
                            val firebaseManager = FirebaseManager(context, firebaseRepository)
                            val authService = AuthenticationService(firebaseManager)
                            val userId = authService.getCurrentUserIdOrDefault()

                            // Create routine completion record
                            val completion = RoutineCompletion(
                                id = UUID.randomUUID().toString(),
                                routineId = routineId,
                                userId = userId,
                                completedAt = Date(System.currentTimeMillis()),
                                notes = "Completed via notification",
                                wasOnTime = true
                            )

                            database.healthRoutineDao().insertCompletion(completion)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }

            "later" -> {
                // Remind later (30 minutes)
                Toast.makeText(
                    context,
                    "⏰ $routineTitle reminder set for 30 minutes",
                    Toast.LENGTH_SHORT
                ).show()

                // Cancel current notification
                val notificationManager = HomeCareNotificationManager(context)
                notificationManager.cancelNotification(HomeCareNotificationManager.ROUTINE_NOTIFICATION_ID)

                // Schedule new notification in 30 minutes
                val alarmScheduler = AlarmScheduler(context)
                alarmScheduler.scheduleRoutineReminder(
                    routineTitle = routineTitle,
                    description = "Reminder: $routineTitle",
                    voicePrompt = "Time for your $routineTitle routine",
                    delayMinutes = 30
                )
            }
        }
    }
}
