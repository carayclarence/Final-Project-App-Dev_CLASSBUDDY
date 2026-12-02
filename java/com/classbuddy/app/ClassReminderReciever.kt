package com.classbuddy.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

class ClassReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val CHANNEL_ID = "class_reminder_channel"
    }

    override fun onReceive(context: Context, intent: Intent) {

        val scheduleId = intent.getIntExtra("schedule_id", -1)
        val minutes = intent.getIntExtra("minutes", 1)
        val triggerTime = intent.getLongExtra("trigger_time", 0L)

        if (scheduleId < 0) return

        // Check if the class still exists in the database.
        val databaseHelper = DatabaseHelper(context)

        val schedule = try {
            databaseHelper.getAllClassSchedules()
                .firstOrNull { it.scheduleId == scheduleId }
        } catch (e: Exception) {
            null
        }

        if (schedule == null) return

        val subject = schedule.subject
        val room = schedule.room
        val validMinutes = if (minutes == 2) 2 else 1

        // Schedule the next weekly reminder.
        if (triggerTime > 0L) {
            ClassReminderScheduler.scheduleNextWeek(
                context,
                scheduleId,
                subject,
                room,
                validMinutes,
                triggerTime + 7L * 24L * 60L * 60L * 1000L
            )
        }

        createNotificationChannel(context)

        // Check Android 13 notification permission.
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openAppIntent = Intent(
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            scheduleId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val roomText = if (room.isBlank()) {
            ""
        } else {
            "\nRoom: $room"
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            android.app.Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Class starting soon!")
                .setContentText("$subject starts in $validMinutes minute(s).")
                .setStyle(
                    android.app.Notification.BigTextStyle().bigText(
                        "$subject starts in $validMinutes minute(s).$roomText"
                    )
                )
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build()

        } else {

            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Class starting soon!")
                .setContentText("$subject starts in $validMinutes minute(s).")
                .setStyle(
                    android.app.Notification.BigTextStyle().bigText(
                        "$subject starts in $validMinutes minute(s).$roomText"
                    )
                )
                .setPriority(android.app.Notification.PRIORITY_HIGH)
                .setDefaults(android.app.Notification.DEFAULT_ALL)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build()
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        try {
            notificationManager.notify(scheduleId, notification)
        } catch (e: SecurityException) {
            // Notification permission is not available.
        }
    }

    private fun createNotificationChannel(context: Context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val soundUri = RingtoneManager.getDefaultUri(
                RingtoneManager.TYPE_NOTIFICATION
            )

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Class Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications before your scheduled classes"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500)
                lightColor = Color.BLUE
                setSound(soundUri, audioAttributes)
            }

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }
}
