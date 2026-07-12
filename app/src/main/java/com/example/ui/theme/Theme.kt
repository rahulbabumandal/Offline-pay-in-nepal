package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = EsewaGreen,
    secondary = EsewaGreenLight,
    tertiary = AccentBlue,
    background = SlateDarkBackground,
    surface = SlateDarkSurface,
    onPrimary = SlateDarkBackground,
    onSecondary = EsewaGreenDark,
    onBackground = TextLight,
    onSurface = TextLight,
    error = ErrorRed
)

private val LightColorScheme = lightColorScheme(
    primary = EsewaGreenDark,
    secondary = EsewaGreen,
    tertiary = AccentBlue,
    background = SlateBackground,
    surface = SlateSurface,
    onPrimary = SlateSurface,
    onSecondary = SlateDarkBackground,
    onBackground = TextDark,
    onSurface = TextDark,
    error = ErrorRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set false to respect our custom brand scheme
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
