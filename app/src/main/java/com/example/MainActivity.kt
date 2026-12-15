package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOutGoogle
import com.example.data.local.DoseStatus
import com.example.data.local.DoseyDatabase
import com.example.data.local.DoseyPreferences
import com.example.data.local.MedicineEntity
import com.example.data.local.UserSettings
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.DoseyRepository
import com.example.notifications.DoseAlarmSoundService
import com.example.notifications.DoseyNotificationHelper
import com.example.ui.DoseyViewModel
import com.example.ui.components.DoseyCard
import com.example.ui.components.MemberAvatarBadge
import com.example.ui.components.TopMemberBar
import com.example.ui.screens.FamilySettingsScreen
import com.example.ui.screens.HistoryExportScreen
import com.example.ui.screens.LoginSetupScreen
import com.example.ui.screens.MedicinesScreen
import com.example.ui.screens.QuickAddMedicineSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.VisitsScreen
import com.example.ui.theme.DoseyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object DoseyRoutes {
    const val TODAY = "today"
    const val MEDICINES = "medicines"
    const val VISITS = "visits"
    const val HISTORY = "history"
    const val FAMILY = "family"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val DoseyNavItems = listOf(
    NavDestinationItem(DoseyRoutes.TODAY, "Today", Icons.Filled.Today, Icons.Outlined.Today),
    NavDestinationItem(DoseyRoutes.MEDICINES, "Medicines", Icons.Filled.Medication, Icons.Outlined.Medication),
    NavDestinationItem(DoseyRoutes.VISITS, "Visits", Icons.Filled.Event, Icons.Outlined.Event),
    NavDestinationItem(DoseyRoutes.HISTORY, "History", Icons.Filled.History, Icons.Outlined.History),
    NavDestinationItem(DoseyRoutes.FAMILY, "Family", Icons.Filled.People, Icons.Outlined.People)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        DoseyNotificationHelper.ensureChannels(this)
        setContent {
            DoseyAuthGate()
        }
    }

    override fun onResume() {
        super.onResume()
        DoseAlarmSoundService.stop(this, keepNotification = true)
    }
}

@Composable
fun DoseyAuthGate() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { DoseyPreferences(context.applicationContext) }
    val userSettings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    LaunchedEffect(userSettings.darkMode) {
        val activity = context as? ComponentActivity ?: return@LaunchedEffect
        if (userSettings.darkMode) {
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            )
        } else {
            activity.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                ),
                navigationBarStyle = SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            )
        }
    }

    DoseyTheme(
        largeTextMode = userSettings.largeTextMode,
        highContrastMode = userSettings.highContrastMode,
        darkMode = userSettings.darkMode
    ) {
        if (user == null) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    LoginSetupScreen(
                        largeTextMode = userSettings.largeTextMode,
                        highContrastMode = userSettings.highContrastMode,
                        onToggleLargeText = { enabled ->
                            scope.launch { preferences.setLargeTextMode(enabled) }
                        },
                        onToggleHighContrast = { enabled ->
                            scope.launch { preferences.setHighContrastMode(enabled) }
                        },
                        onAuthSuccess = { /* AuthStateListener drives navigation cleanly */ }
                    )
                }
            }
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedDoseyApp(
                    currentUser = user,
                    onSignOutSuccess = { /* AuthStateListener returns to LoginSetupScreen */ }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedDoseyApp(
    currentUser: FirebaseUser,
    onSignOutSuccess: () -> Unit
) {
    val uid = currentUser.uid
    val viewModel: DoseyViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbResId = app.resources.getIdentifier("firestore_database_id", "string", app.packageName)
                val databaseId = if (dbResId != 0) {
                    app.getString(dbResId)
                } else {
                    "ai-studio-android-dosey-d13f5250-16f0-4c15-92e7-650f5bc03b39"
                }
                val cloudDb = FirebaseFirestore.getInstance(databaseId)
                val localDb = DoseyDatabase.getInstance(app)
                val prefs = DoseyPreferences(app)
                DoseyViewModel(
                    appContext = app.applicationContext,
                    repository = DoseyRepository(localDb.doseyDao(), prefs),
                    cloudSync = CloudSyncRepository(cloudDb),
                    currentUserId = uid,
                    userDisplayName = currentUser.displayName ?: "Dosey User",
                    userEmail = currentUser.email
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Dose notifications enabled!" else "You can allow notifications anytime in Family & Settings."
            )
        }
    }

    var askedNotificationPermission by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isReady) {
        if (uiState.isReady && !askedNotificationPermission) {
            askedNotificationPermission = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !DoseyNotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: DoseyRoutes.TODAY

    var showAddMedicineSheet by remember { mutableStateOf(false) }
    var editingMedicine by remember { mutableStateOf<MedicineEntity?>(null) }
    var showMemberSwitcher by remember { mutableStateOf(false) }

    val showMedicineFab = currentRoute == DoseyRoutes.TODAY || currentRoute == DoseyRoutes.MEDICINES

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (showMedicineFab) {
                    FloatingActionButton(
                        onClick = {
                            editingMedicine = null
                            showAddMedicineSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_medicine")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Medicine")
                    }
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DoseyNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DoseyNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    TopMemberBar(
                        activeMember = uiState.activeMember,
                        memberCount = uiState.familyMembers.size,
                        onSwitchMemberClick = { showMemberSwitcher = true },
                        onAccessibilityClick = {
                            navController.navigate(DoseyRoutes.FAMILY) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )

                    NavHost(
                        navController = navController,
                        startDestination = DoseyRoutes.TODAY,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(DoseyRoutes.TODAY) {
                            TodayScreen(
                                uiState = uiState,
                                onSelectDay = viewModel::selectDay,
                                onMarkDose = { item, status ->
                                    viewModel.markDose(item, status)
                                    coroutineScope.launch {
                                        val label = when (status) {
                                            DoseStatus.TAKEN -> "Marked ${item.medicine.name} as Taken"
                                            DoseStatus.SKIPPED -> "Skipped ${item.medicine.name}"
                                            DoseStatus.MISSED -> "Marked ${item.medicine.name} as Missed"
                                            else -> "Updated dose"
                                        }
                                        snackbarHostState.showSnackbar(label)
                                    }
                                },
                                onQuickRefill = { med ->
                                    viewModel.refillMedicine(med.id, 30)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Added +30 stock to ${med.name}")
                                    }
                                },
                                onAddMedicineClick = {
                                    editingMedicine = null
                                    showAddMedicineSheet = true
                                },
                                onOpenVisits = {
                                    navController.navigate(DoseyRoutes.VISITS) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(DoseyRoutes.MEDICINES) {
                            MedicinesScreen(
                                medicines = uiState.medicines,
                                onAddClick = {
                                    editingMedicine = null
                                    showAddMedicineSheet = true
                                },
                                onEditClick = { med ->
                                    editingMedicine = med
                                    showAddMedicineSheet = true
                                },
                                onRefillClick = { med, units ->
                                    viewModel.refillMedicine(med.id, units)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Added +$units to ${med.name}")
                                    }
                                },
                                onDeleteClick = { med ->
                                    viewModel.deleteMedicine(med)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Removed ${med.name}")
                                    }
                                }
                            )
                        }

                        composable(DoseyRoutes.VISITS) {
                            VisitsScreen(
                                memberId = uiState.activeMember?.id ?: 1L,
                                appointments = uiState.appointments,
                                onSaveAppointment = { appt ->
                                    viewModel.saveAppointment(appt)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Doctor visit saved & reminder set")
                                    }
                                },
                                onToggleCompleted = viewModel::toggleAppointmentCompleted,
                                onDeleteAppointment = viewModel::deleteAppointment
                            )
                        }

                        composable(DoseyRoutes.HISTORY) {
                            HistoryExportScreen(
                                memberName = uiState.activeMember?.name ?: uiState.userDisplayName,
                                logs = uiState.doseLogs,
                                onBuildSummaryText = viewModel::buildExportSummaryText,
                                onWritePdf = viewModel::writeExportPdf,
                                onCreateSharePdf = { viewModel.createShareablePdfFile(context) },
                                onShowMessage = { msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }

                        composable(DoseyRoutes.FAMILY) {
                            FamilySettingsScreen(
                                userDisplayName = uiState.userDisplayName,
                                userEmail = uiState.userEmail,
                                cloudSyncStatus = uiState.cloudSyncStatus,
                                settings = uiState.settings,
                                members = uiState.familyMembers,
                                activeMember = uiState.activeMember,
                                onSwitchMember = viewModel::switchActiveMember,
                                onAddFamilyMember = { name, rel, notes, idx ->
                                    viewModel.addFamilyMember(name, rel, notes, idx)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Added $name's schedule")
                                    }
                                },
                                onDeleteFamilyMember = viewModel::deleteFamilyMember,
                                onToggleLargeText = viewModel::setLargeTextMode,
                                onToggleHighContrast = viewModel::setHighContrastMode,
                                onToggleDarkMode = viewModel::setDarkMode,
                                onToggleNotifications = viewModel::setNotificationsEnabled,
                                onSelectAlarmDuration = viewModel::setAlarmSoundDurationSeconds,
                                onStopAlarm = {
                                    viewModel.stopActiveAlarm(context)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Alarm silenced")
                                    }
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onTestNotification = {
                                    viewModel.sendTestNotification(context)
                                    coroutineScope.launch {
                                        val msg = if (uiState.settings.alarmSoundDurationSeconds > 0) {
                                            "Ringing ${uiState.settings.alarmSoundDurationSeconds}s alarm notification!"
                                        } else {
                                            "Preview notification sent!"
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                                onShowMessage = { msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onLogout = {
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = coroutineScope,
                                        onSignOutComplete = onSignOutSuccess
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddMedicineSheet) {
        QuickAddMedicineSheet(
            memberId = uiState.activeMember?.id ?: 1L,
            editingMedicine = editingMedicine,
            defaultAdvanceMinutes = uiState.settings.defaultAdvanceMinutes,
            onDismiss = { showAddMedicineSheet = false },
            onSave = { med ->
                viewModel.saveMedicine(med)
                showAddMedicineSheet = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Saved ${med.name} with ${med.reminderMinutesBefore}m advance alerts")
                }
            }
        )
    }

    if (showMemberSwitcher) {
        AlertDialog(
            onDismissRequest = { showMemberSwitcher = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Switch Medication Schedule") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.familyMembers.forEach { member ->
                        val isSelected = member.id == uiState.activeMember?.id
                        DoseyCard(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            onClick = {
                                viewModel.switchActiveMember(member.id)
                                showMemberSwitcher = false
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MemberAvatarBadge(member.name, member.avatarColorIndex, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.name, style = MaterialTheme.typography.titleSmall)
                                    Text(member.relationship, style = MaterialTheme.typography.bodySmall)
                                }
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showMemberSwitcher = false
                    navController.navigate(DoseyRoutes.FAMILY) { launchSingleTop = true }
                }) {
                    Text("Manage Family")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMemberSwitcher = false }) { Text("Close") }
            }
        )
    }
}
