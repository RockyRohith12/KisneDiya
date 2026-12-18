package com.kisnediya.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Red = Color(0xFFC8172D)
val Bg = Color(0xFF0F1113)
val Card = Color(0xFF1B1E21)
val Card2 = Color(0xFF24282C)
val Ink = Color(0xFFF2F4F5)
val Muted = Color(0xFF9AA3AB)
val Ok = Color(0xFF3FBF7F)
val OkBg = Color(0xFF13301F)
val MaybeBg = Color(0xFF3A2A10)
val DangerBg = Color(0xFF3A1218)
val DangerInk = Color(0xFFFFC2CA)

private val scheme = darkColorScheme(
    primary = Red, onPrimary = Color.White,
    background = Bg, onBackground = Ink,
    surface = Bg, onSurface = Ink,
    surfaceVariant = Card, onSurfaceVariant = Muted,
    secondaryContainer = Card2, onSecondaryContainer = Ink,
    error = Red,
)

@Composable
fun KisneTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = scheme, content = content)
