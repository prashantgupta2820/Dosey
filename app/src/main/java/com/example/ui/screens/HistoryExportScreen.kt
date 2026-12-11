package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.ui.components.DoseStatusPill
import com.example.ui.components.DoseyCard
import com.example.ui.components.MascotEmptyState
import com.example.util.DateTimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryExportScreen(
    memberName: String,
    logs: List<DoseLogEntity>,
    onBuildSummaryText: () -> String,
    onBuildCsvText: () -> String,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var filterStatus by remember { mutableStateOf<String?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(onBuildCsvText().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage("Medication history CSV saved!")
            }.onFailure {
                onShowMessage("Could not save file.")
            }
        }
    }

    val takenCount = logs.count { it.status == DoseStatus.TAKEN.name }
    val skippedCount = logs.count { it.status == DoseStatus.SKIPPED.name }
    val missedCount = logs.count { it.status == DoseStatus.MISSED.name }
    val adherencePercent = if (logs.isNotEmpty()) (takenCount * 100) / logs.size else 0

    val filteredLogs = remember(logs, filterStatus) {
        if (filterStatus == null) logs else logs.filter { it.status == filterStatus }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "History & Export",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            // Summary Stats Card
            item {
                DoseyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Adherence Summary ($memberName)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatBlock("Adherence", "$adherencePercent%")
                            StatBlock("Taken", "$takenCount")
                            StatBlock("Skipped", "$skippedCount")
                            StatBlock("Missed", "$missedCount")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val report = onBuildSummaryText()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Dosey Medication History - $memberName")
                                        putExtra(Intent.EXTRA_TEXT, report)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share Medication History")
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("share_history_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Share Report", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val cleanName = memberName.lowercase().replace(" ", "_")
                                    csvLauncher.launch("dosey_history_${cleanName}.csv")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("save_csv_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Save CSV", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Filter Chips
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("All (${logs.size})") }
                    )
                    FilterChip(
                        selected = filterStatus == DoseStatus.TAKEN.name,
                        onClick = { filterStatus = DoseStatus.TAKEN.name },
                        label = { Text("Taken ($takenCount)") }
                    )
                    FilterChip(
                        selected = filterStatus == DoseStatus.SKIPPED.name,
                        onClick = { filterStatus = DoseStatus.SKIPPED.name },
                        label = { Text("Skipped ($skippedCount)") }
                    )
                    FilterChip(
                        selected = filterStatus == DoseStatus.MISSED.name,
                        onClick = { filterStatus = DoseStatus.MISSED.name },
                        label = { Text("Missed ($missedCount)") }
                    )
                }
            }

            if (filteredLogs.isEmpty()) {
                item {
                    MascotEmptyState(
                        title = "No dose logs yet",
                        subtitle = "Mark medicines as Taken, Skipped, or Missed on the Today tab to build your history report."
                    )
                }
            } else {
                items(filteredLogs, key = { it.id }) { log ->
                    val statusEnum = runCatching { DoseStatus.valueOf(log.status) }.getOrDefault(DoseStatus.PENDING)
                    DoseyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.medicineNameSnapshot, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${log.dosageSnapshot} • ${DateTimeUtils.formatEpochDay(log.scheduledDateEpochDay)} at ${DateTimeUtils.formatTime12h(log.scheduledTimeMinutes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Logged: ${DateTimeUtils.formatDateTime(log.actionTimeMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DoseStatusPill(status = statusEnum)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
