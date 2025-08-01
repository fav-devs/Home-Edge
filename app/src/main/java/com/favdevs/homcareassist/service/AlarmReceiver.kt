package com.favdevs.homcareassist.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import com.favdevs.homcareassist.service.SmartLightReminderService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Receives alarm broadcasts and triggers appropriate notifications
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("type") ?: return
        val notificationManager = HomeCareNotificationManager(context)

        when (type) {
            "medication" -> handleMedicationAlarm(context, intent, notificationManager)
            "routine" -> handleRoutineAlarm(context, intent, notificationManager)
        }
    }

    private fun handleMedicationAlarm(
        context: Context,
        intent: Intent,
        notificationManager: HomeCareNotificationManager
    ) {
        val medicationName = intent.getStringExtra("medication_name") ?: "Medication"
        val dosage = intent.getStringExtra("dosage") ?: "Check app for dosage"
        val scheduledTimeMillis = intent.getLongExtra("scheduled_time", System.currentTimeMillis())

        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        val scheduledTime = timeFormat.format(Date(scheduledTimeMillis))

        // Show medication reminder notification
        notificationManager.showMedicationReminder(
            medicationName = medicationName,
            dosage = dosage,
            scheduledTime = scheduledTime
        )

        // Optional: Trigger voice announcement if TTS is available
        speakReminder(context, "Time to take your $medicationName, $dosage")

        // Trigger smart light reminder
        triggerSmartLightReminder(context, "medication", medicationName)
    }

    private fun handleRoutineAlarm(
        context: Context,
        intent: Intent,
        notificationManager: HomeCareNotificationManager
    ) {
        val routineTitle = intent.getStringExtra("routine_title") ?: "Health Routine"
        val description = intent.getStringExtra("description") ?: "Time for your routine"
        val voicePrompt = intent.getStringExtra("voice_prompt") ?: description

        // Show routine reminder notification
        notificationManager.showRoutineReminder(
            routineTitle = routineTitle,
            description = description,
            voicePrompt = voicePrompt
        )

        // Optional: Trigger voice announcement
        speakReminder(context, voicePrompt)

        // Trigger smart light reminder
        triggerSmartLightReminder(context, "routine", routineTitle)
    }

    /**
     * Speak the reminder using Text-to-Speech
     */
    private fun speakReminder(context: Context, message: String) {
        try {
            var tts: TextToSpeech? = null
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    // Set language to default locale
                    val result = tts?.setLanguage(Locale.getDefault())
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        // Fallback to English if default locale not supported
                        tts?.setLanguage(Locale.ENGLISH)
                    }

                    // Speak the message
                    tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "reminder_${System.currentTimeMillis()}")

                    // Clean up TTS after speaking (with delay to allow completion)
                    CoroutineScope(Dispatchers.Main).launch {
                        kotlinx.coroutines.delay(5000) // Wait 5 seconds
                        tts?.shutdown()
                    }
                }
            }
        } catch (e: Exception) {
            // If TTS fails, fall back to notifications only
            e.printStackTrace()
        }
    }

    /**
     * Trigger smart light reminder for medication/routine alerts
     */
    private fun triggerSmartLightReminder(context: Context, type: String, name: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val smartLightService = SmartLightReminderService(context)
                when (type) {
                    "medication" -> {
                        // Flash lights red for medication reminders
                        smartLightService.flashLightsForMedication(name)
                    }
                    "routine" -> {
                        // Flash lights blue for routine reminders
                        smartLightService.flashLightsForRoutine(name)
                    }
                }
            } catch (e: Exception) {
                // Don't crash if smart lights fail - just log the error
                e.printStackTrace()
            }
        }
    }
}
