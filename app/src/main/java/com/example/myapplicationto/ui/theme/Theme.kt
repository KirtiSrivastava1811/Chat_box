package com.example.myapplicationto.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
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
    surfaceContainerHighest = Color.White,
    surfaceContainer = ChatBlueSurface,
    surfaceContainerLow = Color.White,
    outlineVariant = Color(0xFFD7E2F0),
    outline = Color(0xFF7487A2)
)

@Composable
fun MyApplicationToTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkBlueColorScheme,
        typography = Typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(12.dp),
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(30.dp)
        ),
        content = content
    )
}
