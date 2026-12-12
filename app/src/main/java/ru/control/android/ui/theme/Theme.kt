package ru.control.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Orange = Color(0xFFC2410C)
private val OrangeLight = Color(0xFFEA580C)

private val LightColors = lightColorScheme(
    primary = Orange,
    secondary = OrangeLight,
)

private val DarkColors = darkColorScheme(
    primary = OrangeLight,
    secondary = Orange,
)

@Composable
fun ControlTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
