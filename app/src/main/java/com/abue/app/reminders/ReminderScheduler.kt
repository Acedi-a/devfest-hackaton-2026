package com.abue.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.abue.app.MainActivity
import com.abue.app.data.Reminder

object ReminderScheduler {
    private const val TAG = "Abue"

    fun schedule(context: Context, reminder: Reminder) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = reminder.triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 1_000L)

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPi = PendingIntent.getActivity(
            context,
            reminder.id.hashCode(),
            showIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val broadcastPi = buildBroadcastPendingIntent(context, reminder)
        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAt, showPi)

        runCatching {
            alarmManager.setAlarmClock(alarmClockInfo, broadcastPi)
            Log.d(TAG, "Scheduled reminder ${reminder.id} at $triggerAt")
        }.onFailure { err ->
            Log.e(TAG, "Failed to schedule alarm clock", err)
        }
    }

    fun cancel(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildBroadcastPendingIntent(context: Context, reminder: Reminder): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_REMINDER_TITLE, reminder.titulo)
            putExtra(EXTRA_REMINDER_VOICE, reminder.mensajeVoz)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
    const val EXTRA_REMINDER_VOICE = "extra_reminder_voice"
}
