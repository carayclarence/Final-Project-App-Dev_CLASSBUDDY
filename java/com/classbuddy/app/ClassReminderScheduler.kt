package com.classbuddy.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import java.util.TimeZone

object ClassReminderScheduler {

    private const val PREFS = "ClassBuddyReminder"
    private const val REMINDER_MINUTES = "reminder_minutes"
    private const val PHILIPPINES_TIME_ZONE = "Asia/Manila"

    fun getReminderMinutes(context: Context): Int {

        val saved = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).getInt(REMINDER_MINUTES, 1)

        return if (saved == 2) 2 else 1
    }

    fun saveReminderMinutes(context: Context, minutes: Int) {

        val validMinutes = if (minutes == 2) 2 else 1

        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putInt(REMINDER_MINUTES, validMinutes)
            .apply()
    }

    fun scheduleAll(
        context: Context,
        schedules: List<ClassSchedule>
    ) {

        schedules.forEach { schedule ->

            cancelSchedule(context, schedule.scheduleId)

            scheduleClass(
                context,
                schedule,
                getReminderMinutes(context)
            )
        }
    }

    fun scheduleClass(
        context: Context,
        schedule: ClassSchedule,
        minutesBefore: Int
    ) {

        val dayOfWeek = getDayOfWeek(schedule.day) ?: return

        val timeParts = schedule.startTime.trim().split(":")

        if (timeParts.size != 2) return

        val hour = timeParts[0].toIntOrNull() ?: return
        val minute = timeParts[1].toIntOrNull() ?: return

        if (hour !in 0..23 || minute !in 0..59) return

        val validMinutes = if (minutesBefore == 2) 2 else 1

        val timeZone = TimeZone.getTimeZone(PHILIPPINES_TIME_ZONE)

        val classCalendar = Calendar.getInstance(timeZone).apply {

            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)

            val currentDay = get(Calendar.DAY_OF_WEEK)

            var daysUntil = (dayOfWeek - currentDay + 7) % 7

            if (
                daysUntil == 0 &&
                timeInMillis <= System.currentTimeMillis()
            ) {
                daysUntil = 7
            }

            add(Calendar.DAY_OF_YEAR, daysUntil)
        }

        var reminderTime =
            classCalendar.timeInMillis - validMinutes * 60_000L

        if (reminderTime <= System.currentTimeMillis()) {

            classCalendar.add(Calendar.DAY_OF_YEAR, 7)

            reminderTime =
                classCalendar.timeInMillis - validMinutes * 60_000L
        }

        setAlarm(
            context,
            schedule,
            validMinutes,
            reminderTime
        )
    }

    private fun setAlarm(
        context: Context,
        schedule: ClassSchedule,
        minutesBefore: Int,
        triggerTime: Long
    ) {

        if (triggerTime <= System.currentTimeMillis()) return

        val intent = Intent(
            context,
            ClassReminderReceiver::class.java
        ).apply {
            putExtra("schedule_id", schedule.scheduleId)
            putExtra("subject", schedule.subject)
            putExtra("room", schedule.room)
            putExtra("minutes", minutesBefore)
            putExtra("trigger_time", triggerTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(schedule.scheduleId, minutesBefore),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        setAlarmSafely(
            context,
            triggerTime,
            pendingIntent
        )
    }

    fun scheduleNextWeek(
        context: Context,
        scheduleId: Int,
        subject: String,
        room: String,
        minutesBefore: Int,
        nextTriggerTime: Long
    ) {

        if (nextTriggerTime <= System.currentTimeMillis()) return

        val validMinutes = if (minutesBefore == 2) 2 else 1

        val intent = Intent(
            context,
            ClassReminderReceiver::class.java
        ).apply {
            putExtra("schedule_id", scheduleId)
            putExtra("subject", subject)
            putExtra("room", room)
            putExtra("minutes", validMinutes)
            putExtra("trigger_time", nextTriggerTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(scheduleId, validMinutes),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        setAlarmSafely(
            context,
            nextTriggerTime,
            pendingIntent
        )
    }

    private fun setAlarmSafely(
        context: Context,
        triggerTime: Long,
        pendingIntent: PendingIntent
    ) {

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        try {

            val canUseExactAlarm =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    alarmManager.canScheduleExactAlarms()
                } else {
                    true
                }

            if (canUseExactAlarm) {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                }

            } else {

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                }
            }

        } catch (e: SecurityException) {

            // Fallback to an inexact alarm.
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                }
            } catch (_: SecurityException) {
                // Alarm could not be scheduled.
            }
        }
    }

    fun cancelSchedule(
        context: Context,
        scheduleId: Int
    ) {

        cancel(context, scheduleId, 1)
        cancel(context, scheduleId, 2)
    }

    fun cancel(
        context: Context,
        scheduleId: Int,
        minutes: Int
    ) {

        val intent = Intent(
            context,
            ClassReminderReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(scheduleId, minutes),
            intent,
            PendingIntent.FLAG_NO_CREATE or
                    PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {

            val alarmManager = context.getSystemService(
                Context.ALARM_SERVICE
            ) as AlarmManager

            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun requestCode(
        scheduleId: Int,
        minutes: Int
    ): Int {
        return scheduleId * 10 + minutes
    }

    private fun getDayOfWeek(day: String): Int? {

        return when (day.trim().lowercase()) {

            "sunday", "sun" -> Calendar.SUNDAY

            "monday", "mon" -> Calendar.MONDAY

            "tuesday", "tue", "tues" -> Calendar.TUESDAY

            "wednesday", "wed" -> Calendar.WEDNESDAY

            "thursday", "thu", "thur", "thurs" -> Calendar.THURSDAY

            "friday", "fri" -> Calendar.FRIDAY

            "saturday", "sat" -> Calendar.SATURDAY

            else -> null
        }
    }
}
