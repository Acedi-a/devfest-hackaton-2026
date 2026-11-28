# AGENTS.md — Proyecto "Abue" 💙

> Documento guía para agentes de IA y desarrolladores. **Léelo completo antes de tocar código.**
> Hackatón Google DevFest 2026 · Equipo de 2 · **Deadline: hoy 15:00 (UTC-4)**.
> Prioridad absoluta: **que funcione en un celular Android real para la demo**. Simple > elegante.

---

## 1. Qué es

**Abue** es una app Android nativa para **adultos mayores** que les ayuda a entender sus papeles y a no olvidar citas y pagos.

1. **📸 Foto de un papel**: ficha del médico, factura de agua/luz, recibo, receta.
2. **🧠 Gemini lo lee** y lo explica en lenguaje simple y en voz alta: *"Es su factura de agua de noviembre. Debe pagar 85 Bs antes del 10 de diciembre."*
3. **🗣️ Conversación por voz** sobre ese papel: "¿qué día es?", "¿cuánto pago?", "¿dónde queda?".
4. **⏰ Recordatorio automático** a partir de los datos detectados (fecha, hora, fecha límite).
5. **📞 Llamada simulada (diferenciador)**: a la hora del recordatorio **el celular "recibe una llamada"** (pantalla de llamada entrante, ringtone, vibración, incluso con la pantalla bloqueada). Al contestar, una voz sintética dice el recordatorio: *"Hola María, le recuerdo que en 30 minutos tiene cita con el cardiólogo en el Hospital Obrero."*

---

## 2. Stack (decidido, no cambiar)

| Área | Tecnología |
|---|---|
| Lenguaje | **Kotlin** |
| UI | **Jetpack Compose** + Material 3 |
| minSdk / target / compile | **26 / 35 / 35** |
| Build | Gradle (Kotlin DSL) **8.11.1** · AGP **8.7.3** · Kotlin **2.0.21** (plugin `org.jetbrains.kotlin.plugin.compose`) |
| Compose BOM | `androidx.compose:compose-bom:2024.12.01` |
| IA | **Gemini 3.8 Flash** vía **REST directo** (`generateContent`), sin backend |
| HTTP | **OkHttp 4.12.0** + `org.json` (incluido en Android, sin plugin de serialización) |
| Async | Kotlin Coroutines (`kotlinx-coroutines-android:1.9.0`) |
| Cámara | `ActivityResultContracts.TakePicture()` + `FileProvider` (no CameraX) |
| Voz → texto | `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` (diálogo de Google) |
| Texto → voz | `android.speech.tts.TextToSpeech` nativo, español (**no se generan archivos de audio**) |
| Alarmas | `AlarmManager.setAlarmClock()` → `BroadcastReceiver` |
| Llamada fake | Notificación `CATEGORY_CALL` + `fullScreenIntent` + `IncomingCallActivity` |
| Persistencia | `SharedPreferences` con JSON (`org.json`). **Sin Room, sin Firebase.** |
| Navegación | Estado simple en Compose (`sealed class Screen` + `mutableStateOf`). **Sin navigation-compose.** |

**Prohibido** añadir: Hilt/Koin, Room, Retrofit, Firebase, CameraX, navigation-compose, kapt/ksp. Cada dependencia extra = riesgo de build.

---

## 3. Entorno de desarrollo (Linux, sin sudo)

Instalado en espacio de usuario:

- JDK 17 → `~/.jdks/jdk-17*`
- Android SDK → `~/Android/Sdk` (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`)
- No hay `gradle` global: el wrapper se genera una vez con una distribución descargada en `~/.gradle-dist/gradle-8.11.1`.

```bash
export JAVA_HOME=$(ls -d ~/.jdks/jdk-17*)
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH
```

`local.properties` (raíz, **NO se commitea**):

```properties
sdk.dir=/home/acedia/Android/Sdk
GEMINI_API_KEY=pega_tu_key_aqui
```

La key se expone vía `BuildConfig.GEMINI_API_KEY` (`buildFeatures { buildConfig = true }`, leída de `local.properties` en `app/build.gradle.kts`).

### Compilar e instalar (celular conectado por USB con depuración activada)

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.abue.app/.MainActivity
```

No se usa emulador. Para verificar: `./gradlew assembleDebug` debe terminar en `BUILD SUCCESSFUL`.

---

## 4. Estructura del proyecto

```
/ (raíz repo)
├── AGENTS.md
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties            # android.useAndroidX=true, kotlin.code.style=official
├── gradle/wrapper/...           # generado
├── gradlew
├── local.properties             # ignorado por git
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/xml/file_paths.xml       # FileProvider (cache-path "images/")
        ├── res/values/strings.xml, themes.xml
        └── java/com/abue/app/
            ├── MainActivity.kt          # host Compose + navegación por estado
            ├── AbueApp.kt               # Application: crea canales de notificación
            ├── data/
            │   ├── Models.kt            # DocumentInfo, Reminder, ChatMessage
            │   └── Storage.kt           # SharedPreferences JSON (docs + reminders + nombre usuario)
            ├── ai/
            │   ├── GeminiClient.kt      # analyzeImage(), chat()
            │   └── Prompts.kt           # prompts y responseSchema
            ├── voice/
            │   └── Speaker.kt           # wrapper TTS singleton (speak, stop)
            ├── reminders/
            │   ├── ReminderScheduler.kt # schedule(reminder), cancel(id)
            │   ├── ReminderReceiver.kt  # dispara notificación de llamada
            │   ├── BootReceiver.kt      # (opcional) reprograma tras reinicio
            │   └── CallNotifier.kt      # construye notificación CallStyle + fullScreenIntent
            ├── call/
            │   └── IncomingCallActivity.kt  # pantalla de llamada entrante + TTS
            └── ui/
                ├── theme/Theme.kt       # alto contraste, tipografía grande
                ├── components/BigButton.kt
                ├── HomeScreen.kt
                ├── AnalyzingScreen.kt
                ├── DocumentScreen.kt
                ├── ChatScreen.kt
                └── RemindersScreen.kt
```

Paquete / applicationId: **`com.abue.app`**.

---

## 5. Funcionalidades y criterios de aceptación

### F1 · Foto → análisis (MVP)
- Home → botón "📸 Leer un papel" → cámara del sistema (`TakePicture` a un `Uri` de FileProvider en `cacheDir/images/`).
- Redimensionar a **máx. 1280 px** del lado largo, JPEG calidad 85, a Base64 (`Base64.NO_WRAP`).
- Llamar `GeminiClient.analyzeImage(bytes)` → `DocumentInfo`.
- Mostrar `AnalyzingScreen` ("Estoy leyendo su papel…") mientras carga.
- ✅ Acepta: con una foto de un recibo real se muestra tipo, título, resumen, fecha/hora/monto si existen.

### F2 · Explicación hablada (MVP)
- `DocumentScreen`: tarjeta grande con `titulo`, `resumen_voz`, y filas grandes (📅 Fecha, 🕐 Hora, 💰 Monto, 📍 Lugar) solo si no son null.
- Al entrar, **leer en voz alta** `resumen_voz` automáticamente. Botón "🔊 Escuchar otra vez".
- ✅ Acepta: el teléfono habla en español al abrir el resultado.

### F3 · Chat por voz sobre el documento (MVP)
- Botón gigante "🎤 Preguntar" → `RecognizerIntent` (`EXTRA_LANGUAGE = "es-419"`, fallback `es-ES`).
- Envía a `GeminiClient.chat(document, history, pregunta)`: la **imagen original + JSON extraído** van en el primer turno como contexto.
- Respuesta se muestra en burbuja grande y se **lee en voz alta**.
- También permitir escribir (TextField) por si falla el micrófono.
- ✅ Acepta: "¿cuánto tengo que pagar?" → responde el monto correcto hablado.

### F4 · Recordatorios (MVP)
- Desde `DocumentScreen`: botón "⏰ Avisarme" → usa `recordatorios_sugeridos` de Gemini (lista con checkboxes) + opción "Probar en 1 minuto" (**clave para la demo**).
- `RemindersScreen`: lista de próximos recordatorios (texto grande, fecha legible "Mañana 15:00"), botón borrar, botón "📞 Probar llamada ahora" (dispara en 10 s).
- Persistir en `Storage`; `ReminderScheduler.schedule()` usa `AlarmManager.setAlarmClock(AlarmClockInfo(triggerAt, showIntent), broadcastPendingIntent)`.
- `requestCode` del PendingIntent = `reminder.id.hashCode()`; flags `FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT`.
- ✅ Acepta: un recordatorio a +1 min dispara la llamada con la app cerrada y el teléfono bloqueado.

### F5 · Llamada simulada (MVP — diferenciador)
**ReminderReceiver** → `CallNotifier.show(reminder)`:
- Canal `abue_calls`, `IMPORTANCE_HIGH`, sonido = `RingtoneManager.getDefaultUri(TYPE_RINGTONE)` con `AudioAttributes.USAGE_NOTIFICATION_RINGTONE`, vibración activada.
- `NotificationCompat.Builder` con `setCategory(CATEGORY_CALL)`, `setPriority(PRIORITY_MAX)`, `setOngoing(true)`, `setFullScreenIntent(pi, true)`, flag `FLAG_INSISTENT` (ringtone en loop).
- Estilo `NotificationCompat.CallStyle.forIncomingCall(person "Abue 💙", declinePI, answerPI)`.
- Acciones: **Contestar** → abre `IncomingCallActivity` con `answered=true`; **Rechazar** → cancela notificación.

**IncomingCallActivity**:
- Manifest: `android:showWhenLocked="true"`, `android:turnScreenOn="true"`, `launchMode="singleInstance"`, `excludeFromRecents="true"`, `taskAffinity=""`. En código además `setShowWhenLocked(true)`, `setTurnScreenOn(true)` y `KeyguardManager.requestDismissKeyguard` opcional.
- UI tipo llamada: fondo oscuro degradado, avatar 💙, "Abue te está llamando", subtítulo con el título del recordatorio, botón verde grande (Contestar) y rojo (Colgar), animación de pulso.
- Mientras suena (si se abrió por fullScreenIntent sin contestar): reproducir ringtone en loop (`RingtoneManager.getRingtone`, `isLooping=true` en API 28+) + vibración.
- Al **contestar**: parar ringtone, cancelar notificación, mostrar "En llamada 00:05" con contador, y `Speaker.speak(reminder.mensajeVoz)` usando `AudioAttributes.USAGE_VOICE_COMMUNICATION` o `USAGE_MEDIA` a volumen alto. **Repetir el mensaje 2 veces** con pausa. Al terminar el TTS → cerrar a los 2 s.
- Al **colgar**: parar todo, `finish()`.
- ✅ Acepta: pantalla bloqueada → suena como llamada → contestar → voz dice el recordatorio.

### Permisos (Manifest) y solicitud en runtime
```xml
<uses-permission android:name="android.permission.INTERNET"/>
<uses-permission android:name="android.permission.CAMERA"/>            <!-- no estrictamente necesario con TakePicture, pero inofensivo -->
<uses-permission android:name="android.permission.RECORD_AUDIO"/>
<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT"/>
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" android:maxSdkVersion="32"/>
<uses-permission android:name="android.permission.USE_EXACT_ALARM"/>
<uses-permission android:name="android.permission.VIBRATE"/>
<uses-permission android:name="android.permission.WAKE_LOCK"/>
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>
```
- Al primer arranque pedir `POST_NOTIFICATIONS` (API 33+).
- API 34+: si `!notificationManager.canUseFullScreenIntent()` → abrir `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` con explicación simple.
- API 31-32: si `!alarmManager.canScheduleExactAlarms()` → `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM`.
- Declarar `<provider androidx.core.content.FileProvider>` con authority `com.abue.app.fileprovider`.
- `<queries>` con intent `android.speech.RecognitionService` y `android.speech.action.RECOGNIZE_SPEECH` (Android 11+ visibilidad de paquetes).

---

## 6. Integración Gemini

Endpoint:
```
POST https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent
Header: x-goog-api-key: <BuildConfig.GEMINI_API_KEY>
Content-Type: application/json
```

Timeouts OkHttp: connect 15 s, read 60 s. Toda llamada en `Dispatchers.IO`. Errores → mensaje amable ("No pude leer el papel, intente con más luz") + log.

### 6.1 analyzeImage — request
```json
{
  "contents": [{
    "role": "user",
    "parts": [
      {"inlineData": {"mimeType": "image/jpeg", "data": "<BASE64>"}},
      {"text": "<PROMPT_ANALISIS con fecha actual inyectada>"}
    ]
  }],
  "generationConfig": {
    "responseFormat": {
      "text": {"mimeType": "APPLICATION_JSON", "schema": "<JSON Schema de la sección 6.2>"}
    },
    "thinkingConfig": {"thinkingLevel": "low"}
  }
}
```
Sustituir `schema` por el objeto JSON Schema. Concatenar las partes de texto de `candidates[0].content.parts`, excepto las marcadas `thought`, y parsear la respuesta con `JSONObject`.

**PROMPT_ANALISIS** (en `Prompts.kt`):
```
Eres un asistente que ayuda a adultos mayores de Bolivia/Latinoamérica a entender documentos.
Hoy es {FECHA_HOY} ({DIA_SEMANA}), hora actual {HORA_ACTUAL}. Zona horaria del usuario: {TZ}.
Analiza la foto (ficha médica, factura de servicios, recibo, receta, citación, etc.) y extrae los datos.
Reglas:
- "resumen_voz": 1-3 frases MUY simples, tratando de "usted", pensadas para escucharse en voz alta.
  Di montos con moneda en palabras naturales ("ochenta y cinco bolivianos") y fechas como "el martes 10 de diciembre".
- Si un dato no aparece, usa null. No inventes.
- Fechas en formato YYYY-MM-DD, horas en HH:mm (24 h).
- "recordatorios_sugeridos": para citas → 1 día antes a las 19:00 y 1 hora antes; para pagos → 3 días antes y el día límite a las 09:00.
  Solo fechas futuras. "mensaje_voz" debe ser una frase completa para decir por teléfono,
  p.ej. "Le recuerdo que mañana a las 3 de la tarde tiene cita con el cardiólogo en el Hospital Obrero."
```

### 6.2 JSON Schema
```json
{
  "type": "object",
  "properties": {
    "tipo": {"type": "string", "enum": ["cita_medica", "factura", "recibo", "receta", "otro"]},
    "titulo": {"type": "string"},
    "resumen_voz": {"type": "string"},
    "fecha": {"type": ["string", "null"]},
    "hora": {"type": ["string", "null"]},
    "fecha_limite_pago": {"type": ["string", "null"]},
    "monto": {"type": ["number", "null"]},
    "moneda": {"type": ["string", "null"]},
    "lugar": {"type": ["string", "null"]},
    "institucion": {"type": ["string", "null"]},
    "profesional": {"type": ["string", "null"]},
    "recordatorios_sugeridos": {
      "type": "array",
      "items": {
        "type": "object",
        "properties": {
          "fecha_hora": {"type": "string", "description": "YYYY-MM-DDTHH:mm hora local"},
          "mensaje_voz": {"type": "string"}
        },
        "required": ["fecha_hora", "mensaje_voz"]
      }
    }
  },
  "required": ["tipo", "titulo", "resumen_voz", "recordatorios_sugeridos"]
}
```

### 6.3 chat
- `systemInstruction`: *"Eres Abue, un asistente cariñoso y paciente para adultos mayores. Responde en español simple, tratando de usted, en máximo 2-3 frases cortas, sin markdown, sin emojis, sin listas. Responde solo con información del documento; si no está, dilo con amabilidad. Hoy es {FECHA_HOY}."*
- `contents`: un turno de usuario con la imagen si está disponible, datos extraídos, historial como contexto y la pregunta actual.
- `generationConfig.thinkingConfig.thinkingLevel = "low"`. Respuesta en texto plano.

---

## 7. Modelos de datos (`data/Models.kt`)

```kotlin
data class DocumentInfo(
    val id: String,               // UUID
    val tipo: String, val titulo: String, val resumenVoz: String,
    val fecha: String?, val hora: String?, val fechaLimitePago: String?,
    val monto: Double?, val moneda: String?, val lugar: String?,
    val institucion: String?, val profesional: String?,
    val recordatoriosSugeridos: List<SuggestedReminder>,
    val imagePath: String,        // ruta local del JPEG redimensionado
    val createdAt: Long
)
data class SuggestedReminder(val fechaHora: String, val mensajeVoz: String)
data class Reminder(
    val id: String, val documentId: String?, val titulo: String,
    val mensajeVoz: String, val triggerAtMillis: Long
)
data class ChatMessage(val fromUser: Boolean, val text: String)
```
Cada modelo con `toJson(): JSONObject` y `companion fun fromJson(JSONObject)`.
`Storage` (singleton `object`, init con context): `saveDocument`, `getDocument(id)`, `listReminders()`, `saveReminder`, `deleteReminder`, `userName` (default "amigo/a", editable en Home con un toque).

---

## 8. UI / Accesibilidad (obligatorio)

- Texto base **≥ 22 sp**, títulos **≥ 30 sp**, botones **altura ≥ 72 dp**, ancho completo.
- Alto contraste: fondo claro `#FFF8F0`, primario azul `#1565C0`, acento `#2E7D32` (verde) / `#C62828` (rojo). Tema siempre claro.
- Máximo **3 acciones** por pantalla. Iconos + texto siempre (nunca solo icono).
- Todo lo importante **se dice en voz alta**. Botón "🔊" visible en resultados.
- Botón "⬅ Volver" grande arriba; también manejar `BackHandler`.
- Textos en español, tratando de "usted".

Pantallas:
1. **Home**: saludo "Hola, {nombre} 👋", botón "📸 Leer un papel", botón "⏰ Mis recordatorios", (pequeño) "Probar llamada".
2. **Analyzing**: spinner grande + "Estoy leyendo su papel…".
3. **Document**: tarjeta resumen + datos + "🎤 Preguntar" + "⏰ Avisarme".
4. **Chat**: burbujas grandes, "🎤 Hablar", campo de texto.
5. **Reminders**: lista + borrar + probar.
6. **IncomingCall** (Activity aparte).

---

## 9. Reparto de trabajo entre agentes (paralelo)

Cada agente **solo edita sus archivos**. Interfaces definidas arriba son el contrato.

| Agente | Responsabilidad | Archivos |
|---|---|---|
| **A0 · Setup** (primero, bloqueante) | Instalar JDK/SDK, generar proyecto Gradle, wrapper, Manifest con todos los permisos/componentes declarados, `Models.kt`, `Storage.kt`, stubs vacíos de todas las clases, `.gitignore`. Debe compilar. | raíz, `app/build.gradle.kts`, `AndroidManifest.xml`, `res/`, `data/` |
| **A1 · Gemini** | `GeminiClient`, `Prompts`, redimensionado/Base64 de imagen. Test manual con una imagen. | `ai/` |
| **A2 · UI** | Theme, componentes, todas las pantallas Compose, navegación en `MainActivity`, cámara (TakePicture), RecognizerIntent, permisos runtime. | `ui/`, `MainActivity.kt` |
| **A3 · Llamada** | `Speaker`, `ReminderScheduler`, `ReminderReceiver`, `BootReceiver`, `CallNotifier`, `IncomingCallActivity`, canales en `AbueApp`. | `voice/`, `reminders/`, `call/`, `AbueApp.kt` |
| **Integrador** | Une todo, compila, instala en el celular, prueba el guion de demo, arregla bugs. | todos |

---

## 10. Cronograma (hoy)

| Hora | Hito |
|---|---|
| 12:50–13:10 | A0: entorno + esqueleto que compila (`BUILD SUCCESSFUL`) |
| 13:10–14:00 | A1, A2, A3 en paralelo |
| 14:00–14:25 | Integración, instalar APK en celular, probar F1→F5 |
| 14:25–14:45 | Pulido visual, textos, manejo de errores |
| **14:45** | **Feature freeze.** Solo fixes. APK final instalado. |
| 14:45–15:00 | Ensayar demo |

**Si vamos tarde, recortar en este orden** (lo último en recortarse es lo más importante): BootReceiver → escribir en chat → historial de documentos → sugerencias de Gemini (usar solo "Probar en 1 minuto") → chat por voz. **La llamada simulada y la lectura de la foto NO se recortan.**

---

## 11. Guion de demo (2 min)

1. Problema: "Mi abuela recibe fichas y facturas que no entiende y se olvida de sus citas."
2. Foto en vivo de una ficha médica → la app la explica en voz alta.
3. Preguntar por voz: "¿A qué hora es mi cita?" → responde hablando.
4. "Avisarme" → "Probar en 1 minuto" → bloquear el celular.
5. 📞 **Suena la llamada** → contestar → la voz recuerda la cita. 🎉
6. Cierre: sin internet para la llamada, funciona con pantalla bloqueada, pensado para accesibilidad.

---

## 12. Convenciones

- Código en inglés, **textos de UI en español**.
- Sin `!!`; manejar nulls. Errores de red nunca crashean la app.
- Logs con tag `"Abue"`.
- Nunca commitear `local.properties` ni API keys.
- Antes de decir "terminado": `./gradlew assembleDebug` → `BUILD SUCCESSFUL`.
- Commits pequeños y frecuentes: `feat: ...`, `fix: ...`.
