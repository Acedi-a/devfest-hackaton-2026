package com.abue.app.ai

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
import java.util.UUID
import java.util.concurrent.TimeUnit

object TokenHarborClient {
    private const val TAG = "Abue"
    private const val ENDPOINT = "https://tokenharbor.ai/v1/chat/completions"
    private const val MODEL = "claude-haiku-5.5"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun analyzeImage(
        imagePath: String,
        base64Image: String
    ): Result<DocumentInfo> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.TK_HARBOR.trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Falta configurar TK_HARBOR en .env o local.properties.")
            )
        }

        runCatching {
            val analysisPrompt = buildString {
                append(Prompts.buildAnalysisPrompt())
                append("\n\nResponde ÚNICAMENTE con un objeto JSON válido (sin markdown, sin ```json, sin texto extra) con las claves exactas:\n")
                append("tipo (cita_medica|factura|recibo|receta|otro), titulo (string), resumen_voz (string), ")
                append("fecha (YYYY-MM-DD o null), hora (HH:mm o null), fecha_limite_pago (YYYY-MM-DD o null), ")
                append("monto (number o null), moneda (string o null), lugar (string o null), ")
                append("institucion (string o null), profesional (string o null), ")
                append("texto_completo (string con TODO el texto y datos visibles en el papel: paciente, doctor, especialidad, número de ficha/cuenta/recibo, dirección, teléfono, horario, notas, indicaciones, ítems, requisitos, etc., sin omitir nada), ")
                append("recordatorios_sugeridos (array de objetos {\"fecha_hora\": \"YYYY-MM-DDTHH:mm\", \"mensaje_voz\": \"string\"}).")
            }

            val contentParts = JSONArray().apply {
                put(
                    JSONObject()
                        .put("type", "text")
                        .put("text", analysisPrompt)
                )
                put(
                    JSONObject()
                        .put("type", "image_url")
                        .put(
                            "image_url",
                            JSONObject().put("url", "data:image/jpeg;base64,$base64Image")
                        )
                )
            }

            val payload = JSONObject().apply {
                put("model", MODEL)
                put("temperature", 0.2)
                put("max_tokens", 1200)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", contentParts)
                    )
                )
            }

            val rawReply = executeChatCompletion(
                apiKey = apiKey,
                payload = payload,
                errorMessage = "No pude leer el papel, intente con más luz."
            )
            val jsonText = extractJsonObject(rawReply)
            val parsed = JSONObject(jsonText)
            parsed.put("id", UUID.randomUUID().toString())
            parsed.put("image_path", imagePath)
            parsed.put("created_at", System.currentTimeMillis())
            DocumentInfo.fromJson(parsed)
        }.onFailure { err ->
            Log.e(TAG, "Error analyzing image with TokenHarbor", err)
        }
    }

    suspend fun chat(
        document: DocumentInfo,
        history: List<ChatMessage>,
        question: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.TK_HARBOR.trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Falta configurar TK_HARBOR en .env o local.properties.")
            )
        }

        runCatching {
            val systemPrompt = buildString {
                append(Prompts.buildChatSystemInstruction())
                append("\n\nInformación del documento escaneado:\n")
                append(document.toPromptContextJson().toString())
            }

            val messages = JSONArray().apply {
                put(
                    JSONObject()
                        .put("role", "system")
                        .put("content", systemPrompt)
                )
                if (document.resumenVoz.isNotBlank()) {
                    put(
                        JSONObject()
                            .put("role", "assistant")
                            .put("content", document.resumenVoz)
                    )
                }
                history.forEach { msg ->
                    put(
                        JSONObject()
                            .put("role", if (msg.fromUser) "user" else "assistant")
                            .put("content", msg.text)
                    )
                }
                put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", question)
                )
            }

            val payload = JSONObject().apply {
                put("model", MODEL)
                put("temperature", 0.4)
                put("max_tokens", 220)
                put("messages", messages)
            }

            executeChatCompletion(
                apiKey = apiKey,
                payload = payload,
                errorMessage = "Disculpe, no pude responder ahora. Intente de nuevo."
            )
        }.onFailure { err ->
            Log.e(TAG, "Error in TokenHarbor chat", err)
        }
    }

    private fun executeChatCompletion(
        apiKey: String,
        payload: JSONObject,
        errorMessage: String
    ): String {
        val request = Request.Builder()
            .url(ENDPOINT)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                Log.e(TAG, "TokenHarbor HTTP ${response.code}: $rawBody")
                throw IllegalStateException(errorMessage)
            }

            val root = JSONObject(rawBody)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
                .orEmpty()

            if (content.isBlank()) {
                throw IllegalStateException("No obtuve respuesta, intente preguntar otra vez.")
            }
            return content
        }
    }

    private fun extractJsonObject(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return cleaned.substring(start, end + 1)
        }
        return cleaned
    }
}
