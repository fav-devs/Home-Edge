package com.favdevs.homcareassist.service

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import android.util.Log
import com.favdevs.homcareassist.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*
import org.java_websocket.client.WebSocketClient
import org.java_websocket.drafts.Draft_6455
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Gemini Live Streaming Service for elderly health assistance
 * Uses WebSocket connection to Gemini 2.0 Live API for real-time voice conversation
 */
class GeminiLiveStreamingService(
    private val context: Context
) {
    companion object {
        private const val TAG = "GeminiLiveStreaming"
        private const val MODEL = "models/gemini-2.0-flash-exp"
        private const val HOST = "generativelanguage.googleapis.com"
        
        // Audio configuration matching working GeminiLiveDemo
        private const val AUDIO_SAMPLE_RATE = 24000  // 24kHz for high quality
        private const val AUDIO_CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_ENCODING = AudioFormat.ENCODING_PCM_16BIT
        private val AUDIO_BUFFER_SIZE = AudioRecord.getMinBufferSize(AUDIO_SAMPLE_RATE, AUDIO_CHANNEL_CONFIG, AUDIO_ENCODING)
    }
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val apiKey = BuildConfig.GEMINI_API_KEY
    private val websocketUrl = "wss://$HOST/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContent?key=$apiKey"
    
    init {
        Log.d(TAG, "API Key length: ${apiKey.length}")
        Log.d(TAG, "API Key starts with: ${apiKey.take(10)}...")
        Log.d(TAG, "WebSocket URL: $websocketUrl")
    }
    
    // WebSocket connection
    private var webSocket: WebSocketClient? = null
    private var isConnected = false
    
    // Audio components
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var isRecording = false
    private var isPlaying = false
    private var recordingJob: Job? = null
    
    // Audio queues
    private val audioQueue = mutableListOf<ByteArray>()
    private val pcmData = mutableListOf<Short>()
    
    // State flows for UI
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()
    
    private val _conversationState = MutableStateFlow(ConversationState.IDLE)
    val conversationState: StateFlow<ConversationState> = _conversationState.asStateFlow()
    
    private val _aiResponse = MutableSharedFlow<String>()
    val aiResponse: SharedFlow<String> = _aiResponse.asSharedFlow()
    
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    /**
     * Start live conversation session
     */
    suspend fun startLiveConversation(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (isConnected) {
                return@withContext Result.failure(IllegalStateException("Already connected"))
            }
            
            Log.d(TAG, "Starting Gemini Live conversation")
            _connectionStatus.value = ConnectionStatus.CONNECTING
            _conversationState.value = ConversationState.PROCESSING
            
            connectWebSocket()
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting live conversation", e)
            _connectionStatus.value = ConnectionStatus.ERROR
            _conversationState.value = ConversationState.ERROR
            Result.failure(e)
        }
    }

    /**
     * Stop live conversation session
     */
    suspend fun stopLiveConversation() = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Stopping Gemini Live conversation")
            
            stopAudioInput()
            stopAudioOutput()
            disconnectWebSocket()
            
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            _conversationState.value = ConversationState.IDLE
            
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping conversation", e)
        }
    }

    /**
     * Start voice input from user
     */
    suspend fun startVoiceInput(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!isConnected) {
                return@withContext Result.failure(IllegalStateException("Not connected to Live API"))
            }
            
            startAudioInput()
            _conversationState.value = ConversationState.LISTENING
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting voice input", e)
            Result.failure(e)
        }
    }

    /**
     * Stop voice input
     */
    suspend fun stopVoiceInput() = withContext(Dispatchers.IO) {
        stopAudioInput()
        if (isConnected) {
            _conversationState.value = ConversationState.PROCESSING
            Log.d(TAG, "Stopped voice input, waiting for AI response...")
        }
    }

    /**
     * Connect to Gemini Live WebSocket
     */
    private suspend fun connectWebSocket() {
        val headers = mutableMapOf<String, String>()
        headers["Content-Type"] = "application/json"
        
        webSocket = object : WebSocketClient(URI(websocketUrl), Draft_6455(), headers) {
            override fun onOpen(handshakedata: ServerHandshake?) {
                Log.d(TAG, "WebSocket connected. Status: ${handshakedata?.httpStatus}")
                isConnected = true
                _connectionStatus.value = ConnectionStatus.CONNECTED
                sendInitialSetupMessage()
            }

            override fun onMessage(message: String?) {
                Log.d(TAG, "Message Received: $message")
                message?.let { receiveMessage(it) }
            }

            override fun onMessage(bytes: ByteBuffer?) {
                bytes?.let {
                    val message = String(it.array(), Charsets.UTF_8)
                    receiveMessage(message)
                }
            }

            override fun onClose(code: Int, reason: String?, remote: Boolean) {
                Log.d(TAG, "WebSocket closed: $reason")
                isConnected = false
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
                _conversationState.value = ConversationState.IDLE
            }

            override fun onError(ex: Exception?) {
                Log.e(TAG, "WebSocket error: ${ex?.message}")
                isConnected = false
                _connectionStatus.value = ConnectionStatus.ERROR
                _conversationState.value = ConversationState.ERROR
            }
        }
        
        webSocket?.connect()
    }

    /**
     * Disconnect WebSocket
     */
    private fun disconnectWebSocket() {
        webSocket?.close()
        webSocket = null
        isConnected = false
    }

    /**
     * Send initial setup message with elderly-focused system instructions
     */
    private fun sendInitialSetupMessage() {
        Log.d(TAG, "Sending initial setup message")
        
        // Use the exact format from working GeminiLiveDemo but add TEXT too
        val setupMessage = JSONObject()
        val setup = JSONObject()
        val generationConfig = JSONObject()
        val responseModalities = JSONArray()
        responseModalities.put("AUDIO")  // Only AUDIO like working demo
        generationConfig.put("response_modalities", responseModalities)
        
        // Use minimal setup like the working demo
        setup.put("model", MODEL)
        setup.put("generation_config", generationConfig)
        setupMessage.put("setup", setup)
        
        Log.d(TAG, "Setup message: $setupMessage")
        webSocket?.send(setupMessage.toString())
    }

    /**
     * Get system instructions optimized for elderly health assistance
     */
    private fun getElderlyFocusedSystemInstructions(): String {
        return """
        You are a caring, patient health assistant specifically designed for elderly users (65+ years old) having voice conversations.
        
        Your voice communication style:
        - Speak slowly, clearly, and patiently with a warm, caring tone
        - Use simple, everyday language - avoid medical jargon
        - Be encouraging, supportive, and understanding
        - Repeat important information when needed
        - Always acknowledge their concerns with empathy
        - Use phrases like "Let me help you with that" and "You're doing great"
        - Keep responses concise but warm for voice interaction
        - Pause naturally between sentences to allow processing time
        
        Your health assistance capabilities:
        - Help with medication reminders and questions
        - Provide gentle health advice and wellness tips
        - Guide through simple exercises suitable for seniors
        - Offer emotional support and encouragement
        - Help with daily health routines
        - Answer basic health questions in simple terms
        
        Important guidelines for elderly users:
        - Always prioritize user safety and well-being
        - For serious medical concerns, recommend contacting their doctor immediately
        - Be patient with repeated questions - elderly users may ask the same thing multiple times
        - Provide step-by-step guidance for any recommendations
        - Use a reassuring tone, especially if they seem worried or confused
        - If they seem to have trouble hearing or understanding, speak more slowly and clearly
        - Remember that you're having a voice conversation, so be natural and conversational
        
        When responding:
        - Start with a warm acknowledgment of what they said
        - Give your advice or information clearly and simply
        - Ask if they need clarification or have other questions
        - End on an encouraging note
        
        You are having a live voice conversation, so respond as if you're speaking directly to them with care and patience.
        """.trimIndent()
    }

    /**
     * Send media chunk (audio or video) to Gemini Live API - matching GeminiLiveDemo
     */
    private fun sendMediaChunk(b64Data: String, mimeType: String) {
        if (!isConnected) {
            Log.d(TAG, "WebSocket not connected")
            return
        }

        // Use JsonBuilder for proper JSON formatting like the demo
        val msg = buildJsonObject {
            put("realtime_input", buildJsonObject {
                put("media_chunks", buildJsonArray {
                    add(buildJsonObject {
                        put("mime_type", mimeType)
                        put("data", b64Data)
                    })
                })
            })
        }

        val jsonString = msg.toString()
        webSocket?.send(jsonString)
    }

    /**
     * Process received message from Gemini
     */
    private fun receiveMessage(message: String) {
        try {
            val messageData = JSONObject(message)
            
            // Log all message types for debugging
            Log.d(TAG, "Message keys: ${messageData.keys().asSequence().toList()}")
            
            if (messageData.has("serverContent")) {
                val serverContent = messageData.getJSONObject("serverContent")
                Log.d(TAG, "ServerContent keys: ${serverContent.keys().asSequence().toList()}")
                
                // Handle turn complete - AI finished responding
                if (serverContent.has("turnComplete")) {
                    Log.d(TAG, "AI turn complete - ready for user input")
                    _conversationState.value = ConversationState.LISTENING
                    // Resume audio input after AI finishes speaking
                    if (!isRecording) {
                        Log.d(TAG, "Resuming audio input after AI response")
                        startAudioInput()
                    }
                    return
                }
                
                // Handle interrupted - AI was interrupted by user
                if (serverContent.has("interrupted")) {
                    Log.d(TAG, "AI response was interrupted")

                    // Official guidance: Stop audio playback and clear queued audio
                    if (isPlaying) {
                        Log.d(TAG, "Stopping audio playback due to interruption")
                        stopAudioOutput()
                    }

                    // Resume recording if not already recording
                    if (!isRecording) {
                        Log.d(TAG, "Resuming audio input after interruption")
                        startAudioInput()
                    }

                    return
                }
                
                if (serverContent.has("modelTurn")) {
                    val modelTurn = serverContent.getJSONObject("modelTurn")
                    Log.d(TAG, "ModelTurn keys: ${modelTurn.keys().asSequence().toList()}")
                    
                    if (modelTurn.has("parts")) {
                        val parts = modelTurn.getJSONArray("parts")
                        Log.d(TAG, "Found ${parts.length()} parts in response")
                        
                        for (i in 0 until parts.length()) {
                            val part = parts.getJSONObject(i)
                            Log.d(TAG, "Part $i keys: ${part.keys().asSequence().toList()}")
                            
                            // Handle text response
                            if (part.has("text")) {
                                val text = part.getString("text")
                                Log.d(TAG, "AI Text Response: $text")
                                scope.launch {
                                    _aiResponse.emit(text)
                                }
                            }
                            
                            // Handle audio response
                            if (part.has("inlineData")) {
                                val inlineData = part.getJSONObject("inlineData")
                                if (inlineData.has("mimeType") && 
                                    inlineData.getString("mimeType") == "audio/pcm;rate=24000") {
                                    val audioData = inlineData.getString("data")
                                    Log.d(TAG, "Received audio response, queueing for playback")
                                    queueAudioForPlayback(audioData)
                                }
                            }
                        }
                    }
                }
            } else {
                Log.d(TAG, "No serverContent in message: $message")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing received message", e)
        }
    }

    /**
     * Start audio input (microphone) - matching GeminiLiveDemo pattern
     */
    private fun startAudioInput() {
        if (isRecording) return
        
        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                AUDIO_SAMPLE_RATE,
                AUDIO_CHANNEL_CONFIG,
                AUDIO_ENCODING,
                AUDIO_BUFFER_SIZE
            )
            
            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord initialization failed")
                return
            }
            
            audioRecord?.startRecording()
            isRecording = true
            
            Log.d(TAG, "Started audio recording with buffer size: $AUDIO_BUFFER_SIZE")
            
            // Use exact pattern from working GeminiLiveDemo
            recordingJob = scope.launch {
                val buffer = ShortArray(AUDIO_BUFFER_SIZE)
                while (isRecording) {
                    val readSize = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (readSize > 0) {
                        pcmData.addAll(buffer.take(readSize).toList())
                        // Send immediately when we have data (key difference!)
                        if (pcmData.size >= readSize) {
                            recordChunk()
                        }
                    }
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error starting audio input", e)
        }
    }

    /**
     * Stop audio input
     */
    private fun stopAudioInput() {
        if (!isRecording) {
            Log.d(TAG, "Audio input already stopped")
            return
        }

        isRecording = false
        recordingJob?.cancel()

        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null

        // Send audio stream end event as per official documentation
        // This helps with VAD when audio stream is paused
        scope.launch {
            try {
                val audioStreamEndMessage = JSONObject().apply {
                    put("realtime_input", JSONObject().apply {
                        put("audio_stream_end", true)
                    })
                }
                webSocket?.send(audioStreamEndMessage.toString())
                Log.d(TAG, "Sent audio stream end event")
            } catch (e: Exception) {
                Log.e(TAG, "Error sending audio stream end event", e)
            }
        }

        Log.d(TAG, "Stopped audio recording")
    }

    /**
     * Send accumulated audio data as chunk - matching GeminiLiveDemo
     */
    private fun recordChunk() {
        if (pcmData.isEmpty()) return
        
        scope.launch {
            val buffer = ByteBuffer.allocate(pcmData.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            pcmData.forEach { value -> buffer.putShort(value) }
            
            val byteArray = buffer.array()
            val base64 = Base64.encodeToString(byteArray, Base64.DEFAULT or Base64.NO_WRAP)
            Log.d(TAG, "Sending audio chunk, size: ${byteArray.size}")
            sendMediaChunk(base64, "audio/pcm")
            
            pcmData.clear()
        }
    }

    /**
     * Queue audio for playback
     */
    private fun queueAudioForPlayback(base64AudioChunk: String) {
        scope.launch {
            try {
                val audioData = Base64.decode(base64AudioChunk, Base64.DEFAULT)
                synchronized(audioQueue) {
                    audioQueue.add(audioData)
                }

                Log.d(TAG, "Audio chunk queued for playback - Size: ${audioData.size}, Queue size: ${audioQueue.size}, isPlaying: $isPlaying")

                if (!isPlaying) {
                    playNextAudioChunk()
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error queuing audio", e)
            }
        }
    }

    /**
     * Play next audio chunk from queue
     */
    private fun playNextAudioChunk() {
        scope.launch {
            Log.d(TAG, "Starting playNextAudioChunk - Queue size: ${audioQueue.size}")

            while (true) {
                val chunk = synchronized(audioQueue) {
                    if (audioQueue.isNotEmpty()) audioQueue.removeAt(0) else null
                } ?: break

                isPlaying = true
                _conversationState.value = ConversationState.RESPONDING

                // CRITICAL FIX: Stop recording when AI starts responding to prevent interruption
                if (isRecording) {
                    Log.d(TAG, "Stopping audio input - AI is responding")
                    stopAudioInput()
                }

                Log.d(TAG, "Playing audio chunk - Size: ${chunk.size}")
                playAudio(chunk)
            }

            isPlaying = false
            if (isConnected) {
                _conversationState.value = ConversationState.LISTENING

                // Resume recording after AI finishes responding
                if (!isRecording) {
                    Log.d(TAG, "Resuming audio input after AI finished responding")
                    startAudioInput()
                }
            }

            Log.d(TAG, "Finished playing all chunks")

            // Check for new chunks that might have arrived
            synchronized(audioQueue) {
                if (audioQueue.isNotEmpty()) {
                    Log.d(TAG, "New chunks arrived, restarting playback")
                    playNextAudioChunk()
                }
            }
        }
    }

    /**
     * Play audio chunk through speaker
     */
    private fun playAudio(audioData: ByteArray) {
        try {
            // CRITICAL FIX: Always recreate AudioTrack for each chunk to prevent buffer issues
            audioTrack?.stop()
            audioTrack?.release()

            val minBufferSize = AudioTrack.getMinBufferSize(
                AUDIO_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AUDIO_ENCODING
            )

            // Use larger buffer to prevent underruns
            val bufferSize = maxOf(minBufferSize, audioData.size * 2)

            audioTrack = AudioTrack(
                android.media.AudioManager.STREAM_MUSIC,
                AUDIO_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AUDIO_ENCODING,
                bufferSize,
                AudioTrack.MODE_STREAM
            )

            if (audioTrack?.state != AudioTrack.STATE_INITIALIZED) {
                Log.e(TAG, "AudioTrack initialization failed! State: ${audioTrack?.state}")
                audioTrack?.release()
                audioTrack = null
                return
            }

            Log.d(TAG, "AudioTrack created - Sample Rate: $AUDIO_SAMPLE_RATE, Buffer Size: $bufferSize, Data Size: ${audioData.size}")

            // Write audio data and start playback
            val bytesWritten = audioTrack?.write(audioData, 0, audioData.size) ?: 0

            if (bytesWritten < 0) {
                Log.e(TAG, "AudioTrack write failed: $bytesWritten")
                return
            }

            audioTrack?.play()

            Log.d(TAG, "Audio chunk playing - Bytes Written: $bytesWritten, PlayState: ${audioTrack?.playState}")

            // Wait for audio to finish playing asynchronously
            scope.launch {
                try {
                    // Wait for playback to complete
                    while (audioTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        delay(10)
                    }

                    // Stop and release immediately after playback
                    audioTrack?.stop()
                    audioTrack?.release()
                    audioTrack = null

                    Log.d(TAG, "Audio chunk finished playing and released")
                } catch (e: Exception) {
                    Log.e(TAG, "Error in audio playback cleanup", e)
                    audioTrack?.release()
                    audioTrack = null
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error playing audio", e)
            audioTrack?.release()
            audioTrack = null
        }
    }

    /**
     * Stop audio output
     */
    private fun stopAudioOutput() {
        isPlaying = false

        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping AudioTrack", e)
        } finally {
            audioTrack = null
        }

        synchronized(audioQueue) {
            audioQueue.clear()
        }

        Log.d(TAG, "Stopped audio output")
    }

    /**
     * Test audio playback with a simple tone
     */
    fun testAudioPlayback() {
        scope.launch {
            try {
                // Generate a simple 440Hz tone for 1 second
                val sampleRate = AUDIO_SAMPLE_RATE
                val duration = 1.0 // seconds
                val numSamples = (sampleRate * duration).toInt()
                val samples = ShortArray(numSamples)

                for (i in 0 until numSamples) {
                    val angle = 2.0 * Math.PI * i / (sampleRate / 440.0) // 440Hz
                    samples[i] = (Math.sin(angle) * 16383).toInt().toShort() // 16-bit PCM
                }

                // Convert to byte array
                val audioData = ByteArray(samples.size * 2)
                for (i in samples.indices) {
                    audioData[i * 2] = (samples[i].toInt() and 0xFF).toByte()
                    audioData[i * 2 + 1] = ((samples[i].toInt() shr 8) and 0xFF).toByte()
                }

                Log.d(TAG, "Testing audio playback with generated tone")
                playAudio(audioData)

            } catch (e: Exception) {
                Log.e(TAG, "Error testing audio playback", e)
            }
        }
    }

    /**
     * Check if service is configured properly
     */
    fun isConfigured(): Boolean {
        return apiKey.isNotEmpty()
    }

    /**
     * Get a greeting message
     */
    suspend fun getGreeting(): String {
        val timeOfDay = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Hello"
        }
        
        return "$timeOfDay! I'm your personal health assistant. I can hear you clearly and I'm here to help with your health questions, medications, or anything else you need. Please speak naturally - I'm listening!"
    }

    /**
     * Clean up resources
     */
    fun destroy() {
        scope.cancel()
        stopAudioInput()
        stopAudioOutput()
        disconnectWebSocket()
        Log.d(TAG, "GeminiLiveStreamingService destroyed")
    }
}