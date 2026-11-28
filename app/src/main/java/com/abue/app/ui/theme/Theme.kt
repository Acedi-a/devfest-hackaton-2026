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
    val SurfaceSoft = Color(0xFFEDF4FC)
    val Primary = Color(0xFF1565C0)
    val PrimaryDark = Color(0xFF0D47A1)
    val Green = Color(0xFF2E7D32)
    val GreenSoft = Color(0xFFE8F5E9)
    val Red = Color(0xFFC62828)
    val RedSoft = Color(0xFFFFEBEE)
    val Teal = Color(0xFF00695C)
    val WarningBg = Color(0xFFFFF6DB)
    val WarningBorder = Color(0xFFE0A800)
    val WarningText = Color(0xFF5C4100)
    val TextPrimary = Color(0xFF16202A)
    val TextSecondary = Color(0xFF4A5568)
    val Border = Color(0xFFD8E2EE)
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
