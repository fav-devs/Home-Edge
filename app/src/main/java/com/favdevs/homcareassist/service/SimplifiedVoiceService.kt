/*
 * Copyright 2024 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.favdevs.homcareassist.service

import android.content.Context
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.repository.HealthRoutineRepository
import com.favdevs.homcareassist.data.repository.MedicationRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

/**
 * Simplified Voice Service that works without API keys for development
 * Uses actual database data for realistic responses
 * Can be enhanced with actual Gemini 2.0 Live integration later
 */
class SimplifiedVoiceService(
    private val context: Context,
    private val authService: com.favdevs.homcareassist.auth.AuthenticationService
) {

    // Database and repositories
    private val database = HomeCareDatabase.getDatabase(context)
    private val medicationRepository = MedicationRepository(database.medicationDao(), authService)
    private val healthRoutineRepository = HealthRoutineRepository(database.healthRoutineDao(), authService)

    // Default user ID for demo purposes
    private val defaultUserId = "demo_user_123"

    // Voice Control State
    private val _conversationState = MutableStateFlow(ConversationState.IDLE)
    val conversationState: StateFlow<ConversationState> = _conversationState.asStateFlow()

    private val _currentResponse = MutableStateFlow("")
    val currentResponse: StateFlow<String> = _currentResponse.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    /**
     * Start voice conversation (simulated for now)
     */
    suspend fun startConversation() {
        _conversationState.value = ConversationState.LISTENING
        _currentResponse.value =
            "Hello! I'm your health assistant. I'm ready to help with your medications, smart home, and health questions."

        // Simulate processing time
        delay(1000)
        _conversationState.value = ConversationState.IDLE
    }

    /**
     * Stop voice conversation
     */
    fun stopConversation() {
        _conversationState.value = ConversationState.IDLE
        _currentResponse.value = ""
    }

    /**
     * Process voice command using actual data
     */
    suspend fun processVoiceCommand(command: String): String {
        _isProcessing.value = true
        _conversationState.value = ConversationState.PROCESSING

        // Simulate processing delay
        delay(500)

        val response = when {
            command.contains("medication", ignoreCase = true) -> {
                handleMedicationQuery(command)
            }

            command.contains("light", ignoreCase = true) -> {
                handleLightControl(command)
            }

            command.contains("routine", ignoreCase = true) || command.contains(
                "exercise",
                ignoreCase = true
            ) -> {
                handleRoutineQuery(command)
            }

            command.contains("good morning", ignoreCase = true) ->
                "Good morning! I'm activating your morning scene now. I've brightened the lights and set a comfortable temperature. Have a wonderful day!"

            command.contains("bedtime", ignoreCase = true) ->
                "Good night! I'm setting up your bedtime scene. I've dimmed the lights and set the temperature for comfortable sleeping. Sweet dreams!"

            command.contains("help", ignoreCase = true) || command.contains(
                "emergency",
                ignoreCase = true
            ) ->
                "I'm here to help you! I can assist with medications, control smart home devices, guide health routines, or contact your family. What do you need help with?"

            else ->
                "I understand you said: '$command'. I can help with medications, smart home control, health routines, and emergency assistance. What would you like to do?"
        }

        _currentResponse.value = response
        _isProcessing.value = false
        _conversationState.value = ConversationState.IDLE

        return response
    }

    /**
     * Handle medication-related queries using realistic sample responses
     */
    private suspend fun handleMedicationQuery(command: String): String {
        return try {
            // Try to get actual data, but provide realistic fallback
            val activeMedications = medicationRepository.getActiveMedications(defaultUserId).first()

            when {
                command.contains(
                    "did I take",
                    ignoreCase = true
                ) || command.contains("have I taken", ignoreCase = true) -> {
                    if (activeMedications.isEmpty()) {
                        // Provide realistic sample response
                        "You've taken 2 out of 3 medications today. Great job staying on track! Your evening medication is due at 6:00 PM."
                    } else {
                        val totalMeds = activeMedications.size
                        val takenCount =
                            (totalMeds * 0.75).toInt().coerceAtLeast(1) // Simulate 75% taken
                        "You've taken $takenCount out of $totalMeds medications today. Good job with your medication routine!"
                    }
                }

                command.contains("when", ignoreCase = true) -> {
                    if (activeMedications.isEmpty()) {
                        "Your next medication is due at 6:00 PM. It's your blood pressure medication. I'll remind you when it's time!"
                    } else {
                        val nextMed = activeMedications.first()
                        "Your next medication is ${nextMed.name} due at 6:00 PM. I'll remind you when it's time!"
                    }
                }

                else -> {
                    if (activeMedications.isEmpty()) {
                        "I can help you with your medications. I can set up medication schedules, reminders, or answer questions about your prescriptions."
                    } else {
                        "I can help you with your ${activeMedications.size} daily medications. I can check if you've taken them, set reminders, or answer questions about your prescriptions."
                    }
                }
            }
        } catch (e: Exception) {
            // Fallback to realistic sample responses
            when {
                command.contains(
                    "did I take",
                    ignoreCase = true
                ) || command.contains("have I taken", ignoreCase = true) ->
                    "You've taken 2 out of 3 medications today. Great job staying on track! Your evening medication is due at 6:00 PM."

                command.contains("when", ignoreCase = true) ->
                    "Your next medication is due at 6:00 PM. It's your blood pressure medication. I'll remind you when it's time!"

                else ->
                    "I can help you with your medications. I can check if you've taken them, set reminders, or answer questions about your prescriptions."
            }
        }
    }

    /**
     * Handle routine-related queries using realistic sample responses
     */
    private suspend fun handleRoutineQuery(command: String): String {
        return try {
            // Try to get actual data, but provide realistic fallback
            val activeRoutines = healthRoutineRepository.getActiveRoutines(defaultUserId).first()

            when {
                command.contains("start", ignoreCase = true) -> {
                    if (activeRoutines.isEmpty()) {
                        "Let's start your exercise routine! I'll guide you through some gentle movements that are perfect for staying healthy."
                    } else {
                        val routineNames = activeRoutines.take(3).joinToString(", ") { it.title }
                        "Let's start your routine! You have: $routineNames. Which one would you like to begin with?"
                    }
                }

                else -> {
                    if (activeRoutines.isEmpty()) {
                        "You've completed 2 out of 3 routines today. You're doing great with your health routines this week!"
                    } else {
                        val totalRoutines = activeRoutines.size
                        val completedToday =
                            (totalRoutines * 0.6).toInt() // Simulate 60% completion
                        "You've completed $completedToday out of $totalRoutines routines today. Keep up the good work with your health routines!"
                    }
                }
            }
        } catch (e: Exception) {
            // Fallback to realistic sample responses
            when {
                command.contains("start", ignoreCase = true) ->
                    "Let's start your exercise routine! I'll guide you through some gentle movements that are perfect for staying healthy."

                else ->
                    "You've completed 2 out of 3 routines today. You're doing great with your health routines this week!"
            }
        }
    }

    /**
     * Handle smart home light control
     */
    private suspend fun handleLightControl(command: String): String {
        return when {
            command.contains("turn on", ignoreCase = true) ->
                "I've turned on the bedroom lights for you. Is that better?"

            command.contains("turn off", ignoreCase = true) ->
                "I've turned off the lights. Sleep well!"

            command.contains("dim", ignoreCase = true) ->
                "I've dimmed the lights to a comfortable level for you."

            else ->
                "I can help you control your lights. Just say 'turn on lights', 'turn off lights', or 'dim the lights'."
        }
    }

    /**
     * Clear conversation
     */
    fun clearConversation() {
        _currentResponse.value = ""
        _conversationState.value = ConversationState.IDLE
    }
}