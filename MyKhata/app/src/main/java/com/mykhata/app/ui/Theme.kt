
package com.mykhata.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Theme options
const val THEME_SYSTEM = "SYSTEM"
const val THEME_LIGHT = "LIGHT"
const val THEME_DARK = "DARK"

// Main app colors
val KhataGreen = Color(0xFF2ECC71)
val KhataOrange = Color(0xFFFF8A2B)
val KhataRed = Color(0xFFE53935)

// Light theme colors
val KhataCard = Color(0xFFFFFFFF)
val KhataBg = Color(0xFFF5F7FA)
val KhataMuted = Color(0xFF757575)

// Text colors
val KhataText = Color(0xFF212121)
val KhataSurfaceText = Color(0xFF212121)

// Light color scheme
private val KhataLightColorScheme = lightColorScheme(
    primary = Color(0xFF219653),
    onPrimary = Color.White,
    secondary = Color(0xFFF57C00),
    onSecondary = Color.White,
    background = KhataBg,
    onBackground = KhataText,
    surface = KhataCard,
    onSurface = KhataSurfaceText,
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = Color(0xFF616161),
    error = KhataRed,
    onError = Color.White,
    outline = Color(0xFFBDBDBD)
)

// Dark color scheme
private val KhataDarkColorScheme = darkColorScheme(
    primary = Color(0xFF2ECC71),
    onPrimary = Color(0xFF102016),
    secondary = Color(0xFFFFA04D),
    onSecondary = Color.Black,
    background = Color(0xFF121212),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF303030),
    onSurfaceVariant = Color(0xFFCCCCCC),
    error = Color(0xFFFF5252),
    onError = Color.Black,
    outline = Color(0xFF666666)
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
        colorScheme = if (darkTheme) {
            KhataDarkColorScheme
        } else {
            KhataLightColorScheme
        },
        content = content
    )
}
