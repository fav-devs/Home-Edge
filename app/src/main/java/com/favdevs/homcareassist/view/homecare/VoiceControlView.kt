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

package com.favdevs.homcareassist.view.homecare

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.favdevs.homcareassist.service.ConversationState
import com.favdevs.homcareassist.utils.VoicePermissionHandler
import com.favdevs.homcareassist.viewmodel.homecare.VoiceControlViewModel

/**
 * Voice Control View with Gemini 2.0 Live integration
 * Elderly-friendly voice interface with large visual feedback
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceControlView(
    voiceViewModel: VoiceControlViewModel,
    onBackClick: () -> Unit = {}
) {
    val conversationState by voiceViewModel.conversationState.collectAsState()
    val currentResponse by voiceViewModel.currentResponse.collectAsState()
    val isProcessing by voiceViewModel.isProcessing.collectAsState()
    val hasPermissions by voiceViewModel.hasPermissions.collectAsState()

    // Handle permissions first
    if (!hasPermissions) {
        VoicePermissionHandler(
            onPermissionGranted = {
                voiceViewModel.requestPermissions()
            }
        )
    }

    // Animation for voice button
    val scale by animateFloatAsState(
        targetValue = if (conversationState == ConversationState.LISTENING) 1.2f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_button_scale"
    )

    // Animation for processing indicator
    val rotationAngle by animateFloatAsState(
        targetValue = if (isProcessing) 360f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "processing_rotation"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Assistant",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Talk naturally about your health",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }

                // Status indicator
                StatusIndicator(conversationState = conversationState)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Main voice interface
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // Voice response display
            if (currentResponse.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = "Assistant Response",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = currentResponse,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.2f
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }

            // Large voice button
            Box(
                contentAlignment = Alignment.Center
            ) {
                // Outer ring animation
                if (conversationState == ConversationState.LISTENING) {
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .scale(scale)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                CircleShape
                            )
                    )
                }

                // Main voice button
                FloatingActionButton(
                    onClick = {
                        when (conversationState) {
                            ConversationState.IDLE -> {
                                if (hasPermissions) {
                                    voiceViewModel.startConversation()
                                } else {
                                    voiceViewModel.requestPermissions()
                                }
                            }

                            ConversationState.LISTENING -> voiceViewModel.stopConversation()
                            else -> {} // Do nothing during processing
                        }
                    },
                    modifier = Modifier
                        .size(120.dp)
                        .scale(if (conversationState == ConversationState.LISTENING) 1.1f else 1.0f),
                    containerColor = when (conversationState) {
                        ConversationState.LISTENING -> MaterialTheme.colorScheme.error
                        ConversationState.PROCESSING -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    },
                    contentColor = Color.White
                ) {
                    when (conversationState) {
                        ConversationState.LISTENING -> {
                            Icon(
                                Icons.Default.Stop,
                                contentDescription = "Stop listening",
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        ConversationState.PROCESSING -> {
                            Icon(
                                Icons.Default.Psychology,
                                contentDescription = "Processing",
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer { rotationZ = rotationAngle }
                            )
                        }

                        else -> {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = "Start talking",
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Voice button instructions
            Text(
                text = when (conversationState) {
                    ConversationState.IDLE -> if (hasPermissions) "Tap to start talking" else "Tap to enable microphone"
                    ConversationState.LISTENING -> "I'm listening... Tap to stop"
                    ConversationState.PROCESSING -> "Processing your request..."
                    ConversationState.RESPONDING -> "Speaking response..."
                    ConversationState.ERROR -> "Something went wrong. Tap to try again"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Additional status text
            Text(
                text = when (conversationState) {
                    ConversationState.IDLE -> "Say things like 'Did I take my medication?' or 'Turn on the lights'"
                    ConversationState.LISTENING -> "Speak clearly and naturally"
                    ConversationState.PROCESSING -> "Understanding your request..."
                    else -> ""
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        // Quick action suggestions
        if (conversationState == ConversationState.IDLE) {
            QuickActionSuggestions(
                onSuggestionClick = { suggestion ->
                    voiceViewModel.processSuggestion(suggestion)
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun StatusIndicator(conversationState: ConversationState) {
    val color = when (conversationState) {
        ConversationState.IDLE -> MaterialTheme.colorScheme.outline
        ConversationState.LISTENING -> MaterialTheme.colorScheme.error
        ConversationState.PROCESSING -> MaterialTheme.colorScheme.tertiary
        ConversationState.RESPONDING -> MaterialTheme.colorScheme.primary
        ConversationState.ERROR -> MaterialTheme.colorScheme.error
    }

    val icon = when (conversationState) {
        ConversationState.IDLE -> Icons.Default.MicOff
        ConversationState.LISTENING -> Icons.Default.Mic
        ConversationState.PROCESSING -> Icons.Default.Psychology
        ConversationState.RESPONDING -> Icons.Default.RecordVoiceOver
        ConversationState.ERROR -> Icons.Default.Error
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.2f)
        ),
        shape = CircleShape
    ) {
        Icon(
            icon,
            contentDescription = "Status",
            tint = color,
            modifier = Modifier
                .padding(8.dp)
                .size(24.dp)
        )
    }
}

@Composable
private fun QuickActionSuggestions(
    onSuggestionClick: (String) -> Unit
) {
    val suggestions = listOf(
        "Did I take my medication today?",
        "Turn on the bedroom lights",
        "Start my morning routine",
        "Activate bedtime scene",
        "How am I doing with my health goals?",
        "I need help with something"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Try saying:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        )

        suggestions.chunked(2).forEach { rowSuggestions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowSuggestions.forEach { suggestion ->
                    SuggestionChip(
                        onClick = { onSuggestionClick(suggestion) },
                        label = {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp)
                    )
                }

                // Fill remaining space if odd number of suggestions
                if (rowSuggestions.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}