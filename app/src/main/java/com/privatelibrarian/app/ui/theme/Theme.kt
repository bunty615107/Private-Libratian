package com.privatelibrarian.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = LibraryTealLight,
    onPrimary = Ink90,
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = LibraryTealLight,
    secondary = LibraryAmberLight,
    onSecondary = Ink90,
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = LibraryAmberLight,
    tertiary = LibraryRoseLight,
    onTertiary = Ink90,
    background = ParchmentDark,
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF211C2E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF2E293D),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF64748B),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF7F1D1D)
)

private val LightColorScheme = lightColorScheme(
    primary = LibraryTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = LibraryAmber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = LibraryRose,
    onTertiary = Color.White,
    background = Parchment,
    onBackground = Ink90,
    surface = Color.White,
    onSurface = Ink90,
    surfaceVariant = Color(0xFFF1EDE3),
    onSurfaceVariant = Ink80,
    outline = Ink40,
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun PrivateLibrarianTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
