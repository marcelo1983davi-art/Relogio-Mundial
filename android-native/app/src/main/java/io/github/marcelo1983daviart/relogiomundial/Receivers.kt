package io.github.marcelo1983daviart.relogiomundial

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra("label") ?: ""
        val alarmId = intent.getLongExtra("alarmId", -1L)

        // Alarme que não está mais na lista (apagado) ou desligado não toca.
        val alarm = AlarmStore.load(context).firstOrNull { it.id == alarmId }
        if (alarmId != -1L && (alarm == null || !alarm.enabled)) return
        // Reagenda a próxima ocorrência dos alarmes com dias da semana.
        if (alarm != null && alarm.enabled && alarm.days.isNotEmpty()) {
            AlarmScheduler.schedule(context, alarm)
        }
        if (alarm != null && alarm.days.isEmpty()) {
            // Alarme de uma vez só: desliga de vez ao tocar.
            val updated = AlarmStore.load(context).map {
                if (it.id == alarm.id) it.copy(enabled = false) else it
            }
            AlarmStore.save(context, AlarmStore.toJson(updated))
        }

        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            putExtra("label", label)
            putExtra("soundUri", intent.getStringExtra("soundUri") ?: "")
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (e: Exception) {
            // Último recurso: abrir a tela do alarme.
            try {
                context.startActivity(
                    Intent(context, RingActivity::class.java).apply {
                        putExtra("label", label)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                )
            } catch (e2: Exception) {}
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
