package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val JxDarkColorScheme = darkColorScheme(
    primary = JxGoldPrimary,
    onPrimary = JxBgDeep,
    secondary = JxJadeBright,
    onSecondary = JxBgDeep,
    tertiary = JxAzureBright,
    background = JxBgDeep,
    onBackground = JxIvoryText,
    surface = JxSurfaceDark,
    onSurface = JxIvoryText,
    surfaceVariant = JxCardGlass,
    onSurfaceVariant = JxSubText,
    outline = JxGoldDark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = JxDarkColorScheme,
        typography = Typography,
        content = content
    )
}