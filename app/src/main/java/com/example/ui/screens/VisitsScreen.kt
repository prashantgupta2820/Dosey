package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DoctorAppointmentEntity
import com.example.ui.components.DoseyCard
import com.example.ui.components.MascotEmptyState
import com.example.util.DateTimeUtils

@Composable
fun VisitsScreen(
    memberId: Long,
    appointments: List<DoctorAppointmentEntity>,
    onSaveAppointment: (DoctorAppointmentEntity) -> Unit,
    onToggleCompleted: (DoctorAppointmentEntity) -> Unit,
    onDeleteAppointment: (Long) -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Doctor Visits",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Keep track of checkups & questions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("add_visit_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Visit")
                    }
                }
            }

            if (appointments.isEmpty()) {
                item {
                    MascotEmptyState(
                        title = "No doctor visits scheduled",
                        subtitle = "Save upcoming doctor appointments, clinic addresses, and visit reminders offline.",
                        actionLabel = "Add Doctor Visit",
                        onAction = { showAddSheet = true },
                        testTag = "empty_add_visit_button"
                    )
                }
            } else {
                items(appointments, key = { it.id }) { appt ->
                    DoseyCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("visit_card_${appt.id}"),
                        containerColor = if (appt.isCompleted) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Filled.MedicalServices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "Dr. ${appt.doctorName}",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        if (appt.specialty.isNotBlank()) {
                                            Text(
                                                text = appt.specialty,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onDeleteAppointment(appt.id) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete visit",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            Text(
                                text = DateTimeUtils.formatDateTime(appt.appointmentDateTimeMillis),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (appt.clinicLocation.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = appt.clinicLocation,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            if (appt.notes.isNotBlank()) {
                                Text(
                                    text = "Notes: ${appt.notes}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OutlinedButton(
                                onClick = { onToggleCompleted(appt) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("toggle_visit_done_${appt.id}")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (appt.isCompleted) "Completed (Tap to Reopen)" else "Mark Visit Completed")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddAppointmentSheet(
            memberId = memberId,
            onDismiss = { showAddSheet = false },
            onSave = {
                onSaveAppointment(it)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddAppointmentSheet(
    memberId: Long,
    onDismiss: () -> Unit,
    onSave: (DoctorAppointmentEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = DateTimeUtils.todayEpochDay()

    var doctorName by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("") }
    var clinicLocation by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedEpochDay by remember { mutableStateOf(today + 1) }
    var selectedMinutes by remember { mutableIntStateOf(10 * 60) }
    var reminderMinutesBefore by remember { mutableIntStateOf(60) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add Doctor Visit", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = doctorName,
                onValueChange = {
                    doctorName = it
                    errorMsg = null
                },
                label = { Text("Doctor Name (e.g. Dr. Patel)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visit_doctor_input")
            )

            OutlinedTextField(
                value = specialty,
                onValueChange = { specialty = it },
                label = { Text("Specialty (e.g. Cardiologist, GP)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = clinicLocation,
                onValueChange = { clinicLocation = it },
                label = { Text("Clinic / Hospital Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(DateTimeUtils.formatEpochDay(selectedEpochDay), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Filled.AccessTime, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(DateTimeUtils.formatTime12h(selectedMinutes), maxLines = 1)
                }
            }

            Text("Remind me before visit", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30 to "30 min", 60 to "1 hour", 180 to "3 hours", 1440 to "1 day").forEach { (min, label) ->
                    FilterChip(
                        selected = reminderMinutesBefore == min,
                        onClick = { reminderMinutesBefore = min },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Questions or Notes for Doctor") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val clean = doctorName.trim().removePrefix("Dr.").removePrefix("Dr").trim()
                    if (clean.isEmpty()) {
                        errorMsg = "Please enter the doctor's name."
                        return@Button
                    }
                    val millis = DateTimeUtils.epochDayToMillis(selectedEpochDay, selectedMinutes)
                    onSave(
                        DoctorAppointmentEntity(
                            memberId = memberId,
                            doctorName = clean,
                            specialty = specialty.trim(),
                            clinicLocation = clinicLocation.trim(),
                            appointmentDateTimeMillis = millis,
                            notes = notes.trim(),
                            reminderMinutesBefore = reminderMinutesBefore
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("save_visit_button")
            ) {
                Text("Save Doctor Visit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = selectedEpochDay * 86_400_000L + 43_200_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { selectedEpochDay = it / 86_400_000L }
                    showDatePicker = false
                }) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = selectedMinutes / 60,
            initialMinute = selectedMinutes % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Visit Time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    selectedMinutes = state.hour * 60 + state.minute
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}
