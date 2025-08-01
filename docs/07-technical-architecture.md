# Technical Architecture

## 🏗️ **System Overview**

HomeCare Assist is built using modern Android development practices with a focus on reliability, security, and accessibility. The architecture follows MVVM patterns with clean architecture principles, ensuring maintainable and testable code.

## 📱 **Technology Stack**

### **Core Technologies**
- **Platform**: Android API 24+ (Android 7.0+)
- **Language**: Kotlin 1.9.0
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM + Clean Architecture
- **Dependency Injection**: Hilt (Dagger)
- **Asynchronous Programming**: Coroutines + Flow

### **Database & Storage**
- **Local Database**: Room (SQLite)
- **Cloud Database**: Firebase Firestore
- **File Storage**: Firebase Storage
- **Preferences**: DataStore (Preferences)
- **Encryption**: Android Keystore + AES-256

### **External Integrations**
- **AI Services**: Google Gemini AI API
- **Smart Home**: Google Home APIs SDK v17.0.0
- **Authentication**: Google OAuth 2.0
- **Notifications**: Firebase Cloud Messaging
- **Analytics**: Firebase Analytics
- **Crash Reporting**: Firebase Crashlytics

## 🏛️ **Architecture Layers**

### **Presentation Layer**
```
📱 UI Layer (Jetpack Compose)
├── 🖼️ Screens (Composables)
├── 🎮 ViewModels (State Management)
├── 🎨 UI Components (Reusable Components)
├── 🎯 Navigation (Compose Navigation)
└── 🎪 Theme & Design System
```

### **Domain Layer**
```
🧠 Business Logic Layer
├── 📋 Use Cases (Business Operations)
├── 📊 Models (Domain Entities)
├── 🔌 Repository Interfaces
├── 🎯 Business Rules & Validation
└── 🔄 Data Transformation Logic
```

### **Data Layer**
```
💾 Data Access Layer
├── 🗄️ Local Database (Room)
├── ☁️ Remote APIs (Retrofit + OkHttp)
├── 📁 File Storage (Firebase Storage)
├── 🔄 Repository Implementations
└── 📡 Network & Sync Services
```

## 🗄️ **Database Architecture**

### **Room Database Schema**

```kotlin
@Database(
    entities = [
        Medication::class,
        MedicationIntake::class,
        HealthRoutine::class,
        RoutineCompletion::class,
        SmartDevice::class,
        DeviceState::class,
        SmartRoom::class,
        AutomationRule::class,
        SmartScene::class,
        FamilyMember::class,
        CareTask::class,
        VitalSignMeasurement::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class HomeCareDatabase : RoomDatabase() {
    abstract fun medicationDao(): MedicationDao
    abstract fun healthRoutineDao(): HealthRoutineDao
    abstract fun smartHomeDao(): SmartHomeDao
    abstract fun familyDao(): FamilyDao
    abstract fun vitalSignsDao(): VitalSignsDao
}
```

### **Data Access Objects (DAOs)**

```kotlin
@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications WHERE userId = :userId AND isActive = 1")
    fun getActiveMedications(userId: String): Flow<List<Medication>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(medication: Medication)
    
    @Update
    suspend fun updateMedication(medication: Medication)
    
    @Delete
    suspend fun deleteMedication(medication: Medication)
}
```

## 🔄 **State Management**

### **MVVM Architecture**

```kotlin
class MedicationViewModel(
    private val medicationRepository: MedicationRepository,
    private val reminderManager: ReminderManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(MedicationUiState())
    val uiState: StateFlow<MedicationUiState> = _uiState.asStateFlow()
    
    fun loadMedications(userId: String) {
        viewModelScope.launch {
            medicationRepository.getMedications(userId)
                .catch { exception ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = exception.message
                    )
                }
                .collect { medications ->
                    _uiState.value = _uiState.value.copy(
                        medications = medications,
                        isLoading = false,
                        error = null
                    )
                }
        }
    }
}

data class MedicationUiState(
    val medications: List<Medication> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)
```

### **Repository Pattern**

```kotlin
interface MedicationRepository {
    fun getMedications(userId: String): Flow<List<Medication>>
    suspend fun addMedication(medication: Medication)
    suspend fun updateMedication(medication: Medication)
    suspend fun deleteMedication(medicationId: String)
}

class MedicationRepositoryImpl(
    private val localDataSource: MedicationDao,
    private val remoteDataSource: MedicationApiService,
    private val syncManager: DataSyncManager
) : MedicationRepository {
    
    override fun getMedications(userId: String): Flow<List<Medication>> {
        return localDataSource.getActiveMedications(userId)
            .onStart { syncManager.syncMedications(userId) }
    }
}
```

## 🔔 **Notification System**

### **Reminder Management**

```kotlin
class MedicationReminderManager(
    private val context: Context,
    private val alarmManager: AlarmManager,
    private val notificationManager: NotificationManagerCompat
) {
    
    fun scheduleReminder(medication: Medication, reminderTime: Long) {
        val intent = Intent(context, MedicationReminderReceiver::class.java).apply {
            putExtra("medication_id", medication.id)
            putExtra("medication_name", medication.name)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            medication.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminderTime,
            pendingIntent
        )
    }
}
```

### **Push Notifications**

```kotlin
class FCMService : FirebaseMessagingService() {
    
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        
        when (remoteMessage.data["type"]) {
            "medication_reminder" -> handleMedicationReminder(remoteMessage.data)
            "emergency_alert" -> handleEmergencyAlert(remoteMessage.data)
            "family_message" -> handleFamilyMessage(remoteMessage.data)
            "health_update" -> handleHealthUpdate(remoteMessage.data)
        }
    }
}
```

## 🤖 **AI Integration**

### **Gemini AI Service**

```kotlin
class AIHealthAssistant(
    private val generativeModel: GenerativeModel
) {
    
    suspend fun processHealthQuery(
        query: String,
        healthContext: HealthContext
    ): AIResponse {
        val prompt = buildPrompt(query, healthContext)
        
        return try {
            val response = generativeModel.generateContent(prompt)
            AIResponse.Success(response.text ?: "I couldn't process your request.")
        } catch (e: Exception) {
            AIResponse.Error("I'm having trouble right now. Please try again later.")
        }
    }
    
    private fun buildPrompt(query: String, context: HealthContext): String {
        return """
            You are a helpful health assistant for elderly users.
            
            User's current medications: ${context.medications.joinToString { it.name }}
            User's health conditions: ${context.conditions.joinToString()}
            User's query: $query
            
            Provide a helpful, safe response in simple language.
            Always recommend consulting healthcare providers for serious concerns.
        """.trimIndent()
    }
}
```

## 🏠 **Smart Home Integration**

### **Google Home SDK Integration**

```kotlin
class GoogleHomeService(
    private val homeClient: HomeClient,
    private val permissionsManager: PermissionsManager
) {
    
    suspend fun discoverDevices(): List<SmartDevice> {
        return try {
            val structures = homeClient.getStructures().first()
            structures.flatMap { structure ->
                structure.rooms.flatMap { room ->
                    room.devices.map { device ->
                        SmartDevice(
                            id = device.id.id,
                            name = device.name,
                            type = mapDeviceType(device),
                            room = room.name,
                            isOnline = device.sourceConnectivity.connectivityState == ConnectivityState.ONLINE,
                            isEnabled = true,
                            lastSeen = System.currentTimeMillis(),
                            deviceInfo = device.toString(),
                            userId = getCurrentUserId()
                        )
                    }
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
```

## 🔐 **Security Architecture**

### **Data Encryption**

```kotlin
class EncryptionManager {
    private val keyAlias = "homecare_master_key"
    
    fun encryptData(data: String): String {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val keyGenParameterSpec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        
        keyGenerator.init(keyGenParameterSpec)
        val secretKey = keyGenerator.generateKey()
        
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        
        val encryptedData = cipher.doFinal(data.toByteArray())
        val iv = cipher.iv
        
        return Base64.encodeToString(iv + encryptedData, Base64.DEFAULT)
    }
}
```

### **Authentication Flow**

```kotlin
class AuthenticationManager(
    private val googleSignInClient: GoogleSignInClient,
    private val firebaseAuth: FirebaseAuth
) {
    
    suspend fun signInWithGoogle(): AuthResult {
        return try {
            val signInIntent = googleSignInClient.signInIntent
            // Handle sign-in result in activity
            val account = GoogleSignIn.getLastSignedInAccount(context)
            
            if (account != null) {
                val credential = GoogleAuthProvider.getCredential(account.idToken, null)
                val result = firebaseAuth.signInWithCredential(credential).await()
                AuthResult.Success(result.user)
            } else {
                AuthResult.Error("Sign-in failed")
            }
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Authentication error")
        }
    }
}
```

## 📡 **Network & Sync**

### **Data Synchronization**

```kotlin
class DataSyncManager(
    private val localDatabase: HomeCareDatabase,
    private val firestore: FirebaseFirestore,
    private val connectivityManager: ConnectivityManager
) {
    
    suspend fun syncUserData(userId: String) {
        if (!isNetworkAvailable()) return
        
        try {
            // Sync medications
            syncMedications(userId)
            
            // Sync health routines
            syncHealthRoutines(userId)
            
            // Sync family data
            syncFamilyData(userId)
            
            // Sync smart home data
            syncSmartHomeData(userId)
            
        } catch (e: Exception) {
            // Handle sync errors gracefully
            Log.e("DataSync", "Sync failed: ${e.message}")
        }
    }
    
    private suspend fun syncMedications(userId: String) {
        val localMedications = localDatabase.medicationDao().getAllMedications(userId)
        val remoteMedications = firestore.collection("medications")
            .whereEqualTo("userId", userId)
            .get()
            .await()
            .toObjects<Medication>()
        
        // Implement conflict resolution logic
        val mergedMedications = mergeData(localMedications, remoteMedications)
        
        // Update local database
        localDatabase.medicationDao().insertMedications(mergedMedications)
        
        // Update remote database
        mergedMedications.forEach { medication ->
            firestore.collection("medications")
                .document(medication.id)
                .set(medication)
                .await()
        }
    }
}
```

## 🧪 **Testing Strategy**

### **Unit Tests**

```kotlin
@RunWith(MockitoJUnitRunner::class)
class MedicationViewModelTest {
    
    @Mock
    private lateinit var medicationRepository: MedicationRepository
    
    @Mock
    private lateinit var reminderManager: ReminderManager
    
    private lateinit var viewModel: MedicationViewModel
    
    @Before
    fun setup() {
        viewModel = MedicationViewModel(medicationRepository, reminderManager)
    }
    
    @Test
    fun `loadMedications should update UI state with medications`() = runTest {
        // Given
        val medications = listOf(
            Medication(id = "1", name = "Aspirin", dosage = "81mg", frequency = "Daily")
        )
        whenever(medicationRepository.getMedications("user1")).thenReturn(flowOf(medications))
        
        // When
        viewModel.loadMedications("user1")
        
        // Then
        assertEquals(medications, viewModel.uiState.value.medications)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
```

### **Integration Tests**

```kotlin
@RunWith(AndroidJUnit4::class)
@LargeTest
class MedicationFlowTest {
    
    @get:Rule
    val composeTestRule = createComposeRule()
    
    @Test
    fun addMedication_shouldDisplayInList() {
        // Launch the app
        composeTestRule.setContent {
            HomeCareNavigation(database = testDatabase, userId = "test_user")
        }
        
        // Navigate to medications
        composeTestRule.onNodeWithText("Medications").performClick()
        
        // Add new medication
        composeTestRule.onNodeWithText("Add Medication").performClick()
        composeTestRule.onNodeWithText("Medication Name").performTextInput("Test Medicine")
        composeTestRule.onNodeWithText("Save").performClick()
        
        // Verify medication appears in list
        composeTestRule.onNodeWithText("Test Medicine").assertIsDisplayed()
    }
}
```

## 📊 **Performance Optimization**

### **Memory Management**
- **Lazy Loading**: Load data only when needed
- **Image Caching**: Efficient image loading with Coil
- **Database Pagination**: Paginated queries for large datasets
- **Background Processing**: Use WorkManager for heavy operations

### **Battery Optimization**
- **Doze Mode Compatibility**: Handle Android power management
- **Efficient Notifications**: Minimize wake-ups and battery drain
- **Background Sync**: Intelligent sync scheduling
- **Location Services**: Minimize GPS usage

### **Network Optimization**
- **Offline-First**: App works without internet connection
- **Data Compression**: Minimize network usage
- **Caching Strategy**: Intelligent local caching
- **Retry Logic**: Robust error handling and retry mechanisms

---

**Next Document**: [08-deployment-guide.md](./08-deployment-guide.md) - Build, deployment, and distribution instructions
