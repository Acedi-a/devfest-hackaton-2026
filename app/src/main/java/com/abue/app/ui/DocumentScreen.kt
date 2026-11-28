package com.abue.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.R
import com.abue.app.data.DocumentInfo
import com.abue.app.data.SuggestedReminder
import com.abue.app.ui.components.BigButton
import com.abue.app.ui.components.CategoryPill
import com.abue.app.ui.components.TopBackBar
import com.abue.app.ui.theme.AbueColors
import com.abue.app.voice.Speaker
import java.io.File

@Composable
fun DocumentScreen(
    document: DocumentInfo,
    onBack: () -> Unit,
    onAskVoice: () -> Unit,
    onSaveSuggestedReminders: (List<SuggestedReminder>) -> Unit,
    onScheduleQuickTest: (delaySeconds: Int, message: String) -> Unit
) {
    var showReminderModal by remember { mutableStateOf(false) }

    val previewBitmap = remember(document.imagePath) {
        runCatching {
            val file = File(document.imagePath)
            if (file.exists() && file.length() > 0L) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else {
                null
            }
        }.getOrNull()
    }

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

        if (previewBitmap != null) {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, AbueColors.Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "Foto del documento",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                )
            }
        }

        // Voice Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
            border = BorderStroke(2.dp, AbueColors.Primary),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CategoryPill(tipo = document.tipo)

                Text(
                    text = document.titulo,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = AbueColors.PrimaryDark
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AbueColors.SurfaceSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight()
                            .background(AbueColors.Primary)
                    )
                    Text(
                        text = document.resumenVoz,
                        fontSize = 23.sp,
                        lineHeight = 32.sp,
                        color = AbueColors.TextPrimary,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                BigButton(
                    text = "Escuchar otra vez",
                    iconRes = R.drawable.ic_speaker_wave,
                    onClick = { Speaker.speak(document.resumenVoz) },
                    containerColor = AbueColors.Primary
                )
            }
        }

        val detailRows = buildList {
            document.fecha?.let { add("Fecha" to it) }
            document.hora?.let { add("Hora" to it) }
            document.fechaLimitePago?.let { add("Pagar antes de" to it) }
            document.monto?.let { amount ->
                val amountText = if (amount % 1.0 == 0.0) {
                    amount.toInt().toString()
                } else {
                    amount.toString()
                }
                val currency = document.moneda.orEmpty()
                add("Monto" to "$amountText $currency".trim())
            }
            document.lugar?.let { add("Lugar" to it) }
            document.institucion?.let { add("Institución" to it) }
            document.profesional?.let { add("Profesional" to it) }
        }

        if (detailRows.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
                border = BorderStroke(1.5.dp, AbueColors.Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Datos clave",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AbueColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    detailRows.forEachIndexed { index, (label, value) ->
                        InfoRow(
                            label = label,
                            value = value,
                            highlight = label == "Monto" || label == "Pagar antes de"
                        )
                        if (index < detailRows.lastIndex) {
                            HorizontalDivider(
                                color = AbueColors.Border,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        BigButton(
            text = "Preguntar sobre este papel",
            iconRes = R.drawable.ic_mic_voice,
            onClick = onAskVoice,
            containerColor = AbueColors.Teal
        )

        BigButton(
            text = "Avisarme con llamada",
            iconRes = R.drawable.ic_alarm_clock,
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
private fun InfoRow(label: String, value: String, highlight: Boolean = false) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = AbueColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = if (highlight) 26.sp else 23.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) AbueColors.PrimaryDark else AbueColors.TextPrimary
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
        containerColor = AbueColors.Surface,
        title = {
            Text(
                text = "¿Cuándo le llamamos?",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = AbueColors.TextPrimary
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
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                ) {
                    Text(
                        text = "Probar llamada en 15 seg",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Button(
                    onClick = { onQuickDemo(60) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AbueColors.Green,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                ) {
                    Text(
                        text = "Probar en 1 minuto",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (suggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Recordatorios del papel:",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AbueColors.TextPrimary
                    )
                    suggestions.forEachIndexed { index, item ->
                        Surface(
                            color = AbueColors.SurfaceSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AbueColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    checkedStates[index] = !checkedStates[index]
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Checkbox(
                                    checked = checkedStates[index],
                                    onCheckedChange = { checkedStates[index] = it }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = item.fechaHora.replace("T", " "),
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AbueColors.PrimaryDark
                                    )
                                    Text(
                                        text = item.mensajeVoz,
                                        fontSize = 18.sp,
                                        lineHeight = 23.sp,
                                        color = AbueColors.TextSecondary
                                    )
                                }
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
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AbueColors.Primary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Guardar elegidos",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", fontSize = 20.sp, color = AbueColors.PrimaryDark)
            }
        }
    )
}
