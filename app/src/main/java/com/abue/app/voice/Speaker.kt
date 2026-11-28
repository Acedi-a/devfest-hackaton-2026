package com.abue.app.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID

object Speaker {
    private const val TAG = "Abue"

    private var tts: TextToSpeech? = null
    private var isReady = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private var pendingText: String? = null
    private var pendingForCall: Boolean = false
    private var pendingOnDone: (() -> Unit)? = null
    private var activeCallbacks = mutableMapOf<String, () -> Unit>()

    fun init(context: Context) {
        if (tts != null) return
        val appContext = context.applicationContext
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    selectSpanishVoice(engine)
                    engine.setSpeechRate(0.92f)
                    engine.setPitch(1.0f)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit

                        override fun onDone(utteranceId: String?) {
                            val cb = utteranceId?.let { activeCallbacks.remove(it) }
                            if (cb != null) {
                                mainHandler.post { cb() }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            val cb = utteranceId?.let { activeCallbacks.remove(it) }
                            if (cb != null) {
                                mainHandler.post { cb() }
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            Log.w(TAG, "TTS error code=$errorCode")
                            val cb = utteranceId?.let { activeCallbacks.remove(it) }
                            if (cb != null) {
                                mainHandler.post { cb() }
                            }
                        }
                    })
                }
                isReady = true
                val queued = pendingText
                if (queued != null) {
                    val forCall = pendingForCall
                    val onDone = pendingOnDone
                    pendingText = null
                    pendingOnDone = null
                    speakInternal(queued, forCall, onDone)
                }
            } else {
                Log.e(TAG, "TextToSpeech init failed with status=$status")
            }
        }
    }

    private fun selectSpanishVoice(engine: TextToSpeech) {
        val candidates = listOf(
            Locale("es", "BO"),
            Locale("es", "419"),
            Locale("es", "ES"),
            Locale("es", "MX"),
            Locale("es")
        )
        for (locale in candidates) {
            val result = engine.setLanguage(locale)
            if (result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                return
            }
        }
    }

    fun speak(
        text: String,
        forCall: Boolean = false,
        onDone: (() -> Unit)? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            if (onDone != null) mainHandler.post { onDone() }
            return
        }
        if (!isReady || tts == null) {
            pendingText = clean
            pendingForCall = forCall
            pendingOnDone = onDone
            return
        }
        speakInternal(clean, forCall, onDone)
    }

    private fun speakInternal(
        text: String,
        forCall: Boolean,
        onDone: (() -> Unit)?
    ) {
        val engine = tts ?: run {
            if (onDone != null) mainHandler.post { onDone() }
            return
        }

        val attributes = AudioAttributes.Builder()
            .setUsage(
                if (forCall) AudioAttributes.USAGE_MEDIA
                else AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        engine.setAudioAttributes(attributes)

        val utteranceId = UUID.randomUUID().toString()
        if (onDone != null) {
            activeCallbacks[utteranceId] = onDone
        }
        val code = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (code == TextToSpeech.ERROR) {
            activeCallbacks.remove(utteranceId)
            if (onDone != null) mainHandler.post { onDone() }
        }
    }

    fun stop() {
        pendingText = null
        pendingOnDone = null
        activeCallbacks.clear()
        tts?.stop()
    }
}
