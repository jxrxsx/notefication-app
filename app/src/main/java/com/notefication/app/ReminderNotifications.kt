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
    private const val ID_BASE = 1000
    private const val REQUEST_EDIT_BASE = 3000
    private const val REQUEST_REMOVE_BASE = 4000
    private const val REQUEST_DISMISS_BASE = 5000

    fun notificationId(reminderId: Long): Int = (ID_BASE + reminderId).toInt()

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

    fun show(
        context: Context,
        reminderId: Long,
        text: String,
        persistent: Boolean,
        alert: Boolean = true
    ): Boolean {
        if (!canPost(context)) return false

        val appContext = context.applicationContext
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val offset = reminderId.toInt()

        val editIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_EDIT_BASE + offset,
            Intent(appContext, MainActivity::class.java)
                .setAction("${MainActivity.ACTION_EDIT}:$reminderId")
                .putExtra(MainActivity.EXTRA_REMINDER_ID, reminderId),
            flags
        )
        val removeIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_REMOVE_BASE + offset,
            Intent(appContext, RemoveReminderReceiver::class.java)
                .setAction(RemoveReminderReceiver.ACTION_REMOVE)
                .putExtra(RemoveReminderReceiver.EXTRA_REMINDER_ID, reminderId),
            flags
        )
        // Aviso de remoção feita pelo usuário (arrastar, X ou "Limpar tudo").
        // Não dispara quando o app cancela pelo botão Remover.
        val dismissIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_DISMISS_BASE + offset,
            Intent(appContext, DismissReceiver::class.java)
                .setAction("${DismissReceiver.ACTION_DISMISS_PREFIX}:$reminderId")
                .setPackage(appContext.packageName)
                .putExtra(DismissReceiver.EXTRA_REMINDER_ID, reminderId),
            flags
        )

        // Fixa: setOngoing bloqueia o arrastar até o Android 13. No Android 14+
        // o usuário pode arrastar mesmo assim; o DismissReceiver repõe a notificação.
        // Não fixa: pode ser arrastada e sai do banco.
        val notification = Notification.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(appContext.getString(R.string.notification_title))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setColor(appContext.getColor(R.color.accent))
            .setOngoing(persistent)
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
                .notify(notificationId(reminderId), notification)
            true
        } catch (error: SecurityException) {
            false
        }
    }

    fun cancel(context: Context, reminderId: Long) {
        context.getSystemService(NotificationManager::class.java)
            .cancel(notificationId(reminderId))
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
