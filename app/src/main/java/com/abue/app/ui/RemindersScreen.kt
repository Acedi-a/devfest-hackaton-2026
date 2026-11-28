package com.abue.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.data.Reminder
import com.abue.app.ui.components.BigButton
import com.abue.app.ui.components.TopBackBar
import com.abue.app.ui.theme.AbueColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RemindersScreen(
    reminders: List<Reminder>,
    onBack: () -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
    onTestCallNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TopBackBar(title = "Recordatorios", onBack = onBack)

        BigButton(
            text = "📞  Probar llamada ahora (10 s)",
            onClick = onTestCallNow,
            containerColor = AbueColors.Primary
        )

        if (reminders.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
                border = BorderStroke(2.dp, AbueColors.Border),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Todavía no tiene recordatorios guardados. Lea un papel y toque \"Avisarme\" para crear uno.",
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    color = AbueColors.TextPrimary,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(reminders, key = { it.id }) { reminder ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
                        border = BorderStroke(2.dp, AbueColors.Border),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatReadableTime(reminder.triggerAtMillis),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = AbueColors.Primary
                            )
                            Text(
                                text = reminder.titulo,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = AbueColors.TextPrimary
                            )
                            Text(
                                text = reminder.mensajeVoz,
                                fontSize = 20.sp,
                                lineHeight = 27.sp,
                                color = AbueColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { onDeleteReminder(reminder) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AbueColors.Red,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                            ) {
                                Text(
                                    text = "🗑  Borrar recordatorio",
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatReadableTime(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
    val today = LocalDate.now(zone)
    val timeText = dateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    return when (dateTime.toLocalDate()) {
        today -> "Hoy a las $timeText"
        today.plusDays(1) -> "Mañana a las $timeText"
        else -> {
            val dateText = dateTime.format(
                DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es", "BO"))
            )
            "$dateText a las $timeText"
        }
    }
}
