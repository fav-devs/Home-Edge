package com.favdevs.homcareassist.service

import android.content.Context
import android.util.Log
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import com.google.home.HomeDevice

/**
 * Device Analysis Service analyzes user's smart home devices
 * and suggests appropriate automations based on available capabilities
 */
class DeviceAnalysisService(
    private val context: Context,
    private val smartHomeViewModel: SmartHomeViewModel
) {
    companion object {
        private const val TAG = "DeviceAnalysisService"
    }
    
    /**
     * Analyze user's devices and provide automation suggestions
     */
    suspend fun analyzeDevicesForAutomation(): DeviceAnalysisResult {
        try {
            val devices = smartHomeViewModel.uiState.value.devices
            
            Log.i(TAG, "Analyzing ${devices.size} devices for automation capabilities")
            
            // Analyze device capabilities
            val deviceCapabilities = analyzeDeviceCapabilities(devices)
            
            // Generate automation suggestions
            val suggestions = generateAutomationSuggestions(deviceCapabilities)
            
            return DeviceAnalysisResult(
                totalDevices = devices.size,
                deviceCapabilities = deviceCapabilities,
                automationSuggestions = suggestions,
                isSchedulingSupported = true // Assume scheduling is supported
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing devices for automation", e)
            return DeviceAnalysisResult.empty()
        }
    }
    
    /**
     * Analyze individual device capabilities for automation
     */
    private fun analyzeDeviceCapabilities(devices: List<HomeDevice>): List<DeviceCapability> {
        val capabilities = mutableListOf<DeviceCapability>()
        
        devices.forEach { device ->
            val capability = DeviceCapability(
                device = device,
                deviceType = determineDeviceType(device),
                supportedCommands = getSupportedCommands(device),
                supportedEvents = getSupportedEvents(device),
                automationPotential = calculateAutomationPotential(device)
            )
            
            capabilities.add(capability)
            Log.d(TAG, "Device: ${device.name}, Type: ${capability.deviceType}, Commands: ${capability.supportedCommands.size}")
        }
        
        return capabilities
    }
    
    /**
     * Determine the primary device type for automation purposes
     */
    private fun determineDeviceType(device: HomeDevice): DeviceType {
        val name = device.name.lowercase()
        
        return when {
            name.contains("light") || name.contains("lamp") || name.contains("bulb") -> {
                if (name.contains("color") || name.contains("rgb")) {
                    DeviceType.LIGHT_COLOR
                } else if (name.contains("dim")) {
                    DeviceType.LIGHT_DIMMABLE
                } else {
                    DeviceType.LIGHT_BASIC
                }
            }
            name.contains("thermostat") || name.contains("temperature") -> DeviceType.THERMOSTAT
            name.contains("blind") || name.contains("curtain") || name.contains("shade") -> DeviceType.WINDOW_COVERING
            name.contains("speaker") || name.contains("audio") -> DeviceType.SPEAKER
            name.contains("fan") -> DeviceType.FAN
            name.contains("plug") || name.contains("outlet") -> DeviceType.SMART_PLUG
            name.contains("lock") || name.contains("door") -> DeviceType.SMART_LOCK
            name.contains("motion") || name.contains("sensor") -> DeviceType.MOTION_SENSOR
            name.contains("tv") || name.contains("chromecast") -> DeviceType.ENTERTAINMENT
            name.contains("camera") -> DeviceType.CAMERA
            name.contains("doorbell") -> DeviceType.DOORBELL
            else -> DeviceType.UNKNOWN
        }
    }
    
    /**
     * Get supported commands for a device (simplified)
     */
    private fun getSupportedCommands(device: HomeDevice): List<String> {
        val commands = mutableListOf<String>()
        val deviceType = determineDeviceType(device)
        
        when (deviceType) {
            DeviceType.LIGHT_BASIC, DeviceType.LIGHT_DIMMABLE, DeviceType.LIGHT_COLOR -> {
                commands.addAll(listOf("turn_on", "turn_off"))
                if (deviceType != DeviceType.LIGHT_BASIC) {
                    commands.add("adjust_brightness")
                }
                if (deviceType == DeviceType.LIGHT_COLOR) {
                    commands.add("change_color")
                }
            }
            DeviceType.THERMOSTAT -> {
                commands.addAll(listOf("set_temperature", "get_temperature"))
            }
            DeviceType.SPEAKER -> {
                commands.addAll(listOf("play", "pause", "volume_up", "volume_down"))
            }
            DeviceType.SMART_PLUG -> {
                commands.addAll(listOf("turn_on", "turn_off"))
            }
            else -> {
                commands.add("basic_control")
            }
        }
        
        return commands
    }
    
    /**
     * Get supported events for a device (simplified)
     */
    private fun getSupportedEvents(device: HomeDevice): List<String> {
        val events = mutableListOf<String>()
        val deviceType = determineDeviceType(device)
        
        when (deviceType) {
            DeviceType.MOTION_SENSOR -> {
                events.addAll(listOf("motion_detected", "motion_cleared"))
            }
            DeviceType.SMART_LOCK -> {
                events.addAll(listOf("locked", "unlocked"))
            }
            DeviceType.DOORBELL -> {
                events.add("button_pressed")
            }
            else -> {
                events.add("state_changed")
            }
        }
        
        return events
    }
    
    /**
     * Calculate automation potential score for a device
     */
    private fun calculateAutomationPotential(device: HomeDevice): AutomationPotential {
        val deviceType = determineDeviceType(device)
        val commands = getSupportedCommands(device)
        val events = getSupportedEvents(device)
        
        val score = commands.size + (events.size * 2) // Events are more valuable for automation
        
        return when {
            score >= 6 || deviceType in listOf(DeviceType.THERMOSTAT, DeviceType.MOTION_SENSOR) -> AutomationPotential.HIGH
            score >= 3 || deviceType in listOf(DeviceType.LIGHT_DIMMABLE, DeviceType.SPEAKER) -> AutomationPotential.MEDIUM
            score >= 1 -> AutomationPotential.LOW
            else -> AutomationPotential.NONE
        }
    }
    
    /**
     * Generate automation suggestions based on device capabilities
     */
    private fun generateAutomationSuggestions(capabilities: List<DeviceCapability>): List<AutomationSuggestion> {
        val suggestions = mutableListOf<AutomationSuggestion>()
        
        // Group devices by type
        val devicesByType = capabilities.groupBy { it.deviceType }
        
        // Suggest "I'm Cold" automation if we have thermostats or lights
        if (devicesByType.containsKey(DeviceType.THERMOSTAT) || 
            devicesByType.keys.any { it.name.contains("LIGHT") }) {
            suggestions.add(
                AutomationSuggestion(
                    name = "I'm Cold - Warm Up",
                    description = "Increases temperature and sets warm lighting",
                    requiredDevices = listOf(DeviceType.THERMOSTAT, DeviceType.LIGHT_DIMMABLE),
                    availableDevices = devicesByType.keys.toList(),
                    feasibility = if (devicesByType.containsKey(DeviceType.THERMOSTAT)) 
                        AutomationFeasibility.FULLY_SUPPORTED else AutomationFeasibility.PARTIALLY_SUPPORTED,
                    sceneType = SceneType.COMFORT
                )
            )
        }
        
        // Suggest "I'm Tired" automation if we have lights
        if (devicesByType.keys.any { it.name.contains("LIGHT") }) {
            suggestions.add(
                AutomationSuggestion(
                    name = "I'm Tired - Rest Mode",
                    description = "Dims lights and prepares environment for rest",
                    requiredDevices = listOf(DeviceType.LIGHT_DIMMABLE),
                    availableDevices = devicesByType.keys.toList(),
                    feasibility = AutomationFeasibility.FULLY_SUPPORTED,
                    sceneType = SceneType.COMFORT
                )
            )
        }
        
        return suggestions
    }
    
    /**
     * Get device summary for user display
     */
    fun getDeviceSummary(capabilities: List<DeviceCapability>): DeviceSummary {
        val devicesByType = capabilities.groupBy { it.deviceType }
        
        return DeviceSummary(
            totalDevices = capabilities.size,
            lightingDevices = devicesByType.keys.count { it.name.contains("LIGHT") },
            climateDevices = devicesByType.keys.count { 
                it == DeviceType.THERMOSTAT || it == DeviceType.FAN 
            },
            securityDevices = devicesByType.keys.count { 
                it == DeviceType.SMART_LOCK || it == DeviceType.MOTION_SENSOR || it == DeviceType.CAMERA 
            },
            entertainmentDevices = devicesByType.keys.count { 
                it == DeviceType.SPEAKER || it == DeviceType.ENTERTAINMENT 
            },
            highAutomationPotential = capabilities.count { 
                it.automationPotential == AutomationPotential.HIGH 
            }
        )
    }
}

/**
 * Device analysis result
 */
data class DeviceAnalysisResult(
    val totalDevices: Int,
    val deviceCapabilities: List<DeviceCapability>,
    val automationSuggestions: List<AutomationSuggestion>,
    val isSchedulingSupported: Boolean
) {
    companion object {
        fun empty() = DeviceAnalysisResult(0, emptyList(), emptyList(), false)
    }
}

/**
 * Individual device capability analysis
 */
data class DeviceCapability(
    val device: HomeDevice,
    val deviceType: DeviceType,
    val supportedCommands: List<String>,
    val supportedEvents: List<String>,
    val automationPotential: AutomationPotential
)

/**
 * Automation suggestion based on available devices
 */
data class AutomationSuggestion(
    val name: String,
    val description: String,
    val requiredDevices: List<DeviceType>,
    val availableDevices: List<DeviceType>,
    val feasibility: AutomationFeasibility,
    val sceneType: SceneType
)

/**
 * Device summary for user display
 */
data class DeviceSummary(
    val totalDevices: Int,
    val lightingDevices: Int,
    val climateDevices: Int,
    val securityDevices: Int,
    val entertainmentDevices: Int,
    val highAutomationPotential: Int
)

/**
 * Device types for automation
 */
enum class DeviceType {
    LIGHT_BASIC, LIGHT_DIMMABLE, LIGHT_COLOR_TEMP, LIGHT_COLOR,
    THERMOSTAT, FAN, WINDOW_COVERING, SMART_PLUG, SMART_LOCK,
    SPEAKER, ENTERTAINMENT, MOTION_SENSOR, TEMPERATURE_SENSOR, 
    LIGHT_SENSOR, CAMERA, DOORBELL, UNKNOWN
}

/**
 * Automation potential levels
 */
enum class AutomationPotential {
    NONE, LOW, MEDIUM, HIGH
}

/**
 * Automation feasibility levels
 */
enum class AutomationFeasibility {
    FULLY_SUPPORTED, PARTIALLY_SUPPORTED, NOT_SUPPORTED
}

/**
 * Scene types for categorization
 */
enum class SceneType {
    COMFORT, SECURITY, DAILY_ROUTINE, ENTERTAINMENT, ENERGY_SAVING
}
