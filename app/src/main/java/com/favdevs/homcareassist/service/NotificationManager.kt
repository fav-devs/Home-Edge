package com.favdevs.homcareassist.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.favdevs.homcareassist.MainActivity

/**
 * Manages all notifications for HomeCare Assist
 */
class HomeCareNotificationManager(private val context: Context) {

    companion object {
        const val MEDICATION_CHANNEL_ID = "medication_reminders"
        const val ROUTINE_CHANNEL_ID = "routine_reminders"
        const val EMERGENCY_CHANNEL_ID = "emergency_alerts"
        const val WELLNESS_CHANNEL_ID = "wellness_updates"

        const val MEDICATION_NOTIFICATION_ID = 1001
        const val ROUTINE_NOTIFICATION_ID = 1002
        const val EMERGENCY_NOTIFICATION_ID = 1003
        const val WELLNESS_NOTIFICATION_ID = 1004
    }

    private val notificationManager = NotificationManagerCompat.from(context)

    init {
        createNotificationChannels()
    }

    /**
     * Create notification channels for different types of notifications
     */
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channels = listOf(
                NotificationChannel(
                    MEDICATION_CHANNEL_ID,
                    "Medication Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Reminders for taking medications"
                    enableVibration(true)
                    setShowBadge(true)
                },

                NotificationChannel(
                    ROUTINE_CHANNEL_ID,
                    "Health Routine Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Reminders for daily health routines"
                    enableVibration(true)
                    setShowBadge(true)
                },

                NotificationChannel(
                    EMERGENCY_CHANNEL_ID,
                    "Emergency Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Critical emergency notifications"
                    enableVibration(true)
                    setShowBadge(true)
                },

                NotificationChannel(
                    WELLNESS_CHANNEL_ID,
                    "Wellness Updates",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Daily wellness summaries and tips"
                    setShowBadge(false)
                }
            )

            channels.forEach { channel ->
                notificationManager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Show medication reminder notification
     */
    fun showMedicationReminder(
        medicationName: String,
        dosage: String,
        scheduledTime: String
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "medications")
        }

        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, MEDICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Time for your medication")
            .setContentText("$medicationName - $dosage")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("It's time to take your $medicationName ($dosage) scheduled for $scheduledTime. Tap to open HomeCare Assist.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .addAction(
                android.R.drawable.ic_menu_save,
                "Mark Taken",
                createMedicationActionIntent("taken", medicationName)
            )
            .addAction(
                android.R.drawable.ic_menu_recent_history,
                "Snooze 5min",
                createMedicationActionIntent("snooze", medicationName)
            )
            .build()

        notificationManager.notify(MEDICATION_NOTIFICATION_ID, notification)
    }

    /**
     * Show routine reminder notification
     */
    fun showRoutineReminder(
        routineTitle: String,
        description: String,
        voicePrompt: String
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "routines")
        }

        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ROUTINE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("🔔 $routineTitle")
            .setContentText(description)
            .setStyle(
                NotificationCompat.BigTextStyle()
                .bigText(voicePrompt.ifBlank { description })
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .addAction(
                android.R.drawable.ic_menu_save,
                "Mark Complete",
                createRoutineActionIntent("complete", routineTitle)
            )
            .addAction(
                android.R.drawable.ic_menu_recent_history,
                "Remind Later",
                createRoutineActionIntent("later", routineTitle)
            )
            .build()

        notificationManager.notify(ROUTINE_NOTIFICATION_ID, notification)
    }

    /**
     * Show emergency alert notification
     */
    fun showEmergencyAlert(
        alertType: String,
        message: String
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "emergency")
        }

        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, EMERGENCY_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 Emergency Alert")
            .setContentText(message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$alertType: $message\n\nTap to open HomeCare Assist for assistance.")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false) // Don't auto-cancel emergency alerts
            .setOngoing(true) // Make it persistent
            .build()

        notificationManager.notify(EMERGENCY_NOTIFICATION_ID, notification)
    }

    /**
     * Show daily wellness summary notification
     */
    fun showWellnessSummary(
        completionRate: Float,
        summary: String
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completionPercentage = (completionRate * 100).toInt()

        val notification = NotificationCompat.Builder(context, WELLNESS_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("📊 Daily Wellness Summary")
            .setContentText("$completionPercentage% of health goals completed today")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(summary)
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(WELLNESS_NOTIFICATION_ID, notification)
    }

    /**
     * Cancel all notifications
     */
    fun cancelAllNotifications() {
        notificationManager.cancelAll()
    }

    /**
     * Cancel specific notification
     */
    fun cancelNotification(notificationId: Int) {
        notificationManager.cancel(notificationId)
    }

    // Helper methods for creating action intents
    private fun createMedicationActionIntent(
        action: String,
        medicationName: String
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            putExtra("action", action)
            putExtra("type", "medication")
            putExtra("medication_name", medicationName)
        }

        return PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createRoutineActionIntent(action: String, routineTitle: String): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            putExtra("action", action)
            putExtra("type", "routine")
            putExtra("routine_title", routineTitle)
        }

        return PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
