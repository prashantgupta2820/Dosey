package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.DoctorAppointmentEntity
import com.example.data.local.DoseyDatabase
import com.example.data.local.DoseyPreferences
import com.example.data.local.MedicineEntity
import com.example.util.DateTimeUtils
import kotlinx.coroutines.flow.first

object DoseAlarmScheduler {

    const val EXTRA_KIND = "extra_kind"
    const val EXTRA_MEDICINE_ID = "extra_medicine_id"
    const val EXTRA_APPOINTMENT_ID = "extra_appointment_id"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"
    const val EXTRA_TIME_MINUTES = "extra_time_minutes"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    const val KIND_ADVANCE_5_MIN = "advance_5_min"
    const val KIND_EXACT_TIME = "exact_time"
    const val KIND_MISSED_FOLLOWUP = "missed_followup"
    const val KIND_DOCTOR_APPOINTMENT = "doctor_appointment"

    suspend fun rescheduleAll(context: Context) {
        val prefs = DoseyPreferences(context).settingsFlow.first()
        if (!prefs.notificationsEnabled) return

        val dao = DoseyDatabase.getInstance(context).doseyDao()
        val medicines = dao.getAllActiveMedicinesOnce()
        val appointments = dao.getUpcomingAppointmentsOnce()

        val today = DateTimeUtils.todayEpochDay()
        val now = System.currentTimeMillis()

        for (med in medicines) {
            if (!med.notificationsEnabled || !med.isActive) continue
            for (dayOffset in 0L..1L) {
                val epochDay = today + dayOffset
                if (epochDay < med.startDateEpochDay) continue
                if (med.endDateEpochDay != null && epochDay > med.endDateEpochDay) continue

                for (timeMinutes in med.scheduledMinutesList()) {
                    scheduleDoseAlarms(context, med, epochDay, timeMinutes, now)
                }
            }
        }

        for (appt in appointments) {
            scheduleAppointmentAlarm(context, appt, now)
        }
    }

    fun scheduleDoseAlarms(
        context: Context,
        medicine: MedicineEntity,
        epochDay: Long,
        timeMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!medicine.notificationsEnabled || !medicine.isActive) return
        val exactMillis = DateTimeUtils.epochDayToMillis(epochDay, timeMinutes)
        val advanceMinutes = medicine.reminderMinutesBefore.coerceAtLeast(1)
        val advanceMillis = exactMillis - advanceMinutes * 60_000L
        val missedMillis = exactMillis + medicine.missedFollowUpMinutes.coerceAtLeast(5) * 60_000L

        if (advanceMillis > nowMillis) {
            scheduleSingleAlarm(
                context = context,
                requestCode = buildRequestCode(medicine.id, epochDay, timeMinutes, 1),
                triggerMillis = advanceMillis,
                kind = KIND_ADVANCE_5_MIN,
                medicineId = medicine.id,
                epochDay = epochDay,
                timeMinutes = timeMinutes
            )
        }

        if (exactMillis > nowMillis) {
            scheduleSingleAlarm(
                context = context,
                requestCode = buildRequestCode(medicine.id, epochDay, timeMinutes, 2),
                triggerMillis = exactMillis,
                kind = KIND_EXACT_TIME,
                medicineId = medicine.id,
                epochDay = epochDay,
                timeMinutes = timeMinutes
            )
        }

        if (missedMillis > nowMillis) {
            scheduleSingleAlarm(
                context = context,
                requestCode = buildRequestCode(medicine.id, epochDay, timeMinutes, 3),
                triggerMillis = missedMillis,
                kind = KIND_MISSED_FOLLOWUP,
                medicineId = medicine.id,
                epochDay = epochDay,
                timeMinutes = timeMinutes
            )
        }
    }

    fun cancelDoseAlarmsForTodayAndTomorrow(context: Context, medicine: MedicineEntity) {
        val today = DateTimeUtils.todayEpochDay()
        for (dayOffset in 0L..1L) {
            val epochDay = today + dayOffset
            for (timeMinutes in medicine.scheduledMinutesList()) {
                for (slot in 1..3) {
                    cancelAlarm(context, buildRequestCode(medicine.id, epochDay, timeMinutes, slot))
                }
            }
        }
    }

    fun cancelMissedFollowUp(context: Context, medicineId: Long, epochDay: Long, timeMinutes: Int) {
        val requestCode = buildRequestCode(medicineId, epochDay, timeMinutes, 3)
        cancelAlarm(context, requestCode)
    }

    fun scheduleAppointmentAlarm(
        context: Context,
        appointment: DoctorAppointmentEntity,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (appointment.isCompleted) return
        val triggerMillis = appointment.appointmentDateTimeMillis -
            appointment.reminderMinutesBefore.coerceAtLeast(5) * 60_000L
        if (triggerMillis <= nowMillis) return

        val requestCode = (900_000 + appointment.id.toInt())
        val intent = Intent(context, DoseAlarmReceiver::class.java).apply {
            putExtra(EXTRA_KIND, KIND_DOCTOR_APPOINTMENT)
            putExtra(EXTRA_APPOINTMENT_ID, appointment.id)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(context, triggerMillis, pending)
    }

    private fun scheduleSingleAlarm(
        context: Context,
        requestCode: Int,
        triggerMillis: Long,
        kind: String,
        medicineId: Long,
        epochDay: Long,
        timeMinutes: Int
    ) {
        val intent = Intent(context, DoseAlarmReceiver::class.java).apply {
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_MEDICINE_ID, medicineId)
            putExtra(EXTRA_EPOCH_DAY, epochDay)
            putExtra(EXTRA_TIME_MINUTES, timeMinutes)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(context, triggerMillis, pending)
    }

    private fun setAlarm(context: Context, triggerMillis: Long, pending: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        }
    }

    private fun cancelAlarm(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DoseAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun buildRequestCode(medicineId: Long, epochDay: Long, timeMinutes: Int, slot: Int): Int {
        val dayMod = (epochDay % 100L).toInt()
        return ((medicineId.toInt() and 0xFF) * 100000) + (dayMod * 1500) + (timeMinutes * 4) + slot
    }
}
