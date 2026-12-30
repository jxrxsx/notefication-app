package com.notefication.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build

object ReminderNotifications {
    private const val CHANNEL_ID = "lembretes_fixos"
    private const val NOTIFICATION_ID = 1001
    private const val REQUEST_EDIT = 2001
    private const val REQUEST_REMOVE = 2002
    private const val REQUEST_DISMISS = 2003

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return false

        ensureChannel(context)
        val channel = manager.getNotificationChannel(CHANNEL_ID)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun show(context: Context, text: String, alert: Boolean = true): Boolean {
        if (!canPost(context)) return false

        val appContext = context.applicationContext
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val editIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_EDIT,
            Intent(appContext, MainActivity::class.java),
            flags
        )
        val removeIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_REMOVE,
            Intent(appContext, RemoveReminderReceiver::class.java),
            flags
        )
        val dismissIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_DISMISS,
            Intent(appContext, RemoveReminderReceiver::class.java),
            flags
        )

        val notification = Notification.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(appContext.getString(R.string.notification_title))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setColor(appContext.getColor(R.color.accent))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(!alert)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setShowWhen(false)
            .setContentIntent(editIntent)
            .setDeleteIntent(dismissIntent)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(appContext, R.drawable.ic_stat_reminder),
                    appContext.getString(R.string.action_remove),
                    removeIntent
                ).build()
            )
            .build()

        return try {
            appContext.getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, notification)
            true
        } catch (error: SecurityException) {
            false
        }
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_description)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }
}
