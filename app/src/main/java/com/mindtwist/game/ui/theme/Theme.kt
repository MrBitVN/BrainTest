package com.mindtwist.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = TwistOrange,
    secondary = SkyBlue,
    tertiary = SunnyYellow,
    background = CreamBackground,
    surface = CreamBackground,
    onPrimary = CreamBackground,
    onSecondary = CreamBackground,
    onBackground = InkDark,
    onSurface = InkDark
)

@Composable
fun MindTwistTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = MindTwistTypography,
        content = content
    )
}
