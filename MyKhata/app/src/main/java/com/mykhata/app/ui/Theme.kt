package com.mykhata.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val KhataGreen = Color(0xFF2ECC71)
val KhataOrange = Color(0xFFFF8A2B)
val KhataRed = Color(0xFFFF5252)
val KhataCard = Color(0xFF1E1E1E)
val KhataBg = Color(0xFF000000)
val KhataMuted = Color(0xFF9E9E9E)

private val scheme = darkColorScheme(
    primary = KhataGreen,
    onPrimary = Color.Black,
    secondary = KhataOrange,
    onSecondary = Color.Black,
    background = KhataBg,
    onBackground = Color.White,
    surface = Color(0xFF121212),
    onSurface = Color.White,
    surfaceVariant = KhataCard,
    onSurfaceVariant = Color(0xFFBDBDBD),
    error = KhataRed,
    outline = Color(0xFF555555)
)

@Composable
fun MyKhataTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
