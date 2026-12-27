package com.manan.gymreminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        NotificationHelper.showTodayWorkoutNotification(context)
        ReminderScheduler.scheduleDaily530PmIst(context)
    }
}
