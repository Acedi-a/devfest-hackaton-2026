package com.abue.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AbueColors {
    val Background = Color(0xFFFFF8F0)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceSoft = Color(0xFFEAF2FC)
    val Primary = Color(0xFF1565C0)
    val Green = Color(0xFF2E7D32)
    val Red = Color(0xFFC62828)
    val WarningBg = Color(0xFFFFF3CD)
    val WarningText = Color(0xFF5D4000)
    val TextPrimary = Color(0xFF1A1A1A)
    val TextSecondary = Color(0xFF424242)
    val Border = Color(0xFFD0D7DE)
}

private val AbueColorScheme = lightColorScheme(
    primary = AbueColors.Primary,
    onPrimary = Color.White,
    secondary = AbueColors.Green,
    onSecondary = Color.White,
    error = AbueColors.Red,
    onError = Color.White,
    background = AbueColors.Background,
    onBackground = AbueColors.TextPrimary,
    surface = AbueColors.Surface,
    onSurface = AbueColors.TextPrimary
)

private val AbueTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        color = AbueColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        color = AbueColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        color = AbueColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 22.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Normal,
        color = AbueColors.TextPrimary
    ),
    labelLarge = TextStyle(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold
    )
)

@Composable
fun AbueTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AbueColorScheme,
        typography = AbueTypography,
        content = content
    )
}
