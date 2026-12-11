package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.DoctorAppointmentEntity
import com.example.data.local.DoseStatus
import com.example.data.local.MedicineEntity
import com.example.ui.DoseyUiState
import com.example.ui.ScheduledDoseItem
import com.example.ui.components.DoseStatusPill
import com.example.ui.components.DoseyCard
import com.example.ui.components.MascotEmptyState
import com.example.util.DateTimeUtils

@Composable
fun TodayScreen(
    uiState: DoseyUiState,
    onSelectDay: (Long) -> Unit,
    onMarkDose: (ScheduledDoseItem, DoseStatus) -> Unit,
    onQuickRefill: (MedicineEntity) -> Unit,
    onAddMedicineClick: () -> Unit,
    onOpenVisits: () -> Unit
) {
    val today = DateTimeUtils.todayEpochDay()
    val dayStrip = (-1L..5L).map { today + it }
    val progress = if (uiState.totalCountToday > 0) {
        uiState.takenCountToday.toFloat() / uiState.totalCountToday.toFloat()
    } else {
        0f
    }
    val nextVisit = uiState.appointments.firstOrNull {
        !it.isCompleted && it.appointmentDateTimeMillis >= System.currentTimeMillis() - 3_600_000L
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Dashboard Progress & Next Dose Hero Card
            item {
                DoseyCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Today's Progress",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (uiState.totalCountToday == 0) {
                                        "No doses scheduled today"
                                    } else {
                                        "${uiState.takenCountToday} of ${uiState.totalCountToday} doses taken"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = if (uiState.totalCountToday == 0) "0%" else "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        val nextDose = uiState.nextUpcomingDose
                        if (nextDose != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsActive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                        Column {
                                            Text(
                                                text = "Next: ${nextDose.medicine.name} (${nextDose.medicine.dosage})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${DateTimeUtils.formatTime12h(nextDose.timeMinutes)} • Alert ${nextDose.medicine.reminderMinutesBefore}m before & on time",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { onMarkDose(nextDose, DoseStatus.TAKEN) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("hero_take_next_button")
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Take")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Refill / Expiry / Doctor Visit Alerts
            item {
                AnimatedVisibility(
                    visible = uiState.lowStockMedicines.isNotEmpty() ||
                        uiState.expiringMedicines.isNotEmpty() ||
                        nextVisit != null
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.lowStockMedicines.forEach { med ->
                            DoseyCard(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Filled.Inventory2,
                                            contentDescription = "Refill warning",
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Column {
                                            Text(
                                                text = "Refill Soon: ${med.name}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Text(
                                                text = "Only ${med.remainingQuantity} left",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onQuickRefill(med) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("quick_refill_${med.id}")
                                    ) {
                                        Text("+30 Refill")
                                    }
                                }
                            }
                        }

                        uiState.expiringMedicines.forEach { med ->
                            val expiry = med.expiryDateEpochDay ?: today
                            val daysLeft = expiry - today
                            DoseyCard(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.WarningAmber,
                                        contentDescription = "Expiry warning",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Column {
                                        Text(
                                            text = if (daysLeft < 0) "Expired: ${med.name}" else "Expiring Soon: ${med.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = if (daysLeft < 0) {
                                                "Expired on ${DateTimeUtils.formatEpochDay(expiry)} — replace safely."
                                            } else {
                                                "Expires in $daysLeft day(s) (${DateTimeUtils.formatEpochDay(expiry)})."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (nextVisit != null) {
                            UpcomingDoctorBanner(visit = nextVisit, onOpenVisits = onOpenVisits)
                        }
                    }
                }
            }

            // 3. 7-Day Date Selector Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = DateTimeUtils.formatDayHeader(uiState.selectedEpochDay),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(dayStrip) { day ->
                            val isSelected = day == uiState.selectedEpochDay
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = if (isSelected) null else androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectDay(day) }
                                    .testTag("day_chip_$day")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (day == today) "Today\n•" else DateTimeUtils.formatShortDay(day),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Daily Scheduled Doses or Empty State
            if (uiState.medicines.isEmpty()) {
                item {
                    MascotEmptyState(
                        title = "Ready to track your medicines",
                        subtitle = "Add your medicines in seconds with big buttons, 5-minute heads-up alerts, and refill tracking.",
                        actionLabel = "Add First Medicine",
                        onAction = onAddMedicineClick,
                        testTag = "empty_add_medicine_button"
                    )
                }
            } else if (uiState.scheduledDoses.isEmpty()) {
                item {
                    DoseyCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Medication,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No doses scheduled for this day",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Select another date above or tap + Add to schedule a new medicine.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.scheduledDoses,
                    key = { "${it.medicine.id}_${it.epochDay}_${it.timeMinutes}" }
                ) { item ->
                    ScheduledDoseCard(
                        item = item,
                        onMarkDose = onMarkDose
                    )
                }
            }

            // Quick Add button at bottom of list as well
            if (uiState.medicines.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = onAddMedicineClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("today_add_medicine_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Quick Add Medicine", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingDoctorBanner(
    visit: DoctorAppointmentEntity,
    onOpenVisits: () -> Unit
) {
    DoseyCard(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upcoming_visit_banner"),
        onClick = onOpenVisits
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Filled.Event,
                contentDescription = "Doctor visit",
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Doctor Visit: Dr. ${visit.doctorName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = DateTimeUtils.formatDateTime(visit.appointmentDateTimeMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = "View",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun ScheduledDoseCard(
    item: ScheduledDoseItem,
    onMarkDose: (ScheduledDoseItem, DoseStatus) -> Unit
) {
    val med = item.medicine
    val timeText = DateTimeUtils.formatTime12h(item.timeMinutes)

    DoseyCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dose_card_${med.id}_${item.timeMinutes}"),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                DoseStatusPill(status = item.status)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = med.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${med.dosage} • ${med.formType.lowercase().replaceFirstChar { it.uppercase() }}" +
                        if (med.instructions.isNotBlank()) " • ${med.instructions}" else "",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Alert ${med.reminderMinutesBefore}m before & at $timeText • ${med.remainingQuantity} left in stock",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Large, unmissable elderly-friendly Taken / Skip / Missed buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isTaken = item.status == DoseStatus.TAKEN
                val isSkipped = item.status == DoseStatus.SKIPPED
                val isMissed = item.status == DoseStatus.MISSED

                Button(
                    onClick = { onMarkDose(item, DoseStatus.TAKEN) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTaken) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("mark_taken_${med.id}_${item.timeMinutes}")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isTaken) "Taken ✓" else "Taken", maxLines = 1)
                }

                OutlinedButton(
                    onClick = { onMarkDose(item, DoseStatus.SKIPPED) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isSkipped) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("mark_skip_${med.id}_${item.timeMinutes}")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Skip", maxLines = 1)
                }

                OutlinedButton(
                    onClick = { onMarkDose(item, DoseStatus.MISSED) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isMissed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
                        contentColor = if (isMissed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("mark_missed_${med.id}_${item.timeMinutes}")
                ) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Missed", maxLines = 1)
                }
            }
        }
    }
}
