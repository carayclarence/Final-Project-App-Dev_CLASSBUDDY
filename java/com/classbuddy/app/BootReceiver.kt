package com.classbuddy.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {

        if (
            intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {

            try {
                val databaseHelper = DatabaseHelper(context)

                val schedules = databaseHelper.getAllClassSchedules()

                ClassReminderScheduler.scheduleAll(
                    context,
                    schedules
                )

                databaseHelper.close()

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
