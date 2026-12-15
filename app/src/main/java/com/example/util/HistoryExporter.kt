package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.DoctorAppointmentEntity
import com.example.data.local.DoseLogEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.MedicineEntity
import java.io.OutputStream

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

    fun writePdfReport(
        outputStream: OutputStream,
        member: FamilyMemberEntity?,
        medicines: List<MedicineEntity>,
        logs: List<DoseLogEntity>,
        appointments: List<DoctorAppointmentEntity>
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = pageWidth - (margin * 2)
        val bottomLimit = pageHeight - 54f

        val pdf = PdfDocument()
        try {
            val writer = PdfPageWriter(pdf, pageWidth, pageHeight, margin, bottomLimit)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(220, 245, 231)
                textSize = 11f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(23, 122, 73)
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(16, 36, 25)
                textSize = 11.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(42, 60, 49)
                textSize = 10.5f
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(92, 114, 101)
                textSize = 9.5f
            }
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(23, 122, 73)
            }
            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(241, 248, 244)
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(212, 228, 219)
                strokeWidth = 1f
            }

            // Top Medical Header Banner
            val bannerRect = RectF(margin, writer.y, pageWidth - margin, writer.y + 72f)
            writer.canvas.drawRoundRect(bannerRect, 12f, 12f, bannerPaint)
            writer.canvas.drawText("DOSEY MEDICATION REPORT", margin + 16f, writer.y + 28f, titlePaint)
            val patientLabel = member?.let { "${it.name} (${it.relationship})" } ?: "Primary Profile"
            writer.canvas.drawText(
                "Patient: $patientLabel  •  Generated ${DateTimeUtils.formatDateTime(System.currentTimeMillis())}",
                margin + 16f,
                writer.y + 50f,
                subHeaderPaint
            )
            writer.y += 88f

            if (member != null && member.ageNotes.isNotBlank()) {
                writer.drawWrappedText("Patient Notes: ${member.ageNotes}", bodyPaint, contentWidth)
                writer.y += 6f
            }

            // Adherence Summary Box
            val takenCount = logs.count { it.status == "TAKEN" }
            val skippedCount = logs.count { it.status == "SKIPPED" }
            val missedCount = logs.count { it.status == "MISSED" }
            val total = logs.size
            val rate = if (total > 0) (takenCount * 100) / total else 0

            writer.ensureSpace(64f)
            val summaryRect = RectF(margin, writer.y, pageWidth - margin, writer.y + 52f)
            writer.canvas.drawRoundRect(summaryRect, 10f, 10f, cardBgPaint)
            writer.canvas.drawText("ADHERENCE SUMMARY", margin + 14f, writer.y + 19f, sectionPaint)
            writer.canvas.drawText(
                "Adherence: $rate%    |    Taken: $takenCount    |    Skipped: $skippedCount    |    Missed: $missedCount    |    Total Logged: $total",
                margin + 14f,
                writer.y + 39f,
                boldBodyPaint
            )
            writer.y += 68f

            // Active Medications
            writer.ensureSpace(34f)
            writer.canvas.drawText("ACTIVE MEDICATIONS (${medicines.size})", margin, writer.y, sectionPaint)
            writer.y += 8f
            writer.canvas.drawLine(margin, writer.y, pageWidth - margin, writer.y, dividerPaint)
            writer.y += 14f

            if (medicines.isEmpty()) {
                writer.drawWrappedText("No active medicines recorded.", bodyPaint, contentWidth)
                writer.y += 8f
            } else {
                medicines.forEach { med ->
                    writer.ensureSpace(40f)
                    val times = med.scheduledMinutesList().joinToString(", ") { DateTimeUtils.formatTime12h(it) }
                    val endText = med.endDateEpochDay?.let { DateTimeUtils.formatEpochDay(it) } ?: "Ongoing"
                    val expText = med.expiryDateEpochDay?.let { DateTimeUtils.formatEpochDay(it) } ?: "Not set"
                    writer.drawWrappedText("${med.name} — ${med.dosage}", boldBodyPaint, contentWidth)
                    writer.drawWrappedText(
                        "Schedule: $times  |  Start: ${DateTimeUtils.formatEpochDay(med.startDateEpochDay)}  |  End: $endText",
                        bodyPaint,
                        contentWidth
                    )
                    writer.drawWrappedText(
                        "Stock left: ${med.remainingQuantity}  |  Expiry: $expText" +
                            if (med.instructions.isNotBlank()) "  |  ${med.instructions}" else "",
                        mutedPaint,
                        contentWidth
                    )
                    writer.y += 8f
                }
            }

            writer.y += 6f

            // Dose History Logs
            writer.ensureSpace(34f)
            writer.canvas.drawText("DOSE HISTORY (${logs.size})", margin, writer.y, sectionPaint)
            writer.y += 8f
            writer.canvas.drawLine(margin, writer.y, pageWidth - margin, writer.y, dividerPaint)
            writer.y += 14f

            if (logs.isEmpty()) {
                writer.drawWrappedText("No dose logs recorded yet.", bodyPaint, contentWidth)
                writer.y += 8f
            } else {
                logs.take(150).forEach { log ->
                    writer.ensureSpace(30f)
                    val day = DateTimeUtils.formatEpochDay(log.scheduledDateEpochDay)
                    val time = DateTimeUtils.formatTime12h(log.scheduledTimeMinutes)
                    val statusPaint = Paint(boldBodyPaint).apply {
                        textSize = 10.5f
                        color = when (log.status) {
                            "TAKEN" -> Color.rgb(23, 122, 73)
                            "SKIPPED" -> Color.rgb(180, 83, 9)
                            "MISSED" -> Color.rgb(198, 40, 40)
                            else -> Color.rgb(66, 91, 76)
                        }
                    }

                    val rowLeft = "$day • $time — ${log.medicineNameSnapshot} (${log.dosageSnapshot})"
                    val statusText = log.status
                    val statusWidth = statusPaint.measureText(statusText)
                    val maxLeftWidth = contentWidth - statusWidth - 16f

                    val startY = writer.y
                    writer.drawWrappedText(rowLeft, boldBodyPaint, maxLeftWidth)
                    writer.canvas.drawText(statusText, pageWidth - margin - statusWidth, startY, statusPaint)
                    writer.drawWrappedText(
                        "Logged: ${DateTimeUtils.formatDateTime(log.actionTimeMillis)}" +
                            if (log.note.isNotBlank()) " • ${log.note}" else "",
                        mutedPaint,
                        contentWidth
                    )
                    writer.y += 5f
                }
            }

            writer.y += 6f

            // Doctor Appointments
            writer.ensureSpace(34f)
            writer.canvas.drawText("DOCTOR APPOINTMENTS (${appointments.size})", margin, writer.y, sectionPaint)
            writer.y += 8f
            writer.canvas.drawLine(margin, writer.y, pageWidth - margin, writer.y, dividerPaint)
            writer.y += 14f

            if (appointments.isEmpty()) {
                writer.drawWrappedText("No doctor appointments scheduled.", bodyPaint, contentWidth)
            } else {
                appointments.forEach { appt ->
                    writer.ensureSpace(36f)
                    val status = if (appt.isCompleted) "Completed" else "Upcoming"
                    val spec = appt.specialty.ifBlank { "General" }
                    writer.drawWrappedText(
                        "Dr. ${appt.doctorName} ($spec) — $status",
                        boldBodyPaint,
                        contentWidth
                    )
                    writer.drawWrappedText(
                        "${DateTimeUtils.formatDateTime(appt.appointmentDateTimeMillis)}" +
                            if (appt.clinicLocation.isNotBlank()) "  •  ${appt.clinicLocation}" else "",
                        bodyPaint,
                        contentWidth
                    )
                    if (appt.notes.isNotBlank()) {
                        writer.drawWrappedText("Notes: ${appt.notes}", mutedPaint, contentWidth)
                    }
                    writer.y += 6f
                }
            }

            writer.finishCurrentPage()
            pdf.writeTo(outputStream)
            outputStream.flush()
        } finally {
            pdf.close()
        }
    }

    private class PdfPageWriter(
        private val pdf: PdfDocument,
        private val pageWidth: Int,
        private val pageHeight: Int,
        private val margin: Float,
        private val bottomLimit: Float
    ) {
        private var pageNumber = 1
        private var currentPage: PdfDocument.Page = startNewPage()
        val canvas: Canvas
            get() = currentPage.canvas
        var y: Float = margin

        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 140, 128)
            textSize = 9f
        }

        private fun startNewPage(): PdfDocument.Page {
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            return pdf.startPage(info)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > bottomLimit) {
                finishCurrentPage()
                pageNumber += 1
                currentPage = startNewPage()
                y = margin
            }
        }

        fun drawWrappedText(text: String, paint: Paint, maxWidth: Float) {
            val lineHeight = paint.textSize * 1.4f
            val words = text.split(" ")
            var line = StringBuilder()

            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line = StringBuilder(candidate)
                } else {
                    if (line.isNotEmpty()) {
                        ensureSpace(lineHeight)
                        canvas.drawText(line.toString(), margin, y, paint)
                        y += lineHeight
                    }
                    line = StringBuilder(word)
                }
            }
            if (line.isNotEmpty()) {
                ensureSpace(lineHeight)
                canvas.drawText(line.toString(), margin, y, paint)
                y += lineHeight
            }
        }

        fun finishCurrentPage() {
            canvas.drawText(
                "Dosey Medicine Reminder  •  Page $pageNumber",
                margin,
                pageHeight - 24f,
                footerPaint
            )
            pdf.finishPage(currentPage)
        }
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }
}
