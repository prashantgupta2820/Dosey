package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseyDao {

    // Family Members
    @Query("SELECT * FROM family_members ORDER BY isPrimary DESC, createdAtMillis ASC")
    fun observeFamilyMembers(): Flow<List<FamilyMemberEntity>>

    @Query("SELECT * FROM family_members ORDER BY isPrimary DESC, createdAtMillis ASC")
    suspend fun getFamilyMembersOnce(): List<FamilyMemberEntity>

    @Query("SELECT * FROM family_members WHERE id = :memberId LIMIT 1")
    suspend fun getMemberById(memberId: Long): FamilyMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: FamilyMemberEntity): Long

    @Update
    suspend fun updateMember(member: FamilyMemberEntity)

    @Delete
    suspend fun deleteMember(member: FamilyMemberEntity)

    // Medicines
    @Query("SELECT * FROM medicines WHERE memberId = :memberId ORDER BY isActive DESC, createdAtMillis DESC")
    fun observeMedicinesForMember(memberId: Long): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE isActive = 1")
    fun observeAllActiveMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE isActive = 1")
    suspend fun getAllActiveMedicinesOnce(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :medicineId LIMIT 1")
    suspend fun getMedicineById(medicineId: Long): MedicineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: MedicineEntity): Long

    @Update
    suspend fun updateMedicine(medicine: MedicineEntity)

    @Query("DELETE FROM medicines WHERE id = :medicineId")
    suspend fun deleteMedicineById(medicineId: Long)

    @Query("DELETE FROM medicines WHERE memberId = :memberId")
    suspend fun deleteMedicinesForMember(memberId: Long)

    // Dose Logs
    @Query("SELECT * FROM dose_logs WHERE memberId = :memberId ORDER BY scheduledDateTimeMillis DESC, actionTimeMillis DESC")
    fun observeDoseLogsForMember(memberId: Long): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM dose_logs WHERE memberId = :memberId AND scheduledDateEpochDay = :epochDay")
    fun observeDoseLogsForDay(memberId: Long, epochDay: Long): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM dose_logs WHERE medicineId = :medicineId AND scheduledDateEpochDay = :epochDay AND scheduledTimeMinutes = :timeMinutes LIMIT 1")
    suspend fun getDoseLog(medicineId: Long, epochDay: Long, timeMinutes: Int): DoseLogEntity?

    @Query("SELECT * FROM dose_logs WHERE memberId = :memberId ORDER BY scheduledDateTimeMillis DESC")
    suspend fun getDoseLogsForMemberOnce(memberId: Long): List<DoseLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoseLog(log: DoseLogEntity): Long

    @Query("DELETE FROM dose_logs WHERE medicineId = :medicineId")
    suspend fun deleteLogsForMedicine(medicineId: Long)

    @Query("DELETE FROM dose_logs WHERE memberId = :memberId")
    suspend fun deleteLogsForMember(memberId: Long)

    // Doctor Appointments
    @Query("SELECT * FROM doctor_appointments WHERE memberId = :memberId ORDER BY isCompleted ASC, appointmentDateTimeMillis ASC")
    fun observeAppointmentsForMember(memberId: Long): Flow<List<DoctorAppointmentEntity>>

    @Query("SELECT * FROM doctor_appointments WHERE isCompleted = 0")
    suspend fun getUpcomingAppointmentsOnce(): List<DoctorAppointmentEntity>

    @Query("SELECT * FROM doctor_appointments WHERE id = :appointmentId LIMIT 1")
    suspend fun getAppointmentById(appointmentId: Long): DoctorAppointmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: DoctorAppointmentEntity): Long

    @Update
    suspend fun updateAppointment(appointment: DoctorAppointmentEntity)

    @Query("DELETE FROM doctor_appointments WHERE id = :appointmentId")
    suspend fun deleteAppointmentById(appointmentId: Long)

    @Query("DELETE FROM doctor_appointments WHERE memberId = :memberId")
    suspend fun deleteAppointmentsForMember(memberId: Long)
}
