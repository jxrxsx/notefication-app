package com.notefication.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        ReminderStore.migrateLegacy(context)
        val reminders = ReminderStore.getAll(context)
        if (reminders.isEmpty() || !ReminderNotifications.canPost(context)) return

        for (reminder in reminders) {
            ReminderNotifications.show(
                context,
                reminder.id,
                reminder.text,
                reminder.persistent,
                alert = false
            )
        }
    }
}
