package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FrequencyPreset
import com.example.data.local.MedicineEntity
import com.example.data.local.MedicineForm
import com.example.ui.components.DoseyCard
import com.example.util.DateTimeUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddMedicineSheet(
    memberId: Long,
    editingMedicine: MedicineEntity? = null,
    defaultAdvanceMinutes: Int = 5,
    onDismiss: () -> Unit,
    onSave: (MedicineEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = DateTimeUtils.todayEpochDay()

    var name by remember { mutableStateOf(editingMedicine?.name ?: "") }
    var dosage by remember { mutableStateOf(editingMedicine?.dosage ?: "1 pill") }
    var instructions by remember { mutableStateOf(editingMedicine?.instructions ?: "After food") }
    var selectedForm by remember {
        mutableStateOf(
            editingMedicine?.formType?.let { runCatching { MedicineForm.valueOf(it) }.getOrNull() }
                ?: MedicineForm.TABLET
        )
    }
    var selectedFrequency by remember {
        mutableStateOf(
            editingMedicine?.frequencyType?.let { runCatching { FrequencyPreset.valueOf(it) }.getOrNull() }
                ?: FrequencyPreset.ONCE_DAILY
        )
    }

    val initialTimes = remember(editingMedicine) {
        editingMedicine?.scheduledMinutesList() ?: listOf(8 * 60)
    }
    val selectedTimes = remember { mutableStateListOf<Int>().apply { addAll(initialTimes) } }

    var startEpochDay by remember { mutableStateOf(editingMedicine?.startDateEpochDay ?: today) }
    var endEpochDay by remember { mutableStateOf(editingMedicine?.endDateEpochDay) }
    var expiryEpochDay by remember { mutableStateOf(editingMedicine?.expiryDateEpochDay) }

    var stockCount by remember { mutableIntStateOf(editingMedicine?.remainingQuantity ?: 30) }
    var refillThreshold by remember { mutableIntStateOf(editingMedicine?.refillThreshold ?: 5) }
    var reminderBeforeMin by remember {
        mutableIntStateOf(editingMedicine?.reminderMinutesBefore ?: defaultAdvanceMinutes)
    }
    var notificationsEnabled by remember {
        mutableStateOf(editingMedicine?.notificationsEnabled ?: true)
    }

    var errorText by remember { mutableStateOf<String?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }
    var datePickerTarget by remember { mutableStateOf<String?>(null) } // "START", "END", "EXPIRY"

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingMedicine == null) "Quick Add Medicine" else "Edit Medicine",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            // Step 1: Name & Quick Form
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text("Medicine Name (e.g. Metformin)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("medicine_name_input")
            )

            Text("Type of Medicine", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MedicineForm.entries.forEach { form ->
                    FilterChip(
                        selected = selectedForm == form,
                        onClick = {
                            selectedForm = form
                            if (form == MedicineForm.SYRUP) dosage = "5 ml"
                            else if (form == MedicineForm.DROPS) dosage = "2 drops"
                            else if (dosage == "5 ml" || dosage == "2 drops") dosage = "1 pill"
                        },
                        label = { Text(form.label) },
                        modifier = Modifier.height(44.dp)
                    )
                }
            }

            // Step 2: Easy 1-Tap Dosage
            Text("Dosage (Tap a shortcut or type)", style = MaterialTheme.typography.titleMedium)
            val quickDosages = listOf("1 pill", "2 pills", "1/2 pill", "5 ml", "10 ml", "500 mg")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickDosages.forEach { preset ->
                    FilterChip(
                        selected = dosage.equals(preset, ignoreCase = true),
                        onClick = { dosage = preset },
                        label = { Text(preset) },
                        modifier = Modifier.height(44.dp)
                    )
                }
            }
            OutlinedTextField(
                value = dosage,
                onValueChange = { dosage = it },
                label = { Text("Dosage") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("medicine_dosage_input")
            )

            val quickInstructions = listOf("After food", "Before food", "With water", "At bedtime")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickInstructions.forEach { tip ->
                    FilterChip(
                        selected = instructions.equals(tip, ignoreCase = true),
                        onClick = { instructions = tip },
                        label = { Text(tip) },
                        modifier = Modifier.height(44.dp)
                    )
                }
            }

            // Step 3: Frequency & Schedule Times
            Text("How often per day?", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FrequencyPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedFrequency == preset,
                        onClick = {
                            selectedFrequency = preset
                            if (preset != FrequencyPreset.CUSTOM) {
                                selectedTimes.clear()
                                preset.defaultTimesCsv.split(",").forEach { t ->
                                    selectedTimes.add(DateTimeUtils.parseTimeMinutes(t))
                                }
                            }
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.height(44.dp)
                    )
                }
            }

            Text("Reminder Times (Tap to toggle)", style = MaterialTheme.typography.titleMedium)
            val commonTimes = listOf(8 * 60, 12 * 60, 13 * 60 + 30, 18 * 60, 20 * 60, 21 * 60 + 30)
            val displayTimes = (commonTimes + selectedTimes).distinct().sorted()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayTimes.forEach { min ->
                    val isSelected = selectedTimes.contains(min)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSelected && selectedTimes.size > 1) {
                                selectedTimes.remove(min)
                            } else if (!isSelected) {
                                selectedTimes.add(min)
                                selectedTimes.sort()
                            }
                            selectedFrequency = FrequencyPreset.CUSTOM
                        },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else null,
                        label = { Text(DateTimeUtils.formatTime12h(min)) },
                        modifier = Modifier.height(44.dp)
                    )
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Filled.AccessTime, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Custom Time")
                }
            }

            // Step 4: Start Date, End Date & Expiry Date
            Text("Schedule Dates & Expiry", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = endEpochDay == null,
                    onClick = { endEpochDay = null },
                    label = { Text("Ongoing") },
                    modifier = Modifier.height(44.dp)
                )
                listOf(7L, 14L, 30L).forEach { days ->
                    val targetEnd = startEpochDay + days - 1
                    FilterChip(
                        selected = endEpochDay == targetEnd,
                        onClick = { endEpochDay = targetEnd },
                        label = { Text("$days days") },
                        modifier = Modifier.height(44.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { datePickerTarget = "START" },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Start: ${DateTimeUtils.formatEpochDay(startEpochDay)}", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { datePickerTarget = "END" },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = endEpochDay?.let { "End: ${DateTimeUtils.formatEpochDay(it)}" } ?: "End: Ongoing",
                        maxLines = 1
                    )
                }
            }

            OutlinedButton(
                onClick = { datePickerTarget = "EXPIRY" },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = expiryEpochDay?.let { "Expiry Date: ${DateTimeUtils.formatEpochDay(it)}" }
                        ?: "Set Expiry Date (Optional)"
                )
            }

            // Step 5: Refill Stock & 5-Min Reminder Options
            DoseyCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Quantity in Pack", style = MaterialTheme.typography.titleSmall)
                            Text("Tracks refills automatically", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (stockCount > 0) stockCount-- }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease stock")
                            }
                            Text(
                                text = "$stockCount",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(onClick = { stockCount += 5 }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase stock by 5")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Refill Alert When Left", style = MaterialTheme.typography.titleSmall)
                            Text("Warns when stock is low", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (refillThreshold > 1) refillThreshold-- }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease refill threshold")
                            }
                            Text(
                                text = "$refillThreshold",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(onClick = { refillThreshold++ }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase refill threshold")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dose Notifications", style = MaterialTheme.typography.titleSmall)
                            Text("Alert ${reminderBeforeMin}m before + at exact time", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { notificationsEnabled = it }
                        )
                    }

                    if (notificationsEnabled) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15).forEach { min ->
                                FilterChip(
                                    selected = reminderBeforeMin == min,
                                    onClick = { reminderBeforeMin = min },
                                    label = { Text("$min min before") }
                                )
                            }
                        }
                    }
                }
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        errorText = "Please enter the medicine name."
                        return@Button
                    }
                    val timesCsv = selectedTimes.sorted().joinToString(",") {
                        DateTimeUtils.formatTime24h(it)
                    }
                    val entity = MedicineEntity(
                        id = editingMedicine?.id ?: 0L,
                        memberId = memberId,
                        name = cleanName,
                        dosage = dosage.trim().ifEmpty { "1 dose" },
                        instructions = instructions.trim(),
                        formType = selectedForm.name,
                        frequencyType = selectedFrequency.name,
                        scheduleTimesCsv = timesCsv,
                        startDateEpochDay = startEpochDay,
                        endDateEpochDay = endEpochDay,
                        remainingQuantity = stockCount,
                        totalPackQuantity = maxOf(editingMedicine?.totalPackQuantity ?: stockCount, stockCount),
                        refillThreshold = refillThreshold,
                        expiryDateEpochDay = expiryEpochDay,
                        reminderMinutesBefore = reminderBeforeMin,
                        notificationsEnabled = notificationsEnabled,
                        isActive = true
                    )
                    onSave(entity)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("save_medicine_button")
            ) {
                Text(
                    text = if (editingMedicine == null) "Save Medicine & Reminders" else "Update Medicine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(initialHour = 9, initialMinute = 0, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Pick Dose Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minutes = timePickerState.hour * 60 + timePickerState.minute
                        if (!selectedTimes.contains(minutes)) {
                            selectedTimes.add(minutes)
                            selectedTimes.sort()
                        }
                        selectedFrequency = FrequencyPreset.CUSTOM
                        showTimePicker = false
                    }
                ) { Text("Add Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (datePickerTarget != null) {
        val initialEpochDay = when (datePickerTarget) {
            "START" -> startEpochDay
            "END" -> endEpochDay ?: today
            else -> expiryEpochDay ?: (today + 90)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialEpochDay * 86_400_000L + 43_200_000L
        )
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMillis = datePickerState.selectedDateMillis
                        if (pickedMillis != null) {
                            val pickedEpochDay = pickedMillis / 86_400_000L
                            when (datePickerTarget) {
                                "START" -> startEpochDay = pickedEpochDay
                                "END" -> endEpochDay = pickedEpochDay
                                "EXPIRY" -> expiryEpochDay = pickedEpochDay
                            }
                        }
                        datePickerTarget = null
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { datePickerTarget = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
