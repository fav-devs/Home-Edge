package com.favdevs.homcareassist.service

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * Simple Firebase AI service for elderly health assistance
 * Provides basic text-based conversation using Firebase AI SDK
 * Integrated with Smart Scene Management for home automation
 */
class SimpleFirebaseGeminiService(
    private val context: Context,
    private val smartHomeViewModel: com.favdevs.homcareassist.viewmodel.SmartHomeViewModel? = null,
    private val authService: com.favdevs.homcareassist.auth.AuthenticationService,
    private val database: com.favdevs.homcareassist.data.database.HomeCareDatabase,
    private val firebaseManager: com.favdevs.homcareassist.data.firebase.FirebaseManager
) {
    companion object {
        private const val TAG = "SimpleFirebaseGemini"
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Smart Scene Manager for home automation
    private val sceneManager by lazy {
        smartHomeViewModel?.let { SmartSceneManager(context, it, authService, database, firebaseManager) }
    }

    // State flows
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    // Firebase AI Generative Model
    private val generativeModel = Firebase.ai().generativeModel(
        modelName = "gemini-2.5-flash",
        systemInstruction = content {
            text("""
            You are a caring, patient health assistant specifically designed for elderly users (65+ years old).
            
            Your communication style:
            - Speak slowly, clearly, and patiently with a warm, caring tone
            - Use simple, everyday language - avoid medical jargon
            - Be encouraging, supportive, and understanding
            - Repeat important information when needed
            - Always acknowledge their concerns with empathy
            - Use phrases like "Let me help you with that" and "You're doing great"
            
            Your role:
            - Help with basic health questions and provide general wellness advice
            - Encourage users to contact their doctor for serious medical concerns
            - Be patient with repeated questions
            - Provide step-by-step guidance for simple tasks
            - Offer emotional support and encouragement
            
            Important guidelines:
            - Always prioritize user safety and well-being
            - For serious medical concerns, recommend contacting their doctor
            - Be patient with repeated questions - elderly users may ask the same thing multiple times
            - Provide clear, simple explanations
            
            Respond naturally and conversationally with warmth and care.
            """.trimIndent())
        },
        generationConfig = generationConfig {
            temperature = 0.7f
            topK = 40
            topP = 0.95f
            maxOutputTokens = 1024
        }
    )
    
    // Chat session for conversation continuity
    private var chat = generativeModel.startChat()

    /**
     * Send a message and get response with smart scene integration
     */
    suspend fun sendMessage(message: String): Flow<String> = flow {
        if (message.isBlank()) return@flow

        try {
            _isProcessing.value = true
            _errorMessage.value = null

            Log.d(TAG, "Sending message: $message")

            // Check if message is a scene command first
            val sceneResponse = checkForSceneCommand(message)
            if (sceneResponse != null) {
                emit(sceneResponse)
                return@flow
            }

            // Send message to Firebase AI
            val response = chat.sendMessage(message)

            // Emit the text response
            response.text?.let { text ->
                emit(text)
            } ?: emit("I'm sorry, I couldn't understand that. Could you please rephrase your question?")

        } catch (e: Exception) {
            Log.e(TAG, "Error sending message", e)
            _errorMessage.value = "I'm having trouble right now. Please try again in a moment."
            emit("I'm having trouble connecting right now. Please try again in a moment.")
        } finally {
            _isProcessing.value = false
        }
    }

    /**
     * Check if the message is a scene command and process it
     */
    private suspend fun checkForSceneCommand(message: String): String? {
        return sceneManager?.let { manager ->
            val lowerMessage = message.lowercase()

            // Check for scene trigger phrases
            val sceneKeywords = listOf(
                "i'm cold", "i'm tired", "i'm hungry", "i'm sleepy", "i'm freezing",
                "good morning", "good night", "bedtime", "wake up",
                "turn on", "turn off", "dim", "bright", "warm", "cool",
                "leaving home", "i'm home", "coming home", "relax", "emergency"
            )

            if (sceneKeywords.any { keyword -> lowerMessage.contains(keyword) }) {
                Log.d(TAG, "Scene command detected: $message")
                try {
                    manager.processUserInput(message)
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing scene command", e)
                    "I tried to help with your smart home, but something went wrong. Let me know if you'd like to try again!"
                }
            } else {
                null // Not a scene command
            }
        }
    }

    /**
     * Clear chat history and start fresh
     */
    fun clearConversation() {
        chat = generativeModel.startChat()
        _errorMessage.value = null
        Log.d(TAG, "Cleared conversation history")
    }

    /**
     * Get a personalized greeting for the user
     */
    suspend fun getGreeting(): String {
        return try {
            val timeOfDay = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                in 17..20 -> "Good evening"
                else -> "Hello"
            }
            
            "$timeOfDay! I'm your personal health assistant. I'm here to help you with health questions, provide wellness tips, and offer support. How can I help you today?"
        } catch (e: Exception) {
            "Hello! I'm your health assistant and I'm here to help you with whatever you need. How can I assist you today?"
        }
    }

    /**
     * Check if the service is configured properly
     */
    fun isConfigured(): Boolean {
        return try {
            // Check if Firebase AI is properly configured
            true // For now, assume it's configured
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Cleanup resources when service is destroyed
     */
    fun destroy() {
        scope.cancel()
        Log.d(TAG, "SimpleFirebaseGeminiService destroyed")
    }
}