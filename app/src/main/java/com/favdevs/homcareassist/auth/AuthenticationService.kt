package com.favdevs.homcareassist.auth

import com.favdevs.homcareassist.data.firebase.FirebaseManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized authentication service for the app
 * Provides consistent user ID access across all components
 */
@Singleton
class AuthenticationService @Inject constructor(
    private val firebaseManager: FirebaseManager
) {
    
    /**
     * Get the current authenticated user ID
     * Returns null if no user is authenticated
     */
    fun getCurrentUserId(): String? {
        return firebaseManager.getCurrentUserId()
    }
    
    /**
     * Get the current authenticated user ID with fallback
     * Returns a default user ID if no user is authenticated (for development/testing)
     */
    fun getCurrentUserIdOrDefault(): String {
        return firebaseManager.getCurrentUserIdOrDefault()
    }
    
    /**
     * Check if a user is currently authenticated
     */
    fun isUserAuthenticated(): Boolean {
        return firebaseManager.isUserAuthenticated()
    }
    
    /**
     * Get the current user's email
     */
    fun getCurrentUserEmail(): String? {
        return firebaseManager.getCurrentUserEmail()
    }
    
    /**
     * Get the current user's display name
     */
    fun getCurrentUserDisplayName(): String? {
        return firebaseManager.getCurrentUserDisplayName()
    }
    
    /**
     * Get authentication state as a flow
     */
    fun getAuthState(): Flow<Boolean> {
        return firebaseManager.authState.map { authState ->
            authState is com.favdevs.homcareassist.data.firebase.AuthState.Authenticated
        }
    }
    
    /**
     * Sign out the current user
     */
    suspend fun signOut(): Result<Unit> {
        return firebaseManager.signOut()
    }
    
    /**
     * Sign in with Google
     */
    suspend fun signInWithGoogle(idToken: String): Result<String> {
        return firebaseManager.signInWithGoogle(idToken)
    }
}
