
package com.mykhata.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme

// MyKhata brand colours
val KhataGreen = Color(0xFF2ECC71)
val KhataOrange = Color(0xFFFF8A2B)
val KhataRed = Color(0xFFE53935)

// Theme choices
const val THEME_SYSTEM = "System"
const val THEME_LIGHT = "Light"
const val THEME_DARK = "Dark"

// Theme-aware colours used by the screens
val KhataCard: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val KhataBg: Color
    @Composable get() = MaterialTheme.colorScheme.background

val KhataMuted: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

private val LightScheme = lightColorScheme(
    primary = Color(0xFF219653),
    onPrimary = Color.White,
    secondary = KhataOrange,
    onSecondary = Color.Black,
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF212121),
    surface = Color.White,
    onSurface = Color(0xFF212121),
    surfaceVariant = Color(0xFFEAF0EB),
    onSurfaceVariant = Color(0xFF616161),
    error = KhataRed,
    outline = Color(0xFFBDBDBD)
)

private val DarkScheme = darkColorScheme(
    primary = KhataGreen,
    onPrimary = Color(0xFF102016),
    secondary = KhataOrange,
    onSecondary = Color.Black,
    background = Color(0xFF101512),
    onBackground = Color(0xFFF2F5F2),
    surface = Color(0xFF19221C),
    onSurface = Color(0xFFF2F5F2),
    surfaceVariant = Color(0xFF25332A),
    onSurfaceVariant = Color(0xFFB7C4BA),
    error = Color(0xFFFF6B6B),
    outline = Color(0xFF526257)
)

@Composable
fun MyKhataTheme(
    themeMode: String = THEME_SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        THEME_LIGHT -> false
        THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}
