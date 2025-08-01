package com.favdevs.homcareassist.view.homecare

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.favdevs.homcareassist.data.models.RoutineType
import com.favdevs.homcareassist.ui.theme.HomeCareAssistTheme
import com.favdevs.homcareassist.viewmodel.homecare.HealthRoutineViewModel
import com.favdevs.homcareassist.viewmodel.homecare.RoutineReminder
import com.favdevs.homcareassist.viewmodel.homecare.RoutineSummary
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Modern daily routines screen matching main page design
 */
@Composable
fun RoutinesView(
    healthRoutineViewModel: HealthRoutineViewModel,
    onBackClick: () -> Unit = {},
    onAddRoutineClick: () -> Unit = {}
) {
    val upcomingRoutines by healthRoutineViewModel.upcomingRoutines.collectAsState()
    val todaySummary by healthRoutineViewModel.getTodaySummary().collectAsState(
        initial = RoutineSummary(0, 0, 0, 0f)
    )
    val isLoading by healthRoutineViewModel.isLoading.collectAsState()

    // Filter state
    var selectedFilter by remember { mutableStateOf<RoutineType?>(null) }

    // Filter routines based on selected filter
    val filteredRoutines = remember(upcomingRoutines, selectedFilter) {
        if (selectedFilter == null) {
            upcomingRoutines
        } else {
            upcomingRoutines.filter { it.type == selectedFilter }
        }
    }

    // Create default routines if none exist
    LaunchedEffect(Unit) {
        if (upcomingRoutines.isEmpty()) {
            healthRoutineViewModel.createDefaultRoutines()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Modern Header
        item {
            ModernRoutinesHeader(onBackClick = onBackClick)
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        color = Color(0xFF4CAF50)
                    )
                }
            }
        } else {
            // Today's summary
            item {
                TodaySummaryCard(summary = todaySummary)
            }

            // Today's routines
            item {
                TodaysRoutinesCard(
                    routines = filteredRoutines,
                    onRoutineCompleted = { routineId ->
                        healthRoutineViewModel.markRoutineCompleted(routineId)
                    }
                )
            }

            // Routine categories
            item {
                RoutineCategoriesCard(
                    healthRoutineViewModel = healthRoutineViewModel,
                    selectedFilter = selectedFilter,
                    onFilterChange = { newFilter -> selectedFilter = newFilter }
                )
            }

            // Add routine button
            item {
                AddRoutineButton {
                    onAddRoutineClick()
                }
            }

            // Follow-up reminders button
            item {
                FollowUpButton {
                    healthRoutineViewModel.generateFollowUpReminders()
                }
            }
        }
    }
}

@Composable
private fun ModernRoutinesHeader(onBackClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .background(
                        Color(0xFF2A2A2A),
                        RoundedCornerShape(12.dp)
                    )
                    .size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daily Routines",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Stay healthy with daily habits",
                    fontSize = 14.sp,
                    color = Color(0xFFB0B0B0)
                )
            }

            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFF4CAF50),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun TodaySummaryCard(summary: RoutineSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Today's Progress",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ModernSummaryItem(
                    value = summary.completed.toString(),
                    label = "Completed",
                    color = Color(0xFF4CAF50),
                    icon = Icons.Default.CheckCircle
                )

                ModernSummaryItem(
                    value = summary.remaining.toString(),
                    label = "Remaining",
                    color = Color(0xFFFF9800),
                    icon = Icons.Default.PlayArrow
                )

                ModernSummaryItem(
                    value = "${(summary.completionRate * 100).toInt()}%",
                    label = "Progress",
                    color = Color(0xFF2196F3),
                    icon = Icons.Default.Star
                )
            }
        }
    }
}

@Composable
private fun ModernSummaryItem(
    value: String,
    label: String,
    color: Color,
    icon: ImageVector
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF2A2A2A)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color(0xFFB0B0B0)
            )
        }
    }
}

@Composable
private fun TodaysRoutinesCard(
    routines: List<RoutineReminder>,
    onRoutineCompleted: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Today's Routines",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (routines.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "All done!",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Text(
                            text = "No routines scheduled for today",
                            fontSize = 14.sp,
                            color = Color(0xFFB0B0B0),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                routines.forEach { routine ->
                    RoutineReminderItem(
                        routine = routine,
                        onCompleted = { onRoutineCompleted(routine.routineId) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun RoutineReminderItem(
    routine: RoutineReminder,
    onCompleted: () -> Unit
) {
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF2A2A2A)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = getRoutineIcon(routine.type),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = if (routine.isCompleted) Color(0xFF4CAF50) else Color(0xFFFF9800)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = routine.description,
                        fontSize = 14.sp,
                        color = Color(0xFFB0B0B0)
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (routine.isCompleted) Color(0xFF4CAF50) else Color(0xFFFF9800)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = timeFormat.format(routine.scheduledTime),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!routine.isCompleted) {
                Button(
                    onClick = onCompleted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mark Complete",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Completed",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Completed! ✓",
                        fontSize = 16.sp,
                        color = Color(0xFF4CAF50),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineCategoriesCard(
    healthRoutineViewModel: HealthRoutineViewModel,
    selectedFilter: RoutineType?,
    onFilterChange: (RoutineType?) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Routine Categories",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryButton(
                    icon = Icons.Default.Favorite,
                    title = "Hydration",
                    modifier = Modifier.weight(1f)
                ) {
                    // Create a quick hydration routine
                    healthRoutineViewModel.createQuickHydrationRoutine()
                }

                CategoryButton(
                    icon = Icons.Default.PlayArrow,
                    title = "Exercise",
                    modifier = Modifier.weight(1f),
                    isSelected = selectedFilter == RoutineType.EXERCISE
                ) {
                    onFilterChange(if (selectedFilter == RoutineType.EXERCISE) null else RoutineType.EXERCISE)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryButton(
                    icon = Icons.Default.DateRange,
                    title = "Doctor Appointment",
                    modifier = Modifier.weight(1f)
                ) {
                    // Create a sample doctor appointment for demo
                    healthRoutineViewModel.createDoctorAppointment(
                        doctorName = "Smith",
                        appointmentType = "Check-up",
                        appointmentDate = "2024-12-20", // Tomorrow for demo
                        appointmentTime = "14:00",
                        location = "Medical Center",
                        notes = "Annual wellness check"
                    )
                }

                CategoryButton(
                    icon = Icons.Default.Settings,
                    title = "Test Smart Lights",
                    modifier = Modifier.weight(1f)
                ) {
                    // Test smart light system
                    healthRoutineViewModel.testSmartLights()
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryButton(
                    icon = Icons.Default.Favorite,
                    title = "Meals",
                    modifier = Modifier.weight(1f),
                    isSelected = selectedFilter == RoutineType.MEAL
                ) {
                    onFilterChange(if (selectedFilter == RoutineType.MEAL) null else RoutineType.MEAL)
                }

                CategoryButton(
                    icon = Icons.Default.Star,
                    title = "Sleep",
                    modifier = Modifier.weight(1f),
                    isSelected = selectedFilter == RoutineType.SLEEP
                ) {
                    onFilterChange(if (selectedFilter == RoutineType.SLEEP) null else RoutineType.SLEEP)
                }
            }
        }
    }
}

@Composable
private fun CategoryButton(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(80.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            else
                MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AddRoutineButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "Add New Routine",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun FollowUpButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Check My Progress",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// Helper function to get appropriate icon for routine type
private fun getRoutineIcon(type: RoutineType): ImageVector {
    return when (type) {
        RoutineType.HYDRATION -> Icons.Default.Favorite
        RoutineType.EXERCISE -> Icons.Default.PlayArrow
        RoutineType.MEDICATION -> Icons.Default.Favorite
        RoutineType.MEAL -> Icons.Default.Favorite
        RoutineType.SLEEP -> Icons.Default.Star
        RoutineType.APPOINTMENT -> Icons.Default.DateRange
        RoutineType.CUSTOM -> Icons.Default.Settings
    }
}
