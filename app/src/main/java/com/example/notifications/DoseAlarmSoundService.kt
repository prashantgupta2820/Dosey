package com.example.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DoseAlarmSoundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stopTimerJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var activePayload: AlarmPayload? = null

    private data class AlarmPayload(
        val notificationId: Int,
        val medicineId: Long,
        val epochDay: Long,
        val timeMinutes: Int,
        val title: String,
        val body: String,
        val includeQuickActions: Boolean,
        val durationSeconds: Int
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                val keepNotification = intent.getBooleanExtra(EXTRA_KEEP_NOTIFICATION, false)
                val payload = activePayload
                stopPlaybackAndTimer()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                if (keepNotification && payload != null) {
                    DoseyNotificationHelper.showDoseReminderNotification(
                        context = this,
                        notificationId = payload.notificationId,
                        medicineId = payload.medicineId,
                        epochDay = payload.epochDay,
                        timeMinutes = payload.timeMinutes,
                        title = payload.title,
                        body = payload.body,
                        includeQuickActions = payload.includeQuickActions,
                        includeStopAlarm = false,
                        silent = true
                    )
                }
                activePayload = null
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START_ALARM -> {
                val notificationId = intent.getIntExtra(DoseAlarmScheduler.EXTRA_NOTIFICATION_ID, 9001)
                val medicineId = intent.getLongExtra(DoseAlarmScheduler.EXTRA_MEDICINE_ID, 0L)
                val epochDay = intent.getLongExtra(DoseAlarmScheduler.EXTRA_EPOCH_DAY, 0L)
                val timeMinutes = intent.getIntExtra(DoseAlarmScheduler.EXTRA_TIME_MINUTES, 0)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Dosey Medication Reminder"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "It's time for your scheduled dose."
                val includeQuickActions = intent.getBooleanExtra(EXTRA_INCLUDE_QUICK_ACTIONS, false)
                val durationSeconds = intent.getIntExtra(EXTRA_DURATION_SECONDS, 8).coerceIn(5, 10)

                val payload = AlarmPayload(
                    notificationId = notificationId,
                    medicineId = medicineId,
                    epochDay = epochDay,
                    timeMinutes = timeMinutes,
                    title = title,
                    body = body,
                    includeQuickActions = includeQuickActions,
                    durationSeconds = durationSeconds
                )
                activePayload = payload

                DoseyNotificationHelper.ensureChannels(this)
                val notification = DoseyNotificationHelper.buildDoseReminderNotification(
                    context = this,
                    notificationId = notificationId,
                    medicineId = medicineId,
                    epochDay = epochDay,
                    timeMinutes = timeMinutes,
                    title = title,
                    body = body,
                    includeQuickActions = includeQuickActions,
                    includeStopAlarm = true,
                    silent = true
                )

                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
                ServiceCompat.startForeground(this, notificationId, notification, fgsType)

                startAlarmAudioAndVibration()
                scheduleAutoStop(payload)
                return START_NOT_STICKY
            }

            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    private fun startAlarmAudioAndVibration() {
        stopPlaybackAndTimer()

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        if (alarmUri != null) {
            runCatching {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(this@DoseAlarmSoundService, alarmUri)
                    isLooping = true
                    prepare()
                    start()
                }
            }.onFailure {
                mediaPlayer?.release()
                mediaPlayer = null
            }
        }

        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0L, 450L, 350L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, 0)
            }
        }
    }

    private fun scheduleAutoStop(payload: AlarmPayload) {
        stopTimerJob?.cancel()
        stopTimerJob = serviceScope.launch {
            delay(payload.durationSeconds * 1000L)
            stopAudioAndVibrationOnly()
            ServiceCompat.stopForeground(this@DoseAlarmSoundService, ServiceCompat.STOP_FOREGROUND_DETACH)
            DoseyNotificationHelper.showDoseReminderNotification(
                context = this@DoseAlarmSoundService,
                notificationId = payload.notificationId,
                medicineId = payload.medicineId,
                epochDay = payload.epochDay,
                timeMinutes = payload.timeMinutes,
                title = payload.title,
                body = payload.body,
                includeQuickActions = payload.includeQuickActions,
                includeStopAlarm = false,
                silent = true
            )
            activePayload = null
            stopSelf()
        }
    }

    private fun stopPlaybackAndTimer() {
        stopTimerJob?.cancel()
        stopTimerJob = null
        stopAudioAndVibrationOnly()
    }

    private fun stopAudioAndVibrationOnly() {
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        }
        mediaPlayer = null

        runCatching {
            vibrator?.cancel()
        }
        vibrator = null
    }

    override fun onDestroy() {
        stopPlaybackAndTimer()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.example.dosey.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.example.dosey.ACTION_STOP_ALARM"

        const val EXTRA_TITLE = "extra_alarm_title"
        const val EXTRA_BODY = "extra_alarm_body"
        const val EXTRA_INCLUDE_QUICK_ACTIONS = "extra_include_quick_actions"
        const val EXTRA_DURATION_SECONDS = "extra_duration_seconds"
        const val EXTRA_KEEP_NOTIFICATION = "extra_keep_notification"

        fun start(
            context: Context,
            notificationId: Int,
            medicineId: Long,
            epochDay: Long,
            timeMinutes: Int,
            title: String,
            body: String,
            includeQuickActions: Boolean,
            durationSeconds: Int
        ) {
            val intent = Intent(context, DoseAlarmSoundService::class.java).apply {
                action = ACTION_START_ALARM
                putExtra(DoseAlarmScheduler.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(DoseAlarmScheduler.EXTRA_MEDICINE_ID, medicineId)
                putExtra(DoseAlarmScheduler.EXTRA_EPOCH_DAY, epochDay)
                putExtra(DoseAlarmScheduler.EXTRA_TIME_MINUTES, timeMinutes)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_INCLUDE_QUICK_ACTIONS, includeQuickActions)
                putExtra(EXTRA_DURATION_SECONDS, durationSeconds.coerceIn(5, 10))
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context, keepNotification: Boolean = false) {
            val intent = Intent(context, DoseAlarmSoundService::class.java).apply {
                action = ACTION_STOP_ALARM
                putExtra(EXTRA_KEEP_NOTIFICATION, keepNotification)
            }
            runCatching {
                context.startService(intent)
            }
        }
    }
}
