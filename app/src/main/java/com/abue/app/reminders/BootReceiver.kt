package com.abue.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abue.app.data.Storage

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        Storage.init(context)
        val now = System.currentTimeMillis()
        Storage.listReminders(context)
            .filter { it.triggerAtMillis > now }
            .forEach { ReminderScheduler.schedule(context, it) }
    }
}
