package com.abue.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DECLINE) {
            val notificationId = intent.getIntExtra(CallNotifier.EXTRA_NOTIFICATION_ID, 0)
            CallNotifier.cancel(context, notificationId)
        }
    }

    companion object {
        const val ACTION_DECLINE = "com.abue.app.ACTION_DECLINE_CALL"
    }
}
