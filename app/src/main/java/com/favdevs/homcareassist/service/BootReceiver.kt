package com.favdevs.homcareassist.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives boot completed broadcasts and reschedules all alarms
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == Intent.ACTION_PACKAGE_REPLACED
        ) {

            // Reschedule all reminders after boot
            rescheduleAllReminders(context)
        }
    }

    private fun rescheduleAllReminders(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = HomeCareDatabase.getDatabase(context)
                val reminderService = ReminderService(context, database)

                // Reschedule all reminders for the default user
                // In a real app, you'd iterate through all users
                reminderService.scheduleAllReminders("default_user")

            } catch (e: Exception) {
                // Log error but don't crash
                e.printStackTrace()
            }
        }
    }
}
