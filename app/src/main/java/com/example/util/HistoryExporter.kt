package com.example.util

import com.example.data.local.DoctorAppointmentEntity
import com.example.data.local.DoseLogEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.MedicineEntity

object HistoryExporter {

    fun buildTextSummary(
        member: FamilyMemberEntity?,
        medicines: List<MedicineEntity>,
        logs: List<DoseLogEntity>,
        appointments: List<DoctorAppointmentEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("DOSEY MEDICATION REPORT")
        sb.appendLine("Generated: ${DateTimeUtils.formatDateTime(System.currentTimeMillis())}")
        if (member != null) {
            sb.appendLine("Patient: ${member.name} (${member.relationship})")
            if (member.ageNotes.isNotBlank()) {
                sb.appendLine("Notes: ${member.ageNotes}")
            }
        }
        sb.appendLine()

        sb.appendLine("=== ACTIVE MEDICATIONS (${medicines.size}) ===")
        if (medicines.isEmpty()) {
            sb.appendLine("No medicines recorded.")
        } else {
            medicines.forEach { med ->
                val times = med.scheduledMinutesList().joinToString(", ") { DateTimeUtils.formatTime12h(it) }
                val endText = med.endDateEpochDay?.let { DateTimeUtils.formatEpochDay(it) } ?: "Ongoing"
                val expText = med.expiryDateEpochDay?.let { DateTimeUtils.formatEpochDay(it) } ?: "Not set"
                sb.appendLine("- ${med.name} | ${med.dosage} | Times: $times")
                sb.appendLine("  Start: ${DateTimeUtils.formatEpochDay(med.startDateEpochDay)} | End: $endText | Stock left: ${med.remainingQuantity} | Expiry: $expText")
            }
        }
        sb.appendLine()

        val takenCount = logs.count { it.status == "TAKEN" }
        val skippedCount = logs.count { it.status == "SKIPPED" }
        val missedCount = logs.count { it.status == "MISSED" }
        val total = logs.size
        val rate = if (total > 0) (takenCount * 100) / total else 0

        sb.appendLine("=== DOSE ADHERENCE SUMMARY ===")
        sb.appendLine("Total Logged: $total | Taken: $takenCount ($rate%) | Skipped: $skippedCount | Missed: $missedCount")
        sb.appendLine()
        sb.appendLine("=== RECENT DOSE LOGS ===")
        if (logs.isEmpty()) {
            sb.appendLine("No dose logs yet.")
        } else {
            logs.take(100).forEach { log ->
                val day = DateTimeUtils.formatEpochDay(log.scheduledDateEpochDay)
                val time = DateTimeUtils.formatTime12h(log.scheduledTimeMinutes)
                sb.appendLine("$day $time | ${log.medicineNameSnapshot} (${log.dosageSnapshot}) -> ${log.status}")
            }
        }
        sb.appendLine()

        sb.appendLine("=== DOCTOR APPOINTMENTS (${appointments.size}) ===")
        if (appointments.isEmpty()) {
            sb.appendLine("No doctor appointments scheduled.")
        } else {
            appointments.forEach { appt ->
                val status = if (appt.isCompleted) "Completed" else "Upcoming"
                sb.appendLine("- Dr. ${appt.doctorName} (${appt.specialty.ifBlank { "General" }}) | ${DateTimeUtils.formatDateTime(appt.appointmentDateTimeMillis)} | $status")
                if (appt.clinicLocation.isNotBlank()) sb.appendLine("  Location: ${appt.clinicLocation}")
                if (appt.notes.isNotBlank()) sb.appendLine("  Notes: ${appt.notes}")
            }
        }

        return sb.toString()
    }

    fun buildCsv(
        member: FamilyMemberEntity?,
        logs: List<DoseLogEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Patient,Date,ScheduledTime,Medicine,Dosage,Status,LoggedAt,Note")
        val patient = csvEscape(member?.name ?: "Primary User")
        logs.forEach { log ->
            val date = csvEscape(DateTimeUtils.formatEpochDay(log.scheduledDateEpochDay))
            val time = csvEscape(DateTimeUtils.formatTime12h(log.scheduledTimeMinutes))
            val med = csvEscape(log.medicineNameSnapshot)
            val dosage = csvEscape(log.dosageSnapshot)
            val status = csvEscape(log.status)
            val loggedAt = csvEscape(DateTimeUtils.formatDateTime(log.actionTimeMillis))
            val note = csvEscape(log.note)
            sb.appendLine("$patient,$date,$time,$med,$dosage,$status,$loggedAt,$note")
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }
}
