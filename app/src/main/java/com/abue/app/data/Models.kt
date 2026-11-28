package com.abue.app.data

import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.optNullableString(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() && it != "null" }
}

private fun JSONObject.optNullableDouble(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val value = optDouble(key, Double.NaN)
    return if (value.isNaN()) null else value
}

data class SuggestedReminder(
    val fechaHora: String,
    val mensajeVoz: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("fecha_hora", fechaHora)
        put("mensaje_voz", mensajeVoz)
    }

    companion object {
        fun fromJson(json: JSONObject): SuggestedReminder = SuggestedReminder(
            fechaHora = json.optString("fecha_hora", ""),
            mensajeVoz = json.optString("mensaje_voz", "")
        )
    }
}

data class DocumentInfo(
    val id: String,
    val tipo: String,
    val titulo: String,
    val resumenVoz: String,
    val fecha: String?,
    val hora: String?,
    val fechaLimitePago: String?,
    val monto: Double?,
    val moneda: String?,
    val lugar: String?,
    val institucion: String?,
    val profesional: String?,
    val recordatoriosSugeridos: List<SuggestedReminder>,
    val imagePath: String,
    val createdAt: Long,
    val textoCompleto: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("tipo", tipo)
        put("titulo", titulo)
        put("resumen_voz", resumenVoz)
        put("fecha", fecha ?: JSONObject.NULL)
        put("hora", hora ?: JSONObject.NULL)
        put("fecha_limite_pago", fechaLimitePago ?: JSONObject.NULL)
        put("monto", monto ?: JSONObject.NULL)
        put("moneda", moneda ?: JSONObject.NULL)
        put("lugar", lugar ?: JSONObject.NULL)
        put("institucion", institucion ?: JSONObject.NULL)
        put("profesional", profesional ?: JSONObject.NULL)
        put("texto_completo", textoCompleto ?: JSONObject.NULL)
        put(
            "recordatorios_sugeridos",
            JSONArray().apply { recordatoriosSugeridos.forEach { put(it.toJson()) } }
        )
        put("image_path", imagePath)
        put("created_at", createdAt)
    }

    fun toPromptContextJson(): JSONObject = JSONObject().apply {
        put("tipo", tipo)
        put("titulo", titulo)
        put("resumen_voz", resumenVoz)
        put("fecha", fecha ?: JSONObject.NULL)
        put("hora", hora ?: JSONObject.NULL)
        put("fecha_limite_pago", fechaLimitePago ?: JSONObject.NULL)
        put("monto", monto ?: JSONObject.NULL)
        put("moneda", moneda ?: JSONObject.NULL)
        put("lugar", lugar ?: JSONObject.NULL)
        put("institucion", institucion ?: JSONObject.NULL)
        put("profesional", profesional ?: JSONObject.NULL)
        put("texto_completo", textoCompleto ?: JSONObject.NULL)
    }

    companion object {
        fun fromJson(json: JSONObject): DocumentInfo {
            val suggestedArray = json.optJSONArray("recordatorios_sugeridos")
            val suggested = buildList {
                if (suggestedArray != null) {
                    for (i in 0 until suggestedArray.length()) {
                        val item = suggestedArray.optJSONObject(i) ?: continue
                        add(SuggestedReminder.fromJson(item))
                    }
                }
            }
            return DocumentInfo(
                id = json.optString("id", ""),
                tipo = json.optString("tipo", "otro"),
                titulo = json.optString("titulo", "Documento"),
                resumenVoz = json.optString("resumen_voz", ""),
                fecha = json.optNullableString("fecha"),
                hora = json.optNullableString("hora"),
                fechaLimitePago = json.optNullableString("fecha_limite_pago"),
                monto = json.optNullableDouble("monto"),
                moneda = json.optNullableString("moneda"),
                lugar = json.optNullableString("lugar"),
                institucion = json.optNullableString("institucion"),
                profesional = json.optNullableString("profesional"),
                recordatoriosSugeridos = suggested,
                imagePath = json.optString("image_path", ""),
                createdAt = json.optLong("created_at", System.currentTimeMillis()),
                textoCompleto = json.optNullableString("texto_completo")
            )
        }
    }
}

data class Reminder(
    val id: String,
    val documentId: String?,
    val titulo: String,
    val mensajeVoz: String,
    val triggerAtMillis: Long,
    val imagePath: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("document_id", documentId ?: JSONObject.NULL)
        put("titulo", titulo)
        put("mensaje_voz", mensajeVoz)
        put("trigger_at_millis", triggerAtMillis)
        put("image_path", imagePath ?: JSONObject.NULL)
    }

    companion object {
        fun fromJson(json: JSONObject): Reminder = Reminder(
            id = json.optString("id", ""),
            documentId = json.optNullableString("document_id"),
            titulo = json.optString("titulo", "Recordatorio"),
            mensajeVoz = json.optString("mensaje_voz", ""),
            triggerAtMillis = json.optLong("trigger_at_millis", 0L),
            imagePath = json.optNullableString("image_path")
        )
    }
}

data class ChatMessage(
    val fromUser: Boolean,
    val text: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("from_user", fromUser)
        put("text", text)
    }

    companion object {
        fun fromJson(json: JSONObject): ChatMessage = ChatMessage(
            fromUser = json.optBoolean("from_user", false),
            text = json.optString("text", "")
        )
    }
}
