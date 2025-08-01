package com.favdevs.homcareassist.service

import android.content.Context
import android.util.Log
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import com.google.home.HomeDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Device-Aware Scene Automation Engine using real device control
 * Creates intelligent automations based on user's actual smart home devices
 */
class DeviceAwareSceneEngine(
    private val context: Context,
    private val smartHomeViewModel: SmartHomeViewModel
) {
    private val scope = CoroutineScope(Dispatchers.Main)
    
    companion object {
        private const val TAG = "DeviceAwareSceneEngine"
    }
    
    /**
     * Analyze user's devices and prepare for scene automation
     */
    suspend fun createDeviceBasedScenes() {
        try {
            val devices = smartHomeViewModel.uiState.value.devices
            
            Log.i(TAG, "Analyzing ${devices.size} devices for scene automation")
            
            // Categorize devices by type
            val deviceCategories = categorizeDevices(devices)
            
            Log.i(TAG, "Device categories: ${deviceCategories.lights.size} lights, " +
                    "${deviceCategories.thermostats.size} thermostats, " +
                    "${deviceCategories.speakers.size} speakers")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing devices for scenes", e)
        }
    }
    
    /**
     * Execute a scene by name
     */
    suspend fun executeScene(sceneName: String) {
        try {
            val devices = smartHomeViewModel.uiState.value.devices
            val deviceCategories = categorizeDevices(devices)
            
            when (sceneName) {
                "I'm Cold - Warm Up" -> executeColdScene(deviceCategories)
                "I'm Tired - Rest Mode" -> executeTiredScene(deviceCategories)
                "I'm Hungry - Kitchen Ready" -> executeHungryScene(deviceCategories)
                "Good Morning - Daily Routine" -> executeMorningScene(deviceCategories)
                "Good Night - Sleep Preparation" -> executeNightScene(deviceCategories)
                else -> Log.w(TAG, "Unknown scene: $sceneName")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error executing scene: $sceneName", e)
        }
    }
    
    /**
     * Execute "I'm Cold" scene based on available devices
     */
    private suspend fun executeColdScene(devices: DeviceCategories) {
        if (devices.thermostats.isEmpty() && devices.lights.isEmpty()) {
            Log.d(TAG, "No thermostats or lights available for cold scene")
            return
        }
        
        try {
            Log.i(TAG, "Executing 'I'm Cold' scene")
            
            // Increase thermostat temperature if available
            devices.thermostats.forEach { thermostat ->
                smartHomeViewModel.adjustDevice(thermostat, 75) // 75°F
                Log.d(TAG, "Increased temperature on: ${thermostat.name}")
            }
            
            // Set warm, dimmed lighting
            devices.lights.forEach { light ->
                smartHomeViewModel.turnOnDevice(light)
                // Dim to warm setting (if supported)
                smartHomeViewModel.adjustDevice(light, 180) // Warm, dimmed
                Log.d(TAG, "Set warm lighting on: ${light.name}")
            }
            
            // Close blinds if available
            devices.blinds.forEach { blind ->
                smartHomeViewModel.adjustDevice(blind, 0) // Close blinds
                Log.d(TAG, "Closed blinds: ${blind.name}")
            }
            
            Log.i(TAG, "Completed 'I'm Cold' scene")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error executing cold scene", e)
        }
    }
    
    /**
     * Execute "I'm Tired" scene for rest preparation
     */
    private suspend fun executeTiredScene(devices: DeviceCategories) {
        if (devices.lights.isEmpty()) {
            Log.d(TAG, "No lights available for tired scene")
            return
        }
        
        try {
            Log.i(TAG, "Executing 'I'm Tired' scene")
            
            // Dim all lights to very low
            devices.lights.forEach { light ->
                smartHomeViewModel.adjustDevice(light, 50) // Very dim
                Log.d(TAG, "Dimmed light: ${light.name}")
            }
            
            // Close blinds
            devices.blinds.forEach { blind ->
                smartHomeViewModel.adjustDevice(blind, 0) // Close
                Log.d(TAG, "Closed blinds: ${blind.name}")
            }
            
            // Turn off entertainment devices
            devices.entertainment.forEach { device ->
                smartHomeViewModel.toggleDevice(device) // Turn off
                Log.d(TAG, "Turned off entertainment device: ${device.name}")
            }
            
            // Set sleep temperature
            devices.thermostats.forEach { thermostat ->
                smartHomeViewModel.adjustDevice(thermostat, 68) // Cool for sleep
                Log.d(TAG, "Set sleep temperature on: ${thermostat.name}")
            }
            
            Log.i(TAG, "Completed 'I'm Tired' scene")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error executing tired scene", e)
        }
    }
    
    /**
     * Execute "I'm Hungry" scene for kitchen preparation
     */
    private suspend fun executeHungryScene(devices: DeviceCategories) {
        val kitchenLights = devices.lights.filter { light ->
            val name = light.name.lowercase()
            name.contains("kitchen") || name.contains("dining")
        }
        
        if (kitchenLights.isEmpty()) {
            Log.d(TAG, "No kitchen lights available for hungry scene")
            return
        }
        
        try {
            Log.i(TAG, "Executing 'I'm Hungry' scene")
            
            // Turn on kitchen lights to full brightness
            kitchenLights.forEach { light ->
                smartHomeViewModel.turnOnDevice(light)
                smartHomeViewModel.adjustDevice(light, 254) // Maximum brightness
                Log.d(TAG, "Turned on kitchen light: ${light.name}")
            }
            
            Log.i(TAG, "Completed 'I'm Hungry' scene with ${kitchenLights.size} kitchen lights")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error executing hungry scene", e)
        }
    }
    
    /**
     * Execute "Good Morning" scene
     */
    private suspend fun executeMorningScene(devices: DeviceCategories) {
        if (devices.lights.isEmpty()) return
        
        try {
            Log.i(TAG, "Executing 'Good Morning' scene")
            
            // Gradually turn on lights
            devices.lights.forEach { light ->
                smartHomeViewModel.turnOnDevice(light)
                smartHomeViewModel.adjustDevice(light, 200) // Bright morning light
                Log.d(TAG, "Turned on morning light: ${light.name}")
            }
            
            // Open blinds
            devices.blinds.forEach { blind ->
                smartHomeViewModel.adjustDevice(blind, 100) // Fully open
                Log.d(TAG, "Opened blinds: ${blind.name}")
            }
            
            // Set comfortable day temperature
            devices.thermostats.forEach { thermostat ->
                smartHomeViewModel.adjustDevice(thermostat, 72)
                Log.d(TAG, "Set day temperature on: ${thermostat.name}")
            }
            
            Log.i(TAG, "Completed 'Good Morning' scene")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error executing morning scene", e)
        }
    }
    
    /**
     * Execute "Good Night" scene
     */
    private suspend fun executeNightScene(devices: DeviceCategories) {
        if (devices.lights.isEmpty()) return
        
        try {
            Log.i(TAG, "Executing 'Good Night' scene")
            
            // Turn off most lights, keep hallway/bathroom dim
            devices.lights.forEach { light ->
                val name = light.name.lowercase()
                if (name.contains("hallway") || name.contains("bathroom") || name.contains("night")) {
                    // Keep safety lights dim
                    smartHomeViewModel.adjustDevice(light, 30) // Very dim night light
                    Log.d(TAG, "Set night light: ${light.name}")
                } else {
                    // Turn off other lights
                    smartHomeViewModel.toggleDevice(light) // Turn off
                    Log.d(TAG, "Turned off light: ${light.name}")
                }
            }
            
            // Set night temperature
            devices.thermostats.forEach { thermostat ->
                smartHomeViewModel.adjustDevice(thermostat, 65) // Cool for sleep
                Log.d(TAG, "Set night temperature on: ${thermostat.name}")
            }
            
            Log.i(TAG, "Completed 'Good Night' scene")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error executing night scene", e)
        }
    }
    
    /**
     * Categorize devices by type for scene creation
     */
    private fun categorizeDevices(devices: List<HomeDevice>): DeviceCategories {
        val lights = mutableListOf<HomeDevice>()
        val thermostats = mutableListOf<HomeDevice>()
        val blinds = mutableListOf<HomeDevice>()
        val entertainment = mutableListOf<HomeDevice>()
        val speakers = mutableListOf<HomeDevice>()
        
        devices.forEach { device ->
            val name = device.name.lowercase()
            
            when {
                name.contains("light") || name.contains("lamp") || name.contains("bulb") -> {
                    lights.add(device)
                }
                name.contains("thermostat") || name.contains("temperature") -> {
                    thermostats.add(device)
                }
                name.contains("blind") || name.contains("curtain") || name.contains("shade") -> {
                    blinds.add(device)
                }
                name.contains("speaker") || name.contains("audio") -> {
                    speakers.add(device)
                }
                name.contains("tv") || name.contains("entertainment") || name.contains("media") -> {
                    entertainment.add(device)
                }
            }
        }
        
        return DeviceCategories(lights, thermostats, blinds, entertainment, speakers)
    }
    
    /**
     * Get available scenes based on user's devices
     */
    suspend fun getAvailableScenes(): List<String> {
        return try {
            val devices = smartHomeViewModel.uiState.value.devices
            val deviceCategories = categorizeDevices(devices)
            val availableScenes = mutableListOf<String>()
            
            if (deviceCategories.thermostats.isNotEmpty() || deviceCategories.lights.isNotEmpty()) {
                availableScenes.add("I'm Cold - Warm Up")
            }
            
            if (deviceCategories.lights.isNotEmpty()) {
                availableScenes.add("I'm Tired - Rest Mode")
                availableScenes.add("Good Morning - Daily Routine")
                availableScenes.add("Good Night - Sleep Preparation")
            }
            
            val kitchenLights = deviceCategories.lights.filter { light ->
                val name = light.name.lowercase()
                name.contains("kitchen") || name.contains("dining")
            }
            if (kitchenLights.isNotEmpty()) {
                availableScenes.add("I'm Hungry - Kitchen Ready")
            }
            
            availableScenes
            
        } catch (e: Exception) {
            Log.e(TAG, "Error getting available scenes", e)
            emptyList()
        }
    }
}

/**
 * Device categories for scene automation
 */
data class DeviceCategories(
    val lights: List<HomeDevice>,
    val thermostats: List<HomeDevice>,
    val blinds: List<HomeDevice>,
    val entertainment: List<HomeDevice>,
    val speakers: List<HomeDevice>
)
