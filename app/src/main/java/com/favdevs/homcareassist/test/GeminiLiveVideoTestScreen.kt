package com.favdevs.homcareassist.test

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.favdevs.homcareassist.service.ConnectionStatus
import com.favdevs.homcareassist.service.ConversationState
import com.favdevs.homcareassist.service.GeminiLiveVideoService
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeminiLiveVideoTestScreen(context: Context) {
    var aiResponses by remember { mutableStateOf(listOf<String>()) }
    var hasPermissions by remember { mutableStateOf(false) }
    var textureView by remember { mutableStateOf<TextureView?>(null) }
    var cameraDevice by remember { mutableStateOf<CameraDevice?>(null) }
    var cameraSession by remember { mutableStateOf<CameraCaptureSession?>(null) }
    
    val videoService = remember { GeminiLiveVideoService(context) }
    val scope = rememberCoroutineScope()
    
    // Collect state from service
    val connectionStatus by videoService.connectionStatus.collectAsState()
    val conversationState by videoService.conversationState.collectAsState()
    val isProcessing by videoService.isProcessing.collectAsState()
    val isVideoActive by videoService.videoActive.collectAsState()
    
    // Collect AI responses
    LaunchedEffect(videoService) {
        videoService.aiResponse.collect { response ->
            aiResponses = aiResponses + response
        }
    }
    
    // Check permissions
    LaunchedEffect(Unit) {
        hasPermissions = videoService.hasPermissions()
    }
    
    // Permission launcher for both camera and audio
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermissions = permissions[Manifest.permission.CAMERA] == true && 
                        permissions[Manifest.permission.RECORD_AUDIO] == true
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = "🎥🎙️ Gemini Live Video + Audio Test",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // Video Preview Section
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (hasPermissions && isVideoActive) {
                    // Camera preview
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                textureView = this
                                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                                        startCameraPreview(ctx, surface)
                                    }
                                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
                                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                        stopCameraPreview()
                                        return true
                                    }
                                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (!hasPermissions) "Camera permission required" else "Camera inactive",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Status indicators
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when (connectionStatus) {
                    ConnectionStatus.CONNECTED -> Color.Green.copy(alpha = 0.1f)
                    ConnectionStatus.CONNECTING -> Color.Yellow.copy(alpha = 0.1f)
                    ConnectionStatus.ERROR -> Color.Red.copy(alpha = 0.1f)
                    ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.surfaceVariant
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Connection Status
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (connectionStatus) {
                            ConnectionStatus.CONNECTED -> Icons.Default.CheckCircle
                            ConnectionStatus.CONNECTING -> Icons.Default.Refresh
                            ConnectionStatus.ERROR -> Icons.Default.Error
                            ConnectionStatus.DISCONNECTED -> Icons.Default.Cancel
                        },
                        contentDescription = null,
                        tint = when (connectionStatus) {
                            ConnectionStatus.CONNECTED -> Color.Green
                            ConnectionStatus.CONNECTING -> Color.Yellow
                            ConnectionStatus.ERROR -> Color.Red
                            ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connection: $connectionStatus")
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Conversation State
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (conversationState) {
                            ConversationState.LISTENING -> Icons.Default.Mic
                            ConversationState.PROCESSING -> Icons.Default.Psychology
                            ConversationState.RESPONDING -> Icons.Default.VolumeUp
                            else -> Icons.Default.VoiceChat
                        },
                        contentDescription = null,
                        tint = when (conversationState) {
                            ConversationState.LISTENING -> Color.Green
                            ConversationState.PROCESSING -> Color.Blue
                            ConversationState.RESPONDING -> Color.Magenta
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("State: $conversationState")
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Video Status
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isVideoActive) Icons.Default.Videocam else Icons.Default.VideocamOff,
                        contentDescription = null,
                        tint = if (isVideoActive) Color.Green else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Video: ${if (isVideoActive) "Active" else "Inactive"}")
                }
                
                if (!videoService.isConfigured()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "⚠️ API Key not configured. Please add GEMINI_API_KEY to local.properties",
                        color = Color.Red,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // AI Responses
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "AI Video Responses:",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                if (aiResponses.isEmpty()) {
                    Text(
                        text = "No responses yet. Start a video conversation!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        aiResponses.forEachIndexed { index, response ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            ) {
                                Text(
                                    text = "${index + 1}. $response",
                                    modifier = Modifier.padding(12.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Control buttons
        if (!hasPermissions) {
            Button(
                onClick = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.RECORD_AUDIO
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Security, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Grant Camera & Audio Permissions")
            }
        } else {
            // Connection controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            if (connectionStatus == ConnectionStatus.DISCONNECTED) {
                                videoService.startLiveConversation()
                            } else {
                                videoService.stopLiveConversation()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = connectionStatus != ConnectionStatus.CONNECTING
                ) {
                    Icon(
                        imageVector = if (connectionStatus == ConnectionStatus.CONNECTED) 
                            Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (connectionStatus == ConnectionStatus.CONNECTED) "Disconnect" else "Connect"
                    )
                }
                
                Button(
                    onClick = {
                        scope.launch {
                            if (isVideoActive) {
                                videoService.stopVideoCapture()
                            } else {
                                videoService.startVideoCapture()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = connectionStatus == ConnectionStatus.CONNECTED
                ) {
                    Icon(
                        imageVector = if (isVideoActive) Icons.Default.VideocamOff else Icons.Default.Videocam,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isVideoActive) "Stop Video" else "Start Video")
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Voice controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            if (conversationState == ConversationState.LISTENING) {
                                videoService.stopVoiceInput()
                            } else {
                                videoService.startVoiceInput()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = connectionStatus == ConnectionStatus.CONNECTED &&
                            conversationState != ConversationState.RESPONDING
                ) {
                    Icon(
                        imageVector = if (conversationState == ConversationState.LISTENING) 
                            Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (conversationState == ConversationState.LISTENING) "Stop Talk" else "Start Talk"
                    )
                }
                
                Button(
                    onClick = {
                        aiResponses = emptyList()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary
                    )
                ) {
                    Text("Clear Log", style = MaterialTheme.typography.bodySmall)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Quick action
            Button(
                onClick = {
                    scope.launch {
                        if (connectionStatus == ConnectionStatus.DISCONNECTED) {
                            videoService.startLiveConversation()
                            kotlinx.coroutines.delay(2000) // Wait for connection
                        }
                        if (connectionStatus == ConnectionStatus.CONNECTED) {
                            if (!isVideoActive) {
                                videoService.startVideoCapture()
                                kotlinx.coroutines.delay(1000)
                            }
                            videoService.startVoiceInput()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Quick Start Video + Audio")
            }
        }
        
        // Instructions
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text(
                text = """
                Video + Audio Instructions:
                1. Grant camera and microphone permissions
                2. Click "Connect" to establish WebSocket connection
                3. Click "Start Video" to enable camera
                4. Click "Start Talk" to begin voice input
                5. The AI can see and hear you simultaneously
                6. Perfect for health consultations and exercise guidance
                
                Try saying: "Can you see me? I'd like to check my posture."
                """.trimIndent(),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
    
    // Cleanup when composable is disposed
    DisposableEffect(videoService) {
        onDispose {
            videoService.destroy()
        }
    }
}

private fun startCameraPreview(context: Context, surface: SurfaceTexture) {
    // Camera preview implementation would go here
    // This is a simplified version - full implementation would mirror the service
}

private fun stopCameraPreview() {
    // Camera cleanup implementation
}