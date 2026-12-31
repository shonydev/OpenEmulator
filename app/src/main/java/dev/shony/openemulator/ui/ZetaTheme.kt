package dev.shony.openemulator.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun ZetaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF1E2126),
            secondary = Color(0xFF1F9D55),
            background = Color(0xFFEBEAE3),
            surface = Color(0xFFEBEAE3),
            onSurface = Color(0xFF1A1C1E)
        ),
        content = content
    )
}
