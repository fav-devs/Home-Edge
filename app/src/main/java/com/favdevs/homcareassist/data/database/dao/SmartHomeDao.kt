package com.favdevs.homcareassist.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.favdevs.homcareassist.data.models.AutomationRule
import com.favdevs.homcareassist.data.models.DeviceState
import com.favdevs.homcareassist.data.models.DeviceType
import com.favdevs.homcareassist.data.models.SmartDevice
import com.favdevs.homcareassist.data.models.SmartRoom
import com.favdevs.homcareassist.data.models.SmartScene
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for smart home devices and related data
 */
@Dao
interface SmartHomeDao {

    // Smart Devices
    @Query("SELECT * FROM smart_devices WHERE userId = :userId ORDER BY room, name")
    fun getAllDevices(userId: String): Flow<List<SmartDevice>>

    @Query("SELECT * FROM smart_devices WHERE userId = :userId AND room = :room ORDER BY name")
    fun getDevicesByRoom(userId: String, room: String): Flow<List<SmartDevice>>

    @Query("SELECT * FROM smart_devices WHERE userId = :userId AND type = :type ORDER BY name")
    fun getDevicesByType(userId: String, type: DeviceType): Flow<List<SmartDevice>>

    @Query("SELECT * FROM smart_devices WHERE id = :deviceId")
    suspend fun getDevice(deviceId: String): SmartDevice?

    @Query("SELECT * FROM smart_devices WHERE userId = :userId AND isEnabled = 1 ORDER BY name")
    fun getEnabledDevices(userId: String): Flow<List<SmartDevice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: SmartDevice)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevices(devices: List<SmartDevice>)

    @Update
    suspend fun updateDevice(device: SmartDevice)

    @Delete
    suspend fun deleteDevice(device: SmartDevice)

    @Query("DELETE FROM smart_devices WHERE userId = :userId")
    suspend fun deleteAllDevices(userId: String)

    @Query("UPDATE smart_devices SET isOnline = :isOnline, lastSeen = :lastSeen WHERE id = :deviceId")
    suspend fun updateDeviceStatus(deviceId: String, isOnline: Boolean, lastSeen: Long)

    // Device States
    @Query("SELECT * FROM device_states WHERE deviceId = :deviceId ORDER BY lastUpdated DESC")
    fun getDeviceStates(deviceId: String): Flow<List<DeviceState>>

    @Query("SELECT * FROM device_states WHERE deviceId = :deviceId AND property = :property ORDER BY lastUpdated DESC LIMIT 1")
    suspend fun getDeviceState(deviceId: String, property: String): DeviceState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeviceState(state: DeviceState)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeviceStates(states: List<DeviceState>)

    @Query("DELETE FROM device_states WHERE deviceId = :deviceId")
    suspend fun deleteDeviceStates(deviceId: String)

    // Smart Rooms
    @Query("SELECT * FROM smart_rooms WHERE userId = :userId ORDER BY name")
    fun getAllRooms(userId: String): Flow<List<SmartRoom>>

    @Query("SELECT DISTINCT room FROM smart_devices WHERE userId = :userId ORDER BY room")
    fun getUsedRooms(userId: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: SmartRoom)

    @Update
    suspend fun updateRoom(room: SmartRoom)

    @Delete
    suspend fun deleteRoom(room: SmartRoom)

    @Query("UPDATE smart_rooms SET deviceCount = (SELECT COUNT(*) FROM smart_devices WHERE room = smart_rooms.name AND userId = :userId) WHERE userId = :userId")
    suspend fun updateRoomDeviceCounts(userId: String)

    // Automation Rules
    @Query("SELECT * FROM automation_rules WHERE userId = :userId ORDER BY name")
    fun getAllAutomationRules(userId: String): Flow<List<AutomationRule>>

    @Query("SELECT * FROM automation_rules WHERE userId = :userId AND isEnabled = 1")
    fun getEnabledAutomationRules(userId: String): Flow<List<AutomationRule>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutomationRule(rule: AutomationRule)

    @Update
    suspend fun updateAutomationRule(rule: AutomationRule)

    @Delete
    suspend fun deleteAutomationRule(rule: AutomationRule)

    @Query("UPDATE automation_rules SET isEnabled = :isEnabled WHERE id = :ruleId")
    suspend fun toggleAutomationRule(ruleId: String, isEnabled: Boolean)

    // Smart Scenes
    @Query("SELECT * FROM smart_scenes WHERE userId = :userId ORDER BY name")
    fun getAllScenes(userId: String): Flow<List<SmartScene>>

    @Query("SELECT * FROM smart_scenes WHERE userId = :userId AND isEnabled = 1 ORDER BY name")
    fun getEnabledScenes(userId: String): Flow<List<SmartScene>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScene(scene: SmartScene)

    @Update
    suspend fun updateScene(scene: SmartScene)

    @Delete
    suspend fun deleteScene(scene: SmartScene)

    @Query("UPDATE smart_scenes SET isEnabled = :isEnabled WHERE id = :sceneId")
    suspend fun toggleScene(sceneId: String, isEnabled: Boolean)

    // Statistics and Analytics
    @Query("SELECT COUNT(*) FROM smart_devices WHERE userId = :userId")
    suspend fun getTotalDeviceCount(userId: String): Int

    @Query("SELECT COUNT(*) FROM smart_devices WHERE userId = :userId AND isOnline = 1")
    suspend fun getOnlineDeviceCount(userId: String): Int

    @Query("SELECT COUNT(*) FROM smart_devices WHERE userId = :userId AND type = :type")
    suspend fun getDeviceCountByType(userId: String, type: DeviceType): Int

    @Query("SELECT room, COUNT(*) as count FROM smart_devices WHERE userId = :userId GROUP BY room ORDER BY count DESC")
    suspend fun getDeviceCountByRoom(userId: String): List<RoomDeviceCount>

    @Query("SELECT type, COUNT(*) as count FROM smart_devices WHERE userId = :userId GROUP BY type ORDER BY count DESC")
    suspend fun getDeviceCountByType(userId: String): List<TypeDeviceCount>

    // Helper queries for dashboard
    @Query(
        """
        SELECT sd.*, 
               CASE WHEN ds.value IS NOT NULL THEN ds.value ELSE 'Unknown' END as primaryState
        FROM smart_devices sd
        LEFT JOIN device_states ds ON sd.id = ds.deviceId AND ds.property = 'primary_state'
        WHERE sd.userId = :userId AND sd.isEnabled = 1
        ORDER BY sd.lastSeen DESC
        LIMIT :limit
    """
    )
    suspend fun getRecentlyActiveDevices(userId: String, limit: Int = 5): List<DeviceWithState>

    @Query(
        """
        SELECT sd.* FROM smart_devices sd
        WHERE sd.userId = :userId AND sd.isOnline = 0
        ORDER BY sd.lastSeen DESC
    """
    )
    suspend fun getOfflineDevices(userId: String): List<SmartDevice>
}

/**
 * Data classes for query results
 */
data class RoomDeviceCount(
    val room: String,
    val count: Int
)

data class TypeDeviceCount(
    val type: DeviceType,
    val count: Int
)

data class DeviceWithState(
    val id: String,
    val name: String,
    val type: DeviceType,
    val room: String,
    val isOnline: Boolean,
    val isEnabled: Boolean,
    val lastSeen: Long,
    val deviceInfo: String,
    val userId: String,
    val primaryState: String
)
