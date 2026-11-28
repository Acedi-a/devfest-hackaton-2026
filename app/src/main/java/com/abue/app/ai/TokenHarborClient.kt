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
                    throw IllegalStateException("Disculpe, no pude responder ahora. Intente de nuevo.")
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
                content
            }
        }.onFailure { err ->
            Log.e(TAG, "Error in TokenHarbor chat", err)
        }
    }
}
