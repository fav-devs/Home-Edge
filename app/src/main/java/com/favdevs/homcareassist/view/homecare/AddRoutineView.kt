package com.favdevs.homcareassist.view.homecare

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.favdevs.homcareassist.data.models.RoutineType
import com.favdevs.homcareassist.ui.theme.HomeCareAssistTheme
import com.favdevs.homcareassist.viewmodel.homecare.HealthRoutineViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Screen for adding a new health routine with elderly-friendly interface
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRoutineView(
    healthRoutineViewModel: HealthRoutineViewModel,
    onBackClick: () -> Unit = {},
    onRoutineAdded: () -> Unit = {}
) {
    var routineTitle by remember { mutableStateOf("") }
    var routineDescription by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(RoutineType.HYDRATION) }
    var scheduledTime by remember { mutableStateOf("09:00") }
    var selectedDays by remember { mutableStateOf(listOf(1, 2, 3, 4, 5, 6, 7)) } // All days
    var reminderMinutes by remember { mutableStateOf(5) }
    var voicePrompt by remember { mutableStateOf("") }
    var showTimePicker by remember { mutableStateOf(false) }

    val isLoading by healthRoutineViewModel.isLoading.collectAsState()

    HomeCareAssistTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            AddRoutineHeader(onBackClick = onBackClick)

            Spacer(modifier = Modifier.height(24.dp))

            // Form
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Routine Type Selection
                    Column {
                        Text(
                            text = "What type of routine?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        RoutineTypeSelector(
                            selectedType = selectedType,
                            onTypeSelected = { selectedType = it }
                        )
                    }

                    // Routine Title
                    Column {
                        Text(
                            text = "Routine Name",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = routineTitle,
                            onValueChange = { routineTitle = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(getPlaceholderForType(selectedType)) },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Description
                    Column {
                        Text(
                            text = "Description",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = routineDescription,
                            onValueChange = { routineDescription = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Brief description of the routine") },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2
                        )
                    }

                    // Time Selection
                    Column {
                        Text(
                            text = "What time?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Scheduled Time",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = formatTime(scheduledTime),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                TextButton(
                                    onClick = { showTimePicker = true }
                                ) {
                                    Text(
                                        text = "Change",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Days of Week
                    Column {
                        Text(
                            text = "Which days?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        DaySelector(
                            selectedDays = selectedDays,
                            onDaysChanged = { selectedDays = it }
                        )
                    }

                    // Reminder Settings
                    Column {
                        Text(
                            text = "Reminder",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0, 5, 10, 15).forEach { minutes ->
                                FilterChip(
                                    onClick = { reminderMinutes = minutes },
                                    label = {
                                        Text(
                                            text = if (minutes == 0) "No reminder" else "$minutes min before",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    },
                                    selected = reminderMinutes == minutes
                                )
                            }
                        }
                    }

                    // Voice Prompt (Optional)
                    Column {
                        Text(
                            text = "Custom Voice Message (Optional)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = voicePrompt,
                            onValueChange = { voicePrompt = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("What should I say to remind you?") },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save button
            Button(
                onClick = {
                    if (routineTitle.isNotBlank() && routineDescription.isNotBlank()) {
                        healthRoutineViewModel.addRoutine(
                            title = routineTitle,
                            description = routineDescription,
                            type = selectedType,
                            scheduledTime = scheduledTime,
                            daysOfWeek = selectedDays,
                            reminderMinutesBefore = reminderMinutes,
                            voicePrompt = voicePrompt
                        )
                        onRoutineAdded()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                enabled = routineTitle.isNotBlank() && routineDescription.isNotBlank() && !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Save Routine",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Time Picker Dialog
    if (showTimePicker) {
        TimePickerDialog(
            currentTime = scheduledTime,
            onTimeSelected = { newTime ->
                scheduledTime = newTime
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@Composable
private fun AddRoutineHeader(onBackClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = "Add Routine",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun RoutineTypeSelector(
    selectedType: RoutineType,
    onTypeSelected: (RoutineType) -> Unit
) {
    val routineTypes = listOf(
        RoutineType.HYDRATION to Pair(Icons.Default.Favorite, "Hydration"),
        RoutineType.EXERCISE to Pair(Icons.Default.PlayArrow, "Exercise"),
        RoutineType.MEAL to Pair(Icons.Default.Favorite, "Meal"),
        RoutineType.SLEEP to Pair(Icons.Default.Star, "Sleep"),
        RoutineType.APPOINTMENT to Pair(Icons.Default.DateRange, "Appointment"),
        RoutineType.CUSTOM to Pair(Icons.Default.Settings, "Custom")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        routineTypes.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (type, iconAndLabel) ->
                    val (icon, label) = iconAndLabel
                    TypeChip(
                        icon = icon,
                        label = label,
                        isSelected = selectedType == type,
                        onClick = { onTypeSelected(type) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Fill remaining space if row has fewer than 3 items
                repeat(3 - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TypeChip(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = if (isSelected)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected)
                    MaterialTheme.colorScheme.onPrimaryContainer
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DaySelector(
    selectedDays: List<Int>,
    onDaysChanged: (List<Int>) -> Unit
) {
    val days = listOf(
        1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu",
        5 to "Fri", 6 to "Sat", 7 to "Sun"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        days.forEach { (dayNum, dayLabel) ->
            FilterChip(
                onClick = {
                    val newDays = if (selectedDays.contains(dayNum)) {
                        selectedDays - dayNum
                    } else {
                        selectedDays + dayNum
                    }
                    onDaysChanged(newDays)
                },
                label = { Text(dayLabel, style = MaterialTheme.typography.bodySmall) },
                selected = selectedDays.contains(dayNum),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    currentTime: String,
    onTimeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    // Parse current time or use default
    val timeParts = currentTime.split(":")
    val hour = if (timeParts.size >= 2) timeParts[0].toIntOrNull() ?: 9 else 9
    val minute = if (timeParts.size >= 2) timeParts[1].toIntOrNull() ?: 0 else 0

    val timePickerState = rememberTimePickerState(
        initialHour = hour,
        initialMinute = minute,
        is24Hour = false
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Select Time",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            val selectedTime = String.format(
                                Locale.getDefault(),
                                "%02d:%02d",
                                timePickerState.hour,
                                timePickerState.minute
                            )
                            onTimeSelected(selectedTime)
                        }
                    ) {
                        Text("OK")
                    }
                }
            }
        }
    }
}

// Helper functions
private fun getPlaceholderForType(type: RoutineType): String {
    return when (type) {
        RoutineType.HYDRATION -> "e.g., Morning Water"
        RoutineType.EXERCISE -> "e.g., Morning Walk"
        RoutineType.MEAL -> "e.g., Breakfast"
        RoutineType.SLEEP -> "e.g., Bedtime Routine"
        RoutineType.APPOINTMENT -> "e.g., Doctor Visit"
        RoutineType.CUSTOM -> "e.g., Check Blood Pressure"
        else -> "Enter routine name"
    }
}

private fun formatTime(time: String): String {
    val parts = time.split(":")
    val hour = parts[0].toInt()
    val minute = parts[1].toInt()
    val amPm = if (hour < 12) "AM" else "PM"
    val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
    return String.format("%d:%02d %s", displayHour, minute, amPm)
}
