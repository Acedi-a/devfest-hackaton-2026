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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.R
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

        Surface(
            color = AbueColors.SurfaceSoft,
            border = BorderStroke(1.dp, AbueColors.Border),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = document.titulo,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AbueColors.PrimaryDark,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
                        border = BorderStroke(1.5.dp, AbueColors.Border),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Pregúnteme con su voz o toque una pregunta rápida:",
                                fontSize = 21.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AbueColors.TextPrimary
                            )
                            QuickQuestionChip(
                                text = "¿Cuánto tengo que pagar?",
                                enabled = !isSending,
                                onClick = { onSendQuestion("¿Cuánto tengo que pagar?") }
                            )
                            QuickQuestionChip(
                                text = "¿Qué día y hora es?",
                                enabled = !isSending,
                                onClick = { onSendQuestion("¿Qué día y hora es?") }
                            )
                        }
                    }
                }
            }

            items(messages) { msg ->
                val bubbleShape = if (msg.fromUser) {
                    RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
                } else {
                    RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.fromUser) AbueColors.Primary else AbueColors.Surface,
                        border = if (msg.fromUser) null else BorderStroke(1.5.dp, AbueColors.Border),
                        shadowElevation = 2.dp,
                        shape = bubbleShape,
                        modifier = Modifier
                            .fillMaxWidth(0.90f)
                            .clickable(enabled = !msg.fromUser) {
                                Speaker.speak(msg.text)
                            }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (msg.fromUser) "Usted" else "Abue",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (msg.fromUser) Color(0xFFBBDEFB) else AbueColors.PrimaryDark
                                )
                                if (!msg.fromUser) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_speaker_wave),
                                        contentDescription = "Escuchar",
                                        tint = AbueColors.Primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Tocar para oír",
                                        fontSize = 16.sp,
                                        color = AbueColors.Primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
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
                    Surface(
                        color = AbueColors.Surface,
                        border = BorderStroke(1.5.dp, AbueColors.Border),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = AbueColors.Primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Abue está pensando…",
                                fontSize = 21.sp,
                                color = AbueColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = AbueColors.Surface),
            border = BorderStroke(1.5.dp, AbueColors.Border),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BigButton(
                    text = "Hablar para preguntar",
                    iconRes = R.drawable.ic_mic_voice,
                    onClick = onVoiceAsk,
                    enabled = !isSending,
                    containerColor = AbueColors.Primary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = typedText,
                        onValueChange = { typedText = it },
                        placeholder = { Text("O escriba aquí…", fontSize = 20.sp) },
                        textStyle = TextStyle(fontSize = 22.sp),
                        shape = RoundedCornerShape(16.dp),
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
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFCFD8DC),
                            disabledContentColor = Color(0xFF37474F)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.heightIn(min = 60.dp)
                    ) {
                        Text(
                            text = "Enviar",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (typedText.isNotBlank() && !isSending) Color.White else Color(0xFF37474F)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickQuestionChip(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, AbueColors.Primary),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = AbueColors.SurfaceSoft,
            contentColor = AbueColors.PrimaryDark
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) AbueColors.PrimaryDark else Color(0xFF607D8B)
        )
    }
}
