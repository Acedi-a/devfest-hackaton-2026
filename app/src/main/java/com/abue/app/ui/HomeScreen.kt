package com.abue.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.ui.components.BigButton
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
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    nameInput = userName
                    showNameDialog = true
                }
        ) {
            Text(
                text = "Hola, $userName 👋",
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                color = AbueColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Toque aquí si desea cambiar su nombre",
                fontSize = 18.sp,
                color = AbueColors.TextSecondary
            )
        }

        if (missingNotifications || missingFullScreenIntent || missingExactAlarms) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AbueColors.WarningBg),
                border = BorderStroke(2.dp, Color(0xFFE6A700)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "⚠️ Falta un permiso para que suene la llamada",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AbueColors.WarningText
                    )
                    Text(
                        text = "Permita notificaciones y pantalla completa para que Abue pueda llamarle incluso con la pantalla apagada.",
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        color = AbueColors.WarningText
                    )
                    Button(
                        onClick = onRequestPermissions,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AbueColors.Primary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Activar permisos",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }

        BigButton(
            text = "📸  Leer un papel",
            onClick = onTakePhoto,
            containerColor = AbueColors.Primary
        )

        val remindersLabel = if (remindersCount > 0) {
            "⏰  Mis recordatorios ($remindersCount)"
        } else {
            "⏰  Mis recordatorios"
        }
        BigButton(
            text = remindersLabel,
            onClick = onOpenReminders,
            containerColor = AbueColors.Green
        )

        BigButton(
            text = "📞  Probar llamada (15 s)",
            onClick = onTestCall,
            containerColor = Color(0xFF37474F)
        )

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = {
                Text(
                    text = "¿Cómo se llama usted?",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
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
                    }
                ) {
                    Text("Guardar", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancelar", fontSize = 20.sp)
                }
            }
        )
    }
}
