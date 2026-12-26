package io.github.marcelo1983daviart.relogiomundial

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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
import androidx.core.app.NotificationCompat

class AlarmService : Service() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var previousAlarmVolume: Int = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopSelf(); return START_NOT_STICKY }
            ACTION_SNOOZE -> {
                AlarmScheduler.scheduleSnooze(this, intent.getStringExtra("label") ?: "")
                stopSelf(); return START_NOT_STICKY
            }
        }
        val label = intent?.getStringExtra("label") ?: ""
        val notification = buildNotification(label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        startRinging(intent?.getStringExtra("soundUri") ?: "")
        return START_NOT_STICKY
    }

    private fun buildNotification(label: String): Notification {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("alarmes", "Alarmes", NotificationManager.IMPORTANCE_HIGH).apply {
                    setBypassDnd(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
        }
        val ringIntent = Intent(this, RingActivity::class.java).apply {
            putExtra("label", label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val fullScreen = PendingIntent.getActivity(
            this, 7001, ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        fun actionIntent(action: String, code: Int): PendingIntent {
            val i = Intent(this, AlarmService::class.java).apply {
                this.action = action
                putExtra("label", label)
            }
            return PendingIntent.getService(
                this, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        return NotificationCompat.Builder(this, "alarmes")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (label.isBlank()) "Alarme" else label)
            .setContentText("Relógio Mundial")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .setOngoing(true)
            .addAction(0, "Parar", actionIntent(ACTION_STOP, 7002))
            .addAction(0, "Soneca 5 min", actionIntent(ACTION_SNOOZE, 7003))
            .build()
    }

    private fun startRinging(soundUri: String = "") {
        if (player != null) return
        try {
            val audio = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            previousAlarmVolume = audio.getStreamVolume(android.media.AudioManager.STREAM_ALARM)
            audio.setStreamVolume(
                android.media.AudioManager.STREAM_ALARM,
                audio.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM),
                0
            )
        } catch (e: Exception) {}
        try {
            val uri = (if (soundUri.isNotBlank()) android.net.Uri.parse(soundUri) else null)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {}
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION") getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 600, 400, 600, 400)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION") vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {}
    }

    override fun onDestroy() {
        if (previousAlarmVolume >= 0) {
            try {
                val audio = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                audio.setStreamVolume(android.media.AudioManager.STREAM_ALARM, previousAlarmVolume, 0)
            } catch (e: Exception) {}
            previousAlarmVolume = -1
        }
        try { player?.stop() } catch (e: Exception) {}
        player?.release(); player = null
        vibrator?.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "io.github.marcelo1983daviart.relogiomundial.STOP"
        const val ACTION_SNOOZE = "io.github.marcelo1983daviart.relogiomundial.SNOOZE"
        const val NOTIF_ID = 7001
    }
}
