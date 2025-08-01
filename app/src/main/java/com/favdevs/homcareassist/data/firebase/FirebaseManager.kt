package com.favdevs.homcareassist.data.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase Manager for HomeCare Assist
 * Handles Firebase initialization, authentication, and configuration
 */
@Singleton
class FirebaseManager @Inject constructor(
    private val context: Context,
    private val repository: FirebaseRepository
) {
    
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val messaging: FirebaseMessaging by lazy { FirebaseMessaging.getInstance() }
    
    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: Flow<AuthState> = _authState.asStateFlow()
    
    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: Flow<UserProfile?> = _currentUser.asStateFlow()
    
    init {
        initializeFirebase()
        setupAuthListener()
    }
    
    private fun initializeFirebase() {
        try {
            // Initialize Firebase if not already initialized
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            
            // Configure Firestore settings
            val settings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true) // Enable offline persistence
                .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                .build()
            firestore.firestoreSettings = settings
            
            // Enable Firestore logging in debug mode
            FirebaseFirestore.setLoggingEnabled(true)
            
        } catch (e: Exception) {
            _authState.value = AuthState.Error("Failed to initialize Firebase: ${e.message}")
        }
    }
    
    private fun setupAuthListener() {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                // User is signed in
                _authState.value = AuthState.Authenticated(user.uid)
                // loadUserProfile(user.uid) // We'll implement this later
            } else {
                // User is signed out
                _authState.value = AuthState.NotAuthenticated
                _currentUser.value = null
            }
        }
    }
    
    // Authentication Methods
    suspend fun signInWithGoogle(idToken: String): Result<String> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val userId = result.user?.uid ?: throw Exception("Failed to get user ID")
            
            // Setup FCM token for notifications
            setupFCMToken(userId)
            
            Result.success(userId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun signOut(): Result<Unit> {
        return try {
            auth.signOut()
            _currentUser.value = null
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    fun getCurrentUserIdOrDefault(): String {
        return auth.currentUser?.uid ?: "current_user"
    }

    fun isUserAuthenticated(): Boolean {
        return auth.currentUser != null
    }

    fun getCurrentUserEmail(): String? {
        return auth.currentUser?.email
    }

    fun getCurrentUserDisplayName(): String? {
        return auth.currentUser?.displayName
    }
    
    // Firebase Cloud Messaging
    private suspend fun setupFCMToken(userId: String) {
        try {
            val token = messaging.token.await()
            
            // Save FCM token to user profile for family notifications
            val repository = FirebaseRepository(firestore, auth)
            // We'll implement this when we have the full user profile system
            
        } catch (e: Exception) {
            // Log error but don't fail authentication
        }
    }
    
    // Emergency Features
    suspend fun triggerEmergencyAlert(location: String? = null): Result<Unit> {
        return try {
            val userId = getCurrentUserId() ?: throw Exception("User not authenticated")
            
            // Create emergency health insight
            val repository = FirebaseRepository(firestore, auth)
            val emergencyInsight = HealthInsight(
                userId = userId,
                type = InsightType.EMERGENCY_ALERT,
                title = "Emergency Alert Triggered",
                description = "Emergency assistance requested",
                severity = InsightSeverity.EMERGENCY,
                actionRequired = true,
                dataPoints = mapOf(
                    "location" to (location ?: "Unknown"),
                    "timestamp" to System.currentTimeMillis()
                )
            )
            
            repository.createHealthInsight(emergencyInsight)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Get user profile from Firebase
     */
    suspend fun getUserProfile(userId: String): Result<UserProfile?> {
        return try {
            val result = repository.getUserProfile(userId)
            result
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Log emergency event to Firebase
     */
    suspend fun logEmergencyEvent(eventType: String, userId: String): Result<String> {
        return try {
            // Create emergency event data
            val eventData = mapOf(
                "id" to System.currentTimeMillis().toString(),
                "userId" to userId,
                "type" to eventType,
                "timestamp" to System.currentTimeMillis(),
                "location" to "Unknown",
                "resolved" to false,
                "resolvedAt" to null,
                "notes" to "",
                "contactsNotified" to emptyList<String>(),
                "createdAt" to System.currentTimeMillis()
            )

            firestore.collection("emergency_events")
                .document(eventData["id"] as String)
                .set(eventData)
                .await()

            Result.success(eventData["id"] as String)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Offline Support
    fun enableOfflineSupport() {
        try {
            // Firestore offline persistence is already enabled in settings
            // Additional offline configuration can be added here
        } catch (e: Exception) {
            // Handle offline setup errors
        }
    }
}

sealed class AuthState {
    object Loading : AuthState()
    object NotAuthenticated : AuthState()
    data class Authenticated(val userId: String) : AuthState()
    data class Error(val message: String) : AuthState()
}

enum class NotificationType {
    MEDICATION_REMINDER,
    MEDICATION_MISSED,
    ROUTINE_COMPLETED,
    HEALTH_INSIGHT,
    EMERGENCY,
    FAMILY_UPDATE,
    DEVICE_OFFLINE
}
