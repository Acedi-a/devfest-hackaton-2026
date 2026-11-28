package com.abue.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.abue.app.BuildConfig
import com.abue.app.data.ChatMessage
import com.abue.app.data.DocumentInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

object GeminiClient {
    private const val TAG = "Abue"
    private const val ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"
    private const val MAX_IMAGE_DIM = 1280
    private const val JPEG_QUALITY = 85

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun prepareImage(context: Context, sourceUri: Uri): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawBitmap = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                } ?: error("No se pudo abrir la foto.")

                val maxSide = max(rawBitmap.width, rawBitmap.height)
                val scaledBitmap = if (maxSide > MAX_IMAGE_DIM) {
                    val scale = MAX_IMAGE_DIM.toFloat() / maxSide.toFloat()
                    val targetW = (rawBitmap.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (rawBitmap.height * scale).roundToInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true).also {
                        if (it !== rawBitmap) rawBitmap.recycle()
                    }
                } else {
                    rawBitmap
                }

                val baos = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
                scaledBitmap.recycle()
                val jpegBytes = baos.toByteArray()

                val imagesDir = File(context.filesDir, "images").apply { mkdirs() }
                val savedFile = File(imagesDir, "${UUID.randomUUID()}.jpg")
                FileOutputStream(savedFile).use { out ->
                    out.write(jpegBytes)
                }

                val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
                savedFile.absolutePath to base64
            }.onFailure { err ->
                Log.e(TAG, "Error preparing image", err)
            }
        }

    suspend fun analyzeImage(
        imagePath: String,
        base64Image: String
    ): Result<DocumentInfo> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Falta configurar GEMINI_API_KEY en .env o local.properties.")
            )
        }

        runCatching {
            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put(
                                "parts",
                                JSONArray().apply {
                                    put(
                                        JSONObject().put(
                                            "inlineData",
                                            JSONObject()
                                                .put("mimeType", "image/jpeg")
                                                .put("data", base64Image)
                                        )
                                    )
                                    put(JSONObject().put("text", Prompts.buildAnalysisPrompt()))
                                }
                            )
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put(
                            "responseFormat",
                            JSONObject().put(
                                "text",
                                JSONObject()
                                    .put("mimeType", "APPLICATION_JSON")
                                    .put("schema", Prompts.buildAnalysisSchema())
                            )
                        )
                        put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
                    }
                )
            }

            val responseText = executeGenerateContent(apiKey, payload)
            val parsed = JSONObject(responseText)
            parsed.put("id", UUID.randomUUID().toString())
            parsed.put("image_path", imagePath)
            parsed.put("created_at", System.currentTimeMillis())
            DocumentInfo.fromJson(parsed)
        }.onFailure { err ->
            Log.e(TAG, "Error analyzing image", err)
        }
    }

    suspend fun chat(
        document: DocumentInfo,
        history: List<ChatMessage>,
        question: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Falta configurar GEMINI_API_KEY en .env o local.properties.")
            )
        }

        runCatching {
            val parts = JSONArray().apply {
                val imageFile = File(document.imagePath)
                if (imageFile.exists() && imageFile.length() > 0) {
                    val base64 = Base64.encodeToString(imageFile.readBytes(), Base64.NO_WRAP)
                    put(
                        JSONObject().put(
                            "inlineData",
                            JSONObject()
                                .put("mimeType", "image/jpeg")
                                .put("data", base64)
                        )
                    )
                }
                put(
                    JSONObject().put(
                        "text",
                        "Datos extraídos: ${document.toPromptContextJson()}"
                    )
                )
                if (history.isNotEmpty()) {
                    val transcript = JSONArray()
                    for (message in history) {
                        transcript.put(
                            JSONObject()
                                .put("role", if (message.fromUser) "user" else "assistant")
                                .put("text", message.text)
                        )
                    }
                    put(JSONObject().put("text", "Historial de la conversación: $transcript"))
                }
                put(JSONObject().put("text", "Pregunta actual: $question"))
            }

            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put("text", Prompts.buildChatSystemInstruction())
                        )
                    )
                )
                put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
                put(
                    "generationConfig",
                    JSONObject().put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
                )
            }

            executeGenerateContent(apiKey, payload).trim()
        }.onFailure { err ->
            Log.e(TAG, "Error in Gemini chat", err)
        }
    }

    private fun executeGenerateContent(apiKey: String, payload: JSONObject): String {
        val request = Request.Builder()
            .url(ENDPOINT)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.e(TAG, "Gemini HTTP ${response.code}")
                    val message = if (BuildConfig.DEBUG) {
                        val detail = runCatching {
                            JSONObject(rawBody).optJSONObject("error")?.optString("message")
                        }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
                            ?.replace(apiKey, "[clave oculta]")?.take(500)
                        "Gemini HTTP ${response.code}: ${detail ?: "El servidor no envió detalles."}"
                    } else {
                        "No pude leer el papel, intente con más luz."
                    }
                    throw IllegalStateException(message)
                }

                val root = JSONObject(rawBody)
                val candidates = root.optJSONArray("candidates")
                val firstCandidate = candidates?.optJSONObject(0)
                val content = firstCandidate?.optJSONObject("content")
                val text = buildString {
                    val parts = content?.optJSONArray("parts") ?: return@buildString
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        if (!part.optBoolean("thought")) append(part.optString("text"))
                    }
                }
                if (text.isBlank()) {
                    throw IllegalStateException("No pude entender el papel, intente otra foto.")
                }
                return text
            }
        } catch (err: IOException) {
            throw IOException(
                "No pude conectarme a Gemini. Pruebe con otra red Wi-Fi o revise los datos móviles.",
                err
            )
        }
    }
}
