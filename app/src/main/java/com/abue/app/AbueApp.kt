package com.abue.app

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.abue.app.data.Storage
import com.abue.app.voice.Speaker

class AbueApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Storage.init(this)
        Speaker.init(this)
        createCallNotificationChannel()
    }

    private fun createCallNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_CALLS)
        if (existing != null) return

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_CALLS,
            "Llamadas de Abue",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Llamadas simuladas para recordar citas y pagos importantes"
            setSound(ringtoneUri, audioAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 700, 500, 700, 500)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_CALLS = "abue_calls"
    }
}
