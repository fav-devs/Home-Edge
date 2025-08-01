/*
 * Copyright 2024 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.favdevs.homcareassist.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Represents a smart home device connected to the system
 */
@Entity(tableName = "smart_devices")
data class SmartDevice(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: DeviceType,
    val room: String,
    val isOnline: Boolean = true,
    val isEnabled: Boolean = true,
    val lastSeen: Long = System.currentTimeMillis(),
    val deviceInfo: String = "", // JSON string for device-specific info
    val userId: String
)

/**
 * Types of smart home devices supported
 */
enum class DeviceType(val displayName: String, val icon: String) {
    LIGHT("Light", "💡"),
    THERMOSTAT("Thermostat", "🌡️"),
    LOCK("Smart Lock", "🔒"),
    CAMERA("Security Camera", "📹"),
    SPEAKER("Smart Speaker", "🔊"),
    SENSOR("Sensor", "📡"),
    SWITCH("Smart Switch", "🔌"),
    FAN("Smart Fan", "🌀"),
    BLINDS("Smart Blinds", "🪟"),
    DOORBELL("Smart Doorbell", "🔔"),
    SMOKE_DETECTOR("Smoke Detector", "🚨"),
    MOTION_SENSOR("Motion Sensor", "👁️"),
    UNKNOWN("Unknown Device", "❓")
}

/**
 * Device state for different device types
 */
@Entity(tableName = "device_states")
data class DeviceState(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val deviceId: String,
    val property: String, // e.g., "brightness", "temperature", "locked"
    val value: String,    // JSON string for the value
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * Smart home rooms for organization
 */
@Entity(tableName = "smart_rooms")
data class SmartRoom(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val icon: String = "🏠",
    val userId: String,
    val deviceCount: Int = 0
)

/**
 * Device automation rules
 */
@Entity(tableName = "automation_rules")
data class AutomationRule(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val trigger: String,     // JSON string for trigger conditions
    val actions: String,     // JSON string for actions to perform
    val isEnabled: Boolean = true,
    val userId: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Device control commands
 */
data class DeviceCommand(
    val deviceId: String,
    val action: String,
    val parameters: Map<String, Any> = emptyMap()
)

/**
 * Device discovery result
 */
data class DiscoveredDevice(
    val id: String,
    val name: String,
    val type: DeviceType,
    val room: String = "Unknown",
    val isConnectable: Boolean = true,
    val signalStrength: Int = 100, // 0-100
    val manufacturer: String = "Unknown",
    val model: String = "Unknown"
)

/**
 * Smart home scene/preset
 */
@Entity(tableName = "smart_scenes")
data class SmartScene(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val icon: String,
    val description: String,
    val deviceActions: String, // JSON string of device actions
    val isEnabled: Boolean = true,
    val userId: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Common smart home scenes for elderly users
 */
enum class CommonScene(
    val sceneName: String,
    val icon: String,
    val description: String
) {
    GOOD_MORNING("Good Morning", "🌅", "Turn on lights, adjust temperature"),
    BEDTIME("Bedtime", "🌙", "Dim lights, lock doors, set night temperature"),
    MEDICATION_TIME("Medication Time", "💊", "Bright lights, reminder sounds"),
    EMERGENCY("Emergency", "🚨", "All lights on, unlock doors, alert family"),
    AWAY("Away from Home", "🚗", "Turn off lights, lock doors, arm security"),
    WELCOME_HOME("Welcome Home", "🏠", "Turn on lights, comfortable temperature"),
    MOVIE_TIME("Movie Time", "🎬", "Dim lights, close blinds"),
    EXERCISE_TIME("Exercise Time", "🏃", "Bright lights, energizing music")
}

/**
 * Device capability definitions
 */
enum class DeviceCapability(val capabilityName: String) {
    ON_OFF("OnOff"),
    BRIGHTNESS("Brightness"),
    COLOR("Color"),
    TEMPERATURE("Temperature"),
    LOCK("Lock"),
    VOLUME("Volume"),
    MOTION_DETECTION("MotionDetection"),
    CAMERA_STREAM("CameraStream"),
    OPEN_CLOSE("OpenClose"),
    FAN_SPEED("FanSpeed"),
    TIMER("Timer"),
    SCHEDULE("Schedule")
}

/**
 * Device status for UI display
 */
data class DeviceStatus(
    val device: SmartDevice,
    val isOnline: Boolean,
    val primaryState: String, // e.g., "On", "Locked", "72°F"
    val secondaryState: String = "", // Additional info
    val batteryLevel: Int? = null, // 0-100 if battery powered
    val lastActivity: String = "" // Human readable last activity
)
