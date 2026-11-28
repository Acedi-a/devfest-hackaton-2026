package com.abue.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.data.DocumentInfo
import com.abue.app.data.SuggestedReminder
import com.abue.app.ui.components.BigButton
import com.abue.app.ui.components.TopBackBar
import com.abue.app.ui.theme.AbueColors
import com.abue.app.voice.Speaker

@Composable
fun DocumentScreen(
    document: DocumentInfo,
    onBack: () -> Unit,
    onAskVoice: () -> Unit,
    onSaveSuggestedReminders: (List<SuggestedReminder>) -> Unit,
    onScheduleQuickTest: (delaySeconds: Int, message: String) -> Unit
) {
    var showReminderModal by remember { mutableStateOf(false) }

    LaunchedEffect(document.id) {
        Speaker.speak(document.resumenVoz)
    }

    DisposableEffect(document.id) {
        onDispose {
            Speaker.stop()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopBackBar(title = "Su papel", onBack = onBack)

        Card(
            colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
            border = BorderStroke(2.dp, AbueColors.Primary),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = document.titulo,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = AbueColors.Primary
                )
                Text(
                    text = document.resumenVoz,
                    fontSize = 23.sp,
                    lineHeight = 31.sp,
                    color = AbueColors.TextPrimary
                )

                document.fecha?.let { InfoRow("📅 Fecha", it) }
                document.hora?.let { InfoRow("🕐 Hora", it) }
                document.fechaLimitePago?.let { InfoRow("📆 Pagar antes de", it) }
                document.monto?.let { amount ->
                    val amountText = if (amount % 1.0 == 0.0) {
                        amount.toInt().toString()
                    } else {
                        amount.toString()
                    }
                    val currency = document.moneda.orEmpty()
                    InfoRow("💰 Monto", "$amountText $currency".trim())
                }
                document.lugar?.let { InfoRow("📍 Lugar", it) }
                document.institucion?.let { InfoRow("🏥 Institución", it) }
                document.profesional?.let { InfoRow("👨‍⚕️ Profesional", it) }
            }
        }

        BigButton(
            text = "🔊  Escuchar otra vez",
            onClick = { Speaker.speak(document.resumenVoz) },
            containerColor = AbueColors.Primary
        )

        BigButton(
            text = "🎤  Preguntar sobre este papel",
            onClick = onAskVoice,
            containerColor = Color(0xFF00695C)
        )

        BigButton(
            text = "⏰  Avisarme",
            onClick = { showReminderModal = true },
            containerColor = AbueColors.Green
        )

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showReminderModal) {
        ReminderPickerDialog(
            document = document,
            onDismiss = { showReminderModal = false },
            onConfirmSuggested = { selected ->
                onSaveSuggestedReminders(selected)
                showReminderModal = false
            },
            onQuickDemo = { seconds ->
                val message = document.recordatoriosSugeridos.firstOrNull()?.mensajeVoz
                    ?.takeIf { it.isNotBlank() }
                    ?: "Le recuerdo sobre ${document.titulo}. ${document.resumenVoz}"
                onScheduleQuickTest(seconds, message)
                showReminderModal = false
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AbueColors.TextSecondary
        )
        Text(
            text = value,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = AbueColors.TextPrimary
        )
    }
}

@Composable
private fun ReminderPickerDialog(
    document: DocumentInfo,
    onDismiss: () -> Unit,
    onConfirmSuggested: (List<SuggestedReminder>) -> Unit,
    onQuickDemo: (Int) -> Unit
) {
    val suggestions = document.recordatoriosSugeridos
    val checkedStates = remember(document.id) {
        mutableStateListOf<Boolean>().apply {
            repeat(suggestions.size) { add(true) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "¿Cuándo le llamamos?",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onQuickDemo(15) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AbueColors.Primary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⚡ Probar llamada en 15 seg",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                Button(
                    onClick = { onQuickDemo(60) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AbueColors.Green,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⏰ Probar en 1 minuto",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                if (suggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Recordatorios del papel:",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = AbueColors.TextPrimary
                    )
                    suggestions.forEachIndexed { index, item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    checkedStates[index] = !checkedStates[index]
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = checkedStates[index],
                                onCheckedChange = { checkedStates[index] = it }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = item.fechaHora.replace("T", " "),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.mensajeVoz,
                                    fontSize = 18.sp,
                                    color = AbueColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (suggestions.isNotEmpty()) {
                Button(
                    onClick = {
                        val selected = suggestions.filterIndexed { index, _ ->
                            checkedStates.getOrElse(index) { false }
                        }
                        onConfirmSuggested(selected)
                    }
                ) {
                    Text("Guardar elegidos", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", fontSize = 20.sp)
            }
        }
    )
}
