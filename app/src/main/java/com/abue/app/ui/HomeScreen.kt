package com.abue.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.R
import com.abue.app.ui.components.ActionCardButton
import com.abue.app.ui.theme.AbueColors

@Composable
fun HomeScreen(
    userName: String,
    remindersCount: Int,
    missingNotifications: Boolean,
    missingFullScreenIntent: Boolean,
    missingExactAlarms: Boolean,
    onUpdateUserName: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onOpenReminders: () -> Unit,
    onTestCall: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    var showNameDialog by remember { mutableStateOf(false) }
    var nameInput by remember(userName) { mutableStateOf(userName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Branded Hero Card
        Card(
            colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
            border = BorderStroke(1.5.dp, AbueColors.Border),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hero_abue),
                        contentDescription = "Abue asistente",
                        modifier = Modifier.size(76.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hola, $userName",
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = AbueColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "¿En qué le ayudo hoy?",
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            color = AbueColors.TextSecondary
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        nameInput = userName
                        showNameDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, AbueColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AbueColors.SurfaceSoft,
                        contentColor = AbueColors.PrimaryDark
                    )
                ) {
                    Text(
                        text = "Cambiar mi nombre",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AbueColors.PrimaryDark
                    )
                }
            }
        }

        if (missingNotifications || missingFullScreenIntent || missingExactAlarms) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AbueColors.WarningBg),
                border = BorderStroke(2.dp, AbueColors.WarningBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Falta un permiso importante",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AbueColors.WarningText
                    )
                    Text(
                        text = "Active notificaciones y pantalla completa para que la llamada suene incluso con el teléfono bloqueado.",
                        fontSize = 19.sp,
                        lineHeight = 25.sp,
                        color = AbueColors.WarningText
                    )
                    Button(
                        onClick = onRequestPermissions,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AbueColors.Primary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Activar permisos ahora",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        ActionCardButton(
            title = "Leer un papel",
            subtitle = "Tome una foto de su receta, factura o ficha",
            iconRes = R.drawable.ic_camera_scan,
            onClick = onTakePhoto,
            containerColor = AbueColors.Primary,
            contentColor = Color.White
        )

        ActionCardButton(
            title = "Mis recordatorios",
            subtitle = if (remindersCount == 0) {
                "Vea o cree avisos por llamada"
            } else {
                "Tiene $remindersCount aviso${if (remindersCount == 1) "" else "s"} programado${if (remindersCount == 1) "" else "s"}"
            },
            iconRes = R.drawable.ic_alarm_clock,
            onClick = onOpenReminders,
            containerColor = AbueColors.Green,
            contentColor = Color.White,
            countBadge = remindersCount
        )

        ActionCardButton(
            title = "Probar llamada (15 s)",
            subtitle = "Escuche cómo le avisará Abue por teléfono",
            iconRes = R.drawable.ic_phone_call,
            onClick = onTestCall,
            containerColor = AbueColors.Surface,
            contentColor = AbueColors.TextPrimary,
            iconBadgeColor = AbueColors.SurfaceSoft,
            iconTint = AbueColors.Primary,
            borderColor = AbueColors.Border
        )

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = AbueColors.Surface,
            title = {
                Text(
                    text = "¿Cómo se llama usted?",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = AbueColors.TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 22.sp),
                    label = { Text("Su nombre", fontSize = 20.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateUserName(nameInput)
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AbueColors.Primary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Guardar",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancelar", fontSize = 20.sp, color = AbueColors.PrimaryDark)
                }
            }
        )
    }
}
