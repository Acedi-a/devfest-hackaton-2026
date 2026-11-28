package com.abue.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.R
import com.abue.app.data.Reminder
import com.abue.app.ui.components.ActionCardButton
import com.abue.app.ui.components.TopBackBar
import com.abue.app.ui.theme.AbueColors
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RemindersScreen(
    reminders: List<Reminder>,
    onBack: () -> Unit,
    onOpenDocument: (Reminder) -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
    onTestCallNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopBackBar(title = "Recordatorios", onBack = onBack)

        ActionCardButton(
            title = "Probar llamada ahora (10 s)",
            subtitle = "Toque aquí y bloquee la pantalla para probar",
            iconRes = R.drawable.ic_phone_call,
            onClick = onTestCallNow,
            containerColor = AbueColors.Primary,
            contentColor = Color.White
        )

        if (reminders.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
                border = BorderStroke(1.5.dp, AbueColors.Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(AbueColors.SurfaceSoft)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_alarm_clock),
                            contentDescription = null,
                            tint = AbueColors.Primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        text = "Sin recordatorios todavía",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = AbueColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Lea un papel y toque \"Avisarme con llamada\" para crear un recordatorio automático.",
                        fontSize = 20.sp,
                        lineHeight = 27.sp,
                        color = AbueColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(reminders, key = { it.id }) { reminder ->
                    ReminderCard(
                        reminder = reminder,
                        onOpenDocument = { onOpenDocument(reminder) },
                        onDelete = { onDeleteReminder(reminder) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderCard(
    reminder: Reminder,
    onOpenDocument: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbnail = remember(reminder.imagePath) {
        val path = reminder.imagePath
        if (path.isNullOrBlank()) {
            null
        } else {
            runCatching {
                val file = File(path)
                if (file.exists() && file.length() > 0L) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
        border = BorderStroke(1.5.dp, AbueColors.Border),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail,
                    contentDescription = "Foto del documento guardado",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            Surface(
                color = AbueColors.SurfaceSoft,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = formatReadableTime(reminder.triggerAtMillis),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = AbueColors.PrimaryDark,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Text(
                text = reminder.titulo,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                color = AbueColors.TextPrimary
            )

            Surface(
                color = AbueColors.Background,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "\"${reminder.mensajeVoz}\"",
                    fontSize = 19.sp,
                    lineHeight = 26.sp,
                    color = AbueColors.TextSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            if (!reminder.documentId.isNullOrBlank()) {
                Button(
                    onClick = onOpenDocument,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AbueColors.Primary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                ) {
                    Text(
                        text = "Ver papel y preguntar",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            OutlinedButton(
                onClick = onDelete,
                border = BorderStroke(2.dp, AbueColors.Red),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AbueColors.RedSoft,
                    contentColor = AbueColors.Red
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
            ) {
                Text(
                    text = "Borrar recordatorio",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = AbueColors.Red
                )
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
