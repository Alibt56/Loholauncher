package com.bato.loho.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.widget.Toast
import java.util.Calendar

class LohoAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra("alarm_label") ?: "Loho Alarm"
        Toast.makeText(context, "⏰ $label çalıyor!", Toast.LENGTH_LONG).show()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, uri)?.play()
        } catch (_: Exception) {}
    }
}

object LohoAlarmScheduler {
    fun scheduleAlarm(context: Context, timeStr: String, label: String): Boolean {
        return try {
            val parts = timeStr.split(":")
            val hour = parts[0].trim().toInt()
            val minute = parts[1].trim().toInt()
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }
            val intent = Intent(context, LohoAlarmReceiver::class.java).apply {
                putExtra("alarm_label", label)
            }
            val pi = PendingIntent.getBroadcast(
                context, (hour * 60 + minute), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            true
        } catch (_: Exception) {
            false
        }
    }
}
