package com.manan.gymreminder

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

object NotificationHelper {
    const val CHANNEL_ID = "gym_daily_reminder"
    private const val NOTIFICATION_ID = 530

    fun createNotificationChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Daily Gym Reminder (5:30 PM IST)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Sends your daily workout muscle group, exercises, sets, and reps at 5:30 PM IST."
            enableVibration(true)
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun showTodayWorkoutNotification(context: Context) {
        createNotificationChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val todayWorkout = WorkoutRepository(context).getTodayWorkout()
        val title = if (todayWorkout.isRestDay) {
            "Today: ${todayWorkout.muscleGroup}"
        } else {
            "Gym Time (5:30 PM) • ${todayWorkout.muscleGroup}"
        }

        val bodyText = if (todayWorkout.isRestDay || todayWorkout.exercises.isEmpty()) {
            "Rest day! Stretch, hydrate, and recover for tomorrow."
        } else {
            todayWorkout.exercises.joinToString("\n") { ex ->
                "• ${ex.name}: ${ex.sets} sets × ${ex.reps}"
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(
                if (todayWorkout.isRestDay) bodyText else "${todayWorkout.exercises.size} exercises planned today"
            )
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
