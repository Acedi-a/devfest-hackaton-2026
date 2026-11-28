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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.R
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

    val infiniteTransition = rememberInfiniteTransition(label = "callRipple")
    val outerScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_200),
            repeatMode = RepeatMode.Restart
        ),
        label = "outerScale"
    )
    val outerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_200),
            repeatMode = RepeatMode.Restart
        ),
        label = "outerAlpha"
    )
    val avatarScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatarScale"
    )

    val formattedTimer = String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B1E38),
                        Color(0xFF081427),
                        Color(0xFF050C18)
                    )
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isAnswered) Color(0x332E7D32) else Color(0x331565C0),
                    border = BorderStroke(
                        1.dp,
                        if (isAnswered) Color(0xFF66BB6A) else Color(0xFF64B5F6)
                    )
                ) {
                    Text(
                        text = if (isAnswered) {
                            "EN LLAMADA · $formattedTimer"
                        } else {
                            "LLAMADA ENTRANTE"
                        },
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(176.dp)
                ) {
                    if (!isAnswered) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .scale(outerScale)
                                .alpha(outerAlpha)
                                .clip(CircleShape)
                                .background(Color(0xFF42A5F5))
                        )
                        Box(
                            modifier = Modifier
                                .size(144.dp)
                                .clip(CircleShape)
                                .background(Color(0x2642A5F5))
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1565C0),
                        border = BorderStroke(3.dp, Color(0xFF90CAF9)),
                        modifier = Modifier
                            .size(120.dp)
                            .scale(if (isAnswered) 1.0f else avatarScale)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_abue_logo),
                                contentDescription = "Abue",
                                modifier = Modifier.size(92.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "Abue",
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = title,
                    color = Color(0xFFBBDEFB),
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )

                if (isAnswered) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Surface(
                        color = Color(0x1FFFFFFF),
                        border = BorderStroke(1.dp, Color(0x3DFFFFFF)),
                        shape = RoundedCornerShape(22.dp),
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
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_phone_call),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Contestar",
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Button(
                    onClick = onHangUp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC62828),
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                ) {
                    Text(
                        text = if (isAnswered) "Colgar llamada" else "Rechazar",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
