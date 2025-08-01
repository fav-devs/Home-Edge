package com.favdevs.homcareassist.data.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.firestore.toObject
import com.google.firebase.firestore.toObjects
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase repository for HomeCare Assist
 * Handles all Firestore operations with real-time updates
 */
@Singleton
class FirebaseRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    
    private val currentUserId: String?
        get() = auth.currentUser?.uid

    // Collections
    private val usersCollection = firestore.collection("users")
    private val medicationsCollection = firestore.collection("medications")
    private val medicationLogsCollection = firestore.collection("medication_logs")
    private val routinesCollection = firestore.collection("routines")
    private val routineLogsCollection = firestore.collection("routine_logs")
    private val smartDevicesCollection = firestore.collection("smart_devices")
    private val smartScenesCollection = firestore.collection("smart_scenes")
    private val chatMessagesCollection = firestore.collection("chat_messages")
    private val healthInsightsCollection = firestore.collection("health_insights")
    private val familyMembersCollection = firestore.collection("family_members")
    private val activityLogsCollection = firestore.collection("activity_logs")

    // User Profile Operations
    suspend fun createUserProfile(userProfile: UserProfile): Result<String> {
        return try {
            val docRef = usersCollection.document(userProfile.id)
            docRef.set(userProfile).await()
            Result.success(userProfile.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserProfile(userId: String): Result<UserProfile?> {
        return try {
            val doc = usersCollection.document(userId).get().await()
            val profile = doc.toObject<UserProfile>()
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getUserProfileFlow(userId: String): Flow<UserProfile?> {
        return usersCollection.document(userId)
            .snapshots()
            .map { it.toObject<UserProfile>() }
    }

    suspend fun updateUserProfile(userProfile: UserProfile): Result<Unit> {
        return try {
            usersCollection.document(userProfile.id).set(userProfile).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Medication Operations
    suspend fun addMedication(medication: Medication): Result<String> {
        return try {
            val docRef = medicationsCollection.add(medication).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getUserMedications(userId: String): Flow<List<Medication>> {
        return medicationsCollection
            .whereEqualTo("userId", userId)
            .whereEqualTo("isActive", true)
            .orderBy("name")
            .snapshots()
            .map { it.toObjects<Medication>() }
    }

    suspend fun updateMedication(medication: Medication): Result<Unit> {
        return try {
            medicationsCollection.document(medication.id).set(medication).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMedication(medicationId: String): Result<Unit> {
        return try {
            medicationsCollection.document(medicationId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Medication Log Operations
    suspend fun logMedicationTaken(log: MedicationLog): Result<String> {
        return try {
            val docRef = medicationLogsCollection.add(log).await()
            
            // Also log activity for family notifications
            logActivity(ActivityLog(
                userId = log.userId,
                type = ActivityType.MEDICATION_TAKEN,
                description = "Took ${log.medicationName}",
                metadata = mapOf(
                    "medicationId" to log.medicationId,
                    "wasOnTime" to log.wasOnTime
                )
            ))
            
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getMedicationLogs(userId: String, limit: Int = 50): Flow<List<MedicationLog>> {
        return medicationLogsCollection
            .whereEqualTo("userId", userId)
            .orderBy("scheduledTime", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .snapshots()
            .map { it.toObjects<MedicationLog>() }
    }

    // Health Routine Operations
    suspend fun addHealthRoutine(routine: HealthRoutine): Result<String> {
        return try {
            val docRef = routinesCollection.add(routine).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getUserRoutines(userId: String): Flow<List<HealthRoutine>> {
        return routinesCollection
            .whereEqualTo("userId", userId)
            .whereEqualTo("isActive", true)
            .orderBy("name")
            .snapshots()
            .map { it.toObjects<HealthRoutine>() }
    }

    suspend fun updateHealthRoutine(routine: HealthRoutine): Result<Unit> {
        return try {
            routinesCollection.document(routine.id).set(routine).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Smart Home Operations
    suspend fun addSmartDevice(device: SmartDevice): Result<String> {
        return try {
            val docRef = smartDevicesCollection.add(device).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getUserSmartDevices(userId: String): Flow<List<SmartDevice>> {
        return smartDevicesCollection
            .whereEqualTo("userId", userId)
            .orderBy("room")
            .snapshots()
            .map { it.toObjects<SmartDevice>() }
    }

    suspend fun updateSmartDevice(device: SmartDevice): Result<Unit> {
        return try {
            smartDevicesCollection.document(device.id).set(device).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getUserSmartScenes(userId: String): Flow<List<SmartScene>> {
        return smartScenesCollection
            .whereEqualTo("userId", userId)
            .whereEqualTo("isEnabled", true)
            .orderBy("name")
            .snapshots()
            .map { it.toObjects<SmartScene>() }
    }

    // AI Assistant Operations
    suspend fun saveChatMessage(message: ChatMessage): Result<String> {
        return try {
            val docRef = chatMessagesCollection.add(message).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getChatHistory(userId: String, limit: Int = 50): Flow<List<ChatMessage>> {
        return chatMessagesCollection
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .snapshots()
            .map { it.toObjects<ChatMessage>().reversed() } // Reverse to show oldest first
    }

    // Health Insights Operations
    suspend fun createHealthInsight(insight: HealthInsight): Result<String> {
        return try {
            val docRef = healthInsightsCollection.add(insight).await()
            
            // Notify family if critical
            if (insight.severity == InsightSeverity.CRITICAL || insight.severity == InsightSeverity.EMERGENCY) {
                notifyFamily(insight.userId, insight)
            }
            
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getHealthInsights(userId: String): Flow<List<HealthInsight>> {
        return healthInsightsCollection
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects<HealthInsight>() }
    }

    // Family Operations
    suspend fun addFamilyMember(familyMember: FamilyMember): Result<String> {
        return try {
            val docRef = familyMembersCollection.add(familyMember).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getFamilyMembers(userId: String): Flow<List<FamilyMember>> {
        return familyMembersCollection
            .whereEqualTo("userId", userId)
            .whereEqualTo("isActive", true)
            .snapshots()
            .map { it.toObjects<FamilyMember>() }
    }

    // Activity Logging
    suspend fun logActivity(activity: ActivityLog): Result<String> {
        return try {
            val docRef = activityLogsCollection.add(activity).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getRecentActivity(userId: String, limit: Int = 20): Flow<List<ActivityLog>> {
        return activityLogsCollection
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .snapshots()
            .map { it.toObjects<ActivityLog>() }
    }

    // Helper Methods
    private suspend fun notifyFamily(userId: String, insight: HealthInsight) {
        try {
            val familyMembers = familyMembersCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("isActive", true)
                .get()
                .await()
                .toObjects<FamilyMember>()

            // Send push notifications to family members
            familyMembers.forEach { familyMember ->
                sendPushNotificationToFamily(familyMember, insight)
            }
        } catch (e: Exception) {
            // Log error but don't fail the main operation
        }
    }

    /**
     * Send push notification to family member
     */
    private suspend fun sendPushNotificationToFamily(familyMember: FamilyMember, insight: HealthInsight) {
        try {
            // Get the family member's FCM token from their user profile
            val familyProfile = getUserProfile(familyMember.id).getOrNull()
            val fcmToken = familyProfile?.fcmToken

            if (fcmToken != null) {
                val notificationData = mapOf(
                    "title" to "Health Update",
                    "body" to insight.toString(),
                    "type" to "health_insight",
                    "severity" to "normal",
                    "userId" to "user123",
                    "timestamp" to System.currentTimeMillis().toString()
                )

                // Send notification using Firebase Cloud Messaging
                // Note: In a real implementation, you would use Firebase Admin SDK
                // to send the message from your server
                Log.d("FirebaseRepository", "Would send push notification to ${familyMember.name}")
            }
        } catch (e: Exception) {
            Log.e("FirebaseRepository", "Error sending push notification to family member", e)
        }
    }

    // Real-time Dashboard Data
    fun getDashboardData(userId: String): Flow<DashboardData> {
        // Combine multiple flows for real-time dashboard
        return getUserMedications(userId).map { medications ->
            DashboardData(
                medicationCount = medications.size,
                activeMedications = medications.filter { it.isActive },
                // Add more dashboard metrics as needed
            )
        }
    }
}

data class DashboardData(
    val medicationCount: Int = 0,
    val activeMedications: List<Medication> = emptyList(),
    val todayRoutines: List<HealthRoutine> = emptyList(),
    val unreadInsights: Int = 0,
    val connectedDevices: Int = 0
)
