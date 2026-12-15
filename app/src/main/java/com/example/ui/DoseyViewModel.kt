package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DoctorAppointmentEntity
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.MedicineEntity
import com.example.data.local.UserSettings
import com.example.data.remote.CloudMedicineRecord
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.DoseyRepository
import com.example.notifications.DoseAlarmScheduler
import com.example.notifications.DoseAlarmSoundService
import com.example.notifications.DoseyNotificationHelper
import com.example.util.DateTimeUtils
import com.example.util.HistoryExporter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class ScheduledDoseItem(
    val medicine: MedicineEntity,
    val epochDay: Long,
    val timeMinutes: Int,
    val status: DoseStatus,
    val log: DoseLogEntity?
)

sealed interface CloudSyncStatus {
    data object Syncing : CloudSyncStatus
    data class Synced(val cloudMedicineCount: Int) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

data class DoseyUiState(
    val isReady: Boolean = false,
    val currentUserId: String = "",
    val userDisplayName: String = "",
    val userEmail: String? = null,
    val settings: UserSettings = UserSettings(),
    val familyMembers: List<FamilyMemberEntity> = emptyList(),
    val activeMember: FamilyMemberEntity? = null,
    val selectedEpochDay: Long = DateTimeUtils.todayEpochDay(),
    val medicines: List<MedicineEntity> = emptyList(),
    val scheduledDoses: List<ScheduledDoseItem> = emptyList(),
    val nextUpcomingDose: ScheduledDoseItem? = null,
    val takenCountToday: Int = 0,
    val totalCountToday: Int = 0,
    val lowStockMedicines: List<MedicineEntity> = emptyList(),
    val expiringMedicines: List<MedicineEntity> = emptyList(),
    val doseLogs: List<DoseLogEntity> = emptyList(),
    val appointments: List<DoctorAppointmentEntity> = emptyList(),
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.Syncing
)

@OptIn(ExperimentalCoroutinesApi::class)
class DoseyViewModel(
    private val appContext: Context,
    private val repository: DoseyRepository,
    private val cloudSync: CloudSyncRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String?
) : ViewModel() {

    private val selectedDayFlow = MutableStateFlow(DateTimeUtils.todayEpochDay())

    init {
        viewModelScope.launch {
            val existingMembers = repository.getFamilyMembersOnce()
            if (existingMembers.isEmpty()) {
                repository.createOrUpdatePrimaryProfile(
                    name = userDisplayName.ifBlank { "My Profile" },
                    relationship = "Self",
                    ageNotes = "",
                    pinCode = null
                )
            }
            val currentSettings = repository.userSettings
            cloudSync.syncUserProfile(
                displayName = userDisplayName,
                email = userEmail,
                largeTextEnabled = false,
                highContrastEnabled = false
            )
            DoseAlarmScheduler.rescheduleAll(appContext)
        }
    }

    private val minuteTickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
        }
    }

    private val cloudSyncStateFlow: StateFlow<CloudSyncStatus> = cloudSync.observeCloudMedicines()
        .map<List<CloudMedicineRecord>, CloudSyncStatus> { list ->
            CloudSyncStatus.Synced(list.size)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("DoseyViewModel", "Cloud sync observation error", rootError)
            emit(CloudSyncStatus.Error(rootError.localizedMessage ?: "Cloud sync paused"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudSyncStatus.Syncing
        )

    private val activeMemberIdFlow = combine(
        repository.userSettings,
        repository.familyMembers
    ) { settings, members ->
        val resolvedId = when {
            members.any { it.id == settings.activeMemberId } -> settings.activeMemberId
            members.isNotEmpty() -> members.first().id
            else -> -1L
        }
        Triple(settings, members, resolvedId)
    }

    private val memberDataFlow = activeMemberIdFlow.flatMapLatest { (settings, members, memberId) ->
        if (memberId <= 0L) {
            flowOf(
                MemberBundle(
                    settings = settings,
                    members = members,
                    activeMember = null,
                    medicines = emptyList(),
                    logs = emptyList(),
                    appointments = emptyList()
                )
            )
        } else {
            combine(
                repository.observeMedicines(memberId),
                repository.observeDoseLogs(memberId),
                repository.observeAppointments(memberId)
            ) { meds, logs, appts ->
                MemberBundle(
                    settings = settings,
                    members = members,
                    activeMember = members.firstOrNull { it.id == memberId },
                    medicines = meds,
                    logs = logs,
                    appointments = appts
                )
            }
        }
    }

    val uiState: StateFlow<DoseyUiState> = combine(
        memberDataFlow,
        selectedDayFlow,
        minuteTickerFlow,
        cloudSyncStateFlow
    ) { bundle, selectedDay, nowMillis, syncStatus ->
        val today = DateTimeUtils.todayEpochDay()
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val scheduledForSelected = buildScheduledDoses(
            medicines = bundle.medicines,
            logs = bundle.logs,
            epochDay = selectedDay,
            todayEpochDay = today,
            nowMinutes = nowMinutes
        )

        val scheduledForToday = if (selectedDay == today) {
            scheduledForSelected
        } else {
            buildScheduledDoses(
                medicines = bundle.medicines,
                logs = bundle.logs,
                epochDay = today,
                todayEpochDay = today,
                nowMinutes = nowMinutes
            )
        }

        val nextUpcoming = scheduledForToday.firstOrNull {
            it.status == DoseStatus.DUE_NOW ||
                it.status == DoseStatus.DUE_SOON ||
                it.status == DoseStatus.PENDING
        }

        val takenToday = scheduledForToday.count { it.status == DoseStatus.TAKEN }
        val totalToday = scheduledForToday.size

        val lowStock = bundle.medicines.filter {
            it.isActive && it.remainingQuantity <= it.refillThreshold
        }

        val expiring = bundle.medicines.filter { med ->
            med.isActive && med.expiryDateEpochDay != null && (med.expiryDateEpochDay - today) <= 14L
        }

        DoseyUiState(
            isReady = true,
            currentUserId = currentUserId,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            settings = bundle.settings,
            familyMembers = bundle.members,
            activeMember = bundle.activeMember,
            selectedEpochDay = selectedDay,
            medicines = bundle.medicines,
            scheduledDoses = scheduledForSelected,
            nextUpcomingDose = nextUpcoming,
            takenCountToday = takenToday,
            totalCountToday = totalToday,
            lowStockMedicines = lowStock,
            expiringMedicines = expiring,
            doseLogs = bundle.logs,
            appointments = bundle.appointments,
            cloudSyncStatus = syncStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DoseyUiState(
            currentUserId = currentUserId,
            userDisplayName = userDisplayName,
            userEmail = userEmail
        )
    )

    private fun buildScheduledDoses(
        medicines: List<MedicineEntity>,
        logs: List<DoseLogEntity>,
        epochDay: Long,
        todayEpochDay: Long,
        nowMinutes: Int
    ): List<ScheduledDoseItem> {
        val logMap = logs
            .filter { it.scheduledDateEpochDay == epochDay }
            .associateBy { it.medicineId to it.scheduledTimeMinutes }

        val result = mutableListOf<ScheduledDoseItem>()
        for (med in medicines) {
            if (!med.isActive) continue
            if (epochDay < med.startDateEpochDay) continue
            if (med.endDateEpochDay != null && epochDay > med.endDateEpochDay) continue

            for (timeMinutes in med.scheduledMinutesList()) {
                val log = logMap[med.id to timeMinutes]
                val status = when {
                    log != null -> runCatching { DoseStatus.valueOf(log.status) }.getOrDefault(DoseStatus.PENDING)
                    epochDay < todayEpochDay -> DoseStatus.MISSED
                    epochDay > todayEpochDay -> DoseStatus.PENDING
                    else -> {
                        val diff = nowMinutes - timeMinutes
                        when {
                            diff > med.missedFollowUpMinutes -> DoseStatus.MISSED
                            diff >= 0 -> DoseStatus.DUE_NOW
                            diff >= -med.reminderMinutesBefore -> DoseStatus.DUE_SOON
                            else -> DoseStatus.PENDING
                        }
                    }
                }
                result.add(
                    ScheduledDoseItem(
                        medicine = med,
                        epochDay = epochDay,
                        timeMinutes = timeMinutes,
                        status = status,
                        log = log
                    )
                )
            }
        }
        return result.sortedBy { it.timeMinutes }
    }

    fun selectDay(epochDay: Long) {
        selectedDayFlow.value = epochDay
    }

    fun switchActiveMember(memberId: Long) {
        viewModelScope.launch {
            repository.switchActiveMember(memberId)
        }
    }

    fun addFamilyMember(name: String, relationship: String, ageNotes: String, avatarColorIndex: Int) {
        viewModelScope.launch {
            val newId = repository.addFamilyMember(name, relationship, ageNotes, avatarColorIndex)
            repository.switchActiveMember(newId)
        }
    }

    fun deleteFamilyMember(member: FamilyMemberEntity) {
        viewModelScope.launch {
            val primary = uiState.value.familyMembers.firstOrNull { it.isPrimary }
            repository.removeFamilyMember(member)
            if (primary != null && uiState.value.activeMember?.id == member.id) {
                repository.switchActiveMember(primary.id)
            }
            DoseAlarmScheduler.rescheduleAll(appContext)
        }
    }

    fun setLargeTextMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLargeTextMode(enabled)
            cloudSync.syncUserProfile(
                displayName = userDisplayName,
                email = userEmail,
                largeTextEnabled = enabled,
                highContrastEnabled = uiState.value.settings.highContrastMode
            )
        }
    }

    fun setHighContrastMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHighContrastMode(enabled)
            cloudSync.syncUserProfile(
                displayName = userDisplayName,
                email = userEmail,
                largeTextEnabled = uiState.value.settings.largeTextMode,
                highContrastEnabled = enabled
            )
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkMode(enabled)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(enabled)
            if (enabled) {
                DoseAlarmScheduler.rescheduleAll(appContext)
            } else {
                DoseAlarmSoundService.stop(appContext)
            }
        }
    }

    fun setAlarmSoundDurationSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.setAlarmSoundDurationSeconds(seconds)
        }
    }

    fun stopActiveAlarm(context: Context) {
        DoseAlarmSoundService.stop(context)
    }

    fun saveMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            val savedId = repository.saveMedicine(medicine)
            val savedMed = repository.getMedicineById(savedId)
            if (savedMed != null) {
                DoseAlarmScheduler.cancelDoseAlarmsForTodayAndTomorrow(appContext, savedMed)
                DoseAlarmScheduler.rescheduleAll(appContext)
                val memberName = repository.getMemberById(savedMed.memberId)?.name ?: userDisplayName
                cloudSync.syncMedicine(savedMed, memberName)
            }
        }
    }

    fun deleteMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            DoseAlarmScheduler.cancelDoseAlarmsForTodayAndTomorrow(appContext, medicine)
            repository.deleteMedicine(medicine.id)
            cloudSync.deleteCloudMedicine(medicine.id)
        }
    }

    fun refillMedicine(medicineId: Long, addedUnits: Int) {
        viewModelScope.launch {
            repository.refillMedicine(medicineId, addedUnits)
            val updated = repository.getMedicineById(medicineId)
            if (updated != null) {
                val memberName = repository.getMemberById(updated.memberId)?.name ?: userDisplayName
                cloudSync.syncMedicine(updated, memberName)
            }
        }
    }

    fun markDose(item: ScheduledDoseItem, status: DoseStatus) {
        viewModelScope.launch {
            repository.markDose(
                medicine = item.medicine,
                epochDay = item.epochDay,
                timeMinutes = item.timeMinutes,
                newStatus = status
            )
            DoseAlarmScheduler.cancelMissedFollowUp(
                appContext,
                item.medicine.id,
                item.epochDay,
                item.timeMinutes
            )
            val updated = repository.getMedicineById(item.medicine.id)
            if (updated != null) {
                val memberName = repository.getMemberById(updated.memberId)?.name ?: userDisplayName
                cloudSync.syncMedicine(updated, memberName)
                if (status == DoseStatus.TAKEN && updated.remainingQuantity <= updated.refillThreshold) {
                    DoseyNotificationHelper.showAlertNotification(
                        context = appContext,
                        notificationId = 500_000 + updated.id.toInt(),
                        title = "Refill Reminder: ${updated.name}",
                        body = "Only ${updated.remainingQuantity} left. Time to order a refill."
                    )
                }
            }
        }
    }

    fun saveAppointment(appointment: DoctorAppointmentEntity) {
        viewModelScope.launch {
            val id = repository.saveAppointment(appointment)
            val saved = repository.getAppointmentById(id)
            if (saved != null) {
                DoseAlarmScheduler.scheduleAppointmentAlarm(appContext, saved)
                cloudSync.syncAppointment(saved)
            }
        }
    }

    fun toggleAppointmentCompleted(appointment: DoctorAppointmentEntity) {
        viewModelScope.launch {
            repository.toggleAppointmentCompleted(appointment)
            val updated = repository.getAppointmentById(appointment.id)
            if (updated != null) {
                cloudSync.syncAppointment(updated)
            }
        }
    }

    fun deleteAppointment(appointmentId: Long) {
        viewModelScope.launch {
            repository.deleteAppointment(appointmentId)
            cloudSync.deleteCloudAppointment(appointmentId)
        }
    }

    fun sendTestNotification(context: Context) {
        val nextDose = uiState.value.nextUpcomingDose
        val durationSeconds = uiState.value.settings.alarmSoundDurationSeconds
        val title = if (nextDose != null) {
            "In 5 min: ${nextDose.medicine.name}"
        } else {
            "Dosey Alarm Reminder Test"
        }
        val body = if (nextDose != null) {
            "${nextDose.medicine.dosage} at ${DateTimeUtils.formatTime12h(nextDose.timeMinutes)}. Notifications are working!"
        } else {
            if (durationSeconds > 0) {
                "Ringing for ${durationSeconds}s so you never miss a dose."
            } else {
                "You'll get a gentle 5-minute heads-up and an on-time alert for every scheduled dose."
            }
        }
        DoseyNotificationHelper.triggerDoseAlarmNotification(
            context = context,
            notificationId = 9999,
            medicineId = nextDose?.medicine?.id ?: 0L,
            epochDay = DateTimeUtils.todayEpochDay(),
            timeMinutes = nextDose?.timeMinutes ?: 480,
            title = title,
            body = body,
            includeQuickActions = nextDose != null,
            alarmDurationSeconds = durationSeconds
        )
    }

    fun buildExportSummaryText(): String {
        val state = uiState.value
        return HistoryExporter.buildTextSummary(
            member = state.activeMember,
            medicines = state.medicines,
            logs = state.doseLogs,
            appointments = state.appointments
        )
    }

    fun buildExportCsvText(): String {
        val state = uiState.value
        return HistoryExporter.buildCsv(
            member = state.activeMember,
            logs = state.doseLogs
        )
    }

    fun writeExportPdf(outputStream: java.io.OutputStream) {
        val state = uiState.value
        HistoryExporter.writePdfReport(
            outputStream = outputStream,
            member = state.activeMember,
            medicines = state.medicines,
            logs = state.doseLogs,
            appointments = state.appointments
        )
    }

    fun createShareablePdfFile(context: Context): java.io.File {
        val reportsDir = java.io.File(context.cacheDir, "reports").apply { mkdirs() }
        val rawName = uiState.value.activeMember?.name ?: uiState.value.userDisplayName
        val safeName = rawName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "patient" }
        val file = java.io.File(reportsDir, "dosey_report_${safeName}.pdf")
        file.outputStream().use { stream ->
            writeExportPdf(stream)
        }
        return file
    }

    private data class MemberBundle(
        val settings: UserSettings,
        val members: List<FamilyMemberEntity>,
        val activeMember: FamilyMemberEntity?,
        val medicines: List<MedicineEntity>,
        val logs: List<DoseLogEntity>,
        val appointments: List<DoctorAppointmentEntity>
    )
}
