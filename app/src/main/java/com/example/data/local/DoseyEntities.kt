package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DoseStatus(val label: String) {
    PENDING("Pending"),
    DUE_SOON("In 5 min"),
    DUE_NOW("Due now"),
    TAKEN("Taken"),
    SKIPPED("Skipped"),
    MISSED("Missed")
}

enum class MedicineForm(val label: String) {
    TABLET("Tablet"),
    CAPSULE("Capsule"),
    SYRUP("Syrup"),
    DROPS("Drops"),
    INHALER("Inhaler"),
    INJECTION("Injection")
}

enum class FrequencyPreset(val label: String, val defaultTimesCsv: String) {
    ONCE_DAILY("Once a day", "08:00"),
    TWICE_DAILY("Twice a day", "08:00,20:00"),
    THREE_TIMES_DAILY("3 times a day", "08:00,13:00,20:00"),
    FOUR_TIMES_DAILY("4 times a day", "08:00,12:00,16:00,21:00"),
    CUSTOM("Custom times", "09:00")
}

@Entity(tableName = "family_members")
data class FamilyMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val relationship: String,
    val ageNotes: String = "",
    val pinCode: String? = null,
    val avatarColorIndex: Int = 0,
    val isPrimary: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val memberId: Long,
    val name: String,
    val dosage: String,
    val instructions: String = "With water",
    val formType: String = MedicineForm.TABLET.name,
    val frequencyType: String = FrequencyPreset.ONCE_DAILY.name,
    val scheduleTimesCsv: String = "08:00",
    val startDateEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val remainingQuantity: Int = 30,
    val totalPackQuantity: Int = 30,
    val refillThreshold: Int = 5,
    val expiryDateEpochDay: Long? = null,
    val reminderMinutesBefore: Int = 5,
    val missedFollowUpMinutes: Int = 20,
    val notificationsEnabled: Boolean = true,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun scheduledMinutesList(): List<Int> {
        return scheduleTimesCsv
            .split(",")
            .mapNotNull { token ->
                val trimmed = token.trim()
                if (trimmed.isEmpty()) null else com.example.util.DateTimeUtils.parseTimeMinutes(trimmed)
            }
            .distinct()
            .sorted()
    }
}

@Entity(tableName = "dose_logs")
data class DoseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val medicineId: Long,
    val memberId: Long,
    val medicineNameSnapshot: String,
    val dosageSnapshot: String,
    val scheduledDateEpochDay: Long,
    val scheduledTimeMinutes: Int,
    val scheduledDateTimeMillis: Long,
    val status: String, // DoseStatus.TAKEN, SKIPPED, MISSED
    val actionTimeMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "doctor_appointments")
data class DoctorAppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val memberId: Long,
    val doctorName: String,
    val specialty: String = "",
    val clinicLocation: String = "",
    val appointmentDateTimeMillis: Long,
    val notes: String = "",
    val reminderMinutesBefore: Int = 60,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
