package com.vertex.terminal.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// Vertex brand colors — always dark; no light scheme.
internal val VertexGreen = Color(0xFF1DB954)
internal val VertexBlue = Color(0xFF4A90D9)
internal val VertexPurple = Color(0xFFC792EA)

public val VertexDarkColorScheme: ColorScheme = darkColorScheme(
    primary = VertexGreen,
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF003914),
    onPrimaryContainer = Color(0xFF5AFF8A),
    secondary = VertexBlue,
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF003355),
    onSecondaryContainer = Color(0xFF9FCFFF),
    tertiary = VertexPurple,
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF3A1F5A),
    onTertiaryContainer = Color(0xFFE8BAFF),
    background = Color(0xFF0D0D0D),
    onBackground = Color(0xFFD4D4D4),
    surface = Color(0xFF141414),
    onSurface = Color(0xFFE8E8E8),
    surfaceVariant = Color(0xFF1E1E1E),
    onSurfaceVariant = Color(0xFFAEAEAE),
    outline = Color(0xFF3A3A3A),
    error = Color(0xFFFF5252),
    onError = Color(0xFF000000),
)
