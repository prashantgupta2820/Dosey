package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MedicineEntity
import com.example.ui.components.DoseyCard
import com.example.ui.components.MascotEmptyState
import com.example.util.DateTimeUtils

@Composable
fun MedicinesScreen(
    medicines: List<MedicineEntity>,
    onAddClick: () -> Unit,
    onEditClick: (MedicineEntity) -> Unit,
    onRefillClick: (MedicineEntity, Int) -> Unit,
    onDeleteClick: (MedicineEntity) -> Unit
) {
    val today = DateTimeUtils.todayEpochDay()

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
                            text = "Medicines & Refills",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${medicines.size} active schedule(s)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onAddClick,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("medicines_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (medicines.isEmpty()) {
                item {
                    MascotEmptyState(
                        title = "No medicines added yet",
                        subtitle = "Store dosages, start/end dates, refill counts, and expiry alerts offline.",
                        actionLabel = "Add Medicine",
                        onAction = onAddClick,
                        testTag = "medicines_empty_add"
                    )
                }
            } else {
                items(medicines, key = { it.id }) { med ->
                    val stockFraction = if (med.totalPackQuantity > 0) {
                        (med.remainingQuantity.toFloat() / med.totalPackQuantity.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val isLowStock = med.remainingQuantity <= med.refillThreshold
                    val daysToExpiry = med.expiryDateEpochDay?.let { it - today }
                    val isExpiring = daysToExpiry != null && daysToExpiry <= 14L

                    DoseyCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("medicine_item_${med.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(med.name, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "${med.dosage} • ${med.instructions}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onEditClick(med) }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit ${med.name}")
                                    }
                                    IconButton(onClick = { onDeleteClick(med) }) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete ${med.name}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            val timesLabel = med.scheduledMinutesList().joinToString(" • ") {
                                DateTimeUtils.formatTime12h(it)
                            }
                            Text(
                                text = "Times: $timesLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Dates: ${DateTimeUtils.formatEpochDay(med.startDateEpochDay)} → " +
                                    (med.endDateEpochDay?.let { DateTimeUtils.formatEpochDay(it) } ?: "Ongoing"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Stock & Refill Bar
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Stock: ${med.remainingQuantity} left",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isLowStock) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                    )
                                    med.expiryDateEpochDay?.let { exp ->
                                        Text(
                                            text = "Exp: ${DateTimeUtils.formatEpochDay(exp)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isExpiring) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { stockFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = if (isLowStock) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }

                            if (isLowStock || isExpiring) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isLowStock) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Inventory2,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                                Text(
                                                    "Refill Alert",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                        }
                                    }
                                    if (isExpiring) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.errorContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.WarningAmber,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                                Text(
                                                    if ((daysToExpiry ?: 0) < 0) "Expired" else "Expiring Soon",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onRefillClick(med, 30) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("refill_30_${med.id}")
                                ) {
                                    Text("+30 Refill")
                                }
                                OutlinedButton(
                                    onClick = { onEditClick(med) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Edit Schedule")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
