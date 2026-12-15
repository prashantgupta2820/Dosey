package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.DoseStatus
import com.example.data.local.DoseyDatabase
import com.example.data.local.DoseyPreferences
import com.example.data.repository.DoseyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DoseActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_STOP_ALARM) {
            val keepNotification = intent.getBooleanExtra(
                DoseAlarmSoundService.EXTRA_KEEP_NOTIFICATION,
                false
            )
            DoseAlarmSoundService.stop(context, keepNotification = keepNotification)
            return
        }

        DoseAlarmSoundService.stop(context, keepNotification = false)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val medicineId = intent.getLongExtra(DoseAlarmScheduler.EXTRA_MEDICINE_ID, -1L)
                val epochDay = intent.getLongExtra(DoseAlarmScheduler.EXTRA_EPOCH_DAY, -1L)
                val timeMinutes = intent.getIntExtra(DoseAlarmScheduler.EXTRA_TIME_MINUTES, -1)
                val notificationId = intent.getIntExtra(DoseAlarmScheduler.EXTRA_NOTIFICATION_ID, -1)

                if (medicineId <= 0L || epochDay <= 0L || timeMinutes < 0) return@launch

                val db = DoseyDatabase.getInstance(context)
                val repo = DoseyRepository(db.doseyDao(), DoseyPreferences(context))
                val medicine = repo.getMedicineById(medicineId) ?: return@launch

                val status = when (intent.action) {
                    ACTION_MARK_TAKEN -> DoseStatus.TAKEN
                    ACTION_MARK_SKIPPED -> DoseStatus.SKIPPED
                    else -> return@launch
                }

                repo.markDose(medicine, epochDay, timeMinutes, status)
                DoseAlarmScheduler.cancelMissedFollowUp(context, medicineId, epochDay, timeMinutes)
                if (notificationId != -1) {
                    DoseyNotificationHelper.cancelNotification(context, notificationId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_TAKEN = "com.example.dosey.ACTION_MARK_TAKEN"
        const val ACTION_MARK_SKIPPED = "com.example.dosey.ACTION_MARK_SKIPPED"
        const val ACTION_STOP_ALARM = "com.example.dosey.ACTION_STOP_ALARM"
    }
}
