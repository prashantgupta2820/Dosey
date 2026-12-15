package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object DoseyNotificationHelper {
    const val CHANNEL_DOSES = "dose_reminders"
    const val CHANNEL_ALERTS = "health_alerts"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val doseChannel = NotificationChannel(
                CHANNEL_DOSES,
                context.getString(R.string.notification_channel_doses_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_doses_desc)
                enableVibration(true)
            }

            val alertChannel = NotificationChannel(
                CHANNEL_ALERTS,
                context.getString(R.string.notification_channel_alerts_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_alerts_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(doseChannel)
            manager.createNotificationChannel(alertChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun triggerDoseAlarmNotification(
        context: Context,
        notificationId: Int,
        medicineId: Long,
        epochDay: Long,
        timeMinutes: Int,
        title: String,
        body: String,
        includeQuickActions: Boolean,
        alarmDurationSeconds: Int
    ) {
        if (alarmDurationSeconds > 0) {
            val started = runCatching {
                DoseAlarmSoundService.start(
                    context = context,
                    notificationId = notificationId,
                    medicineId = medicineId,
                    epochDay = epochDay,
                    timeMinutes = timeMinutes,
                    title = title,
                    body = body,
                    includeQuickActions = includeQuickActions,
                    durationSeconds = alarmDurationSeconds.coerceIn(5, 10)
                )
            }.isSuccess
            if (started) return
        }

        showDoseReminderNotification(
            context = context,
            notificationId = notificationId,
            medicineId = medicineId,
            epochDay = epochDay,
            timeMinutes = timeMinutes,
            title = title,
            body = body,
            includeQuickActions = includeQuickActions,
            includeStopAlarm = false,
            silent = false
        )
    }

    fun buildDoseReminderNotification(
        context: Context,
        notificationId: Int,
        medicineId: Long,
        epochDay: Long,
        timeMinutes: Int,
        title: String,
        body: String,
        includeQuickActions: Boolean,
        includeStopAlarm: Boolean = false,
        silent: Boolean = false
    ): android.app.Notification {
        ensureChannels(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, DoseActionReceiver::class.java).apply {
            action = DoseActionReceiver.ACTION_STOP_ALARM
            putExtra(DoseAlarmScheduler.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId * 10 + 4,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_DOSES)
            .setSmallIcon(R.drawable.ic_dosey_badge)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (includeStopAlarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setSilent(silent)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(deletePendingIntent)

        if (includeStopAlarm) {
            val stopIntent = Intent(context, DoseActionReceiver::class.java).apply {
                action = DoseActionReceiver.ACTION_STOP_ALARM
                putExtra(DoseAlarmScheduler.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(DoseAlarmSoundService.EXTRA_KEEP_NOTIFICATION, true)
            }
            val stopPending = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 3,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Stop Alarm", stopPending)
        }

        if (includeQuickActions) {
            val takenIntent = Intent(context, DoseActionReceiver::class.java).apply {
                action = DoseActionReceiver.ACTION_MARK_TAKEN
                putExtra(DoseAlarmScheduler.EXTRA_MEDICINE_ID, medicineId)
                putExtra(DoseAlarmScheduler.EXTRA_EPOCH_DAY, epochDay)
                putExtra(DoseAlarmScheduler.EXTRA_TIME_MINUTES, timeMinutes)
                putExtra(DoseAlarmScheduler.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val takenPending = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 1,
                takenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val skipIntent = Intent(context, DoseActionReceiver::class.java).apply {
                action = DoseActionReceiver.ACTION_MARK_SKIPPED
                putExtra(DoseAlarmScheduler.EXTRA_MEDICINE_ID, medicineId)
                putExtra(DoseAlarmScheduler.EXTRA_EPOCH_DAY, epochDay)
                putExtra(DoseAlarmScheduler.EXTRA_TIME_MINUTES, timeMinutes)
                putExtra(DoseAlarmScheduler.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val skipPending = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 2,
                skipIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            builder.addAction(0, "Taken", takenPending)
            builder.addAction(0, "Skip", skipPending)
        }

        return builder.build()
    }

    fun showDoseReminderNotification(
        context: Context,
        notificationId: Int,
        medicineId: Long,
        epochDay: Long,
        timeMinutes: Int,
        title: String,
        body: String,
        includeQuickActions: Boolean,
        includeStopAlarm: Boolean = false,
        silent: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return
        val notification = buildDoseReminderNotification(
            context = context,
            notificationId = notificationId,
            medicineId = medicineId,
            epochDay = epochDay,
            timeMinutes = timeMinutes,
            title = title,
            body = body,
            includeQuickActions = includeQuickActions,
            includeStopAlarm = includeStopAlarm,
            silent = silent
        )

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked mid-flight
        }
    }

    fun showAlertNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_dosey_badge)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
