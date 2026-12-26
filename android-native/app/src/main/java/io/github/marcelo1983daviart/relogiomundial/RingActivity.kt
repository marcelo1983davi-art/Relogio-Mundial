package io.github.marcelo1983daviart.relogiomundial

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RingActivity : Activity() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        val label = intent.getStringExtra("label") ?: ""
        val timeText = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date())

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            setBackgroundColor(0xFF0B1220.toInt())
        }
        layout.addView(TextView(this).apply {
            text = "⏰"; textSize = 72f; gravity = Gravity.CENTER
        })
        layout.addView(TextView(this).apply {
            text = if (label.isBlank()) "Alarme" else label
            textSize = 34f; gravity = Gravity.CENTER; setTextColor(0xFFFFFFFF.toInt())
        })
        layout.addView(TextView(this).apply {
            text = timeText; textSize = 24f; gravity = Gravity.CENTER
            setTextColor(0xFF94A3B8.toInt())
        })
        layout.addView(TextView(this).apply {
            text = "Arraste para cima para desativar"
            textSize = 16f; gravity = Gravity.CENTER
            setTextColor(0xFF94A3B8.toInt())
            setPadding(0, 24, 0, 24)
        })
        var downY = 0f
        layout.setOnTouchListener { view, event ->
            when (event.action) {
                android.view.MotionEvent.ACTION_DOWN -> { downY = event.rawY; true }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val dy = event.rawY - downY
                    if (dy < 0) view.translationY = dy
                    true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    val dy = event.rawY - downY
                    if (dy < -250f) {
                        stopService(android.content.Intent(this@RingActivity, AlarmService::class.java))
                        stopRinging(); finish()
                    } else {
                        view.animate().translationY(0f).setDuration(200).start()
                    }
                    true
                }
                else -> false
            }
        }
        layout.addView(Button(this).apply {
            text = "Parar"; textSize = 20f
            setOnClickListener { stopService(android.content.Intent(this@RingActivity, AlarmService::class.java)); stopRinging(); finish() }
        })
        layout.addView(Button(this).apply {
            text = "Soneca 5 minutos"; textSize = 18f
            setOnClickListener {
                AlarmScheduler.scheduleSnooze(this@RingActivity, label)
                stopService(android.content.Intent(this@RingActivity, AlarmService::class.java))
                stopRinging(); finish()
            }
        })
        setContentView(layout)
        startRinging()
    }

    private fun startRinging() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@RingActivity, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            // Sem som: a vibração e a tela continuam.
        }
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
        } catch (e: Exception) {
            // Vibração indisponível.
        }
    }

    private fun stopRinging() {
        try { player?.stop() } catch (e: Exception) {}
        player?.release(); player = null
        vibrator?.cancel()
    }

    override fun onDestroy() {
        stopRinging()
        super.onDestroy()
    }
}
