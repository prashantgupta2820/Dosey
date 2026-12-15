package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.DoseStatus
import com.example.data.local.DoseyDatabase
import com.example.data.local.DoseyPreferences
import com.example.data.repository.DoseyRepository
import com.example.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DoseAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = DoseyPreferences(context).settingsFlow.first()
                if (!prefs.notificationsEnabled) return@launch

                val db = DoseyDatabase.getInstance(context)
                val dao = db.doseyDao()
                val repo = DoseyRepository(dao, DoseyPreferences(context))

                val kind = intent.getStringExtra(DoseAlarmScheduler.EXTRA_KIND) ?: return@launch
                val notificationId = intent.getIntExtra(DoseAlarmScheduler.EXTRA_NOTIFICATION_ID, 1001)

                if (kind == DoseAlarmScheduler.KIND_DOCTOR_APPOINTMENT) {
                    val apptId = intent.getLongExtra(DoseAlarmScheduler.EXTRA_APPOINTMENT_ID, -1L)
                    val appt = dao.getAppointmentById(apptId) ?: return@launch
                    if (appt.isCompleted) return@launch
                    val member = dao.getMemberById(appt.memberId)
                    val memberPrefix = if (member != null && !member.isPrimary) "${member.name}: " else ""
                    DoseyNotificationHelper.triggerDoseAlarmNotification(
                        context = context,
                        notificationId = notificationId,
                        medicineId = 0L,
                        epochDay = DateTimeUtils.todayEpochDay(),
                        timeMinutes = 0,
                        title = "${memberPrefix}Doctor Visit Reminder",
                        body = "Dr. ${appt.doctorName} at ${DateTimeUtils.formatTimeFromMillis(appt.appointmentDateTimeMillis)}" +
                            if (appt.clinicLocation.isNotBlank()) " • ${appt.clinicLocation}" else "",
                        includeQuickActions = false,
                        alarmDurationSeconds = prefs.alarmSoundDurationSeconds
                    )
                    return@launch
                }

                val medicineId = intent.getLongExtra(DoseAlarmScheduler.EXTRA_MEDICINE_ID, -1L)
                val epochDay = intent.getLongExtra(DoseAlarmScheduler.EXTRA_EPOCH_DAY, -1L)
                val timeMinutes = intent.getIntExtra(DoseAlarmScheduler.EXTRA_TIME_MINUTES, -1)
                if (medicineId <= 0L || epochDay <= 0L || timeMinutes < 0) return@launch

                val medicine = dao.getMedicineById(medicineId) ?: return@launch
                if (!medicine.isActive || !medicine.notificationsEnabled) return@launch

                val existingLog = dao.getDoseLog(medicineId, epochDay, timeMinutes)
                if (existingLog != null && existingLog.status != DoseStatus.MISSED.name) {
                    // Already Taken or Skipped — do not fire reminder or missed alert
                    return@launch
                }

                val member = dao.getMemberById(medicine.memberId)
                val memberTag = if (member != null && !member.isPrimary) " (${member.name})" else ""
                val timeText = DateTimeUtils.formatTime12h(timeMinutes)

                when (kind) {
                    DoseAlarmScheduler.KIND_ADVANCE_5_MIN -> {
                        DoseyNotificationHelper.triggerDoseAlarmNotification(
                            context = context,
                            notificationId = notificationId,
                            medicineId = medicine.id,
                            epochDay = epochDay,
                            timeMinutes = timeMinutes,
                            title = "In ${medicine.reminderMinutesBefore} min: ${medicine.name}$memberTag",
                            body = "${medicine.dosage} scheduled at $timeText. ${medicine.instructions}".trim(),
                            includeQuickActions = false,
                            alarmDurationSeconds = prefs.alarmSoundDurationSeconds
                        )
                    }

                    DoseAlarmScheduler.KIND_EXACT_TIME -> {
                        DoseyNotificationHelper.triggerDoseAlarmNotification(
                            context = context,
                            notificationId = notificationId,
                            medicineId = medicine.id,
                            epochDay = epochDay,
                            timeMinutes = timeMinutes,
                            title = "Time to take ${medicine.name}$memberTag",
                            body = "${medicine.dosage} • Due now ($timeText). Tap Taken when done.",
                            includeQuickActions = true,
                            alarmDurationSeconds = prefs.alarmSoundDurationSeconds
                        )

                        // Check refill and expiry alerts softly on exact dose time
                        if (medicine.remainingQuantity <= medicine.refillThreshold) {
                            DoseyNotificationHelper.showAlertNotification(
                                context = context,
                                notificationId = (500_000 + medicine.id.toInt()),
                                title = "Refill needed: ${medicine.name}$memberTag",
                                body = "Only ${medicine.remainingQuantity} left. Remember to refill soon."
                            )
                        }
                        medicine.expiryDateEpochDay?.let { expiry ->
                            val daysLeft = expiry - DateTimeUtils.todayEpochDay()
                            if (daysLeft <= 14L) {
                                val expiryMsg = if (daysLeft < 0) {
                                    "${medicine.name} expired on ${DateTimeUtils.formatEpochDay(expiry)}."
                                } else {
                                    "${medicine.name} expires in $daysLeft day(s) (${DateTimeUtils.formatEpochDay(expiry)})."
                                }
                                DoseyNotificationHelper.showAlertNotification(
                                    context = context,
                                    notificationId = (600_000 + medicine.id.toInt()),
                                    title = "Expiry Alert$memberTag",
                                    body = expiryMsg
                                )
                            }
                        }
                    }

                    DoseAlarmScheduler.KIND_MISSED_FOLLOWUP -> {
                        if (existingLog == null) {
                            repo.markDose(
                                medicine = medicine,
                                epochDay = epochDay,
                                timeMinutes = timeMinutes,
                                newStatus = DoseStatus.MISSED,
                                note = "Auto-marked missed after ${medicine.missedFollowUpMinutes} min"
                            )
                        }
                        DoseyNotificationHelper.triggerDoseAlarmNotification(
                            context = context,
                            notificationId = notificationId,
                            medicineId = medicine.id,
                            epochDay = epochDay,
                            timeMinutes = timeMinutes,
                            title = "Missed Dose: ${medicine.name}$memberTag",
                            body = "Your $timeText dose (${medicine.dosage}) wasn't logged yet. Tap Taken if you took it.",
                            includeQuickActions = true,
                            alarmDurationSeconds = prefs.alarmSoundDurationSeconds
                        )
                    }
                }

                // Ensure next day's alarms stay scheduled
                DoseAlarmScheduler.rescheduleAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
