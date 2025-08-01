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

package com.favdevs.homcareassist.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

/**
 * Voice Permission Helper for elderly-friendly permission requests
 * Provides clear explanations and easy-to-understand permission dialogs
 */
object VoicePermissionHelper {

    /**
     * Check if voice recording permission is granted
     */
    fun hasVoicePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Check if all voice-related permissions are granted
     */
    fun hasAllVoicePermissions(context: Context): Boolean {
        val permissions = listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.INTERNET,
            Manifest.permission.ACCESS_NETWORK_STATE
        )

        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Get required permissions that are not yet granted
     */
    fun getMissingPermissions(context: Context): List<String> {
        val requiredPermissions = listOf(
            Manifest.permission.RECORD_AUDIO
        )

        return requiredPermissions.filter { permission ->
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) != PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Get user-friendly explanation for each permission
     */
    fun getPermissionExplanation(permission: String): String {
        return when (permission) {
            Manifest.permission.RECORD_AUDIO ->
                "This allows you to talk to your health assistant using your voice. " +
                        "Your voice will be processed securely to help with medications, smart home control, and health questions."

            else -> "This permission helps the app work properly for your health and safety."
        }
    }

    /**
     * Get elderly-friendly permission title
     */
    fun getPermissionTitle(permission: String): String {
        return when (permission) {
            Manifest.permission.RECORD_AUDIO -> "Voice Assistant Permission"
            else -> "App Permission"
        }
    }
}

/**
 * Composable for handling voice permissions with elderly-friendly UI
 */
@Composable
fun VoicePermissionHandler(
    onPermissionGranted: () -> Unit,
    onPermissionDenied: () -> Unit = {}
) {
    val context = LocalContext.current
    var showRationale by remember { mutableStateOf(false) }
    var showPermissionDeniedDialog by remember { mutableStateOf(false) }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            onPermissionGranted()
        } else {
            showPermissionDeniedDialog = true
        }
    }

    // Check permissions on composition
    LaunchedEffect(Unit) {
        when {
            VoicePermissionHelper.hasVoicePermission(context) -> {
                onPermissionGranted()
            }

            (context as? Activity)?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) == true -> {
                showRationale = true
            }

            else -> {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Show rationale dialog
    if (showRationale) {
        VoicePermissionRationaleDialog(
            onConfirm = {
                showRationale = false
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = {
                showRationale = false
                onPermissionDenied()
            }
        )
    }

    // Show permission denied dialog
    if (showPermissionDeniedDialog) {
        VoicePermissionDeniedDialog(
            onRetry = {
                showPermissionDeniedDialog = false
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = {
                showPermissionDeniedDialog = false
                onPermissionDenied()
            }
        )
    }
}

/**
 * Elderly-friendly rationale dialog explaining why voice permission is needed
 */
@Composable
private fun VoicePermissionRationaleDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "🎤 Voice Assistant Help",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = "To help you with your health and home, I need permission to listen to your voice.\n\n" +
                        "This lets you:\n" +
                        "• Ask about your medications\n" +
                        "• Control your smart home devices\n" +
                        "• Get health guidance\n" +
                        "• Call for help in emergencies\n\n" +
                        "Your voice is processed securely and privately.",
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm
            ) {
                Text(
                    text = "Allow Voice",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text = "Not Now",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
            }
        }
    )
}

/**
 * Dialog shown when voice permission is denied
 */
@Composable
private fun VoicePermissionDeniedDialog(
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "🎤 Voice Permission Needed",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = "Without voice permission, you won't be able to:\n\n" +
                        "• Talk to your health assistant\n" +
                        "• Use voice commands for your smart home\n" +
                        "• Get voice-guided help\n\n" +
                        "You can still use the app with touch, but voice features will be disabled.\n\n" +
                        "To enable voice features later, go to Settings > Apps > HomeCare Assist > Permissions.",
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            TextButton(
                onClick = onRetry
            ) {
                Text(
                    text = "Try Again",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text = "Continue Without Voice",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
            }
        }
    )
}

/**
 * Composable button for requesting voice permissions
 */
@Composable
fun VoicePermissionButton(
    onPermissionGranted: () -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    val context = LocalContext.current
    var showHandler by remember { mutableStateOf(false) }

    androidx.compose.material3.Button(
        onClick = {
            if (VoicePermissionHelper.hasVoicePermission(context)) {
                onPermissionGranted()
            } else {
                showHandler = true
            }
        },
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Default.Mic,
            contentDescription = "Enable Voice"
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Enable Voice Assistant")
    }

    if (showHandler) {
        VoicePermissionHandler(
            onPermissionGranted = {
                showHandler = false
                onPermissionGranted()
            },
            onPermissionDenied = {
                showHandler = false
            }
        )
    }
}