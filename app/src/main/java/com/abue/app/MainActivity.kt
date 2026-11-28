package com.abue.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.abue.app.ai.GeminiClient
import com.abue.app.ai.TokenHarborClient
import com.abue.app.data.ChatMessage
import com.abue.app.data.DocumentInfo
import com.abue.app.data.Reminder
import com.abue.app.data.Storage
import com.abue.app.data.SuggestedReminder
import com.abue.app.reminders.ReminderScheduler
import com.abue.app.ui.AnalyzingScreen
import com.abue.app.ui.ChatScreen
import com.abue.app.ui.DocumentScreen
import com.abue.app.ui.HomeScreen
import com.abue.app.ui.RemindersScreen
import com.abue.app.ui.theme.AbueColors
import com.abue.app.ui.theme.AbueTheme
import com.abue.app.voice.Speaker
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

sealed class Screen {
    data object Home : Screen()
    data object Analyzing : Screen()
    data class Document(val doc: DocumentInfo) : Screen()
    data class Chat(val doc: DocumentInfo) : Screen()
    data object Reminders : Screen()
}

class MainActivity : ComponentActivity() {

    private var currentScreen by mutableStateOf<Screen>(Screen.Home)
    private var userName by mutableStateOf("amigo/a")
    private var reminders by mutableStateOf<List<Reminder>>(emptyList())
    private val chatMessages = mutableStateListOf<ChatMessage>()
    private var isChatSending by mutableStateOf(false)
    private var errorMessage by mutableStateOf<String?>(null)

    private var missingNotifications by mutableStateOf(false)
    private var missingFullScreenIntent by mutableStateOf(false)
    private var missingExactAlarms by mutableStateOf(false)

    private var pendingPhotoUri: Uri? = null
    private var activeChatDoc: DocumentInfo? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            refreshPermissions()
        }

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                launchCamera()
            } else {
                errorMessage = "Para leer un papel, permita el acceso a la cámara. " +
                    "Puede activarlo en Ajustes > Aplicaciones > Abue > Permisos."
            }
        }

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val uri = pendingPhotoUri
            if (success && uri != null) {
                analyzeCapturedPhoto(uri)
            }
        }

    private val speechRecognizerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val spoken = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                    ?.trim()
                if (!spoken.isNullOrBlank()) {
                    sendChatQuestion(spoken)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Storage.init(this)
        Speaker.init(this)

        userName = Storage.userName
        reminders = Storage.listReminders(this)
        refreshPermissions()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && missingNotifications) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            AbueTheme {
                AbueRoot()
            }
        }
    }

    @Composable
    private fun AbueRoot() {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    refreshPermissions()
                    reminders = Storage.listReminders(this@MainActivity)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        BackHandler(enabled = currentScreen !is Screen.Home) {
            navigateBack()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AbueColors.Background)
                .safeDrawingPadding()
        ) {
            when (val screen = currentScreen) {
                Screen.Home -> HomeScreen(
                    userName = userName,
                    remindersCount = reminders.size,
                    missingNotifications = missingNotifications,
                    missingFullScreenIntent = missingFullScreenIntent,
                    missingExactAlarms = missingExactAlarms,
                    onUpdateUserName = { newName ->
                        Storage.userName = newName
                        userName = Storage.userName
                    },
                    onTakePhoto = ::requestCamera,
                    onOpenReminders = {
                        reminders = Storage.listReminders(this@MainActivity)
                        currentScreen = Screen.Reminders
                    },
                    onTestCall = {
                        scheduleQuickReminder(
                            delaySeconds = 15,
                            title = "Cita de prueba con el cardiólogo",
                            voiceMessage = "Hola $userName, le recuerdo que en 30 minutos tiene cita con el cardiólogo en el Hospital Obrero."
                        )
                    },
                    onRequestPermissions = { requestMissingPermissions() }
                )

                Screen.Analyzing -> AnalyzingScreen()

                is Screen.Document -> DocumentScreen(
                    document = screen.doc,
                    onBack = { currentScreen = Screen.Home },
                    onAskVoice = {
                        chatMessages.clear()
                        activeChatDoc = screen.doc
                        currentScreen = Screen.Chat(screen.doc)
                    },
                    onSaveSuggestedReminders = { selected ->
                        saveSuggestedReminders(screen.doc, selected)
                    },
                    onScheduleQuickTest = { seconds, message ->
                        scheduleQuickReminder(
                            delaySeconds = seconds,
                            title = screen.doc.titulo,
                            voiceMessage = message,
                            documentId = screen.doc.id,
                            imagePath = screen.doc.imagePath
                        )
                    }
                )

                is Screen.Chat -> ChatScreen(
                    document = screen.doc,
                    messages = chatMessages,
                    isSending = isChatSending,
                    onBack = { currentScreen = Screen.Document(screen.doc) },
                    onVoiceAsk = { launchVoiceRecognizer(screen.doc) },
                    onSendQuestion = { question ->
                        activeChatDoc = screen.doc
                        sendChatQuestion(question)
                    }
                )

                Screen.Reminders -> RemindersScreen(
                    reminders = reminders,
                    onBack = { currentScreen = Screen.Home },
                    onOpenDocument = { reminder ->
                        val doc = reminder.documentId?.let { Storage.getDocument(it, this@MainActivity) }
                        if (doc != null) {
                            currentScreen = Screen.Document(doc)
                        } else {
                            errorMessage = "No encontré el papel guardado de este recordatorio."
                        }
                    },
                    onDeleteReminder = { reminder ->
                        ReminderScheduler.cancel(this@MainActivity, reminder.id)
                        Storage.deleteReminder(reminder.id, this@MainActivity)
                        reminders = Storage.listReminders(this@MainActivity)
                    },
                    onTestCallNow = {
                        scheduleQuickReminder(
                            delaySeconds = 10,
                            title = "Recordatorio de prueba",
                            voiceMessage = "Hola $userName, esta es una llamada de prueba de Abue. Todo funciona muy bien."
                        )
                    }
                )
            }
        }

        val currentError = errorMessage
        if (currentError != null) {
            AlertDialog(
                onDismissRequest = { errorMessage = null },
                title = {
                    Text(
                        text = "Un momentito",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = currentError,
                        fontSize = 22.sp,
                        lineHeight = 29.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { errorMessage = null },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = AbueColors.Primary,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        )
                    ) {
                        Text(
                            text = "Entendido",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            )
        }
    }

    private fun navigateBack() {
        when (val screen = currentScreen) {
            is Screen.Chat -> currentScreen = Screen.Document(screen.doc)
            is Screen.Document, Screen.Reminders -> currentScreen = Screen.Home
            Screen.Analyzing -> currentScreen = Screen.Home
            Screen.Home -> Unit
        }
    }

    private fun requestCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        runCatching {
            val imagesDir = File(cacheDir, "images").apply { mkdirs() }
            val photoFile = File(imagesDir, "capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                this,
                "com.abue.app.fileprovider",
                photoFile
            )
            pendingPhotoUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            errorMessage = "No pude abrir la cámara. Intente de nuevo, por favor."
        }
    }

    private fun analyzeCapturedPhoto(uri: Uri) {
        currentScreen = Screen.Analyzing
        lifecycleScopeLaunch {
            val prepared = GeminiClient.prepareImage(this, uri)
            prepared.fold(
                onSuccess = { (savedPath, base64) ->
                    // GeminiClient.analyzeImage(savedPath, base64) comentado por saturación 503 en Gemini 3.8
                    TokenHarborClient.analyzeImage(savedPath, base64).fold(
                        onSuccess = { doc ->
                            Storage.saveDocument(doc, this)
                            currentScreen = Screen.Document(doc)
                        },
                        onFailure = { err ->
                            currentScreen = Screen.Home
                            errorMessage = err.message
                                ?: "No pude leer el papel, intente con más luz."
                        }
                    )
                },
                onFailure = {
                    currentScreen = Screen.Home
                    errorMessage = "No pude procesar la foto. Intente tomar otra."
                }
            )
        }
    }

    private fun launchVoiceRecognizer(doc: DocumentInfo) {
        activeChatDoc = doc
        Speaker.stop()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-419")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Pregúnteme sobre su papel…")
        }
        runCatching {
            speechRecognizerLauncher.launch(intent)
        }.onFailure {
            errorMessage = "El micrófono de voz no está disponible. Puede escribir su pregunta abajo."
        }
    }

    private fun sendChatQuestion(question: String) {
        val doc = activeChatDoc ?: return
        val historySnapshot = chatMessages.toList()
        chatMessages.add(ChatMessage(fromUser = true, text = question))
        isChatSending = true

        lifecycleScopeLaunch {
            TokenHarborClient.chat(doc, historySnapshot, question).fold(
                onSuccess = { reply ->
                    isChatSending = false
                    chatMessages.add(ChatMessage(fromUser = false, text = reply))
                },
                onFailure = { err ->
                    isChatSending = false
                    chatMessages.add(
                        ChatMessage(
                            fromUser = false,
                            text = err.message ?: "Disculpe, no pude responder ahora. Intente de nuevo."
                        )
                    )
                }
            )
        }
    }

    private fun saveSuggestedReminders(doc: DocumentInfo, selected: List<SuggestedReminder>) {
        if (selected.isEmpty()) return
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        var savedCount = 0

        selected.forEach { item ->
            val triggerMillis = runCatching {
                LocalDateTime.parse(item.fechaHora).atZone(zone).toInstant().toEpochMilli()
            }.getOrDefault(0L)

            if (triggerMillis > now) {
                val reminder = Reminder(
                    id = UUID.randomUUID().toString(),
                    documentId = doc.id,
                    titulo = doc.titulo,
                    mensajeVoz = item.mensajeVoz,
                    triggerAtMillis = triggerMillis,
                    imagePath = doc.imagePath
                )
                Storage.saveReminder(reminder, this)
                ReminderScheduler.schedule(this, reminder)
                savedCount++
            }
        }

        reminders = Storage.listReminders(this)
        val toastMsg = if (savedCount > 0) {
            "Listo, le llamaré para recordarle."
        } else {
            "Las fechas sugeridas ya pasaron. Puede usar Probar en 15 seg."
        }
        Toast.makeText(this, toastMsg, Toast.LENGTH_LONG).show()
    }

    private fun scheduleQuickReminder(
        delaySeconds: Int,
        title: String,
        voiceMessage: String,
        documentId: String? = null,
        imagePath: String? = null
    ) {
        val triggerAt = System.currentTimeMillis() + delaySeconds * 1_000L
        val reminder = Reminder(
            id = UUID.randomUUID().toString(),
            documentId = documentId,
            titulo = title,
            mensajeVoz = voiceMessage,
            triggerAtMillis = triggerAt,
            imagePath = imagePath
        )
        Storage.saveReminder(reminder, this)
        ReminderScheduler.schedule(this, reminder)
        reminders = Storage.listReminders(this)

        val toastText = "Le llamaré en $delaySeconds segundos. Puede bloquear el celular."
        Toast.makeText(this, toastText, Toast.LENGTH_LONG).show()
        Speaker.speak("Listo, le llamaré en $delaySeconds segundos.")
    }

    private fun refreshPermissions() {
        missingNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        } else {
            false
        }

        missingFullScreenIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = getSystemService(NotificationManager::class.java)
            nm != null && !nm.canUseFullScreenIntent()
        } else {
            false
        }

        missingExactAlarms = if (Build.VERSION.SDK_INT in Build.VERSION_CODES.S..Build.VERSION_CODES.S_V2) {
            val am = getSystemService(AlarmManager::class.java)
            am != null && !am.canScheduleExactAlarms()
        } else {
            false
        }
    }

    private fun requestMissingPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && missingNotifications) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && missingFullScreenIntent) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                Uri.parse("package:$packageName")
            )
            runCatching { startActivity(intent) }
            return
        }
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.S..Build.VERSION_CODES.S_V2 && missingExactAlarms) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:$packageName")
            )
            runCatching { startActivity(intent) }
        }
    }

    private fun lifecycleScopeLaunch(block: suspend () -> Unit) {
        lifecycleScope.launch {
            block()
        }
    }
}
