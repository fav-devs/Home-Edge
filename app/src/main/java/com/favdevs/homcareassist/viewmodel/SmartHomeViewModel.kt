package com.favdevs.homcareassist.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.favdevs.homcareassist.HomeApp
import com.favdevs.homcareassist.data.models.DeviceCommand
import com.favdevs.homcareassist.data.models.DiscoveredDevice
import com.favdevs.homcareassist.data.models.SmartDevice
import com.favdevs.homcareassist.data.models.SmartRoom
import com.google.home.Structure
import com.google.home.HomeDevice
import com.google.home.Room
import com.google.home.DeviceType
import com.google.home.Trait
import com.google.home.ConnectivityState
import com.google.home.automation.UnknownDeviceType
import com.google.home.matter.standard.OnOff
import com.google.home.matter.standard.LevelControl
import com.google.home.matter.standard.LevelControlTrait
import com.google.home.matter.standard.Thermostat
import com.google.home.matter.standard.ThermostatTrait
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * UI state for smart home management using real Google Home API
 */
data class SmartHomeUiState(
    val structures: List<Structure> = emptyList(),
    val selectedStructure: Structure? = null,
    val rooms: List<Room> = emptyList(),
    val devices: List<HomeDevice> = emptyList(),
    val devicesWithoutRooms: List<HomeDevice> = emptyList(),
    val isLoading: Boolean = false,
    val isConnected: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for smart home management using real Google Home API
 * Based on the sample app pattern for authentic Google Home integration
 */
class SmartHomeViewModel(
    private val homeApp: HomeApp
) : ViewModel() {

    companion object {
        private const val TAG = "SmartHomeViewModel"
    }

    private val _uiState = MutableStateFlow(SmartHomeUiState())
    val uiState: StateFlow<SmartHomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // Wait for authentication before subscribing to structures
            if (homeApp.permissionsManager.isSignedIn.value) {
                launch { subscribeToStructures() }
            }
            // Subscribe when authentication completes
            homeApp.permissionsManager.isSignedIn.collect { isSignedIn ->
                if (isSignedIn) {
                    launch { subscribeToStructures() }
                }
            }
        }
    }

    /**
     * Subscribe to structures from Google Home API
     */
    private suspend fun subscribeToStructures() {
        try {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            homeApp.homeClient.structures().collect { structureSet ->
                val structures = structureSet.toList()
                _uiState.value = _uiState.value.copy(
                    structures = structures,
                    isLoading = false,
                    isConnected = structures.isNotEmpty()
                )

                // Auto-select first structure if none selected
                if (_uiState.value.selectedStructure == null && structures.isNotEmpty()) {
                    selectStructure(structures.first())
                }
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = "Failed to load structures: ${e.message}"
            )
        }
    }

    /**
     * Select a structure and subscribe to its rooms and devices
     */
    fun selectStructure(structure: Structure) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(selectedStructure = structure)

            // Subscribe to rooms and devices for this structure
            launch { subscribeToRooms(structure) }
            launch { subscribeToDevices(structure) }
        }
    }

    /**
     * Subscribe to rooms in the selected structure
     */
    private suspend fun subscribeToRooms(structure: Structure) {
        try {
            structure.rooms().collect { roomSet ->
                val roomsList = roomSet.toList()
                _uiState.value = _uiState.value.copy(rooms = roomsList)
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                error = "Failed to load rooms: ${e.message}"
            )
        }
    }

    /**
     * Subscribe to devices in the selected structure
     */
    private suspend fun subscribeToDevices(structure: Structure) {
        try {
            structure.devices().collect { deviceSet ->
                val devicesList = deviceSet.toList()

                // Simplified room filtering for now
                val devicesWithoutRoomsList = emptyList<HomeDevice>()

                _uiState.value = _uiState.value.copy(
                    devices = devicesList,
                    devicesWithoutRooms = devicesWithoutRoomsList
                )
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                error = "Failed to load devices: ${e.message}"
            )
        }
    }

    /**
     * Toggle a Google Home device on/off using real Google Home API
     */
    fun toggleDevice(device: HomeDevice) {
        viewModelScope.launch {
            try {
                // Get the device's primary type and traits
                val deviceTypes = device.types().first()
                var primaryType: DeviceType = UnknownDeviceType()

                // Find the primary type
                for (type in deviceTypes) {
                    if (type.metadata.isPrimaryType) {
                        primaryType = type
                        break
                    }
                }

                // If no primary type found but only one type, use it
                if (primaryType is UnknownDeviceType && deviceTypes.size == 1) {
                    primaryType = deviceTypes.first()
                }

                // Check if device is online
                val isOnline = primaryType.metadata.sourceConnectivity.connectivityState == ConnectivityState.ONLINE ||
                        primaryType.metadata.sourceConnectivity.connectivityState == ConnectivityState.PARTIALLY_ONLINE

                if (!isOnline) {
                    _uiState.value = _uiState.value.copy(
                        error = "Device ${device.name} is offline"
                    )
                    return@launch
                }

                // Get traits and find OnOff trait
                val traits = primaryType.traits()
                val onOffTrait = traits.find { it is OnOff } as? OnOff

                if (onOffTrait != null) {
                    // Toggle the device based on current state
                    if (onOffTrait.onOff == true) {
                        onOffTrait.off()
                    } else {
                        onOffTrait.on()
                    }

                    _uiState.value = _uiState.value.copy(error = null)
                } else {
                    _uiState.value = _uiState.value.copy(
                        error = "Device ${device.name} doesn't support on/off control"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error controlling device: ${e.message}"
                )
            }
        }
    }

    /**
     * Adjust a Google Home device (brightness, temperature, etc.) using real Google Home API
     */
    fun adjustDevice(device: HomeDevice, value: Int) {
        viewModelScope.launch {
            try {
                // Get the device's primary type and traits
                val deviceTypes = device.types().first()
                var primaryType: DeviceType = UnknownDeviceType()

                // Find the primary type
                for (type in deviceTypes) {
                    if (type.metadata.isPrimaryType) {
                        primaryType = type
                        break
                    }
                }

                // If no primary type found but only one type, use it
                if (primaryType is UnknownDeviceType && deviceTypes.size == 1) {
                    primaryType = deviceTypes.first()
                }

                // Check if device is online
                val isOnline = primaryType.metadata.sourceConnectivity.connectivityState == ConnectivityState.ONLINE ||
                        primaryType.metadata.sourceConnectivity.connectivityState == ConnectivityState.PARTIALLY_ONLINE

                if (!isOnline) {
                    _uiState.value = _uiState.value.copy(
                        error = "Device ${device.name} is offline"
                    )
                    return@launch
                }

                // Get traits and find appropriate adjustment trait
                val traits = primaryType.traits()
                val levelControlTrait = traits.find { it is LevelControl } as? LevelControl
                val thermostatTrait = traits.find { it is Thermostat } as? Thermostat

                when {
                    levelControlTrait != null -> {
                        // Adjust brightness/level (0-254 range for Matter)
                        val adjustedValue = (value.coerceIn(0, 100) * 254 / 100).toUByte()
                        levelControlTrait.moveToLevelWithOnOff(
                            level = adjustedValue,
                            transitionTime = null,
                            optionsMask = LevelControlTrait.OptionsBitmap(),
                            optionsOverride = LevelControlTrait.OptionsBitmap()
                        )
                        _uiState.value = _uiState.value.copy(error = null)
                    }

                    thermostatTrait != null -> {
                        // Adjust temperature setpoint
                        val currentSetpoint = thermostatTrait.occupiedCoolingSetpoint ?: thermostatTrait.occupiedHeatingSetpoint
                        val newSetpoint = currentSetpoint?.let { (it + value * 100).toShort() } // Temperature in hundredths of degrees

                        if (newSetpoint != null) {
                            thermostatTrait.update {
                                if (thermostatTrait.systemMode == ThermostatTrait.SystemModeEnum.Cool) {
                                    setOccupiedCoolingSetpoint(newSetpoint)
                                } else {
                                    setOccupiedHeatingSetpoint(newSetpoint)
                                }
                            }
                            _uiState.value = _uiState.value.copy(error = null)
                        } else {
                            _uiState.value = _uiState.value.copy(
                                error = "Unable to adjust thermostat setpoint"
                            )
                        }
                    }

                    else -> {
                        _uiState.value = _uiState.value.copy(
                            error = "Device ${device.name} doesn't support adjustment"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error adjusting device: ${e.message}"
                )
            }
        }
    }

    /**
     * Activate a scene (simplified for now)
     */
    fun activateScene(sceneName: String) {
        viewModelScope.launch {
            try {
                // Simplified scene activation for now
                executeSceneFallback(sceneName)

                _uiState.value = _uiState.value.copy(
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error activating scene: ${e.message}"
                )
            }
        }
    }

    /**
     * Refresh structures and devices
     */
    fun refreshDevices() {
        viewModelScope.launch {
            subscribeToStructures()
        }
    }

    /**
     * Clear any error messages
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    /**
     * Get devices in a specific room
     */
    fun getDevicesInRoom(room: Room): List<HomeDevice> {
        // Simplified implementation for now
        return _uiState.value.devices
    }

    /**
     * Check if user is authenticated with Google Home
     */
    fun isAuthenticated(): Boolean {
        return homeApp.permissionsManager.isSignedIn.value
    }

    /**
     * Get device connectivity state
     */
    suspend fun isDeviceOnline(device: HomeDevice): Boolean {
        return try {
            val deviceTypes = device.types().first()
            var primaryType: DeviceType = UnknownDeviceType()

            // Find the primary type
            for (type in deviceTypes) {
                if (type.metadata.isPrimaryType) {
                    primaryType = type
                    break
                }
            }

            // If no primary type found but only one type, use it
            if (primaryType is UnknownDeviceType && deviceTypes.size == 1) {
                primaryType = deviceTypes.first()
            }

            primaryType.metadata.sourceConnectivity.connectivityState == ConnectivityState.ONLINE ||
                    primaryType.metadata.sourceConnectivity.connectivityState == ConnectivityState.PARTIALLY_ONLINE
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Get device on/off state
     */
    suspend fun getDeviceOnOffState(device: HomeDevice): Boolean? {
        return try {
            val deviceTypes = device.types().first()
            var primaryType: DeviceType = UnknownDeviceType()

            // Find the primary type
            for (type in deviceTypes) {
                if (type.metadata.isPrimaryType) {
                    primaryType = type
                    break
                }
            }

            // If no primary type found but only one type, use it
            if (primaryType is UnknownDeviceType && deviceTypes.size == 1) {
                primaryType = deviceTypes.first()
            }

            // Get OnOff trait
            val traits = primaryType.traits()
            val onOffTrait = traits.find { it is OnOff } as? OnOff
            onOffTrait?.onOff
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Request device commissioning using Google Home API
     */
    fun requestCommissioning() {
        viewModelScope.launch {
            try {
                // Use the HomeApp's commissioning manager
                homeApp.commissioningManager.requestCommissioning()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to start commissioning: ${e.message}"
                )
            }
        }
    }

    /**
     * Turn on a specific device (for emergency protocols)
     */
    fun turnOnDevice(device: HomeDevice) {
        viewModelScope.launch {
            try {
                // Get the device's primary type and traits
                val deviceTypes = device.types().first()
                var primaryType: DeviceType = UnknownDeviceType()

                // deviceTypes is likely a Set<DeviceType>, not a Flow
                primaryType = deviceTypes.firstOrNull { type -> type.metadata.isPrimaryType }
                    ?: deviceTypes.firstOrNull()
                    ?: UnknownDeviceType()

                // Check if device is online
                val isOnline = primaryType.metadata.sourceConnectivity.connectivityState == ConnectivityState.ONLINE ||
                        primaryType.metadata.sourceConnectivity.connectivityState == ConnectivityState.PARTIALLY_ONLINE

                if (!isOnline) {
                    Log.w(TAG, "Device ${device.name} is offline, cannot turn on")
                    return@launch
                }

                // Get traits and find OnOff trait
                val traits = primaryType.traits()
                val onOffTrait = traits.find { it is OnOff } as? OnOff

                if (onOffTrait != null) {
                    onOffTrait.on()
                    Log.d(TAG, "Device turned on: ${device.name}")
                } else {
                    Log.w(TAG, "Device ${device.name} does not support on/off control")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error turning on device: ${device.name}", e)
            }
        }
    }

    /**
     * Fallback scene execution when Google Home automations are not available
     */
    private suspend fun executeSceneFallback(sceneName: String) {
        try {
            val devices = _uiState.value.devices

            when (sceneName.lowercase()) {
                "good morning", "morning" -> {
                    // Turn on lights, adjust temperature
                    devices.take(2).forEach { device -> toggleDevice(device) }
                }
                "good night", "bedtime" -> {
                    // Dim lights, lock doors
                    devices.take(2).forEach { device -> toggleDevice(device) }
                }
                "i'm cold", "warm up" -> {
                    // Adjust thermostat, turn on heaters
                    devices.take(1).forEach { device -> adjustDevice(device, 22) }
                }
                else -> {
                    Log.d(TAG, "Scene fallback executed for: $sceneName")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in scene fallback execution", e)
        }
    }
}
