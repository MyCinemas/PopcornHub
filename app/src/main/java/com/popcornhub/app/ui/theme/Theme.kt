package com.popcornhub.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PopcornHubColors = darkColors(
    primary = Orange,
    primaryVariant = OrangeDark,
    secondary = Orange,
    background = DarkBg,
    surface = DarkSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun PopcornHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = PopcornHubColors,
        content = content
    )
}
