package com.abue.app.reminders

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.graphics.drawable.IconCompat
import com.abue.app.AbueApp
import com.abue.app.R
import com.abue.app.call.IncomingCallActivity
import com.abue.app.data.Reminder

object CallNotifier {
    private const val TAG = "Abue"

    fun show(context: Context, reminder: Reminder) {
        val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return
        val notificationId = reminder.id.hashCode()

        val fullScreenIntent = buildCallActivityIntent(context, reminder, notificationId, answered = false)
        val fullScreenPi = PendingIntent.getActivity(
            context,
            notificationId,
            fullScreenIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val answerIntent = buildCallActivityIntent(context, reminder, notificationId, answered = true)
        val answerPi = PendingIntent.getActivity(
            context,
            notificationId + 1,
            answerIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val declineIntent = Intent(context, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_DECLINE
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val declinePi = PendingIntent.getBroadcast(
            context,
            notificationId + 2,
            declineIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val caller = Person.Builder()
            .setName("Abue 💙")
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_abue_logo))
            .setImportant(true)
            .build()

        val notification = NotificationCompat.Builder(context, AbueApp.CHANNEL_CALLS)
            .setSmallIcon(R.drawable.ic_abue_logo)
            .setContentTitle("Abue 💙 te está llamando")
            .setContentText(reminder.titulo)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setStyle(
                NotificationCompat.CallStyle.forIncomingCall(caller, declinePi, answerPi)
            )
            .build()
            .apply {
                flags = flags or Notification.FLAG_INSISTENT
            }

        runCatching {
            notificationManager.notify(notificationId, notification)
        }.onFailure { err ->
            Log.e(TAG, "Failed to post call notification", err)
        }
    }

    fun cancel(context: Context, notificationId: Int) {
        if (notificationId == 0) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(notificationId)
    }

    private fun buildCallActivityIntent(
        context: Context,
        reminder: Reminder,
        notificationId: Int,
        answered: Boolean
    ): Intent = Intent(context, IncomingCallActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminder.id)
        putExtra(ReminderScheduler.EXTRA_REMINDER_TITLE, reminder.titulo)
        putExtra(ReminderScheduler.EXTRA_REMINDER_VOICE, reminder.mensajeVoz)
        putExtra(EXTRA_ANSWERED, answered)
    }

    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_ANSWERED = "extra_answered"
}
