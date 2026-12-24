
package com.mykhata.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

const val THEME_SYSTEM = "SYSTEM"
const val THEME_LIGHT = "LIGHT"
const val THEME_DARK = "DARK"

val KhataGreen = Color(0xFF20A866)
val KhataOrange = Color(0xFFF28C28)
val KhataRed = Color(0xFFE53935)

val KhataCard = Color(0xFFFFFFFF)
val KhataBg = Color(0xFFF4F7F5)
val KhataMuted = Color(0xFF718078)

val KhataText = Color(0xFF202B25)
val KhataSurfaceText = Color(0xFF202B25)

private val KhataLightColorScheme = lightColorScheme(
    primary = Color(0xFF168A52),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDF5E7),
    onPrimaryContainer = Color(0xFF104D30),
    secondary = Color(0xFFF28C28),
    onSecondary = Color.White,
    background = Color(0xFFF4F7F5),
    onBackground = Color(0xFF202B25),
    surface = Color.White,
    onSurface = Color(0xFF202B25),
    surfaceVariant = Color(0xFFEDF2EE),
    onSurfaceVariant = Color(0xFF58675E),
    error = KhataRed,
    onError = Color.White,
    outline = Color(0xFFD5DED8),
    outlineVariant = Color(0xFFE6ECE8)
)

private val KhataDarkColorScheme = darkColorScheme(
    primary = Color(0xFF55D995),
    onPrimary = Color(0xFF00391F),
    primaryContainer = Color(0xFF145C38),
    onPrimaryContainer = Color(0xFFB8F5D0),
    secondary = Color(0xFFFFAC5C),
    onSecondary = Color(0xFF482400),
    background = Color(0xFF101713),
    onBackground = Color(0xFFE8F0EA),
    surface = Color(0xFF1B241F),
    onSurface = Color(0xFFE8F0EA),
    surfaceVariant = Color(0xFF29352E),
    onSurfaceVariant = Color(0xFFBECBC1),
    error = Color(0xFFFF6B65),
    onError = Color(0xFF410000),
    outline = Color(0xFF536359),
    outlineVariant = Color(0xFF39463D)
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
