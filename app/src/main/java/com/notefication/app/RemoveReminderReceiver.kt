package com.notefication.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class RemoveReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMOVE) return

        val id = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (id <= 0) return

        ReminderStore.delete(context, id)
        ReminderNotifications.cancel(context, id)
    }

    companion object {
        const val ACTION_REMOVE = "com.notefication.app.ACTION_REMOVE_REMINDER"
        const val EXTRA_REMINDER_ID = "lembrete_id"
    }
}
