package com.favdevs.homcareassist.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Configuration for scene automations - stores which devices are selected for each scene
 */
@Entity(tableName = "automation_configs")
data class AutomationConfig(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val sceneType: String, // SceneIntent name (e.g., "IM_COLD", "GOOD_MORNING")
    val deviceIds: String, // JSON array of selected device IDs
    val isConfigured: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Device compatibility for different scene types
 */
data class DeviceCompatibility(
    val deviceType: DeviceType,
    val isCompatible: Boolean,
    val supportedActions: List<String>,
    val description: String
)

/**
 * Scene device selection for configuration
 */
data class SceneDeviceSelection(
    val device: SmartDevice,
    val isSelected: Boolean,
    val compatibility: DeviceCompatibility,
    val suggestedAction: String? = null
)

/**
 * Scene configuration data
 */
data class SceneConfiguration(
    val sceneType: String,
    val sceneName: String,
    val description: String,
    val icon: String,
    val compatibleDeviceTypes: List<DeviceType>,
    val isConfigured: Boolean = false,
    val selectedDevices: List<SmartDevice> = emptyList()
)

/**
 * Get device compatibility for different scenes
 */
object SceneDeviceCompatibility {
    
    fun getCompatibilityForScene(sceneType: String, deviceType: DeviceType): DeviceCompatibility {
        return when (sceneType) {
            "IM_COLD" -> when (deviceType) {
                DeviceType.THERMOSTAT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("increase_temperature"), 
                    "Increase temperature to 75°F"
                )
                DeviceType.LIGHT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("turn_on", "set_warm_color"), 
                    "Set warm, dimmed lighting"
                )
                DeviceType.BLINDS -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("close"), 
                    "Close to keep heat in"
                )
                DeviceType.FAN -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("turn_off"), 
                    "Turn off to avoid cooling"
                )
                else -> DeviceCompatibility(deviceType, false, emptyList(), "Not compatible")
            }
            
            "IM_TIRED" -> when (deviceType) {
                DeviceType.LIGHT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("dim", "turn_off"), 
                    "Dim lights for relaxation"
                )
                DeviceType.THERMOSTAT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("set_temperature"), 
                    "Set comfortable sleep temperature"
                )
                DeviceType.BLINDS -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("close"), 
                    "Close for privacy"
                )
                DeviceType.SPEAKER -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("turn_off", "play_sleep_sounds"), 
                    "Turn off or play sleep sounds"
                )
                else -> DeviceCompatibility(deviceType, false, emptyList(), "Not compatible")
            }
            
            "GOOD_MORNING" -> when (deviceType) {
                DeviceType.LIGHT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("turn_on", "brighten"), 
                    "Turn on bright lights"
                )
                DeviceType.BLINDS -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("open"), 
                    "Open to let in natural light"
                )
                DeviceType.THERMOSTAT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("set_temperature"), 
                    "Set comfortable day temperature"
                )
                DeviceType.SPEAKER -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("play_music", "morning_briefing"), 
                    "Play morning music or news"
                )
                else -> DeviceCompatibility(deviceType, false, emptyList(), "Not compatible")
            }
            
            "GOOD_NIGHT" -> when (deviceType) {
                DeviceType.LIGHT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("turn_off", "dim"), 
                    "Turn off most lights, keep hallway dim"
                )
                DeviceType.LOCK -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("lock"), 
                    "Lock doors for security"
                )
                DeviceType.THERMOSTAT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("set_night_temperature"), 
                    "Set cool temperature for sleep"
                )
                DeviceType.BLINDS -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("close"), 
                    "Close for privacy and darkness"
                )
                else -> DeviceCompatibility(deviceType, false, emptyList(), "Not compatible")
            }
            
            "IM_HUNGRY" -> when (deviceType) {
                DeviceType.LIGHT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("turn_on", "brighten"), 
                    "Bright kitchen lighting for cooking"
                )
                else -> DeviceCompatibility(deviceType, false, emptyList(), "Not compatible")
            }
            
            "EMERGENCY" -> when (deviceType) {
                DeviceType.LIGHT -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("turn_on", "max_brightness"), 
                    "Turn on all lights for visibility"
                )
                DeviceType.LOCK -> DeviceCompatibility(
                    deviceType, true, 
                    listOf("unlock"), 
                    "Unlock doors for emergency access"
                )
                else -> DeviceCompatibility(deviceType, false, emptyList(), "Not compatible")
            }
            
            else -> DeviceCompatibility(deviceType, false, emptyList(), "Scene not supported")
        }
    }
    
    fun getCompatibleDeviceTypes(sceneType: String): List<DeviceType> {
        return DeviceType.values().filter { deviceType ->
            getCompatibilityForScene(sceneType, deviceType).isCompatible
        }
    }
}
