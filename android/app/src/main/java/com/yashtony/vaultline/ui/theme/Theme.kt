package com.yashtony.vaultline.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Navy        = Color(0xFF1F4E79)
private val NavyLight   = Color(0xFF3A6DA0)
private val Accent      = Color(0xFFFFB300)
private val SurfaceLite = Color(0xFFF7F8FB)

private val LightColors = lightColorScheme(
    primary       = Navy,
    onPrimary     = Color.White,
    secondary     = Accent,
    background    = SurfaceLite,
    surface       = Color.White,
    onSurface     = Color(0xFF1A1A1A)
)

private val DarkColors = darkColorScheme(
    primary       = NavyLight,
    onPrimary     = Color.White,
    secondary     = Accent,
    background    = Color(0xFF0E1116),
    surface       = Color(0xFF161A22),
    onSurface     = Color(0xFFE6E8EE)
)

private val VaultlineTypography = Typography(
    headlineLarge  = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold,    letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge     = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge      = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium     = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelLarge     = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium,  letterSpacing = 0.5.sp)
)

@Composable
fun VaultlineTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography  = VaultlineTypography,
        content     = content
    )
}
