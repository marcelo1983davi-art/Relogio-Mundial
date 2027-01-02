package io.github.marcelo1983daviart.relogiomundial

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class AlarmItem(val id: Long, val time: String, val label: String, val days: List<Int>, val enabled: Boolean, val soundUri: String = "")

object AlarmStore {
    private const val PREFS = "relogio-alarms-native"
    private const val KEY = "alarms-json"

    fun save(context: Context, json: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, json).apply()
    }

    fun load(context: Context): List<AlarmItem> {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val result = mutableListOf<AlarmItem>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o: JSONObject = arr.getJSONObject(i)
                val daysArr = o.optJSONArray("days") ?: JSONArray()
                val days = mutableListOf<Int>()
                for (d in 0 until daysArr.length()) days.add(daysArr.getInt(d))
                result.add(
                    AlarmItem(
                        id = o.optLong("id", i.toLong()),
                        time = o.optString("time", "07:00"),
                        label = o.optString("label", ""),
                        days = days,
                        enabled = o.optBoolean("enabled", true),
                        soundUri = o.optString("soundUri", "")
                    )
                )
            }
        } catch (e: Exception) {
            // Lista inválida: nenhum alarme agendado.
        }
        return result
    }

    fun toJson(alarms: List<AlarmItem>): String {
        val arr = JSONArray()
        for (a in alarms) {
            arr.put(JSONObject().apply {
                put("id", a.id); put("time", a.time); put("label", a.label)
                put("days", JSONArray(a.days)); put("enabled", a.enabled)
                put("soundUri", a.soundUri)
            })
        }
        return arr.toString()
    }
}

object AlarmScheduler {
    fun syncAll(context: Context) {
        val alarms = AlarmStore.load(context)
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancela também ids conhecidos de sincronizações anteriores:
        // alarme apagado da lista não pode continuar agendado (alarme fantasma).
        val prefs = context.getSharedPreferences("relogio-alarms-native", Context.MODE_PRIVATE)
        val known = (prefs.getString("known-ids", "") ?: "")
            .split(",").mapNotNull { it.toLongOrNull() }
        for (id in known + alarms.map { it.id }) {
            val ghost = AlarmItem(id, "00:00", "", emptyList(), false)
            val pending = pendingIntent(context, ghost, create = false)
            if (pending != null) manager.cancel(pending)
        }
        prefs.edit().putString("known-ids", alarms.joinToString(",") { it.id.toString() }).apply()
        for (alarm in alarms) {
            if (alarm.enabled) schedule(context, alarm)
        }
    }

    fun schedule(context: Context, alarm: AlarmItem) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = nextTriggerMillis(alarm) ?: return
        val pending = pendingIntent(context, alarm, create = true) ?: return
        val showIntent = PendingIntent.getActivity(
            context, requestCode(alarm),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, showIntent), pending)
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        }
    }

    fun scheduleSnooze(context: Context, label: String, minutes: Int = 5) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("label", label)
            putExtra("alarmId", -1L)
            putExtra("snooze", true)
        }
        val pending = PendingIntent.getBroadcast(
            context, 987654, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val trigger = System.currentTimeMillis() + minutes * 60_000L
        val showIntent = PendingIntent.getActivity(
            context, 987654, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, showIntent), pending)
        } catch (e: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    private fun requestCode(alarm: AlarmItem): Int = (alarm.id % 1_000_000L).toInt() + 1000

    private fun pendingIntent(context: Context, alarm: AlarmItem, create: Boolean): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("label", alarm.label)
            putExtra("alarmId", alarm.id)
            putExtra("soundUri", alarm.soundUri)
        }
        val flags = (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE) or
            PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode(alarm), intent, flags)
    }

    // days: 0=domingo ... 6=sábado (mesmo formato do site). Vazio = uma vez.
    fun nextTriggerMillis(alarm: AlarmItem, from: Long = System.currentTimeMillis()): Long? {
        val parts = alarm.time.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        for (addDays in 0..7) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = from
                add(Calendar.DAY_OF_YEAR, addDays)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis <= from) continue
            val jsDay = cal.get(Calendar.DAY_OF_WEEK) - 1 // Calendar: 1=domingo
            if (alarm.days.isEmpty() || alarm.days.contains(jsDay)) return cal.timeInMillis
        }
        return null
    }
}
