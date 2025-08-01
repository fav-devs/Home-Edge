package com.favdevs.homcareassist.view.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.favdevs.homcareassist.data.models.HealthRoutine
import com.favdevs.homcareassist.data.models.Medication
import com.favdevs.homcareassist.data.models.RoutineType
import com.favdevs.homcareassist.data.models.EmergencyContact
import com.favdevs.homcareassist.data.models.ContactMethod
import com.favdevs.homcareassist.viewmodel.onboarding.UserProfile
import java.util.*

/**
 * Profile setup step for collecting user information
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupStep(
    profile: UserProfile,
    onProfileUpdate: (UserProfile) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var emergencyPhrase by remember { mutableStateOf(profile.emergencyPhrase) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var emergencyPhraseError by remember { mutableStateOf<String?>(null) }

    // Validation function
    fun validateAndProceed() {
        nameError = when {
            name.isBlank() -> "Please enter your name"
            name.length < 2 -> "Name must be at least 2 characters"
            else -> null
        }

        emergencyPhraseError = when {
            emergencyPhrase.isBlank() -> "Please enter an emergency phrase"
            emergencyPhrase.length < 3 -> "Emergency phrase must be at least 3 characters"
            else -> null
        }

        if (nameError == null && emergencyPhraseError == null) {
            // Update profile and proceed
            onProfileUpdate(profile.copy(name = name.trim(), emergencyPhrase = emergencyPhrase.trim()))
            onNext()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = "Profile",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Let's get to know you",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                nameError = null // Clear error when user types
            },
            label = { Text("Your Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Name"
                )
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = emergencyPhrase,
            onValueChange = {
                emergencyPhrase = it
                emergencyPhraseError = null // Clear error when user types
            },
            label = { Text("Emergency Phrase") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = emergencyPhraseError != null,
            supportingText = emergencyPhraseError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } }
                ?: { Text("Say this phrase to trigger emergency help", color = Color(0xFFB0B0B0)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Emergency,
                    contentDescription = "Emergency"
                )
            }
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("Back")
            }

            Button(
                onClick = { validateAndProceed() },
                enabled = name.isNotBlank() && emergencyPhrase.isNotBlank()
            ) {
                Text("Next")
            }
        }
    }
}

/**
 * Emergency contact setup step for collecting caregiver and emergency contact information
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyContactSetupStep(
    emergencyContacts: List<EmergencyContact>,
    onAddContact: (EmergencyContact) -> Unit,
    onRemoveContact: (String) -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var contactRelationship by remember { mutableStateOf("") }
    var isPrimary by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var relationshipError by remember { mutableStateOf<String?>(null) }

    // Validation function
    fun validateAndAddContact() {
        nameError = when {
            contactName.isBlank() -> "Please enter contact name"
            contactName.length < 2 -> "Name must be at least 2 characters"
            else -> null
        }

        phoneError = when {
            contactPhone.isBlank() -> "Please enter phone number"
            !contactPhone.matches(Regex("^[+]?[0-9\\s\\-()]{10,}$")) -> "Please enter a valid phone number"
            else -> null
        }

        relationshipError = when {
            contactRelationship.isBlank() -> "Please specify relationship"
            else -> null
        }

        if (nameError == null && phoneError == null && relationshipError == null) {
            val newContact = EmergencyContact(
                id = UUID.randomUUID().toString(),
                userId = "default_user", // This will be updated with actual user ID
                name = contactName,
                relationship = contactRelationship,
                phoneNumber = contactPhone,
                email = contactEmail.takeIf { it.isNotBlank() },
                isPrimary = isPrimary || emergencyContacts.isEmpty(), // First contact is always primary
                canReceiveAlerts = true,
                preferredContactMethod = ContactMethod.PHONE
            )

            onAddContact(newContact)

            // Reset form
            contactName = ""
            contactPhone = ""
            contactEmail = ""
            contactRelationship = ""
            isPrimary = false
            showAddForm = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Icon(
            imageVector = Icons.Default.ContactPhone,
            contentDescription = "Emergency Contacts",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Emergency Contacts",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Add people who can help you in case of emergency. We recommend adding at least one contact.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFB0B0B0),
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Existing contacts list
        if (emergencyContacts.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Your Emergency Contacts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    emergencyContacts.forEach { contact ->
                        EmergencyContactItem(
                            contact = contact,
                            onRemove = { onRemoveContact(contact.id) }
                        )

                        if (contact != emergencyContacts.last()) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Add contact button or form
        if (!showAddForm) {
            OutlinedButton(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Contact"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Emergency Contact")
            }
        } else {
            // Add contact form
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Add Emergency Contact",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Contact name field
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = {
                            contactName = it
                            nameError = null
                        },
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = nameError != null,
                        supportingText = nameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Name"
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Phone number field
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = {
                            contactPhone = it
                            phoneError = null
                        },
                        label = { Text("Phone Number") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = phoneError != null,
                        supportingText = phoneError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = "Phone"
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Email field (optional)
                    OutlinedTextField(
                        value = contactEmail,
                        onValueChange = { contactEmail = it },
                        label = { Text("Email (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = "Email"
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Relationship field
                    OutlinedTextField(
                        value = contactRelationship,
                        onValueChange = {
                            contactRelationship = it
                            relationshipError = null
                        },
                        label = { Text("Relationship") },
                        placeholder = { Text("e.g., Daughter, Son, Caregiver, Doctor") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = relationshipError != null,
                        supportingText = relationshipError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = "Relationship"
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Primary contact checkbox (only show if no contacts exist yet)
                    if (emergencyContacts.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = true, // First contact is always primary
                                onCheckedChange = { },
                                enabled = false
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Primary emergency contact",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB0B0B0)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Form buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                showAddForm = false
                                // Reset form
                                contactName = ""
                                contactPhone = ""
                                contactEmail = ""
                                contactRelationship = ""
                                nameError = null
                                phoneError = null
                                relationshipError = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = { validateAndAddContact() },
                            modifier = Modifier.weight(1f),
                            enabled = contactName.isNotBlank() && contactPhone.isNotBlank() && contactRelationship.isNotBlank()
                        ) {
                            Text("Add Contact")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Navigation buttons
        OnboardingNavigationButtons(
            showBack = true,
            showNext = true,
            showSkip = true,
            nextText = if (emergencyContacts.isNotEmpty()) "Continue" else "Continue",
            nextEnabled = true, // Allow proceeding even without contacts
            onBack = onBack,
            onNext = onNext,
            onSkip = onSkip
        )
    }
}

@Composable
private fun EmergencyContactItem(
    contact: EmergencyContact,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (contact.isPrimary) Icons.Default.Star else Icons.Default.Person,
                contentDescription = if (contact.isPrimary) "Primary Contact" else "Contact",
                tint = if (contact.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "${contact.relationship} • ${contact.phoneNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0B0B0)
                )

                if (contact.isPrimary) {
                    Text(
                        text = "Primary Contact",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(
                onClick = onRemove
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove Contact",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Smart home setup step with real Google Home integration
 */
@Composable
fun SmartHomeSetupStep(
    isConnected: Boolean,
    isConnecting: Boolean = false,
    connectionError: String? = null,
    onConnect: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Home,
            contentDescription = "Smart Home",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Connect Smart Home",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Connect your smart home devices to enable voice control and automation.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = Color(0xFFB0B0B0)
        )
        
        Spacer(modifier = Modifier.height(32.dp))

        // Connection status card
        when {
            isConnected -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Connected",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Google Home connected successfully!",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            isConnecting -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Connecting to Google Home...",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
            connectionError != null -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = "Error",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Connection failed",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = connectionError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
            
            Row {
                if (!isConnected && !isConnecting) {
                    OutlinedButton(onClick = onSkip) {
                        Text("Skip for now")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onConnect) {
                        Text("Connect to Google Home")
                    }
                } else if (connectionError != null && !isConnecting) {
                    OutlinedButton(onClick = onSkip) {
                        Text("Skip for now")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onConnect) {
                        Text("Try Again")
                    }
                } else if (isConnected) {
                    Button(onClick = onNext) {
                        Text("Continue")
                    }
                } else if (isConnecting) {
                    Button(
                        onClick = { /* Disabled while connecting */ },
                        enabled = false
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connecting...")
                    }
                }
            }
        }
    }
}

/**
 * Medication setup step with functional form
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationSetupStep(
    medications: List<Medication>,
    onAddMedication: (Medication) -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var medicationName by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var timesPerDay by remember { mutableStateOf("1") }
    var selectedTime by remember { mutableStateOf("08:00") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var dosageError by remember { mutableStateOf<String?>(null) }

    fun validateAndAddMedication() {
        nameError = if (medicationName.isBlank()) "Please enter medication name" else null
        dosageError = if (dosage.isBlank()) "Please enter dosage" else null

        if (nameError == null && dosageError == null) {
            val medication = Medication(
                id = UUID.randomUUID().toString(),
                userId = "current_user",
                name = medicationName.trim(),
                dosage = dosage.trim(),
                instructions = instructions.trim().ifBlank { "Take as prescribed" },
                startDate = Date(),
                timesPerDay = timesPerDay.toIntOrNull() ?: 1,
                scheduleHours = listOf(selectedTime)
            )
            onAddMedication(medication)

            // Reset form
            medicationName = ""
            dosage = ""
            instructions = ""
            timesPerDay = "1"
            selectedTime = "08:00"
            showAddForm = false
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Medication,
            contentDescription = "Medications",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Add Your Medications",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Add your medications to get reminders and track your health.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = Color(0xFFB0B0B0)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Show added medications
        if (medications.isNotEmpty()) {
            Text(
                text = "Your Medications:",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            medications.forEach { medication ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = medication.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${medication.dosage} • ${medication.timesPerDay}x daily",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (medication.instructions.isNotBlank()) {
                            Text(
                                text = medication.instructions,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Add medication form or button
        if (showAddForm) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Add Medication",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )

                    OutlinedTextField(
                        value = medicationName,
                        onValueChange = {
                            medicationName = it
                            nameError = null
                        },
                        label = { Text("Medication Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = nameError != null,
                        supportingText = nameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } }
                    )

                    OutlinedTextField(
                        value = dosage,
                        onValueChange = {
                            dosage = it
                            dosageError = null
                        },
                        label = { Text("Dosage (e.g., 10mg, 1 tablet)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = dosageError != null,
                        supportingText = dosageError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } }
                    )

                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Instructions (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Take with food, etc.") }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddForm = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = { validateAndAddMedication() },
                            modifier = Modifier.weight(1f),
                            enabled = medicationName.isNotBlank() && dosage.isNotBlank()
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        } else {
            OutlinedButton(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Medication")
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
            
            Row {
                OutlinedButton(onClick = onSkip) {
                    Text("Skip for now")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onNext) {
                    Text("Continue")
                }
            }
        }
    }
}

/**
 * Health routine setup step with functional form
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthRoutineSetupStep(
    routines: List<HealthRoutine>,
    onAddRoutine: (HealthRoutine) -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var routineTitle by remember { mutableStateOf("") }
    var routineDescription by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(RoutineType.EXERCISE) }
    var selectedTime by remember { mutableStateOf("08:00") }
    var frequency by remember { mutableStateOf("Daily") }

    var titleError by remember { mutableStateOf<String?>(null) }

    fun validateAndAddRoutine() {
        titleError = if (routineTitle.isBlank()) "Please enter routine title" else null

        if (titleError == null) {
            val routine = HealthRoutine(
                id = UUID.randomUUID().toString(),
                userId = "current_user",
                title = routineTitle.trim(),
                description = routineDescription.trim().ifBlank { "Health routine" },
                type = selectedType,
                scheduledTime = selectedTime,
                daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7), // Daily by default
                isActive = true,
                voicePrompt = "Time for your ${routineTitle.trim().lowercase()} routine!",
                createdAt = Date()
            )
            onAddRoutine(routine)

            // Reset form
            routineTitle = ""
            routineDescription = ""
            selectedType = RoutineType.EXERCISE
            selectedTime = "08:00"
            frequency = "Daily"
            showAddForm = false
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = "Health Routines",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Set Up Health Routines",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Create daily routines to maintain your health and wellness.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = Color(0xFFB0B0B0)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Show added routines
        if (routines.isNotEmpty()) {
            Text(
                text = "Your Health Routines:",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            routines.forEach { routine ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = routine.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${routine.type.name.lowercase().replaceFirstChar { it.uppercase() }} • ${routine.scheduledTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (routine.description.isNotBlank()) {
                            Text(
                                text = routine.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Add routine form or button
        if (showAddForm) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Add Health Routine",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )

                    OutlinedTextField(
                        value = routineTitle,
                        onValueChange = {
                            routineTitle = it
                            titleError = null
                        },
                        label = { Text("Routine Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = titleError != null,
                        supportingText = titleError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        placeholder = { Text("Morning walk, Evening meditation, etc.") }
                    )

                    OutlinedTextField(
                        value = routineDescription,
                        onValueChange = { routineDescription = it },
                        label = { Text("Description (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Brief description of the routine") }
                    )

                    // Routine type selection
                    Text(
                        text = "Routine Type:",
                        style = MaterialTheme.typography.labelMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoutineType.values().forEach { type ->
                            FilterChip(
                                onClick = { selectedType = type },
                                label = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                selected = selectedType == type,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddForm = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = { validateAndAddRoutine() },
                            modifier = Modifier.weight(1f),
                            enabled = routineTitle.isNotBlank()
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        } else {
            OutlinedButton(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Health Routine")
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("Back")
            }

            Row {
                OutlinedButton(onClick = onSkip) {
                    Text("Skip for now")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onNext) {
                    Text("Continue")
                }
            }
        }
    }
}

/**
 * Completion step
 */
@Composable
fun CompletionStep(
    userName: String,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Complete",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Welcome to HomeCare Assist, ${userName.ifBlank { "User" }}!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "You're all set! Your personal health assistant is ready to help you manage your medications, routines, and smart home.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = Color(0xFFB0B0B0),
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onComplete,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Get Started", style = MaterialTheme.typography.titleMedium)
        }
    }
}
