package com.example

import com.example.data.local.DoctorAppointmentEntity
import com.example.data.local.DoseLogEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.MedicineEntity
import com.example.notifications.DoseAlarmScheduler
import com.example.util.DateTimeUtils
import com.example.util.HistoryExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `time formatting and parsing round trip works`() {
        val minutes = DateTimeUtils.parseTimeMinutes("08:30")
        assertEquals(510, minutes)
        assertEquals("08:30", DateTimeUtils.formatTime24h(minutes))
        assertEquals("8:30 AM", DateTimeUtils.formatTime12h(minutes))
        assertEquals("8:00 PM", DateTimeUtils.formatTime12h(20 * 60))
    }

    @Test
    fun `medicine scheduled minutes parse and sort cleanly`() {
        val today = DateTimeUtils.todayEpochDay()
        val med = MedicineEntity(
            id = 1L,
            memberId = 1L,
            name = "Metformin",
            dosage = "1 pill",
            scheduleTimesCsv = "20:00, 08:00, 13:00",
            startDateEpochDay = today
        )
        assertEquals(listOf(480, 780, 1200), med.scheduledMinutesList())
    }

    @Test
    fun `alarm request codes separate 5min advance exact and missed slots`() {
        val today = DateTimeUtils.todayEpochDay()
        val advance = DoseAlarmScheduler.buildRequestCode(1L, today, 480, 1)
        val exact = DoseAlarmScheduler.buildRequestCode(1L, today, 480, 2)
        val missed = DoseAlarmScheduler.buildRequestCode(1L, today, 480, 3)

        assertNotEquals(advance, exact)
        assertNotEquals(exact, missed)
    }

    @Test
    fun `history exporter builds clinical report and csv`() {
        val today = DateTimeUtils.todayEpochDay()
        val member = FamilyMemberEntity(id = 1L, name = "Martha", relationship = "Self", isPrimary = true)
        val med = MedicineEntity(
            id = 1L,
            memberId = 1L,
            name = "Lisinopril",
            dosage = "10 mg",
            scheduleTimesCsv = "08:00",
            startDateEpochDay = today,
            remainingQuantity = 4
        )
        val log = DoseLogEntity(
            id = 1L,
            medicineId = 1L,
            memberId = 1L,
            medicineNameSnapshot = "Lisinopril",
            dosageSnapshot = "10 mg",
            scheduledDateEpochDay = today,
            scheduledTimeMinutes = 480,
            scheduledDateTimeMillis = DateTimeUtils.epochDayToMillis(today, 480),
            status = "TAKEN"
        )
        val appt = DoctorAppointmentEntity(
            id = 1L,
            memberId = 1L,
            doctorName = "Patel",
            specialty = "Cardiology",
            appointmentDateTimeMillis = DateTimeUtils.epochDayToMillis(today + 1, 600)
        )

        val summary = HistoryExporter.buildTextSummary(member, listOf(med), listOf(log), listOf(appt))
        val csv = HistoryExporter.buildCsv(member, listOf(log))

        assertTrue(summary.contains("DOSEY MEDICATION REPORT"))
        assertTrue(summary.contains("Martha"))
        assertTrue(summary.contains("Lisinopril"))
        assertTrue(summary.contains("Dr. Patel"))
        assertTrue(csv.contains("Patient,Date,ScheduledTime,Medicine,Dosage,Status,LoggedAt,Note"))
        assertTrue(csv.contains("\"TAKEN\""))
    }
}
