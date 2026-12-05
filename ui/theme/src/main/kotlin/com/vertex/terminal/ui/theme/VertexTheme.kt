package com.vertex.terminal.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable

@Composable
public fun VertexTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VertexDarkColorScheme,
        typography = VertexTypography,
        content = content,
    )
}

/**
 * Convenience accessors that mirror [MaterialTheme] inside a [VertexTheme] composition.
 */
public object VertexTheme {
    public val colorScheme: ColorScheme
        @Composable get() = MaterialTheme.colorScheme

    public val typography: Typography
        @Composable get() = MaterialTheme.typography
}
