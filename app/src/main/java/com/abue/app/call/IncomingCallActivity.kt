package com.abue.app.call

import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.reminders.CallNotifier
import com.abue.app.reminders.ReminderScheduler
import com.abue.app.voice.Speaker
import kotlinx.coroutines.delay

class IncomingCallActivity : ComponentActivity() {

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var notificationId: Int = 0
    private var reminderTitle by mutableStateOf("Recordatorio de Abue")
    private var reminderVoice by mutableStateOf("Hola, le recuerdo revisar su cita o pago.")
    private var isAnswered by mutableStateOf(false)
    private var isEnding by mutableStateOf(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        Speaker.init(this)

        notificationId = intent.getIntExtra(CallNotifier.EXTRA_NOTIFICATION_ID, 0)
        CallNotifier.cancel(this, notificationId)

        reminderTitle = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: "Recordatorio de Abue"
        reminderVoice = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_VOICE)
            ?.takeIf { it.isNotBlank() }
            ?: "Hola, le recuerdo revisar su recordatorio."

        val alreadyAnswered = intent.getBooleanExtra(CallNotifier.EXTRA_ANSWERED, false)

        if (alreadyAnswered) {
            answerCall()
        } else {
            startRinging()
        }

        setContent {
            IncomingCallScreen(
                title = reminderTitle,
                voiceMessage = reminderVoice,
                isAnswered = isAnswered,
                onAnswer = { answerCall() },
                onHangUp = { hangUp() }
            )
        }
    }

    private fun startRinging() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                isLooping = true
            }
            play()
        }

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }

        val pattern = longArrayOf(0L, 800L, 600L)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun stopRinging() {
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun answerCall() {
        if (isAnswered) return
        isAnswered = true
        stopRinging()
        CallNotifier.cancel(this, notificationId)

        mainHandler.postDelayed({
            if (!isEnding && !isFinishing) {
                speakMessageTwice(attempt = 1)
            }
        }, 300L)
    }

    private fun speakMessageTwice(attempt: Int) {
        if (isEnding || isFinishing) return
        Speaker.speak(reminderVoice, forCall = true) {
            if (isEnding || isFinishing) return@speak
            if (attempt < 2) {
                mainHandler.postDelayed({
                    speakMessageTwice(attempt + 1)
                }, 1_200L)
            } else {
                mainHandler.postDelayed({
                    hangUp()
                }, 2_000L)
            }
        }
    }

    private fun hangUp() {
        if (isEnding) return
        isEnding = true
        mainHandler.removeCallbacksAndMessages(null)
        stopRinging()
        Speaker.stop()
        CallNotifier.cancel(this, notificationId)
        finish()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        stopRinging()
        if (isAnswered) {
            Speaker.stop()
        }
        super.onDestroy()
    }
}

@Composable
private fun IncomingCallScreen(
    title: String,
    voiceMessage: String,
    isAnswered: Boolean,
    onAnswer: () -> Unit,
    onHangUp: () -> Unit
) {
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isAnswered) {
        if (isAnswered) {
            elapsedSeconds = 0
            while (true) {
                delay(1_000L)
                elapsedSeconds += 1
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "callPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val formattedTimer = String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B1F3A), Color(0xFF07111F))
                )
            )
            .padding(horizontal = 24.dp, vertical = 40.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1565C0),
                    modifier = Modifier
                        .size(124.dp)
                        .scale(if (isAnswered) 1.0f else pulseScale)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "💙",
                            fontSize = 54.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = if (isAnswered) "En llamada  $formattedTimer" else "Abue te está llamando",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = title,
                    color = Color(0xFFBBDEFB),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )

                if (isAnswered) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Surface(
                        color = Color(0x22FFFFFF),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = voiceMessage,
                            color = Color.White,
                            fontSize = 23.sp,
                            lineHeight = 31.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!isAnswered) {
                    Button(
                        onClick = onAnswer,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2E7D32),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                    ) {
                        Text(
                            text = "📞  Contestar",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = onHangUp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC62828),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                ) {
                    Text(
                        text = "✖  Colgar",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
