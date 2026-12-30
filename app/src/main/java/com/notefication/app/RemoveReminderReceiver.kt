package com.notefication.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class RemoveReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderStore.clear(context)
        ReminderNotifications.cancel(context)
    }
}
