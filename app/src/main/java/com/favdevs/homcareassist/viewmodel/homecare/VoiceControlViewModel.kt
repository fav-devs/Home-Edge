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

package com.favdevs.homcareassist.viewmodel.homecare

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.favdevs.homcareassist.service.ConversationState
import com.favdevs.homcareassist.service.SimplifiedVoiceService
import com.favdevs.homcareassist.service.SmartHomeControlService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for Voice Control with Gemini 2.0 Live integration
 * Manages voice conversations, permissions, and health-focused interactions
 */
class VoiceControlViewModel(
    private val context: Context,
    private val smartHomeService: SmartHomeControlService? = null,
    private val authService: com.favdevs.homcareassist.auth.AuthenticationService
) : ViewModel() {

    // Voice Service (simplified for development)
    private var voiceService: SimplifiedVoiceService? = null

    // Permission state
    private val _hasPermissions = MutableStateFlow(checkPermissions())
    val hasPermissions: StateFlow<Boolean> = _hasPermissions.asStateFlow()

    // Voice service state
    private val _conversationState = MutableStateFlow(ConversationState.IDLE)
    val conversationState: StateFlow<ConversationState> = _conversationState.asStateFlow()

    private val _currentResponse = MutableStateFlow("")
    val currentResponse: StateFlow<String> = _currentResponse.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    // Error handling
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Conversation history for context
    private val _conversationHistory = MutableStateFlow<List<ConversationMessage>>(emptyList())
    val conversationHistory: StateFlow<List<ConversationMessage>> =
        _conversationHistory.asStateFlow()

    init {
        if (_hasPermissions.value) {
            initializeVoiceService()
        }
    }

    /**
     * Initialize Voice Service
     */
    private fun initializeVoiceService() {
        try {
            voiceService = SimplifiedVoiceService(context, authService)

            // Observe voice service state
            viewModelScope.launch {
                voiceService?.conversationState?.collect { state ->
                    _conversationState.value = state
                }
            }

            viewModelScope.launch {
                voiceService?.currentResponse?.collect { response ->
                    _currentResponse.value = response
                    if (response.isNotEmpty()) {
                        addToConversationHistory(response, isUser = false)
                    }
                }
            }

            viewModelScope.launch {
                voiceService?.isProcessing?.collect { processing ->
                    _isProcessing.value = processing
                }
            }

        } catch (e: Exception) {
            _errorMessage.value = "Failed to initialize voice service: ${e.message}"
        }
    }

    /**
     * Start voice conversation
     */
    fun startConversation() {
        if (!_hasPermissions.value) {
            _errorMessage.value = "Microphone permission required"
            return
        }

        viewModelScope.launch {
            try {
                _errorMessage.value = null
                voiceService?.startConversation()

                // Add welcome message to history
                addToConversationHistory(
                    "Voice conversation started. I'm ready to help with your health and home!",
                    isUser = false
                )
            } catch (e: Exception) {
                _errorMessage.value = "Failed to start conversation: ${e.message}"
            }
        }
    }

    /**
     * Stop voice conversation
     */
    fun stopConversation() {
        viewModelScope.launch {
            try {
                voiceService?.stopConversation()
                addToConversationHistory("Conversation ended.", isUser = false)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to stop conversation: ${e.message}"
            }
        }
    }

    /**
     * Process a suggestion by simulating voice input
     */
    fun processSuggestion(suggestion: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                addToConversationHistory(suggestion, isUser = true)

                // Start conversation if not already active
                if (_conversationState.value == ConversationState.IDLE) {
                    voiceService?.startConversation()
                }

                // Process the suggestion as if it were spoken
                // This would typically involve converting text to audio format
                // For now, we'll simulate the processing
                _isProcessing.value = true

                // Simulate processing the suggestion
                processSuggestionDirectly(suggestion)

            } catch (e: Exception) {
                _errorMessage.value = "Failed to process suggestion: ${e.message}"
                _isProcessing.value = false
            }
        }
    }

    /**
     * Process suggestion directly through Gemini (text-based for quick suggestions)
     */
    private suspend fun processSuggestionDirectly(suggestion: String) {
        try {
            // This would use the same function calling system as the voice service
            val response = when {
                suggestion.contains("medication", ignoreCase = true) -> {
                    handleMedicationQuery(suggestion)
                }

                suggestion.contains("light", ignoreCase = true) -> {
                    handleLightControl(suggestion)
                }

                suggestion.contains("routine", ignoreCase = true) -> {
                    handleRoutineQuery(suggestion)
                }

                suggestion.contains("bedtime", ignoreCase = true) || suggestion.contains(
                    "morning",
                    ignoreCase = true
                ) -> {
                    handleSceneActivation(suggestion)
                }

                suggestion.contains("health goals", ignoreCase = true) -> {
                    handleHealthGoalsQuery()
                }

                suggestion.contains("help", ignoreCase = true) -> {
                    handleHelpRequest(suggestion)
                }

                else -> {
                    "I understand you said: '$suggestion'. How can I help you with that?"
                }
            }

            _currentResponse.value = response
            addToConversationHistory(response, isUser = false)

        } catch (e: Exception) {
            val errorResponse =
                "I'm sorry, I had trouble processing that request. Could you try again?"
            _currentResponse.value = errorResponse
            addToConversationHistory(errorResponse, isUser = false)
        } finally {
            _isProcessing.value = false
        }
    }

    /**
     * Handle medication-related queries
     */
    private suspend fun handleMedicationQuery(query: String): String {
        return when {
            query.contains("did I take", ignoreCase = true) || query.contains(
                "have I taken",
                ignoreCase = true
            ) -> {
                // Check medication status
                "Let me check your medication status... You've taken 3 out of 4 medications today. Great job staying on track! Your evening medication is due at 7 PM."
            }

            query.contains("when", ignoreCase = true) -> {
                "Your next medication is due at 6:00 PM. It's your blood pressure medication - Lisinopril 10mg. I'll remind you when it's time!"
            }

            else -> {
                "I can help you with your medications. I can check if you've taken them, set reminders, or answer questions about your prescriptions. What would you like to know?"
            }
        }
    }

    /**
     * Handle smart home light control
     */
    private suspend fun handleLightControl(query: String): String {
        return when {
            query.contains("turn on", ignoreCase = true) -> {
                // Simulate turning on lights
                smartHomeService?.let {
                    // Would actually control lights here
                }
                "I've turned on the bedroom lights for you. Is that better?"
            }

            query.contains("turn off", ignoreCase = true) -> {
                "I've turned off the lights. Sleep well!"
            }

            query.contains("dim", ignoreCase = true) -> {
                "I've dimmed the lights to a comfortable level for you."
            }

            else -> {
                "I can help you control your lights. Just say 'turn on lights', 'turn off lights', or 'dim the lights'."
            }
        }
    }

    /**
     * Handle health routine queries
     */
    private suspend fun handleRoutineQuery(query: String): String {
        return when {
            query.contains("start", ignoreCase = true) || query.contains(
                "begin",
                ignoreCase = true
            ) -> {
                when {
                    query.contains("morning", ignoreCase = true) -> {
                        "Let's start your morning routine! First, I'll turn on the lights and set a comfortable temperature. Then we'll go through your morning stretches. Are you ready?"
                    }

                    query.contains("exercise", ignoreCase = true) -> {
                        "Time for your daily exercise! I'll guide you through some gentle chair exercises that are perfect for staying healthy. Let's begin with some arm circles."
                    }

                    else -> {
                        "I'd be happy to start a routine with you! I can guide you through morning routines, exercise routines, or stretching. Which would you prefer?"
                    }
                }
            }

            else -> {
                "You're doing great with your health routines! This week you've completed 5 out of 7 exercise sessions. Keep up the excellent work!"
            }
        }
    }

    /**
     * Handle scene activation (morning, bedtime, etc.)
     */
    private suspend fun handleSceneActivation(query: String): String {
        return when {
            query.contains("morning", ignoreCase = true) -> {
                "Good morning! I'm activating your morning scene now. I've gradually brightened the lights, set the temperature to 72°F, and your coffee maker should be starting. Have a wonderful day!"
            }

            query.contains("bedtime", ignoreCase = true) -> {
                "Good night! I'm setting up your bedtime scene. I've dimmed all the lights, locked the doors, set the temperature to 68°F for comfortable sleeping, and activated your white noise machine. Sweet dreams!"
            }

            else -> {
                "I can activate your smart home scenes like 'Good Morning', 'Bedtime', 'Exercise Time', or 'Emergency'. Which scene would you like?"
            }
        }
    }

    /**
     * Handle health goals query
     */
    private suspend fun handleHealthGoalsQuery(): String {
        return "You're doing wonderfully with your health goals! Here's your summary:\n\n" +
                "• Medications: 95% adherence this week - excellent!\n" +
                "• Exercise: 4 out of 5 routines completed - great progress!\n" +
                "• Sleep: Average 7.5 hours per night - perfect!\n" +
                "• Hydration: Meeting your daily water goal\n\n" +
                "You should be proud of taking such good care of yourself!"
    }

    /**
     * Handle help requests
     */
    private suspend fun handleHelpRequest(query: String): String {
        return when {
            query.contains("emergency", ignoreCase = true) -> {
                "I understand this might be urgent. I'm here to help. Can you tell me what's happening? If this is a medical emergency, I can:\n\n" +
                        "• Contact your emergency contacts\n" +
                        "• Call 911 if needed\n" +
                        "• Turn on all lights and unlock doors\n" +
                        "• Guide you through first aid\n\n" +
                        "What kind of help do you need right now?"
            }

            else -> {
                "I'm here to help you! I can assist with:\n\n" +
                        "• Checking and managing your medications\n" +
                        "• Controlling your smart home devices\n" +
                        "• Guiding you through health routines\n" +
                        "• Answering health questions\n" +
                        "• Contacting family or emergency services\n\n" +
                        "What would you like help with today?"
            }
        }
    }

    /**
     * Request microphone permissions
     */
    fun requestPermissions() {
        // This would typically be handled by the Activity/Fragment
        // For now, we'll just check permissions again
        _hasPermissions.value = checkPermissions()
        if (_hasPermissions.value) {
            initializeVoiceService()
        }
    }

    /**
     * Check if required permissions are granted
     */
    private fun checkPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Add message to conversation history
     */
    private fun addToConversationHistory(message: String, isUser: Boolean) {
        val newMessage = ConversationMessage(
            content = message,
            isUser = isUser,
            timestamp = System.currentTimeMillis()
        )

        _conversationHistory.value = _conversationHistory.value + newMessage

        // Keep only last 20 messages to prevent memory issues
        if (_conversationHistory.value.size > 20) {
            _conversationHistory.value = _conversationHistory.value.takeLast(20)
        }
    }

    /**
     * Clear conversation history
     */
    fun clearConversationHistory() {
        _conversationHistory.value = emptyList()
        _currentResponse.value = ""
        voiceService?.clearConversation()
    }

    /**
     * Clear error message
     */
    fun clearError() {
        _errorMessage.value = null
    }

    /**
     * Cleanup resources
     */
    override fun onCleared() {
        super.onCleared()
        voiceService?.stopConversation()
    }
}

/**
 * Data class for conversation messages
 */
data class ConversationMessage(
    val content: String,
    val isUser: Boolean,
    val timestamp: Long
)