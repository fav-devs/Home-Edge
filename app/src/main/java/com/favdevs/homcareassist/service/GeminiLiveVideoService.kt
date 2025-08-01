package com.favdevs.homcareassist.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Handler
import android.os.HandlerThread
import android.util.Base64
import android.util.Log
import android.util.Size
import android.view.Surface
import androidx.core.content.ContextCompat
import com.favdevs.homcareassist.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*
import org.java_websocket.client.WebSocketClient
import org.java_websocket.drafts.Draft_6455
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.*

/**
 * Gemini Live Video Service for elderly health assistance
 * Combines video, audio, and real-time AI interaction
 * Uses WebSocket connection to Gemini 2.0 Live API with video input
 */
class GeminiLiveVideoService(
    private val context: Context
) {
    companion object {
        private const val TAG = "GeminiLiveVideo"
        private const val MODEL = "models/gemini-2.0-flash-exp"
        private const val HOST = "generativelanguage.googleapis.com"
        
        // Audio configuration
        private const val AUDIO_SAMPLE_RATE = 24000
        private const val AUDIO_CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_ENCODING = AudioFormat.ENCODING_PCM_16BIT
        
        // Video configuration
        private const val MAX_IMAGE_DIMENSION = 1024
        private const val JPEG_QUALITY = 70
        private const val IMAGE_SEND_INTERVAL = 3000L // 3 seconds
    }
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val apiKey = BuildConfig.GEMINI_API_KEY
    private val websocketUrl = "wss://$HOST/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContent?key=$apiKey"
    
    // WebSocket connection
    private var webSocket: WebSocketClient? = null
    private var isConnected = false
    
    // Audio components
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var isRecording = false
    private var isPlaying = false
    private var recordingJob: Job? = null
    private val pcmData = mutableListOf<Short>()
    private val audioQueue = mutableListOf<ByteArray>()
    
    // Camera components
    private var cameraDevice: CameraDevice? = null
    private var cameraCaptureSession: CameraCaptureSession? = null
    private var captureRequestBuilder: CaptureRequest.Builder? = null
    private var imageReader: ImageReader? = null
    private val cameraThread = HandlerThread("CameraThread").apply { start() }
    private val cameraHandler = Handler(cameraThread.looper)
    private lateinit var cameraId: String
    private lateinit var previewSize: Size
    private var lastImageSendTime: Long = 0
    private var isCameraActive = false
    
    // State flows for UI
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()
    
    private val _conversationState = MutableStateFlow(ConversationState.IDLE)
    val conversationState: StateFlow<ConversationState> = _conversationState.asStateFlow()
    
    private val _aiResponse = MutableSharedFlow<String>()
    val aiResponse: SharedFlow<String> = _aiResponse.asSharedFlow()
    
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()
    
    private val _videoActive = MutableStateFlow(false)
    val videoActive: StateFlow<Boolean> = _videoActive.asStateFlow()

    /**
     * Start live conversation with video and audio
     */
    suspend fun startLiveConversation(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (isConnected) {
                return@withContext Result.failure(IllegalStateException("Already connected"))
            }
            
            Log.d(TAG, "Starting Gemini Live video conversation")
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
            Log.d(TAG, "Stopping Gemini Live video conversation")
            
            stopAudioInput()
            stopVideoCapture()
            stopAudioOutput()
            disconnectWebSocket()
            
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            _conversationState.value = ConversationState.IDLE
            _videoActive.value = false
            
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping conversation", e)
        }
    }

    /**
     * Start video capture
     */
    suspend fun startVideoCapture(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!hasPermissions()) {
                return@withContext Result.failure(SecurityException("Camera permission required"))
            }
            
            if (!isConnected) {
                return@withContext Result.failure(IllegalStateException("Not connected to Live API"))
            }
            
            openCamera()
            _videoActive.value = true
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting video capture", e)
            Result.failure(e)
        }
    }

    /**
     * Stop video capture
     */
    suspend fun stopVideoCapture() = withContext(Dispatchers.IO) {
        closeCamera()
        _videoActive.value = false
        Log.d(TAG, "Video capture stopped")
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
        }
    }

    /**
     * Check if all required permissions are granted
     */
    fun hasPermissions(): Boolean {
        val cameraPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        
        val audioPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        
        return cameraPermission && audioPermission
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
                Log.d(TAG, "Received message: $message")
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
     * Send initial setup message with video and audio capabilities
     */
    private fun sendInitialSetupMessage() {
        Log.d(TAG, "Sending initial setup message with video support")
        
        val setupMessage = JSONObject().apply {
            put("setup", JSONObject().apply {
                put("model", MODEL)
                put("generation_config", JSONObject().apply {
                    val responseModalities = JSONArray().apply {
                        put("AUDIO")  // Enable audio responses
                        put("TEXT")   // Also enable text for logging
                    }
                    put("response_modalities", responseModalities)
                })
                put("system_instruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", getVideoHealthSystemInstructions())
                        })
                    })
                })
            })
        }
        
        Log.d(TAG, "Setup message: $setupMessage")
        webSocket?.send(setupMessage.toString())
    }

    /**
     * Get system instructions optimized for video health assistance
     */
    private fun getVideoHealthSystemInstructions(): String {
        return """
        You are a caring, patient health assistant specifically designed for elderly users (65+ years old) having video conversations.
        
        Your video + voice communication capabilities:
        - You can see the user through their camera and hear their voice
        - You can analyze their physical appearance, posture, and environment
        - Speak slowly, clearly, and patiently with a warm, caring tone
        - Use simple, everyday language - avoid medical jargon
        - Be encouraging, supportive, and understanding
        
        Your video health assistance capabilities:
        - Observe their physical condition, posture, and mobility
        - Check if they appear to be taking medications correctly
        - Notice any visible health concerns or changes
        - Guide through exercises by watching their form
        - Assess their living environment for safety
        - Monitor their general well-being visually
        
        Video conversation guidelines:
        - Always acknowledge what you can see: "I can see you're sitting comfortably"
        - Comment positively on their appearance: "You're looking well today"
        - If you notice concerning signs, ask gently: "I noticed you seem a bit tired, how are you feeling?"
        - For exercises, provide real-time feedback: "Great posture! Now lift your arm a bit higher"
        - Be observant but not intrusive - focus on health and safety
        
        Important safety guidelines:
        - If you see signs of distress, falls, or medical emergency, prioritize immediate help
        - For serious visual health concerns, recommend contacting their doctor
        - Be patient with technology - many elderly users are new to video calls
        - If video quality is poor, acknowledge it and focus on voice interaction
        
        Remember you're having a live video conversation, so:
        - Reference what you see naturally in conversation
        - Combine visual observations with voice responses
        - Be warm and personal - video makes the interaction more intimate
        - Help them feel comfortable being on camera
        
        You are their trusted health companion who can both see and hear them, providing comprehensive elderly care assistance.
        """.trimIndent()
    }

    /**
     * Open camera for video capture
     */
    private fun openCamera() {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            cameraId = cameraManager.cameraIdList[0]
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return
            previewSize = map.getOutputSizes(SurfaceTexture::class.java)[0]

            imageReader = ImageReader.newInstance(
                MAX_IMAGE_DIMENSION, MAX_IMAGE_DIMENSION,
                ImageFormat.JPEG, 2
            ).apply {
                setOnImageAvailableListener(imageAvailableListener, cameraHandler)
            }

            cameraManager.openCamera(cameraId, cameraStateCallback, cameraHandler)

        } catch (e: CameraAccessException) {
            Log.e(TAG, "Error opening camera", e)
        } catch (e: SecurityException) {
            Log.e(TAG, "Camera permission required", e)
        }
    }

    private val cameraStateCallback = object : CameraDevice.StateCallback() {
        override fun onOpened(camera: CameraDevice) {
            cameraDevice = camera
            createCameraSession()
        }

        override fun onDisconnected(camera: CameraDevice) {
            cameraDevice?.close()
            cameraDevice = null
        }

        override fun onError(camera: CameraDevice, error: Int) {
            cameraDevice?.close()
            cameraDevice = null
            Log.e(TAG, "Camera error: $error")
        }
    }

    private fun createCameraSession() {
        try {
            val surfaces = listOf(imageReader!!.surface)
            
            captureRequestBuilder = cameraDevice?.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)?.apply {
                addTarget(imageReader!!.surface)
            }

            cameraDevice?.createCaptureSession(
                surfaces,
                cameraCaptureSessionCallback, cameraHandler
            )

        } catch (e: CameraAccessException) {
            Log.e(TAG, "Error creating camera session", e)
        }
    }

    private val cameraCaptureSessionCallback = object : CameraCaptureSession.StateCallback() {
        override fun onConfigured(session: CameraCaptureSession) {
            cameraCaptureSession = session
            startImageCapture()
        }

        override fun onConfigureFailed(session: CameraCaptureSession) {
            Log.e(TAG, "Camera session configuration failed")
        }
    }

    private fun startImageCapture() {
        if (cameraDevice == null) return

        captureRequestBuilder?.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
        try {
            cameraCaptureSession?.setRepeatingRequest(
                captureRequestBuilder?.build()!!,
                null, cameraHandler
            )
        } catch (e: CameraAccessException) {
            Log.e(TAG, "Error starting image capture", e)
        }
    }

    private val imageAvailableListener = ImageReader.OnImageAvailableListener { reader ->
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastImageSendTime >= IMAGE_SEND_INTERVAL) {
            val image = reader.acquireLatestImage() ?: return@OnImageAvailableListener
            val buffer = image.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)
            image.close()

            scope.launch(Dispatchers.IO) {
                processAndSendImage(bytes)
            }
            lastImageSendTime = currentTime
            Log.d(TAG, "Image captured and sent")

        } else {
            val image = reader.acquireLatestImage()?.close() // Release the image
        }
    }

    private suspend fun processAndSendImage(imageBytes: ByteArray) {
        val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

        // Resize if necessary
        val scaledBitmap = scaleBitmap(bitmap, MAX_IMAGE_DIMENSION)

        // Compress with quality
        val byteArrayOutputStream = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, byteArrayOutputStream)

        // Create Base64 string
        val b64Image = Base64.encodeToString(byteArrayOutputStream.toByteArray(), Base64.DEFAULT or Base64.NO_WRAP)

        // Send to WebSocket
        sendMediaChunk(b64Image, "image/jpeg")

        // Clean up
        scaledBitmap.recycle()
        byteArrayOutputStream.close()
    }

    private fun scaleBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        if (width <= maxDimension && height <= maxDimension) {
            return bitmap
        }

        val newWidth: Int
        val newHeight: Int

        if (width > height) {
            val ratio = width.toFloat() / maxDimension
            newWidth = maxDimension
            newHeight = (height / ratio).toInt()
        } else {
            val ratio = height.toFloat() / maxDimension
            newHeight = maxDimension
            newWidth = (width / ratio).toInt()
        }

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /**
     * Close camera
     */
    private fun closeCamera() {
        cameraCaptureSession?.close()
        cameraCaptureSession = null
        cameraDevice?.close()
        cameraDevice = null
        imageReader?.close()
        imageReader = null
        isCameraActive = false
    }

    /**
     * Send media chunk (audio or video) to Gemini Live API
     */
    private fun sendMediaChunk(b64Data: String, mimeType: String) {
        if (!isConnected) return

        val message = buildJsonObject {
            put("realtime_input", buildJsonObject {
                put("media_chunks", buildJsonArray {
                    add(buildJsonObject {
                        put("mime_type", mimeType)
                        put("data", b64Data)
                    })
                })
            })
        }

        val jsonString = message.toString()
        webSocket?.send(jsonString)
    }

    /**
     * Process received message from Gemini
     */
    private fun receiveMessage(message: String) {
        try {
            val messageData = JSONObject(message)
            
            if (messageData.has("serverContent")) {
                val serverContent = messageData.getJSONObject("serverContent")
                if (serverContent.has("modelTurn")) {
                    val modelTurn = serverContent.getJSONObject("modelTurn")
                    if (modelTurn.has("parts")) {
                        val parts = modelTurn.getJSONArray("parts")
                        for (i in 0 until parts.length()) {
                            val part = parts.getJSONObject(i)
                            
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
                                    queueAudioForPlayback(audioData)
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing received message", e)
        }
    }

    /**
     * Start audio input (microphone)
     */
    private fun startAudioInput() {
        if (isRecording) return
        
        try {
            val bufferSize = AudioRecord.getMinBufferSize(
                AUDIO_SAMPLE_RATE,
                AUDIO_CHANNEL_CONFIG,
                AUDIO_ENCODING
            )
            
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                AUDIO_SAMPLE_RATE,
                AUDIO_CHANNEL_CONFIG,
                AUDIO_ENCODING,
                bufferSize
            )
            
            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord initialization failed")
                return
            }
            
            audioRecord?.startRecording()
            isRecording = true
            
            Log.d(TAG, "Started audio recording")
            
            recordingJob = scope.launch {
                val buffer = ShortArray(bufferSize)
                while (isRecording) {
                    val readSize = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (readSize > 0) {
                        pcmData.addAll(buffer.take(readSize).toList())
                        if (pcmData.size >= readSize) {
                            sendAudioChunk()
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
        isRecording = false
        recordingJob?.cancel()
        
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        
        Log.d(TAG, "Stopped audio recording")
    }

    /**
     * Send accumulated audio data as chunk
     */
    private fun sendAudioChunk() {
        if (pcmData.isEmpty()) return
        
        scope.launch {
            val buffer = ByteBuffer.allocate(pcmData.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            pcmData.forEach { value -> buffer.putShort(value) }
            
            val byteArray = buffer.array()
            val base64Audio = Base64.encodeToString(byteArray, Base64.DEFAULT or Base64.NO_WRAP)
            sendMediaChunk(base64Audio, "audio/pcm")
            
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
                
                if (!isPlaying) {
                    playNextAudioChunk()
                }
                
                Log.d(TAG, "Audio chunk queued for playback")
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
            while (true) {
                val chunk = synchronized(audioQueue) {
                    if (audioQueue.isNotEmpty()) audioQueue.removeAt(0) else null
                } ?: break
                
                isPlaying = true
                _conversationState.value = ConversationState.RESPONDING
                playAudio(chunk)
            }
            
            isPlaying = false
            if (isConnected) {
                _conversationState.value = ConversationState.LISTENING
            }
            
            // Check for new chunks that might have arrived
            synchronized(audioQueue) {
                if (audioQueue.isNotEmpty()) {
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
            if (audioTrack == null) {
                audioTrack = AudioTrack(
                    android.media.AudioManager.STREAM_MUSIC,
                    AUDIO_SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AUDIO_ENCODING,
                    AudioTrack.getMinBufferSize(
                        AUDIO_SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AUDIO_ENCODING
                    ),
                    AudioTrack.MODE_STREAM
                )
            }
            
            audioTrack?.write(audioData, 0, audioData.size)
            audioTrack?.play()
            
            // Wait for audio to finish playing
            scope.launch {
                while (audioTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    delay(10)
                }
                audioTrack?.stop()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error playing audio", e)
        }
    }

    /**
     * Stop audio output
     */
    private fun stopAudioOutput() {
        isPlaying = false
        audioTrack?.stop()
        audioTrack?.release()
        audioTrack = null
        
        synchronized(audioQueue) {
            audioQueue.clear()
        }
        
        Log.d(TAG, "Stopped audio output")
    }

    /**
     * Check if service is configured properly
     */
    fun isConfigured(): Boolean {
        return apiKey.isNotEmpty()
    }

    /**
     * Get a greeting message for video chat
     */
    suspend fun getGreeting(): String {
        val timeOfDay = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Hello"
        }
        
        return "$timeOfDay! I can see and hear you clearly. I'm your personal health assistant, ready to help with your health questions, observe your well-being, and guide you through exercises. How are you feeling today?"
    }

    /**
     * Clean up resources
     */
    fun destroy() {
        scope.cancel()
        stopAudioInput()
        // Stop video capture synchronously for cleanup
        closeCamera()
        _videoActive.value = false
        stopAudioOutput()
        disconnectWebSocket()
        cameraThread.quitSafely()
        Log.d(TAG, "GeminiLiveVideoService destroyed")
    }
}