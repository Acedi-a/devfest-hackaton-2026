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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.data.ChatMessage
import com.abue.app.data.DocumentInfo
import com.abue.app.ui.components.BigButton
import com.abue.app.ui.components.TopBackBar
import com.abue.app.ui.theme.AbueColors
import com.abue.app.voice.Speaker

@Composable
fun ChatScreen(
    document: DocumentInfo,
    messages: List<ChatMessage>,
    isSending: Boolean,
    onBack: () -> Unit,
    onVoiceAsk: () -> Unit,
    onSendQuestion: (String) -> Unit
) {
    var typedText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
            val last = messages.last()
            if (!last.fromUser) {
                Speaker.speak(last.text)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { Speaker.stop() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        TopBackBar(title = "Preguntar", onBack = onBack)

        Text(
            text = document.titulo,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = AbueColors.Primary,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        color = AbueColors.SurfaceSoft,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Toque el botón azul y pregunte lo que necesite, por ejemplo: \"¿Cuánto tengo que pagar?\" o \"¿A qué hora es?\".",
                            fontSize = 22.sp,
                            lineHeight = 30.sp,
                            color = AbueColors.TextPrimary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            }

            items(messages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.fromUser) AbueColors.Primary else AbueColors.Surface,
                        border = if (msg.fromUser) null else BorderStroke(2.dp, AbueColors.Border),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .clickable(enabled = !msg.fromUser) {
                                Speaker.speak(msg.text)
                            }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (msg.fromUser) "Usted" else "Abue 🔊",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (msg.fromUser) Color(0xFFBBDEFB) else AbueColors.Primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = msg.text,
                                fontSize = 22.sp,
                                lineHeight = 30.sp,
                                color = if (msg.fromUser) Color.White else AbueColors.TextPrimary
                            )
                        }
                    }
                }
            }

            if (isSending) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(color = AbueColors.Primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Pensando respuesta…",
                            fontSize = 22.sp,
                            color = AbueColors.TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        BigButton(
            text = "🎤  Hablar para preguntar",
            onClick = onVoiceAsk,
            enabled = !isSending,
            containerColor = AbueColors.Primary
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = typedText,
                onValueChange = { typedText = it },
                placeholder = { Text("O escriba aquí…", fontSize = 20.sp) },
                textStyle = TextStyle(fontSize = 22.sp),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = {
                    val q = typedText.trim()
                    if (q.isNotEmpty() && !isSending) {
                        typedText = ""
                        onSendQuestion(q)
                    }
                },
                enabled = typedText.isNotBlank() && !isSending,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AbueColors.Green,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.heightIn(min = 60.dp)
            ) {
                Text("Enviar", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
