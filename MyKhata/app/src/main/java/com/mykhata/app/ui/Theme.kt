
package com.mykhata.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val KhataGreen = Color(0xFF2ECC71)
val KhataOrange = Color(0xFFFF8A2B)
val KhataRed = Color(0xFFE53935)
val KhataCard = Color(0xFFFFFFFF)
val KhataBg = Color(0xFFF5F7FA)
val KhataMuted = Color(0xFF757575)

private val scheme = lightColorScheme(
    primary = Color(0xFF219653),
    onPrimary = Color.White,
    secondary = Color(0xFFF57C00),
    onSecondary = Color.White,
    background = KhataBg,
    onBackground = Color(0xFF212121),
    surface = Color.White,
    onSurface = Color(0xFF212121),
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = Color(0xFF616161),
    error = KhataRed,
    outline = Color(0xFFBDBDBD)
)

@Composable
fun MyKhataTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
