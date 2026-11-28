package com.abue.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.abue.app.data.Reminder
import com.abue.app.data.Storage

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val powerManager = context.getSystemService(PowerManager::class.java)
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Abue:ReminderWakeLock"
        )
        wakeLock?.acquire(10_000L)

        try {
            Storage.init(context)
            val id = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID).orEmpty()
            val stored = if (id.isNotBlank()) Storage.getReminder(id, context) else null

            val reminder = stored ?: Reminder(
                id = id.ifBlank { System.currentTimeMillis().toString() },
                documentId = null,
                titulo = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TITLE)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Recordatorio de Abue",
                mensajeVoz = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_VOICE)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Hola, le recuerdo revisar su recordatorio pendiente.",
                triggerAtMillis = System.currentTimeMillis()
            )

            CallNotifier.show(context, reminder)
        } finally {
            if (wakeLock?.isHeld == true) {
                wakeLock.release()
            }
        }
    }
}
