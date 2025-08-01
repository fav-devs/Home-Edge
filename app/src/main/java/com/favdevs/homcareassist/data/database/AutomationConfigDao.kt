package com.favdevs.homcareassist.data.database

import androidx.room.*
import com.favdevs.homcareassist.data.models.AutomationConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationConfigDao {
    
    @Query("SELECT * FROM automation_configs WHERE userId = :userId")
    fun getAllConfigurations(userId: String): Flow<List<AutomationConfig>>
    
    @Query("SELECT * FROM automation_configs WHERE userId = :userId AND sceneType = :sceneType LIMIT 1")
    suspend fun getConfigurationForScene(userId: String, sceneType: String): AutomationConfig?
    
    @Query("SELECT * FROM automation_configs WHERE userId = :userId AND isConfigured = 1")
    fun getConfiguredScenes(userId: String): Flow<List<AutomationConfig>>
    
    @Query("SELECT * FROM automation_configs WHERE userId = :userId AND isConfigured = 0")
    fun getUnconfiguredScenes(userId: String): Flow<List<AutomationConfig>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfiguration(config: AutomationConfig)
    
    @Update
    suspend fun updateConfiguration(config: AutomationConfig)
    
    @Delete
    suspend fun deleteConfiguration(config: AutomationConfig)
    
    @Query("DELETE FROM automation_configs WHERE userId = :userId AND sceneType = :sceneType")
    suspend fun deleteConfigurationForScene(userId: String, sceneType: String)
    
    @Query("UPDATE automation_configs SET isConfigured = :isConfigured, deviceIds = :deviceIds, updatedAt = :updatedAt WHERE userId = :userId AND sceneType = :sceneType")
    suspend fun updateSceneConfiguration(
        userId: String, 
        sceneType: String, 
        deviceIds: String, 
        isConfigured: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )
}
