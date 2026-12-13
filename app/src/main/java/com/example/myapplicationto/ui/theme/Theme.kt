package com.example.myapplicationto.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkBlueColorScheme = lightColorScheme(
    primary = ChatBlue,
    onPrimary = Color.White,
    primaryContainer = ChatBlueLight,
    onPrimaryContainer = ChatBlueDark,
    secondary = ChatBlueDark,
    onSecondary = Color.White,
    secondaryContainer = ChatBlueLight,
    onSecondaryContainer = ChatBlueDark,
    background = ChatBlueDark,
    onBackground = Color.White,
    surface = Color.White,
    onSurface = ChatText,
    surfaceVariant = ChatBlueSurface,
    onSurfaceVariant = ChatMutedText,
    outline = ChatBlue
)

@Composable
fun MyApplicationToTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkBlueColorScheme,
        typography = Typography,
        content = content
    )
}
