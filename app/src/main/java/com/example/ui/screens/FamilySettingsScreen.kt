package com.example.ui.screens

import android.app.AlarmManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.UserSettings
import com.example.notifications.DoseyNotificationHelper
import com.example.ui.CloudSyncStatus
import com.example.ui.components.DoseyCard
import com.example.ui.components.MemberAvatarBadge

@Composable
fun FamilySettingsScreen(
    userDisplayName: String,
    userEmail: String?,
    cloudSyncStatus: CloudSyncStatus,
    settings: UserSettings,
    members: List<FamilyMemberEntity>,
    activeMember: FamilyMemberEntity?,
    onSwitchMember: (Long) -> Unit,
    onAddFamilyMember: (name: String, relationship: String, ageNotes: String, colorIndex: Int) -> Unit,
    onDeleteFamilyMember: (FamilyMemberEntity) -> Unit,
    onToggleLargeText: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectAlarmDuration: (Int) -> Unit,
    onStopAlarm: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTestNotification: () -> Unit,
    onShowMessage: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val websiteUrl = stringResource(R.string.dosey_website_url)
    var showAddMemberDialog by remember { mutableStateOf(false) }

    val hasNotificationPermission = DoseyNotificationHelper.hasNotificationPermission(context)
    val canExactAlarms = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        } else true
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
            // Google Account & Sync Banner
            item {
                DoseyCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName.ifBlank { "Google Account" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = when (cloudSyncStatus) {
                                    is CloudSyncStatus.Synced -> "Cloud backup active (${cloudSyncStatus.cloudMedicineCount} synced)"
                                    CloudSyncStatus.Syncing -> "Syncing with Google Cloud..."
                                    is CloudSyncStatus.Error -> "Offline mode (will sync when online)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Icon(
                            Icons.Filled.CloudDone,
                            contentDescription = "Google Cloud Sync",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Family & Settings", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Profiles, large text, contrast & reminders",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showAddMemberDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_family_member_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Family")
                    }
                }
            }

            // Family Member Schedules
            items(members, key = { it.id }) { member ->
                val isSelected = activeMember?.id == member.id
                DoseyCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("family_member_card_${member.id}"),
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    onClick = { onSwitchMember(member.id) }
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MemberAvatarBadge(member.name, member.avatarColorIndex, size = 46.dp)
                            Column {
                                Text(member.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = buildString {
                                        append(member.relationship)
                                        if (member.ageNotes.isNotBlank()) append(" • ${member.ageNotes}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSelected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Active profile",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (!member.isPrimary) {
                                IconButton(onClick = { onDeleteFamilyMember(member) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove ${member.name}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Accessibility Controls for Elderly Users
            item {
                DoseyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Elderly Comfort & Accessibility", style = MaterialTheme.typography.titleMedium)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Large Easy-Read Fonts", style = MaterialTheme.typography.bodyLarge)
                                    Text("Increases text size across Dosey", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Switch(
                                checked = settings.largeTextMode,
                                onCheckedChange = onToggleLargeText,
                                modifier = Modifier.testTag("settings_large_text_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Contrast, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("High-Contrast Mode", style = MaterialTheme.typography.bodyLarge)
                                    Text("Sharper borders and maximum text contrast", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Switch(
                                checked = settings.highContrastMode,
                                onCheckedChange = onToggleHighContrast,
                                modifier = Modifier.testTag("settings_high_contrast_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Dark Mode", style = MaterialTheme.typography.bodyLarge)
                                    Text("Soft dark background for night viewing", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Switch(
                                checked = settings.darkMode,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("settings_dark_mode_switch")
                            )
                        }
                    }
                }
            }

            // Notifications & Reliability Controls
            item {
                DoseyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Reminders & Notifications", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("5-Min & On-Time Alerts", style = MaterialTheme.typography.bodyLarge)
                                    Text("Includes missed dose & refill alerts", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Switch(
                                checked = settings.notificationsEnabled,
                                onCheckedChange = onToggleNotifications
                            )
                        }

                        if (settings.notificationsEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Alarm Ring Duration", style = MaterialTheme.typography.bodyLarge)
                                        Text("Rings & vibrates for 5–10 seconds on dose alerts", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0 to "Off", 5 to "5s", 8 to "8s", 10 to "10s").forEach { (seconds, label) ->
                                        val selected = settings.alarmSoundDurationSeconds == seconds
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectAlarmDuration(seconds) },
                                            label = { Text(label) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("alarm_duration_${seconds}s_chip")
                                        )
                                    }
                                }
                            }
                        }

                        if (!hasNotificationPermission) {
                            Button(
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Allow Dose Notifications")
                            }
                        }

                        if (!canExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Enable Exact Alarm Timing")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTestNotification,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_notification_button")
                            ) {
                                val label = if (settings.alarmSoundDurationSeconds > 0) {
                                    "Test ${settings.alarmSoundDurationSeconds}s Alarm"
                                } else {
                                    "Preview Notification"
                                }
                                Text(label, maxLines = 1)
                            }
                            if (settings.alarmSoundDurationSeconds > 0) {
                                OutlinedButton(
                                    onClick = onStopAlarm,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("stop_alarm_button")
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = "Stop Alarm")
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Share Dosey Website & APK Link
            item {
                DoseyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Share Dosey App Link", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Invite family members to download the Dosey APK from the official Dosey website:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = websiteUrl,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Download Dosey Medicine Reminder")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Get Dosey — our easy medicine reminder app for seniors and families: $websiteUrl"
                                        )
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(share, "Share Dosey Website Link"))
                                    }.onFailure {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Dosey Link", websiteUrl))
                                        onShowMessage("No share app found. Link copied!")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_website_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Share Link", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(websiteUrl)).apply {
                                            addCategory(Intent.CATEGORY_BROWSABLE)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(viewIntent)
                                    }.onFailure {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Dosey Link", websiteUrl))
                                        onShowMessage("No browser found. Website link copied!")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("visit_website_button")
                            ) {
                                Icon(Icons.Filled.OpenInBrowser, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Open Site", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Dosey Link", websiteUrl))
                                onShowMessage("Dosey website link copied!")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("copy_website_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Website Link", maxLines = 1)
                        }
                    }
                }
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out of Google", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (showAddMemberDialog) {
        AddFamilyMemberDialog(
            nextColorIndex = members.size,
            onDismiss = { showAddMemberDialog = false },
            onAdd = { name, relation, notes, colorIdx ->
                onAddFamilyMember(name, relation, notes, colorIdx)
                showAddMemberDialog = false
            }
        )
    }
}

@Composable
private fun AddFamilyMemberDialog(
    nextColorIndex: Int,
    onDismiss: () -> Unit,
    onAdd: (name: String, relationship: String, ageNotes: String, colorIndex: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("Parent") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Add Family Member") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Member Name") },
                    singleLine = true,
                    modifier = Modifier.testTag("family_name_input")
                )
                OutlinedTextField(
                    value = relationship,
                    onValueChange = { relationship = it },
                    label = { Text("Relationship (e.g. Mom, Dad, Spouse)") },
                    singleLine = true,
                    modifier = Modifier.testTag("family_relation_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Optional Health Notes") },
                    singleLine = true
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorMsg = "Please enter a name."
                    } else {
                        onAdd(name.trim(), relationship.trim().ifEmpty { "Family" }, notes.trim(), nextColorIndex)
                    }
                },
                modifier = Modifier.testTag("save_family_member_button")
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
