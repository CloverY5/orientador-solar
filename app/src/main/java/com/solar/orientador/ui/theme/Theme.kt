package com.solar.orientador.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Sol = Color(0xFFF59E0B)
val SolOscuro = Color(0xFFB45309)
val Cielo = Color(0xFF0369A1)
val Ok = Color(0xFF16A34A)
val Alerta = Color(0xFFDC2626)

private val Claro = lightColorScheme(
    primary = SolOscuro, onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE8C2), onPrimaryContainer = Color(0xFF3B1F00),
    secondary = Cielo, onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6ECFA), onSecondaryContainer = Color(0xFF00283F),
)
private val Oscuro = darkColorScheme(
    primary = Sol, onPrimary = Color(0xFF3B1F00),
    primaryContainer = Color(0xFF6B3A00), onPrimaryContainer = Color(0xFFFFE8C2),
    secondary = Color(0xFF7CC4F0), onSecondary = Color(0xFF00283F),
    secondaryContainer = Color(0xFF0B4A6E), onSecondaryContainer = Color(0xFFD6ECFA),
)

@Composable
fun OrientadorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = content)
}
