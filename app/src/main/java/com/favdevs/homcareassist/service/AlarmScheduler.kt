package com.favdevs.homcareassist.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

/**
 * Schedules alarms for medication and routine reminders
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    companion object {
        const val MEDICATION_ALARM_REQUEST_CODE = 2001
        const val ROUTINE_ALARM_REQUEST_CODE = 2002
    }

    /**
     * Schedule a medication reminder
     */
    fun scheduleMedicationReminder(
        medicationId: String = "",
        medicationName: String,
        dosage: String,
        scheduledTime: Calendar,
        reminderMinutesBefore: Int = 0
    ) {
        val triggerTime = Calendar.getInstance().apply {
            timeInMillis = scheduledTime.timeInMillis
            add(Calendar.MINUTE, -reminderMinutesBefore)
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("type", "medication")
            putExtra("medication_id", medicationId)
            putExtra("medication_name", medicationName)
            putExtra("dosage", dosage)
            putExtra("scheduled_time", scheduledTime.timeInMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (medicationId + scheduledTime.timeInMillis).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactAlarm(triggerTime.timeInMillis, pendingIntent)
    }

    /**
     * Schedule a medication reminder with delay (for snoozing)
     */
    fun scheduleMedicationReminder(
        medicationName: String,
        dosage: String,
        delayMinutes: Int
    ) {
        val triggerTime = System.currentTimeMillis() + (delayMinutes * 60 * 1000)

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("type", "medication")
            putExtra("medication_name", medicationName)
            putExtra("dosage", dosage)
            putExtra("scheduled_time", triggerTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (medicationName + triggerTime).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactAlarm(triggerTime, pendingIntent)
    }

    /**
     * Schedule a routine reminder
     */
    fun scheduleRoutineReminder(
        routineId: String = "",
        routineTitle: String,
        description: String,
        voicePrompt: String,
        scheduledTime: Calendar,
        reminderMinutesBefore: Int = 0
    ) {
        val triggerTime = Calendar.getInstance().apply {
            timeInMillis = scheduledTime.timeInMillis
            add(Calendar.MINUTE, -reminderMinutesBefore)
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("type", "routine")
            putExtra("routine_id", routineId)
            putExtra("routine_title", routineTitle)
            putExtra("description", description)
            putExtra("voice_prompt", voicePrompt)
            putExtra("scheduled_time", scheduledTime.timeInMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (routineId + scheduledTime.timeInMillis).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactAlarm(triggerTime.timeInMillis, pendingIntent)
    }

    /**
     * Schedule a routine reminder with delay (for "remind later")
     */
    fun scheduleRoutineReminder(
        routineTitle: String,
        description: String,
        voicePrompt: String,
        delayMinutes: Int
    ) {
        val triggerTime = System.currentTimeMillis() + (delayMinutes * 60 * 1000)

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("type", "routine")
            putExtra("routine_title", routineTitle)
            putExtra("description", description)
            putExtra("voice_prompt", voicePrompt)
            putExtra("scheduled_time", triggerTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (routineTitle + triggerTime).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactAlarm(triggerTime, pendingIntent)
    }

    /**
     * Schedule daily recurring reminders for a medication
     */
    fun scheduleDailyMedicationReminders(
        medicationId: String,
        medicationName: String,
        dosage: String,
        scheduleHours: List<String>, // List of "HH:mm" times
        reminderMinutesBefore: Int = 5
    ) {
        scheduleHours.forEach { timeStr ->
            val timeParts = timeStr.split(":")
            val hour = timeParts[0].toInt()
            val minute = timeParts[1].toInt()

            val scheduledTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)

                // If the time has already passed today, schedule for tomorrow
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            scheduleMedicationReminder(
                medicationId = medicationId,
                medicationName = medicationName,
                dosage = dosage,
                scheduledTime = scheduledTime,
                reminderMinutesBefore = reminderMinutesBefore
            )
        }
    }

    /**
     * Schedule daily recurring reminders for a routine
     */
    fun scheduleDailyRoutineReminders(
        routineId: String,
        routineTitle: String,
        description: String,
        voicePrompt: String,
        scheduledTime: String, // "HH:mm" format
        daysOfWeek: List<Int>, // 1-7 (Monday-Sunday)
        reminderMinutesBefore: Int = 5
    ) {
        val timeParts = scheduledTime.split(":")
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()

        // Schedule for the next 7 days
        for (i in 0..6) {
            val calendar = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, i)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            if (daysOfWeek.contains(dayOfWeek) && calendar.timeInMillis > System.currentTimeMillis()) {
                scheduleRoutineReminder(
                    routineId = routineId,
                    routineTitle = routineTitle,
                    description = description,
                    voicePrompt = voicePrompt,
                    scheduledTime = calendar,
                    reminderMinutesBefore = reminderMinutesBefore
                )
            }
        }
    }

    /**
     * Cancel a specific alarm
     */
    fun cancelAlarm(requestCode: Int) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    /**
     * Schedule an exact alarm with proper API level handling
     */
    private fun scheduleExactAlarm(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }

                else -> {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            }
        } catch (e: SecurityException) {
            // Fallback to inexact alarm if exact alarms are not permitted
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}
