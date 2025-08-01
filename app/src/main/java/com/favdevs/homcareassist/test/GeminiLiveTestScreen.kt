package com.favdevs.homcareassist.test

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.favdevs.homcareassist.service.ConnectionStatus
import com.favdevs.homcareassist.service.ConversationState
import com.favdevs.homcareassist.service.GeminiLiveFirebaseService


import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeminiLiveTestScreen(context: Context) {
    var aiResponses by remember { mutableStateOf(listOf<String>()) }
    var hasAudioPermission by remember { mutableStateOf(false) }
    
    val firebaseService = remember { GeminiLiveFirebaseService(context) }

    val scope = rememberCoroutineScope()
    
    // Collect state from Firebase service
    val connectionStatus by firebaseService.connectionStatus.collectAsState()
    val conversationState by firebaseService.conversationState.collectAsState()
    val aiResponse by firebaseService.aiResponse.collectAsState()

    // Collect AI responses
    LaunchedEffect(aiResponse) {
        if (aiResponse.isNotEmpty()) {
            aiResponses = aiResponses + aiResponse
        }
    }
    
    // Check audio permission
    LaunchedEffect(Unit) {
        hasAudioPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasAudioPermission = isGranted
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = "🎙️ Gemini Live API Test",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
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
                
                // Firebase AI configuration check removed - handled by Firebase SDK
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
                    text = "AI Responses:",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                if (aiResponses.isEmpty()) {
                    Text(
                        text = "No responses yet. Start a conversation!",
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
        if (!hasAudioPermission) {
            Button(
                onClick = {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Mic, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Grant Audio Permission")
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Connect/Disconnect button (Firebase)
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                if (connectionStatus == ConnectionStatus.DISCONNECTED) {
                                    firebaseService.startLiveConversation()
                                } else {
                                    firebaseService.stopLiveConversation()
                                }
                            } catch (e: Exception) {
                                aiResponses = aiResponses + "💥 Exception: ${e.message}"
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

                // Voice input button (Firebase)
                Button(
                    onClick = {
                        scope.launch {
                            if (conversationState == ConversationState.LISTENING) {
                                firebaseService.stopVoiceInput()
                            } else {
                                firebaseService.startVoiceInput()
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
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Quick test actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                if (connectionStatus == ConnectionStatus.DISCONNECTED) {
                                    firebaseService.startLiveConversation()
                                    kotlinx.coroutines.delay(2000) // Wait for connection
                                    firebaseService.startVoiceInput()
                                } else {
                                    firebaseService.startVoiceInput()
                                }
                            } catch (e: Exception) {
                                aiResponses = aiResponses + "💥 Quick Start Exception: ${e.message}"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text("Quick Start", style = MaterialTheme.typography.bodySmall)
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

            // Test Audio button
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        firebaseService.testAudioPlayback()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.VolumeUp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test Audio Playback (440Hz Tone)")
            }

            // Additional Firebase AI Test Section
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val result = firebaseService.testFirebaseAI()
                                result.onSuccess { response ->
                                    aiResponses = aiResponses + "✅ Firebase AI Test: $response"
                                }.onFailure { error ->
                                    aiResponses = aiResponses + "❌ Firebase AI Test Error: ${error.message}"
                                }
                            } catch (e: Exception) {
                                aiResponses = aiResponses + "💥 Firebase AI Test Exception: ${e.message}"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text("Test Firebase AI", style = MaterialTheme.typography.bodySmall)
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
                    Text("Clear All Logs", style = MaterialTheme.typography.bodySmall)
                }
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
                🔥 Firebase AI Live API Instructions:
                1. Click "Connect" to establish Firebase AI connection
                2. Click "Start Talk" to begin voice input
                3. Speak naturally about health topics
                4. Click "Stop Talk" when finished speaking
                5. Listen to AI's voice response
                6. The AI is trained for elderly health assistance

                Try saying: "Hello, can you help me with my medications?"
                """.trimIndent(),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
    
    // Cleanup when composable is disposed
    DisposableEffect(firebaseService) {
        onDispose {
            firebaseService.cleanup()
        }
    }
}