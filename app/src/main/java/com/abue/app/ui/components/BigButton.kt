package com.abue.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abue.app.ui.theme.AbueColors

@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AbueColors.Primary,
    contentColor: Color = Color.White,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true
) {
    val resolvedContentColor = if (enabled) contentColor else Color(0xFF37474F)

    Button(
        onClick = onClick,
        enabled = enabled,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 1.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = Color(0xFFCFD8DC),
            disabledContentColor = Color(0xFF37474F)
        ),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = resolvedContentColor,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = text,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = resolvedContentColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ActionCardButton(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AbueColors.Primary,
    contentColor: Color = Color.White,
    iconBadgeColor: Color = Color(0x2BFFFFFF),
    iconTint: Color = contentColor,
    borderColor: Color? = null,
    countBadge: Int? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 5.dp,
        border = borderColor?.let { BorderStroke(2.dp, it) },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(iconBadgeColor)
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 23.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Spacer(modifier = Modifier.heightIn(min = 2.dp))
                Text(
                    text = subtitle,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    color = contentColor.copy(alpha = 0.88f)
                )
            }

            if (countBadge != null && countBadge > 0) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.padding(end = 10.dp)
                ) {
                    Text(
                        text = countBadge.toString(),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = containerColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "›",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun TopBackBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, AbueColors.Primary),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = AbueColors.Surface,
                contentColor = AbueColors.Primary
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier.heightIn(min = 58.dp)
        ) {
            Text(
                text = "← Volver",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = AbueColors.Primary
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = AbueColors.TextPrimary
        )
    }
}

@Composable
fun CategoryPill(tipo: String, modifier: Modifier = Modifier) {
    val (label, bgColor, textColor) = when (tipo) {
        "cita_medica" -> Triple("Cita médica", AbueColors.SurfaceSoft, AbueColors.PrimaryDark)
        "factura" -> Triple("Factura de pago", AbueColors.WarningBg, AbueColors.WarningText)
        "recibo" -> Triple("Recibo", AbueColors.GreenSoft, AbueColors.Green)
        "receta" -> Triple("Receta médica", Color(0xFFE0F2F1), AbueColors.Teal)
        else -> Triple("Documento", AbueColors.SurfaceSoft, AbueColors.TextPrimary)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}
