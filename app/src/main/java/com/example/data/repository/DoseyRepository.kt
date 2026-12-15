package com.example.data.repository

import com.example.data.local.DoctorAppointmentEntity
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.DoseyDao
import com.example.data.local.DoseyPreferences
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.MedicineEntity
import com.example.data.local.UserSettings
import com.example.util.DateTimeUtils
import kotlinx.coroutines.flow.Flow

class DoseyRepository(
    private val dao: DoseyDao,
    private val preferences: DoseyPreferences
) {
    val userSettings: Flow<UserSettings> = preferences.settingsFlow
    val familyMembers: Flow<List<FamilyMemberEntity>> = dao.observeFamilyMembers()
    val allActiveMedicines: Flow<List<MedicineEntity>> = dao.observeAllActiveMedicines()

    fun observeMedicines(memberId: Long): Flow<List<MedicineEntity>> =
        dao.observeMedicinesForMember(memberId)

    fun observeDoseLogs(memberId: Long): Flow<List<DoseLogEntity>> =
        dao.observeDoseLogsForMember(memberId)

    fun observeDoseLogsForDay(memberId: Long, epochDay: Long): Flow<List<DoseLogEntity>> =
        dao.observeDoseLogsForDay(memberId, epochDay)

    fun observeAppointments(memberId: Long): Flow<List<DoctorAppointmentEntity>> =
        dao.observeAppointmentsForMember(memberId)

    suspend fun getFamilyMembersOnce(): List<FamilyMemberEntity> = dao.getFamilyMembersOnce()

    suspend fun getAllActiveMedicinesOnce(): List<MedicineEntity> = dao.getAllActiveMedicinesOnce()

    suspend fun getUpcomingAppointmentsOnce(): List<DoctorAppointmentEntity> =
        dao.getUpcomingAppointmentsOnce()

    suspend fun getMemberById(memberId: Long): FamilyMemberEntity? = dao.getMemberById(memberId)

    suspend fun getMedicineById(medicineId: Long): MedicineEntity? = dao.getMedicineById(medicineId)

    suspend fun getAppointmentById(appointmentId: Long): DoctorAppointmentEntity? =
        dao.getAppointmentById(appointmentId)

    suspend fun createOrUpdatePrimaryProfile(
        name: String,
        relationship: String = "Self",
        ageNotes: String = "",
        pinCode: String? = null
    ): Long {
        val existing = dao.getFamilyMembersOnce().firstOrNull { it.isPrimary }
        return if (existing != null) {
            dao.updateMember(
                existing.copy(
                    name = name.trim(),
                    relationship = relationship.trim().ifEmpty { "Self" },
                    ageNotes = ageNotes.trim(),
                    pinCode = pinCode?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            preferences.setLoggedIn(true, existing.id)
            existing.id
        } else {
            val newId = dao.insertMember(
                FamilyMemberEntity(
                    name = name.trim(),
                    relationship = relationship.trim().ifEmpty { "Self" },
                    ageNotes = ageNotes.trim(),
                    pinCode = pinCode?.trim()?.takeIf { it.isNotEmpty() },
                    avatarColorIndex = 0,
                    isPrimary = true
                )
            )
            preferences.setLoggedIn(true, newId)
            newId
        }
    }

    suspend fun addFamilyMember(
        name: String,
        relationship: String,
        ageNotes: String,
        avatarColorIndex: Int
    ): Long {
        val id = dao.insertMember(
            FamilyMemberEntity(
                name = name.trim(),
                relationship = relationship.trim().ifEmpty { "Family" },
                ageNotes = ageNotes.trim(),
                avatarColorIndex = avatarColorIndex,
                isPrimary = false
            )
        )
        return id
    }

    suspend fun updateFamilyMember(member: FamilyMemberEntity) = dao.updateMember(member)

    suspend fun removeFamilyMember(member: FamilyMemberEntity) {
        if (member.isPrimary) return
        dao.deleteLogsForMember(member.id)
        dao.deleteMedicinesForMember(member.id)
        dao.deleteAppointmentsForMember(member.id)
        dao.deleteMember(member)
    }

    suspend fun switchActiveMember(memberId: Long) = preferences.setActiveMemberId(memberId)

    suspend fun loginExistingMember(memberId: Long) = preferences.setLoggedIn(true, memberId)

    suspend fun logout() = preferences.setLoggedIn(false)

    suspend fun setLargeTextMode(enabled: Boolean) = preferences.setLargeTextMode(enabled)

    suspend fun setHighContrastMode(enabled: Boolean) = preferences.setHighContrastMode(enabled)

    suspend fun setDarkMode(enabled: Boolean) = preferences.setDarkMode(enabled)

    suspend fun setNotificationsEnabled(enabled: Boolean) =
        preferences.setNotificationsEnabled(enabled)

    suspend fun setAlarmSoundDurationSeconds(seconds: Int) =
        preferences.setAlarmSoundDurationSeconds(seconds)

    suspend fun setDefaultAdvanceMinutes(minutes: Int) =
        preferences.setDefaultAdvanceMinutes(minutes)

    suspend fun saveMedicine(medicine: MedicineEntity): Long {
        return if (medicine.id == 0L) {
            dao.insertMedicine(medicine)
        } else {
            dao.updateMedicine(medicine)
            medicine.id
        }
    }

    suspend fun deleteMedicine(medicineId: Long) {
        dao.deleteLogsForMedicine(medicineId)
        dao.deleteMedicineById(medicineId)
    }

    suspend fun refillMedicine(medicineId: Long, addedUnits: Int) {
        val med = dao.getMedicineById(medicineId) ?: return
        val updatedRemaining = (med.remainingQuantity + addedUnits).coerceAtLeast(0)
        val updatedTotal = maxOf(med.totalPackQuantity, updatedRemaining)
        dao.updateMedicine(
            med.copy(
                remainingQuantity = updatedRemaining,
                totalPackQuantity = updatedTotal
            )
        )
    }

    suspend fun markDose(
        medicine: MedicineEntity,
        epochDay: Long,
        timeMinutes: Int,
        newStatus: DoseStatus,
        note: String = ""
    ) {
        val existingLog = dao.getDoseLog(medicine.id, epochDay, timeMinutes)
        val wasTaken = existingLog?.status == DoseStatus.TAKEN.name
        val willBeTaken = newStatus == DoseStatus.TAKEN

        val scheduledMillis = DateTimeUtils.epochDayToMillis(epochDay, timeMinutes)
        val log = DoseLogEntity(
            id = existingLog?.id ?: 0L,
            medicineId = medicine.id,
            memberId = medicine.memberId,
            medicineNameSnapshot = medicine.name,
            dosageSnapshot = medicine.dosage,
            scheduledDateEpochDay = epochDay,
            scheduledTimeMinutes = timeMinutes,
            scheduledDateTimeMillis = scheduledMillis,
            status = newStatus.name,
            actionTimeMillis = System.currentTimeMillis(),
            note = note
        )
        dao.insertDoseLog(log)

        // Adjust stock accurately when toggling to/from TAKEN
        if (!wasTaken && willBeTaken && medicine.remainingQuantity > 0) {
            dao.updateMedicine(medicine.copy(remainingQuantity = medicine.remainingQuantity - 1))
        } else if (wasTaken && !willBeTaken) {
            dao.updateMedicine(medicine.copy(remainingQuantity = medicine.remainingQuantity + 1))
        }
    }

    suspend fun getDoseLog(medicineId: Long, epochDay: Long, timeMinutes: Int): DoseLogEntity? =
        dao.getDoseLog(medicineId, epochDay, timeMinutes)

    suspend fun getDoseLogsForMemberOnce(memberId: Long): List<DoseLogEntity> =
        dao.getDoseLogsForMemberOnce(memberId)

    suspend fun saveAppointment(appointment: DoctorAppointmentEntity): Long {
        return if (appointment.id == 0L) {
            dao.insertAppointment(appointment)
        } else {
            dao.updateAppointment(appointment)
            appointment.id
        }
    }

    suspend fun toggleAppointmentCompleted(appointment: DoctorAppointmentEntity) {
        dao.updateAppointment(appointment.copy(isCompleted = !appointment.isCompleted))
    }

    suspend fun deleteAppointment(appointmentId: Long) {
        dao.deleteAppointmentById(appointmentId)
    }
}
