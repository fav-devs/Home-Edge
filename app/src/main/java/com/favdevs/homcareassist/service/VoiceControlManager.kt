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
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Voice Control Manager for elderly-friendly voice interactions
 * Handles speech recognition, text-to-speech, and voice command processing
 */
class VoiceControlManager(
    private val context: Context,
    private val onVoiceCommand: (VoiceCommand) -> Unit = {}
) : RecognitionListener, TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "VoiceControlManager"
        private const val SPEECH_TIMEOUT_MS = 8000L

        // Common phrases for elderly users
        private val MEDICATION_KEYWORDS = listOf(
            "medication", "medicine", "pill", "pills", "dose", "dosage",
            "take my medication", "medicine time", "pill time"
        )

        private val SMART_HOME_KEYWORDS = listOf(
            "turn on", "turn off", "lights", "temperature", "thermostat",
            "lock", "unlock", "doors", "good morning", "bedtime", "emergency"
        )

        private val ROUTINE_KEYWORDS = listOf(
            "exercise", "routine", "workout", "stretch", "walk",
            "start routine", "begin exercise", "morning routine"
        )

        private val EMERGENCY_KEYWORDS = listOf(
            "help", "emergency", "call", "urgent", "pain", "fell", "falling"
        )
    }

    // Speech Recognition
    private var speechRecognizer: SpeechRecognizer? = null
    private var recognizerIntent: Intent? = null

    // Text-to-Speech
    private var textToSpeech: TextToSpeech? = null
    private var isTTSReady = false

    // Voice Control State
    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _voiceStatus = MutableStateFlow<VoiceStatus>(VoiceStatus.IDLE)
    val voiceStatus: StateFlow<VoiceStatus> = _voiceStatus.asStateFlow()

    private val _lastRecognizedText = MutableStateFlow("")
    val lastRecognizedText: StateFlow<String> = _lastRecognizedText.asStateFlow()

    init {
        initializeSpeechRecognizer()
        initializeTextToSpeech()
    }

    /**
     * Initialize Speech Recognition for voice input
     */
    private fun initializeSpeechRecognizer() {
        try {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer?.setRecognitionListener(this)

                recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    putExtra(
                        RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                        SPEECH_TIMEOUT_MS
                    )
                    putExtra(
                        RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                        SPEECH_TIMEOUT_MS
                    )
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                    // Make speech recognition more accessible for elderly users
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                    putExtra(RecognizerIntent.EXTRA_SECURE, true)
                }

                Log.d(TAG, "Speech recognizer initialized successfully")
            } else {
                Log.w(TAG, "Speech recognition not available on this device")
                _voiceStatus.value = VoiceStatus.NOT_AVAILABLE
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing speech recognizer", e)
            _voiceStatus.value = VoiceStatus.ERROR
        }
    }

    /**
     * Initialize Text-to-Speech for voice responses
     */
    private fun initializeTextToSpeech() {
        try {
            textToSpeech = TextToSpeech(context, this)
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing text-to-speech", e)
        }
    }

    /**
     * Start listening for voice commands
     */
    fun startListening() {
        if (_isListening.value) {
            Log.d(TAG, "Already listening, ignoring start request")
            return
        }

        try {
            speechRecognizer?.startListening(recognizerIntent)
            _isListening.value = true
            _voiceStatus.value = VoiceStatus.LISTENING
            Log.d(TAG, "Started listening for voice commands")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting voice recognition", e)
            _voiceStatus.value = VoiceStatus.ERROR
            _isListening.value = false
        }
    }

    /**
     * Stop listening for voice commands
     */
    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            _isListening.value = false
            _voiceStatus.value = VoiceStatus.IDLE
            Log.d(TAG, "Stopped listening for voice commands")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping voice recognition", e)
        }
    }

    /**
     * Speak text using Text-to-Speech (elderly-friendly settings)
     */
    fun speak(text: String, urgent: Boolean = false) {
        if (!isTTSReady) {
            Log.w(TAG, "TTS not ready, cannot speak: $text")
            return
        }

        try {
            // Configure TTS for elderly users
            textToSpeech?.setSpeechRate(0.8f) // Slower speech rate
            textToSpeech?.setPitch(1.0f) // Normal pitch

            val queueMode = if (urgent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "utterance_${System.currentTimeMillis()}"

            textToSpeech?.speak(text, queueMode, null, utteranceId)
            Log.d(TAG, "Speaking: $text")
        } catch (e: Exception) {
            Log.e(TAG, "Error speaking text: $text", e)
        }
    }

    /**
     * Process voice commands and extract intent
     */
    private fun processVoiceCommand(recognizedText: String) {
        val lowerText = recognizedText.lowercase()
        Log.d(TAG, "Processing voice command: $recognizedText")

        val command = when {
            // Emergency commands (highest priority)
            containsAny(lowerText, EMERGENCY_KEYWORDS) -> {
                VoiceCommand(
                    type = CommandType.EMERGENCY,
                    action = "help_needed",
                    parameters = mapOf("text" to recognizedText),
                    confidence = calculateConfidence(lowerText, EMERGENCY_KEYWORDS),
                    originalText = recognizedText
                )
            }

            // Medication commands
            containsAny(lowerText, MEDICATION_KEYWORDS) -> {
                when {
                    lowerText.contains("take") || lowerText.contains("time") -> {
                        VoiceCommand(
                            type = CommandType.MEDICATION,
                            action = "medication_reminder",
                            parameters = mapOf("action" to "remind"),
                            confidence = calculateConfidence(lowerText, MEDICATION_KEYWORDS),
                            originalText = recognizedText
                        )
                    }

                    lowerText.contains("did i take") || lowerText.contains("have i taken") -> {
                        VoiceCommand(
                            type = CommandType.MEDICATION,
                            action = "check_adherence",
                            parameters = mapOf("action" to "check"),
                            confidence = calculateConfidence(lowerText, MEDICATION_KEYWORDS),
                            originalText = recognizedText
                        )
                    }

                    else -> {
                        VoiceCommand(
                            type = CommandType.MEDICATION,
                            action = "medication_info",
                            parameters = mapOf("query" to recognizedText),
                            confidence = calculateConfidence(lowerText, MEDICATION_KEYWORDS),
                            originalText = recognizedText
                        )
                    }
                }
            }

            // Smart home commands
            containsAny(lowerText, SMART_HOME_KEYWORDS) -> {
                when {
                    lowerText.contains("good morning") -> {
                        VoiceCommand(
                            type = CommandType.SMART_HOME,
                            action = "activate_scene",
                            parameters = mapOf("scene" to "good_morning"),
                            confidence = calculateConfidence(lowerText, SMART_HOME_KEYWORDS),
                            originalText = recognizedText
                        )
                    }

                    lowerText.contains("bedtime") || (lowerText.contains("good") && lowerText.contains(
                        "night"
                    )) -> {
                        VoiceCommand(
                            type = CommandType.SMART_HOME,
                            action = "activate_scene",
                            parameters = mapOf("scene" to "bedtime"),
                            confidence = calculateConfidence(lowerText, SMART_HOME_KEYWORDS),
                            originalText = recognizedText
                        )
                    }

                    lowerText.contains("emergency") -> {
                        VoiceCommand(
                            type = CommandType.SMART_HOME,
                            action = "activate_scene",
                            parameters = mapOf("scene" to "emergency"),
                            confidence = calculateConfidence(lowerText, SMART_HOME_KEYWORDS),
                            originalText = recognizedText
                        )
                    }

                    lowerText.contains("turn on") && lowerText.contains("light") -> {
                        VoiceCommand(
                            type = CommandType.SMART_HOME,
                            action = "control_device",
                            parameters = mapOf("device" to "lights", "action" to "on"),
                            confidence = calculateConfidence(lowerText, SMART_HOME_KEYWORDS),
                            originalText = recognizedText
                        )
                    }

                    lowerText.contains("turn off") && lowerText.contains("light") -> {
                        VoiceCommand(
                            type = CommandType.SMART_HOME,
                            action = "control_device",
                            parameters = mapOf("device" to "lights", "action" to "off"),
                            confidence = calculateConfidence(lowerText, SMART_HOME_KEYWORDS),
                            originalText = recognizedText
                        )
                    }

                    else -> {
                        VoiceCommand(
                            type = CommandType.SMART_HOME,
                            action = "general_control",
                            parameters = mapOf("command" to recognizedText),
                            confidence = calculateConfidence(lowerText, SMART_HOME_KEYWORDS),
                            originalText = recognizedText
                        )
                    }
                }
            }

            // Health routine commands
            containsAny(lowerText, ROUTINE_KEYWORDS) -> {
                VoiceCommand(
                    type = CommandType.HEALTH_ROUTINE,
                    action = if (lowerText.contains("start") || lowerText.contains("begin")) "start_routine" else "routine_info",
                    parameters = mapOf("routine" to extractRoutineType(lowerText)),
                    confidence = calculateConfidence(lowerText, ROUTINE_KEYWORDS),
                    originalText = recognizedText
                )
            }

            // General health questions
            else -> {
                VoiceCommand(
                    type = CommandType.HEALTH_QUESTION,
                    action = "ask_ai",
                    parameters = mapOf("question" to recognizedText),
                    confidence = 0.5f, // Lower confidence for general questions
                    originalText = recognizedText
                )
            }
        }

        // Only process commands with reasonable confidence
        if (command.confidence > 0.3f) {
            onVoiceCommand(command)
            _lastRecognizedText.value = recognizedText
        } else {
            Log.d(TAG, "Command confidence too low: ${command.confidence}")
            speak("I didn't understand that. Could you please repeat?")
        }
    }

    /**
     * Calculate confidence score for voice command recognition
     */
    private fun calculateConfidence(text: String, keywords: List<String>): Float {
        val words = text.split(" ")
        val keywordMatches = keywords.count { keyword ->
            words.any { word -> word.contains(keyword, ignoreCase = true) }
        }
        return (keywordMatches.toFloat() / keywords.size).coerceIn(0f, 1f)
    }

    /**
     * Check if text contains any of the given keywords
     */
    private fun containsAny(text: String, keywords: List<String>): Boolean {
        return keywords.any { keyword -> text.contains(keyword, ignoreCase = true) }
    }

    /**
     * Extract routine type from voice command
     */
    private fun extractRoutineType(text: String): String {
        return when {
            text.contains("exercise") || text.contains("workout") -> "exercise"
            text.contains("stretch") -> "stretching"
            text.contains("walk") -> "walking"
            text.contains("morning") -> "morning_routine"
            else -> "general"
        }
    }

    /**
     * Cleanup resources
     */
    fun destroy() {
        try {
            speechRecognizer?.destroy()
            textToSpeech?.shutdown()
            Log.d(TAG, "Voice control manager destroyed")
        } catch (e: Exception) {
            Log.e(TAG, "Error destroying voice control manager", e)
        }
    }

    // RecognitionListener implementation
    override fun onReadyForSpeech(params: Bundle?) {
        _voiceStatus.value = VoiceStatus.READY
        Log.d(TAG, "Ready for speech")
    }

    override fun onBeginningOfSpeech() {
        _voiceStatus.value = VoiceStatus.SPEAKING
        Log.d(TAG, "Beginning of speech detected")
    }

    override fun onRmsChanged(rmsdB: Float) {
        // Could be used for visual feedback of voice level
    }

    override fun onBufferReceived(buffer: ByteArray?) {
        // Not used
    }

    override fun onEndOfSpeech() {
        _voiceStatus.value = VoiceStatus.PROCESSING
        Log.d(TAG, "End of speech detected")
    }

    override fun onError(error: Int) {
        val errorMessage = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
            SpeechRecognizer.ERROR_NETWORK -> "Network error"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_NO_MATCH -> "No speech match found"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
            SpeechRecognizer.ERROR_SERVER -> "Server error"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
            else -> "Unknown error: $error"
        }

        Log.e(TAG, "Speech recognition error: $errorMessage")
        _voiceStatus.value = VoiceStatus.ERROR
        _isListening.value = false

        // Provide user-friendly feedback for common errors
        when (error) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                speak("I didn't hear anything. Please try speaking again.")
            }

            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                speak("There's a network problem. Please check your internet connection.")
            }

            else -> {
                speak("Sorry, I had trouble understanding. Please try again.")
            }
        }
    }

    override fun onResults(results: Bundle?) {
        results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.let { matches ->
            if (matches.isNotEmpty()) {
                val recognizedText = matches[0]
                Log.d(TAG, "Speech recognized: $recognizedText")
                processVoiceCommand(recognizedText)
            }
        }
        _isListening.value = false
        _voiceStatus.value = VoiceStatus.IDLE
    }

    override fun onPartialResults(partialResults: Bundle?) {
        partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.let { matches ->
            if (matches.isNotEmpty()) {
                Log.d(TAG, "Partial result: ${matches[0]}")
                _lastRecognizedText.value = matches[0]
            }
        }
    }

    override fun onEvent(eventType: Int, params: Bundle?) {
        // Not used
    }

    // TextToSpeech.OnInitListener implementation
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.language = Locale.getDefault()
            isTTSReady = true
            Log.d(TAG, "Text-to-speech initialized successfully")
        } else {
            Log.e(TAG, "Text-to-speech initialization failed")
        }
    }
}

/**
 * Voice command data class
 */
data class VoiceCommand(
    val type: CommandType,
    val action: String,
    val parameters: Map<String, String> = emptyMap(),
    val confidence: Float,
    val originalText: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Types of voice commands
 */
enum class CommandType {
    MEDICATION,
    SMART_HOME,
    HEALTH_ROUTINE,
    EMERGENCY,
    HEALTH_QUESTION
}

/**
 * Voice control status
 */
enum class VoiceStatus {
    IDLE,
    READY,
    LISTENING,
    SPEAKING,
    PROCESSING,
    ERROR,
    NOT_AVAILABLE
}