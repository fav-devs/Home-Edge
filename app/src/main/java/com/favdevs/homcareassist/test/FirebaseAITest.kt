package com.favdevs.homcareassist.test

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.favdevs.homcareassist.service.SimpleFirebaseGeminiService
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirebaseAITestScreen(context: Context) {
    var userInput by remember { mutableStateOf("") }
    var chatHistory by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val geminiService = remember { 
        val firebaseRepository = com.favdevs.homcareassist.data.firebase.FirebaseRepository(
            com.google.firebase.firestore.FirebaseFirestore.getInstance(),
            com.google.firebase.auth.FirebaseAuth.getInstance()
        )
        val firebaseManager = com.favdevs.homcareassist.data.firebase.FirebaseManager(context, firebaseRepository)
        val authService = com.favdevs.homcareassist.auth.AuthenticationService(firebaseManager)
        val database = com.favdevs.homcareassist.data.database.HomeCareDatabase.getDatabase(context)
        SimpleFirebaseGeminiService(context, null, authService, database, firebaseManager)
    }
    val scope = rememberCoroutineScope()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "🧪 Firebase AI Test",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // Chat history
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (chatHistory.isEmpty()) {
                    Text(
                        text = "No messages yet. Try asking about health or medications!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                chatHistory.forEach { (user, ai) ->
                    // User message
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "You: $user",
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    
                    // AI response
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = "AI: $ai",
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                
                if (isLoading) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI is thinking...")
                        }
                    }
                }
            }
        }
        
        // Error message
        errorMessage?.let { error ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = "Error: $error",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        
        // Input area
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = userInput,
                onValueChange = { userInput = it },
                placeholder = { Text("Ask about health, medications, or wellness...") },
                modifier = Modifier.weight(1f),
                enabled = !isLoading
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Button(
                onClick = {
                    if (userInput.isNotBlank() && !isLoading) {
                        val message = userInput
                        userInput = ""
                        isLoading = true
                        errorMessage = null
                        
                        scope.launch {
                            try {
                                Log.d("FirebaseAITest", "Sending message: $message")
                                
                                geminiService.sendMessage(message).collect { response ->
                                    Log.d("FirebaseAITest", "Received response: $response")
                                    chatHistory = chatHistory + (message to response)
                                    isLoading = false
                                }
                            } catch (e: Exception) {
                                Log.e("FirebaseAITest", "Error testing Firebase AI", e)
                                errorMessage = "Failed to get AI response: ${e.message}"
                                isLoading = false
                            }
                        }
                    }
                },
                enabled = userInput.isNotBlank() && !isLoading
            ) {
                Text("Send")
            }
        }
        
        // Quick test buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    userInput = "Hello, can you help me with my medications?"
                },
                modifier = Modifier.weight(1f),
                enabled = !isLoading
            ) {
                Text("Test 1")
            }
            
            Button(
                onClick = {
                    userInput = "What are some gentle exercises for seniors?"
                },
                modifier = Modifier.weight(1f),
                enabled = !isLoading
            ) {
                Text("Test 2")
            }
            
            Button(
                onClick = {
                    chatHistory = emptyList()
                    errorMessage = null
                    geminiService.clearConversation()
                },
                modifier = Modifier.weight(1f),
                enabled = !isLoading
            ) {
                Text("Clear")
            }
        }
    }
}