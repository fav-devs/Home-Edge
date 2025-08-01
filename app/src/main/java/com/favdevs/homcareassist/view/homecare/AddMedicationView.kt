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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.favdevs.homcareassist.ui.theme.HomeCareAssistTheme
import com.favdevs.homcareassist.viewmodel.homecare.MedicationViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Screen for adding a new medication with elderly-friendly interface
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMedicationView(
    medicationViewModel: MedicationViewModel,
    onBackClick: () -> Unit = {},
    onMedicationAdded: () -> Unit = {}
) {
    var medicationName by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var prescribedBy by remember { mutableStateOf("") }
    var timesPerDay by remember { mutableStateOf(1) }
    var selectedTimes by remember { mutableStateOf(listOf("08:00")) }

    val isLoading by medicationViewModel.isLoading.collectAsState()

    HomeCareAssistTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            AddMedicationHeader(onBackClick = onBackClick)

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
                    // Medication Name
                    Column {
                        Text(
                            text = "Medication Name",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = medicationName,
                            onValueChange = { medicationName = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter medication name") },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Dosage
                    Column {
                        Text(
                            text = "Dosage",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = dosage,
                            onValueChange = { dosage = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("e.g., 10mg, 1 tablet") },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Times per day
                    Column {
                        Text(
                            text = "How many times per day?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            for (i in 1..4) {
                                FilterChip(
                                    onClick = {
                                        timesPerDay = i
                                        selectedTimes = getDefaultTimesForFrequency(i)
                                    },
                                    label = {
                                        Text(
                                            text = "$i time${if (i > 1) "s" else ""}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    },
                                    selected = timesPerDay == i,
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    // Time selection
                    if (timesPerDay > 0) {
                        Column {
                            Text(
                                text = "When to take it?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            selectedTimes.forEachIndexed { index, time ->
                                TimeSelectionCard(
                                    time = time,
                                    label = getTimeLabel(index, timesPerDay),
                                    onTimeChange = { newTime ->
                                        selectedTimes = selectedTimes.toMutableList().apply {
                                            set(index, newTime)
                                        }
                                    }
                                )
                                if (index < selectedTimes.size - 1) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }

                    // Instructions
                    Column {
                        Text(
                            text = "Instructions (Optional)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = instructions,
                            onValueChange = { instructions = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("e.g., Take with food") },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2
                        )
                    }

                    // Prescribed by
                    Column {
                        Text(
                            text = "Prescribed by (Optional)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = prescribedBy,
                            onValueChange = { prescribedBy = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Doctor's name") },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save button
            Button(
                onClick = {
                    if (medicationName.isNotBlank() && dosage.isNotBlank()) {
                        medicationViewModel.addMedication(
                            name = medicationName,
                            dosage = dosage,
                            instructions = instructions.ifBlank { "Take as prescribed" },
                            timesPerDay = timesPerDay,
                            scheduleHours = selectedTimes,
                            prescribedBy = prescribedBy.ifBlank { null }
                        )
                        onMedicationAdded()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                enabled = medicationName.isNotBlank() && dosage.isNotBlank() && !isLoading,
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
                        text = "Save Medication",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AddMedicationHeader(onBackClick: () -> Unit) {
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
            text = "Add Medication",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun TimeSelectionCard(
    time: String,
    label: String,
    onTimeChange: (String) -> Unit
) {
    var showTimePicker by remember { mutableStateOf(false) }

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
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = formatTime(time),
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

    if (showTimePicker) {
        TimePickerDialog(
            currentTime = time,
            onTimeSelected = { newTime ->
                onTimeChange(newTime)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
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
    val calendar = Calendar.getInstance()
    val timeParts = currentTime.split(":")
    val hour = if (timeParts.size >= 2) timeParts[0].toIntOrNull() ?: 8 else 8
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
private fun getDefaultTimesForFrequency(frequency: Int): List<String> {
    return when (frequency) {
        1 -> listOf("08:00")
        2 -> listOf("08:00", "20:00")
        3 -> listOf("08:00", "14:00", "20:00")
        4 -> listOf("08:00", "12:00", "16:00", "20:00")
        else -> listOf("08:00")
    }
}

private fun getTimeLabel(index: Int, total: Int): String {
    return when (total) {
        1 -> "Morning"
        2 -> if (index == 0) "Morning" else "Evening"
        3 -> when (index) {
            0 -> "Morning"
            1 -> "Afternoon"
            else -> "Evening"
        }

        4 -> when (index) {
            0 -> "Morning"
            1 -> "Noon"
            2 -> "Afternoon"
            else -> "Evening"
        }

        else -> "Time ${index + 1}"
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
