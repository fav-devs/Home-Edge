package com.favdevs.homcareassist.view.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.favdevs.homcareassist.auth.GoogleHomeAuthManager
import com.favdevs.homcareassist.auth.GoogleHomeAuthResult
import com.favdevs.homcareassist.auth.GoogleHomeAuthState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Google Home authentication screen for elderly users
 * Large buttons, clear text, and simple flow
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleHomeAuthScreen(
    authManager: GoogleHomeAuthManager,
    onAuthSuccess: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Collect authentication state
    val authState by authManager.authState.collectAsStateWithLifecycle()
    val connectionInfo by remember {
        derivedStateOf { authManager.getConnectionInfo() }
    }

    var showError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    // Initialize auth manager on first composition
    LaunchedEffect(Unit) {
        authManager.initialize()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        // Google Home Icon
        Icon(
            imageVector = Icons.Default.Home,
            contentDescription = "Google Home",
            modifier = Modifier.size(80.dp),
            tint = if (authState == GoogleHomeAuthState.AUTHENTICATED) Color(0xFF4285F4) else Color.Gray
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Title
        Text(
            text = "Google Home Connection",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Status Message
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (authState == GoogleHomeAuthState.AUTHENTICATED)
                    Color(0xFFE8F5E8) else Color(0xFFFFF3E0)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = connectionInfo.statusMessage,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (authState == GoogleHomeAuthState.AUTHENTICATED) {
                    Spacer(modifier = Modifier.height(12.dp))

                    connectionInfo.userEmail?.let { email ->
                        Text(
                            text = "Account: $email",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }

                    if (connectionInfo.deviceCount > 0) {
                        Text(
                            text = "${connectionInfo.deviceCount} devices available",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }

                    if (connectionInfo.lastSyncTime > 0) {
                        val formatter = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
                        Text(
                            text = "Last sync: ${formatter.format(Date(connectionInfo.lastSyncTime))}",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Action Button
        when (authState) {
            GoogleHomeAuthState.NOT_INITIALIZED,
            GoogleHomeAuthState.AUTHENTICATING -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = Color(0xFF4285F4)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Initializing...",
                    fontSize = 16.sp,
                    color = Color.Gray
                )
            }

            GoogleHomeAuthState.INITIALIZED,
            GoogleHomeAuthState.NOT_AUTHENTICATED -> {
                Button(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            showError = null

                            when (val result = authManager.signIn()) {
                                is GoogleHomeAuthResult.Success -> {
                                    onAuthSuccess()
                                }

                                is GoogleHomeAuthResult.PermissionFlowStarted -> {
                                    // Permission flow started, wait for result
                                }

                                is GoogleHomeAuthResult.Error -> {
                                    showError = result.message
                                }
                            }
                            isLoading = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4285F4)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = "Connect to Google Home",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            GoogleHomeAuthState.AUTHENTICATED -> {
                // Connected - show management options
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = { onAuthSuccess() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF34A853)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Manage Smart Home",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                authManager.signOut()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Disconnect",
                            fontSize = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = {
                            scope.launch {
                                authManager.refreshStatus()
                            }
                        }
                    ) {
                        Text(
                            text = "Refresh Status",
                            fontSize = 14.sp
                        )
                    }
                }
            }

            GoogleHomeAuthState.ERROR -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        modifier = Modifier.size(48.dp),
                        tint = Color(0xFFEA4335)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Connection Error",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFEA4335)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            authManager.initialize()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4285F4)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Try Again",
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        // Error Message
        showError?.let { error ->
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFEBEE)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = error,
                    modifier = Modifier.padding(16.dp),
                    fontSize = 14.sp,
                    color = Color(0xFFEA4335),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Help Text
        Text(
            text = "Connect to Google Home to control your smart devices with voice commands and automated routines.",
            fontSize = 14.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}
