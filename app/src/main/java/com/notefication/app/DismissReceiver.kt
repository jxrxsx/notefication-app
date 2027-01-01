package com.notefication.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Recebe o aviso do Android quando o usuário remove a notificação (arrastar,
 * botão X ou "Limpar tudo"). O Android 14 em diante permite arrastar
 * notificações fixas, então aqui a notificação fixa é postada de novo.
 * Se o lembrete não for fixo, ele sai do banco.
 * Cancelar pelo app (botão Remover) não dispara este aviso.
 */
class DismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (!action.startsWith(ACTION_DISMISS_PREFIX)) return

        val id = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (id <= 0) return

        val reminder = ReminderStore.get(context, id)
        if (reminder == null) {
            ReminderNotifications.cancel(context, id)
            return
        }

        if (reminder.persistent) {
            ReminderNotifications.show(
                context,
                reminder.id,
                reminder.text,
                reminder.persistent,
                alert = false
            )
        } else {
            ReminderStore.delete(context, reminder.id)
            ReminderNotifications.cancel(context, reminder.id)
        }
    }

    companion object {
        const val ACTION_DISMISS_PREFIX = "com.notefication.app.ACTION_DISMISS_REMINDER"
        const val EXTRA_REMINDER_ID = "lembrete_id"
    }
}
