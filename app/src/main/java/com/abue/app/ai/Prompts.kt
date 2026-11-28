package com.abue.app.ai

import org.json.JSONArray
import org.json.JSONObject
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object Prompts {

    private val spanishLocale = Locale("es", "BO")

    fun buildAnalysisPrompt(): String {
        val now = ZonedDateTime.now()
        val fechaHoy = now.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val diaSemana = now.dayOfWeek.getDisplayName(TextStyle.FULL, spanishLocale)
        val horaActual = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val tz = now.zone.id

        return """
            Eres un asistente que ayuda a adultos mayores de Bolivia/Latinoamérica a entender documentos.
            Hoy es $fechaHoy ($diaSemana), hora actual $horaActual. Zona horaria del usuario: $tz.
            Analiza la foto (ficha médica, factura de servicios, recibo, receta, citación, etc.) y extrae los datos.
            Reglas:
            - "resumen_voz": 1-3 frases MUY simples, tratando de "usted", pensadas para escucharse en voz alta.
              Di montos con moneda en palabras naturales ("ochenta y cinco bolivianos") y fechas como "el martes 10 de diciembre".
            - Si un dato no aparece, usa null. No inventes.
            - Fechas en formato YYYY-MM-DD, horas en HH:mm (24 h).
            - "recordatorios_sugeridos": para citas -> 1 día antes a las 19:00 y 1 hora antes; para pagos -> 3 días antes y el día límite a las 09:00.
              Solo fechas futuras. "mensaje_voz" debe ser una frase completa para decir por teléfono,
              p.ej. "Le recuerdo que mañana a las 3 de la tarde tiene cita con el cardiólogo en el Hospital Obrero."
        """.trimIndent()
    }

    fun buildAnalysisSchema(): JSONObject = JSONObject().apply {
        put("type", "object")
        put(
            "properties",
            JSONObject().apply {
                put(
                    "tipo",
                    JSONObject().apply {
                        put("type", "string")
                        put(
                            "enum",
                            JSONArray(listOf("cita_medica", "factura", "recibo", "receta", "otro"))
                        )
                    }
                )
                put("titulo", JSONObject().put("type", "string"))
                put("resumen_voz", JSONObject().put("type", "string"))
                put("fecha", nullableType("string"))
                put("hora", nullableType("string"))
                put("fecha_limite_pago", nullableType("string"))
                put("monto", nullableType("number"))
                put("moneda", nullableType("string"))
                put("lugar", nullableType("string"))
                put("institucion", nullableType("string"))
                put("profesional", nullableType("string"))
                put(
                    "recordatorios_sugeridos",
                    JSONObject().apply {
                        put("type", "array")
                        put(
                            "items",
                            JSONObject().apply {
                                put("type", "object")
                                put(
                                    "properties",
                                    JSONObject().apply {
                                        put(
                                            "fecha_hora",
                                            JSONObject()
                                                .put("type", "string")
                                                .put("description", "YYYY-MM-DDTHH:mm hora local")
                                        )
                                        put(
                                            "mensaje_voz",
                                            JSONObject().put("type", "string")
                                        )
                                    }
                                )
                                put(
                                    "required",
                                    JSONArray(listOf("fecha_hora", "mensaje_voz"))
                                )
                            }
                        )
                    }
                )
            }
        )
        put(
            "required",
            JSONArray(listOf("tipo", "titulo", "resumen_voz", "recordatorios_sugeridos"))
        )
    }

    private fun nullableType(type: String): JSONObject =
        JSONObject().put("type", JSONArray().put(type).put("null"))

    fun buildChatSystemInstruction(): String {
        val fechaHoy = ZonedDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        return "Eres Abue, un asistente cariñoso y paciente para adultos mayores. " +
            "Responde en español simple, tratando de usted, en máximo 2-3 frases cortas, " +
            "sin markdown, sin emojis, sin listas. Responde solo con información del documento; " +
            "si no está, dilo con amabilidad. Hoy es $fechaHoy."
    }
}
