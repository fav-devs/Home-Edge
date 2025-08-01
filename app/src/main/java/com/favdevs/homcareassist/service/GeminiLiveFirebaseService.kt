package com.favdevs.homcareassist.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.LiveServerContent
import com.google.firebase.ai.type.TextPart
import kotlinx.coroutines.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Firebase AI Logic SDK implementation for Gemini Live API
 * Using the OFFICIAL Firebase AI SDK with LiveGenerativeModel
 */
@OptIn(PublicPreviewAPI::class)
class GeminiLiveFirebaseService(
    private val context: Context
) {
    companion object {
        private const val TAG = "GeminiLiveFirebase"
        private const val MODEL = "gemini-2.0-flash-live-preview-04-09"
        private const val LOCATION = "us-central1"
    }
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    // State flows
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _conversationState = MutableStateFlow(ConversationState.IDLE)
    val conversationState: StateFlow<ConversationState> = _conversationState.asStateFlow()

    private val _aiResponse = MutableStateFlow("")
    val aiResponse: StateFlow<String> = _aiResponse.asStateFlow()

    // Firebase AI components
    private var liveSession: LiveSession? = null
    private var isConnected = false
    private var isReceiving = false
    private var originalAudioMode: Int = AudioManager.MODE_NORMAL
    
    /**
     * Start Live conversation using Firebase AI Logic SDK
     */
    suspend fun startLiveConversation(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting Firebase AI Live conversation")

            // Stop any existing session first
            if (isConnected || liveSession != null) {
                Log.d(TAG, "Stopping existing session before starting new one")
                stopLiveConversation()
                delay(500) // Give it time to clean up
            }

            // Create LiveGenerativeModel with Firebase AI Logic SDK
            val model = Firebase.ai(backend = GenerativeBackend.vertexAI(location = LOCATION)).liveModel(
                modelName = MODEL,
                generationConfig = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                }
            )
            
            // Connect to the session
            liveSession = model.connect()
            isConnected = true
            
            _connectionStatus.value = ConnectionStatus.CONNECTED
            _conversationState.value = ConversationState.LISTENING
            
            Log.d(TAG, "Firebase AI Live session connected successfully")

            // Configure audio routing for speaker output
            configureAudioForSpeaker()

            // Start the recommended audio conversation with permission check
            if (hasAudioPermission()) {
                liveSession?.startAudioConversation()

                // Start listening for responses
                startListeningForResponses()
            } else {
                Log.w(TAG, "Audio permission not granted, cannot start audio conversation")
            }

            // Send an initial greeting to get the conversation started
            liveSession?.send("Hello! I'm ready to have a conversation. Please introduce yourself and let me know how you can help with health and wellness topics.")

            Log.d(TAG, "Audio conversation started with initial greeting")
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting Firebase AI Live conversation", e)
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            Result.failure(e)
        }
    }
    
    /**
     * Stop Live conversation
     */
    suspend fun stopLiveConversation() = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Stopping Firebase AI Live conversation")

            // Stop receiving first if we're currently receiving
            if (isReceiving) {
                try {
                    liveSession?.stopReceiving()
                    Log.d(TAG, "Stopped receiving from session")
                } catch (e: Exception) {
                    Log.w(TAG, "Error stopping receiving: ${e.message}")
                }
                isReceiving = false
            }

            // Stop audio conversation if active
            try {
                liveSession?.stopAudioConversation()
                Log.d(TAG, "Stopped audio conversation")
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping audio conversation: ${e.message}")
            }

            // Close the session
            try {
                liveSession?.close()
                Log.d(TAG, "Closed live session")
            } catch (e: Exception) {
                Log.w(TAG, "Error closing session: ${e.message}")
            }

            liveSession = null
            isConnected = false

            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            _conversationState.value = ConversationState.IDLE

            // Restore original audio routing
            restoreAudioRouting()

            Log.d(TAG, "Firebase AI Live conversation stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping Firebase AI Live conversation", e)
        }
    }
    
    /**
     * Send text input to the conversation
     */
    suspend fun sendTextInput(text: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!isConnected || liveSession == null) {
                return@withContext Result.failure(IllegalStateException("Not connected to Live API"))
            }
            
            Log.d(TAG, "Sending text input: $text")
            
            // Send text using Firebase AI Logic SDK
            liveSession?.send(content { text(text) })
            
            _conversationState.value = ConversationState.PROCESSING
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending text input", e)
            Result.failure(e)
        }
    }
    
    /**
     * Test the Firebase AI Live implementation with text-to-text
     */
    suspend fun testFirebaseAI(): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Testing Firebase AI Live with text-to-text")
            
            // Create a text-to-text model for testing
            val model = Firebase.ai(backend = GenerativeBackend.vertexAI(location = LOCATION)).liveModel(
                modelName = MODEL,
                generationConfig = liveGenerationConfig {
                    responseModality = ResponseModality.TEXT
                }
            )
            
            val session = model.connect()
            
            // Send a test message
            session.send(content { text("Hello, can you hear me? Please respond with a short greeting.") })
            
            var response = ""
            
            // Collect responses
            session.receive().collect { liveServerMessage ->
                when (liveServerMessage) {
                    is LiveServerContent -> {
                        liveServerMessage.content?.let { content ->
                            // Extract text from content parts
                            content.parts.forEach { part ->
                                if (part is TextPart) {
                                    response += part.text
                                    Log.d(TAG, "Received text: ${part.text}")
                                }
                            }
                        }

                        // Check if turn is complete
                        if (liveServerMessage.turnComplete) {
                            Log.d(TAG, "Turn complete, stopping collection")
                            return@collect
                        }
                    }
                    else -> {
                        Log.d(TAG, "Received other message type: ${liveServerMessage::class.simpleName}")
                    }
                }
            }
            
            session.close()
            
            Log.d(TAG, "Firebase AI test completed successfully")
            Result.success(response.ifEmpty { "Test completed but no response received" })
            
        } catch (e: Exception) {
            Log.e(TAG, "Error testing Firebase AI", e)
            Result.failure(e)
        }
    }
    
    /**
     * Check if the service is connected
     */
    fun isConnected(): Boolean = isConnected

    /**
     * Start voice input (placeholder implementation)
     */
    suspend fun startVoiceInput(): Result<Unit> {
        return try {
            Log.d(TAG, "Starting voice input...")
            _conversationState.value = ConversationState.LISTENING
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice input", e)
            Result.failure(e)
        }
    }

    /**
     * Stop voice input (placeholder implementation)
     */
    suspend fun stopVoiceInput(): Result<Unit> {
        return try {
            Log.d(TAG, "Stopping voice input...")
            _conversationState.value = ConversationState.IDLE
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop voice input", e)
            Result.failure(e)
        }
    }

    /**
     * Test audio playback (placeholder implementation)
     */
    suspend fun testAudioPlayback(): Result<Unit> {
        return try {
            Log.d(TAG, "Testing audio playback...")
            _aiResponse.value = "🔊 Audio test completed"
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to test audio playback", e)
            Result.failure(e)
        }
    }

    /**
     * Start listening for responses from the Firebase AI Live session
     */
    private fun startListeningForResponses() {
        if (isReceiving) {
            Log.w(TAG, "Already receiving responses, skipping")
            return
        }

        scope.launch {
            try {
                isReceiving = true
                Log.d(TAG, "Starting to receive responses")

                liveSession?.receive()?.collect { liveServerMessage ->
                    Log.d(TAG, "Received message: ${liveServerMessage::class.simpleName}")

                    when (liveServerMessage) {
                        is LiveServerContent -> {
                            liveServerMessage.content?.let { content ->
                                // Extract text from content parts
                                content.parts.forEach { part ->
                                    if (part is TextPart) {
                                        val responseText = part.text
                                        Log.d(TAG, "Received text response: $responseText")
                                        _aiResponse.value = responseText
                                    }
                                }
                            }

                            // Update conversation state based on turn completion
                            if (liveServerMessage.turnComplete) {
                                Log.d(TAG, "Turn complete")
                                _conversationState.value = ConversationState.IDLE
                            } else {
                                _conversationState.value = ConversationState.RESPONDING
                            }
                        }
                        else -> {
                            Log.d(TAG, "Received other message type: ${liveServerMessage::class.simpleName}")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error listening for responses", e)
                _conversationState.value = ConversationState.IDLE
            } finally {
                isReceiving = false
                Log.d(TAG, "Stopped receiving responses")
            }
        }
    }

    /**
     * Configure audio routing to use speaker instead of earpiece
     */
    private fun configureAudioForSpeaker() {
        try {
            // Save original audio mode
            originalAudioMode = audioManager.mode

            // Set audio mode to normal (not in-call mode)
            audioManager.mode = AudioManager.MODE_NORMAL

            // Enable speaker phone
            audioManager.isSpeakerphoneOn = true

            // Set volume to media stream (not voice call stream)
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC),
                0
            )

            Log.d(TAG, "Audio configured for speaker output")
        } catch (e: Exception) {
            Log.e(TAG, "Error configuring audio for speaker", e)
        }
    }

    /**
     * Restore original audio routing
     */
    private fun restoreAudioRouting() {
        try {
            // Restore original audio mode
            audioManager.mode = originalAudioMode

            // Disable speaker phone
            audioManager.isSpeakerphoneOn = false

            Log.d(TAG, "Audio routing restored")
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring audio routing", e)
        }
    }

    /**
     * Clean up resources
     */
    fun cleanup() {
        scope.launch {
            try {
                // Stop receiving if active
                if (isReceiving) {
                    liveSession?.stopReceiving()
                    isReceiving = false
                }

                // Stop audio conversation
                liveSession?.stopAudioConversation()

                // Close session
                liveSession?.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error during cleanup", e)
            }
        }
        liveSession = null
        isConnected = false
        isReceiving = false

        // Restore audio routing
        restoreAudioRouting()

        scope.cancel()
    }

    /**
     * Check if audio permission is granted
     */
    private fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Destroy the service and clean up resources
     */
    fun destroy() {
        cleanup()
        Log.d(TAG, "GeminiLiveFirebaseService destroyed")
    }
}
