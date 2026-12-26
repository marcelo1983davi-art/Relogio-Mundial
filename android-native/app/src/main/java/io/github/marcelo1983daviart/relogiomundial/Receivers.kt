package io.github.marcelo1983daviart.relogiomundial

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra("label") ?: ""
        val alarmId = intent.getLongExtra("alarmId", -1L)

        // Reagenda a próxima ocorrência dos alarmes com dias da semana.
        val alarm = AlarmStore.load(context).firstOrNull { it.id == alarmId }
        if (alarm != null && alarm.enabled && alarm.days.isNotEmpty()) {
            AlarmScheduler.schedule(context, alarm)
        }

        val ringIntent = Intent(context, RingActivity::class.java).apply {
            putExtra("label", label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val fullScreen = PendingIntent.getActivity(
            context, (alarmId % 1_000_000L).toInt() + 5000, ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("alarmes", "Alarmes", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val notification = NotificationCompat.Builder(context, "alarmes")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (label.isBlank()) "Alarme" else label)
            .setContentText("Relógio Mundial")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify((alarmId % 1_000_000L).toInt() + 5000, notification)
        } catch (e: SecurityException) {
            // Sem permissão de notificação: tenta abrir a tela direto.
        }
        try {
            context.startActivity(ringIntent)
        } catch (e: Exception) {
            // A notificação em tela cheia assume.
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            AlarmScheduler.syncAll(context)
        }
    }
}
