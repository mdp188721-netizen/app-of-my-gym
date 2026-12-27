package com.manan.gymreminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZoneId
import java.time.ZonedDateTime

object ReminderScheduler {
    private const val REQUEST_CODE = 1730
    private val indiaZone: ZoneId = ZoneId.of("Asia/Kolkata")

    fun scheduleDaily530PmIst(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nowIst = ZonedDateTime.now(indiaZone)
        var nextTrigger = nowIst
            .withHour(17)
            .withMinute(30)
            .withSecond(0)
            .withNano(0)

        if (!nextTrigger.isAfter(nowIst)) {
            nextTrigger = nextTrigger.plusDays(1)
        }

        val triggerAtMillis = nextTrigger.toInstant().toEpochMilli()

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}
