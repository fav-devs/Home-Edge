package com.favdevs.homcareassist.service

import android.content.Context
import android.util.Log
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.models.AutomationConfig
import com.favdevs.homcareassist.data.models.SmartDevice
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manages automation configurations and executions
 */
class AutomationManager(
    private val context: Context,
    private val smartHomeViewModel: SmartHomeViewModel,
    private val database: HomeCareDatabase
) {
    private val gson = Gson()
    private val scope = CoroutineScope(Dispatchers.IO)
    
    companion object {
        private const val TAG = "AutomationManager"
    }
    
    /**
     * Check if a scene is configured
     */
    suspend fun isSceneConfigured(userId: String, sceneIntent: SceneIntent): Boolean {
        return try {
            val config = database.automationConfigDao().getConfigurationForScene(userId, sceneIntent.name)
            config?.isConfigured == true
        } catch (e: Exception) {
            Log.e(TAG, "Error checking scene configuration", e)
            false
        }
    }
    
    /**
     * Get configured scenes for a user
     */
    fun getConfiguredScenes(userId: String): Flow<List<AutomationConfig>> {
        return database.automationConfigDao().getConfiguredScenes(userId)
    }
    
    /**
     * Save scene configuration
     */
    suspend fun saveSceneConfiguration(
        userId: String,
        sceneIntent: SceneIntent,
        selectedDevices: List<SmartDevice>
    ): Boolean {
        return try {
            val deviceIds = gson.toJson(selectedDevices.map { it.id })
            
            val config = AutomationConfig(
                userId = userId,
                sceneType = sceneIntent.name,
                deviceIds = deviceIds,
                isConfigured = true,
                updatedAt = System.currentTimeMillis()
            )
            
            database.automationConfigDao().insertConfiguration(config)
            Log.d(TAG, "Saved configuration for scene: ${sceneIntent.name} with ${selectedDevices.size} devices")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving scene configuration", e)
            false
        }
    }
    
    /**
     * Get devices configured for a scene
     */
    suspend fun getConfiguredDevices(userId: String, sceneIntent: SceneIntent): List<SmartDevice> {
        return try {
            val config = database.automationConfigDao().getConfigurationForScene(userId, sceneIntent.name)
            if (config?.isConfigured == true) {
                val deviceIds: List<String> = gson.fromJson(
                    config.deviceIds,
                    object : TypeToken<List<String>>() {}.type
                )
                
                // Get actual device objects from the smart home DAO
                val allDevices = database.smartHomeDao().getAllDevices(userId).first()
                allDevices.filter { device -> deviceIds.contains(device.id) }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting configured devices", e)
            emptyList()
        }
    }
    
    /**
     * Execute a configured scene
     */
    suspend fun executeScene(userId: String, sceneIntent: SceneIntent): Boolean {
        return try {
            val configuredDevices = getConfiguredDevices(userId, sceneIntent)
            
            if (configuredDevices.isEmpty()) {
                Log.w(TAG, "No devices configured for scene: ${sceneIntent.name}")
                return false
            }
            
            Log.d(TAG, "Executing scene: ${sceneIntent.name} with ${configuredDevices.size} devices")
            
            // Execute scene based on type
            when (sceneIntent) {
                SceneIntent.IM_COLD -> executeColdScene(configuredDevices)
                SceneIntent.IM_TIRED -> executeTiredScene(configuredDevices)
                SceneIntent.GOOD_MORNING -> executeGoodMorningScene(configuredDevices)
                SceneIntent.GOOD_NIGHT -> executeGoodNightScene(configuredDevices)
                SceneIntent.IM_HUNGRY -> executeHungryScene(configuredDevices)
                SceneIntent.EMERGENCY -> executeEmergencyScene(configuredDevices)
                else -> {
                    Log.w(TAG, "Scene execution not implemented for: ${sceneIntent.name}")
                    return false
                }
            }
            
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error executing scene: ${sceneIntent.name}", e)
            false
        }
    }
    
    /**
     * Delete scene configuration
     */
    suspend fun deleteSceneConfiguration(userId: String, sceneIntent: SceneIntent): Boolean {
        return try {
            database.automationConfigDao().deleteConfigurationForScene(userId, sceneIntent.name)
            Log.d(TAG, "Deleted configuration for scene: ${sceneIntent.name}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting scene configuration", e)
            false
        }
    }
    
    // Scene execution methods
    private suspend fun executeColdScene(devices: List<SmartDevice>) {
        withContext(Dispatchers.Main) {
            devices.forEach { device ->
                when (device.type) {
                    com.favdevs.homcareassist.data.models.DeviceType.THERMOSTAT -> {
                        // Increase temperature to 75°F
                        executeDeviceCommand(device, "set_temperature", "75")
                        Log.d(TAG, "Increased temperature on: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.LIGHT -> {
                        // Turn on warm lighting
                        executeDeviceCommand(device, "turn_on", "true")
                        executeDeviceCommand(device, "set_brightness", "80")
                        executeDeviceCommand(device, "set_color_temp", "warm")
                        Log.d(TAG, "Set warm lighting on: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.BLINDS -> {
                        // Close blinds to keep heat in
                        executeDeviceCommand(device, "set_position", "0")
                        Log.d(TAG, "Closed blinds: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.FAN -> {
                        // Turn off fan to avoid cooling
                        executeDeviceCommand(device, "turn_off", "true")
                        Log.d(TAG, "Turned off fan: ${device.name}")
                    }
                    else -> Log.d(TAG, "Device type ${device.type} not supported in cold scene")
                }
            }
        }
    }
    
    private suspend fun executeTiredScene(devices: List<SmartDevice>) {
        withContext(Dispatchers.Main) {
            devices.forEach { device ->
                when (device.type) {
                    com.favdevs.homcareassist.data.models.DeviceType.LIGHT -> {
                        // Dim lights to 20%
                        executeDeviceCommand(device, "set_brightness", "20")
                        Log.d(TAG, "Dimmed light: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.THERMOSTAT -> {
                        // Set comfortable sleep temperature
                        executeDeviceCommand(device, "set_temperature", "68")
                        Log.d(TAG, "Set sleep temperature on: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.BLINDS -> {
                        // Close blinds for privacy
                        executeDeviceCommand(device, "set_position", "0")
                        Log.d(TAG, "Closed blinds: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.SPEAKER -> {
                        // Turn off or play sleep sounds
                        executeDeviceCommand(device, "turn_off", "true")
                        Log.d(TAG, "Controlled speaker: ${device.name}")
                    }
                    else -> Log.d(TAG, "Device type ${device.type} not supported in tired scene")
                }
            }
        }
    }
    
    private suspend fun executeGoodMorningScene(devices: List<SmartDevice>) {
        withContext(Dispatchers.Main) {
            devices.forEach { device ->
                when (device.type) {
                    com.favdevs.homcareassist.data.models.DeviceType.LIGHT -> {
                        // Turn on bright lights
                        executeDeviceCommand(device, "turn_on", "true")
                        executeDeviceCommand(device, "set_brightness", "100")
                        Log.d(TAG, "Turned on bright light: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.BLINDS -> {
                        // Open blinds
                        executeDeviceCommand(device, "set_position", "100")
                        Log.d(TAG, "Opened blinds: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.THERMOSTAT -> {
                        // Set comfortable day temperature
                        executeDeviceCommand(device, "set_temperature", "72")
                        Log.d(TAG, "Set day temperature on: ${device.name}")
                    }
                    else -> Log.d(TAG, "Device type ${device.type} not supported in morning scene")
                }
            }
        }
    }
    
    private suspend fun executeGoodNightScene(devices: List<SmartDevice>) {
        withContext(Dispatchers.Main) {
            devices.forEach { device ->
                when (device.type) {
                    com.favdevs.homcareassist.data.models.DeviceType.LIGHT -> {
                        // Turn off most lights, keep some dim for safety
                        if (device.room.lowercase().contains("hallway") ||
                            device.room.lowercase().contains("bathroom")) {
                            executeDeviceCommand(device, "set_brightness", "10")
                        } else {
                            executeDeviceCommand(device, "turn_off", "true")
                        }
                        Log.d(TAG, "Controlled light for night: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.LOCK -> {
                        // Lock doors
                        executeDeviceCommand(device, "lock", "true")
                        Log.d(TAG, "Locked door: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.THERMOSTAT -> {
                        // Set cool sleep temperature
                        executeDeviceCommand(device, "set_temperature", "65")
                        Log.d(TAG, "Set night temperature on: ${device.name}")
                    }
                    else -> Log.d(TAG, "Device type ${device.type} not supported in night scene")
                }
            }
        }
    }
    
    private suspend fun executeHungryScene(devices: List<SmartDevice>) {
        withContext(Dispatchers.Main) {
            devices.forEach { device ->
                when (device.type) {
                    com.favdevs.homcareassist.data.models.DeviceType.LIGHT -> {
                        // Turn on bright kitchen lights
                        if (device.room.lowercase().contains("kitchen") ||
                            device.room.lowercase().contains("dining")) {
                            executeDeviceCommand(device, "turn_on", "true")
                            executeDeviceCommand(device, "set_brightness", "100")
                            Log.d(TAG, "Turned on kitchen light: ${device.name}")
                        }
                    }
                    else -> Log.d(TAG, "Device type ${device.type} not supported in hungry scene")
                }
            }
        }
    }

    private suspend fun executeEmergencyScene(devices: List<SmartDevice>) {
        withContext(Dispatchers.Main) {
            devices.forEach { device ->
                when (device.type) {
                    com.favdevs.homcareassist.data.models.DeviceType.LIGHT -> {
                        // Turn on all lights to maximum
                        executeDeviceCommand(device, "turn_on", "true")
                        executeDeviceCommand(device, "set_brightness", "100")
                        Log.d(TAG, "Emergency: Turned on light: ${device.name}")
                    }
                    com.favdevs.homcareassist.data.models.DeviceType.LOCK -> {
                        // Unlock doors for emergency access
                        executeDeviceCommand(device, "unlock", "true")
                        Log.d(TAG, "Emergency: Unlocked door: ${device.name}")
                    }
                    else -> Log.d(TAG, "Device type ${device.type} not supported in emergency scene")
                }
            }
        }
    }
    
    /**
     * Execute a command on a device
     * This integrates with your existing device control system
     */
    private suspend fun executeDeviceCommand(device: SmartDevice, command: String, value: String) {
        try {
            // Store the command in device state for tracking
            val deviceState = com.favdevs.homcareassist.data.models.DeviceState(
                deviceId = device.id,
                property = command,
                value = value,
                lastUpdated = System.currentTimeMillis()
            )

            // Save to database
            database.smartHomeDao().insertDeviceState(deviceState)

            // Here you would integrate with your actual device control system
            // For now, we'll log the command and simulate execution
            Log.d(TAG, "Executing command '$command' with value '$value' on device '${device.name}'")

            // If you have real Google Home devices, you can integrate with SmartHomeViewModel here
            // by finding the corresponding HomeDevice and calling the appropriate method

        } catch (e: Exception) {
            Log.e(TAG, "Error executing command on device ${device.name}", e)
        }
    }
}
