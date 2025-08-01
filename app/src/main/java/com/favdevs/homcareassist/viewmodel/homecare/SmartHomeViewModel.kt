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

package com.favdevs.homcareassist.viewmodel.homecare

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.models.DeviceStatus
import com.favdevs.homcareassist.data.models.DeviceType
import com.favdevs.homcareassist.data.models.DiscoveredDevice
import com.favdevs.homcareassist.data.models.SmartDevice
import com.favdevs.homcareassist.data.models.SmartRoom
import com.favdevs.homcareassist.data.models.SmartScene
import com.favdevs.homcareassist.service.SmartHomeControlService
import com.favdevs.homcareassist.service.SmartHomeDiscoveryService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for managing smart home devices and controls
 */
class SmartHomeViewModel(
    private val database: HomeCareDatabase,
    private val userId: String,
    private val context: Context? = null
) : ViewModel() {

    private val discoveryService = context?.let { SmartHomeDiscoveryService(it, database) }
    private val controlService = context?.let { SmartHomeControlService(it, database) }
    private val smartHomeDao = database.smartHomeDao()

    // UI State
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private val _selectedRoom = MutableStateFlow("All Rooms")
    val selectedRoom: StateFlow<String> = _selectedRoom.asStateFlow()

    // Data flows
    val allDevices: StateFlow<List<SmartDevice>> = smartHomeDao.getAllDevices(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val enabledDevices: StateFlow<List<SmartDevice>> = smartHomeDao.getEnabledDevices(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val allRooms: StateFlow<List<SmartRoom>> = smartHomeDao.getAllRooms(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val allScenes: StateFlow<List<SmartScene>> = smartHomeDao.getEnabledScenes(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    // Filtered devices based on selected room
    val filteredDevices: StateFlow<List<SmartDevice>> = combine(
        allDevices,
        selectedRoom
    ) { devices, room ->
        if (room == "All Rooms") {
            devices
        } else {
            devices.filter { it.room == room }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    // Device statistics
    val deviceStats: StateFlow<DeviceStatistics> = combine(
        allDevices,
        allRooms
    ) { devices, rooms ->
        DeviceStatistics(
            totalDevices = devices.size,
            onlineDevices = devices.count { it.isOnline },
            totalRooms = rooms.size,
            devicesByType = devices.groupBy { it.type }.mapValues { it.value.size }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), DeviceStatistics())

    init {
        // Initialize default setup if no devices exist
        viewModelScope.launch {
            val deviceCount = smartHomeDao.getTotalDeviceCount(userId)
            if (deviceCount == 0) {
                discoveryService?.initializeDefaultSetup(userId)
            }
        }
    }

    /**
     * Start device discovery
     */
    fun startDeviceDiscovery() {
        if (discoveryService == null) return

        viewModelScope.launch {
            _isDiscovering.value = true
            try {
                discoveryService.discoverDevices().collect { devices ->
                    _discoveredDevices.value = devices
                }
            } catch (e: Exception) {
                // Handle discovery error
            } finally {
                _isDiscovering.value = false
            }
        }
    }

    /**
     * Add a discovered device
     */
    fun addDevice(discoveredDevice: DiscoveredDevice) {
        if (discoveryService == null) return

        viewModelScope.launch {
            _isLoading.value = true
            try {
                discoveryService.addDevice(discoveredDevice, userId)
                // Remove from discovered devices list
                _discoveredDevices.value =
                    _discoveredDevices.value.filter { it.id != discoveredDevice.id }
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Remove a device
     */
    fun removeDevice(deviceId: String) {
        if (discoveryService == null) return

        viewModelScope.launch {
            _isLoading.value = true
            try {
                discoveryService.removeDevice(deviceId)
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Toggle a device (on/off, lock/unlock, etc.)
     */
    fun toggleDevice(deviceId: String) {
        if (controlService == null) return

        viewModelScope.launch {
            controlService.toggleDevice(deviceId).collect { success ->
                if (!success) {
                    // Handle error - could show toast or update UI
                }
            }
        }
    }

    /**
     * Set device brightness
     */
    fun setBrightness(deviceId: String, brightness: Int) {
        if (controlService == null) return

        viewModelScope.launch {
            controlService.setBrightness(deviceId, brightness).collect { success ->
                // Handle result
            }
        }
    }

    /**
     * Set thermostat temperature
     */
    fun setTemperature(deviceId: String, temperature: Int) {
        if (controlService == null) return

        viewModelScope.launch {
            controlService.setTemperature(deviceId, temperature).collect { success ->
                // Handle result
            }
        }
    }

    /**
     * Execute a smart scene
     */
    fun executeScene(sceneId: String) {
        if (controlService == null) return

        viewModelScope.launch {
            _isLoading.value = true
            try {
                controlService.executeScene(sceneId).collect { success ->
                    // Handle result
                }
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Execute emergency scene
     */
    fun executeEmergencyScene() {
        if (controlService == null) return

        viewModelScope.launch {
            controlService.executeEmergencyScene(userId).collect { success ->
                // Handle result
            }
        }
    }

    /**
     * Execute bedtime scene
     */
    fun executeBedtimeScene() {
        if (controlService == null) return

        viewModelScope.launch {
            controlService.executeBedtimeScene(userId).collect { success ->
                // Handle result
            }
        }
    }

    /**
     * Execute good morning scene
     */
    fun executeGoodMorningScene() {
        if (controlService == null) return

        viewModelScope.launch {
            controlService.executeGoodMorningScene(userId).collect { success ->
                // Handle result
            }
        }
    }

    /**
     * Set selected room filter
     */
    fun setSelectedRoom(room: String) {
        _selectedRoom.value = room
    }

    /**
     * Get device status for display
     */
    suspend fun getDeviceStatus(deviceId: String): DeviceStatus? {
        return controlService?.getDeviceStatus(deviceId)
    }

    /**
     * Update device enabled state
     */
    fun toggleDeviceEnabled(deviceId: String) {
        viewModelScope.launch {
            val device = smartHomeDao.getDevice(deviceId)
            if (device != null) {
                val updatedDevice = device.copy(isEnabled = !device.isEnabled)
                smartHomeDao.updateDevice(updatedDevice)
            }
        }
    }
}

/**
 * Data class for device statistics
 */
data class DeviceStatistics(
    val totalDevices: Int = 0,
    val onlineDevices: Int = 0,
    val totalRooms: Int = 0,
    val devicesByType: Map<DeviceType, Int> = emptyMap()
)
