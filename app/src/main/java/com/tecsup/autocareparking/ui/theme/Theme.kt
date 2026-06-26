package com.tecsup.autocareparking.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ObsidianColors = darkColorScheme(
    primary = md_theme_obsidian_primary,
    onPrimary = md_theme_obsidian_onPrimary,
    primaryContainer = md_theme_obsidian_primaryContainer,
    onPrimaryContainer = md_theme_obsidian_onPrimaryContainer,
    secondary = md_theme_obsidian_secondary,
    onSecondary = md_theme_obsidian_onSecondary,
    secondaryContainer = md_theme_obsidian_secondaryContainer,
    onSecondaryContainer = md_theme_obsidian_onSecondaryContainer,
    tertiary = md_theme_obsidian_tertiary,
    onTertiary = md_theme_obsidian_onTertiary,
    tertiaryContainer = md_theme_obsidian_tertiaryContainer,
    onTertiaryContainer = md_theme_obsidian_onTertiaryContainer,
    error = md_theme_obsidian_error,
    errorContainer = md_theme_obsidian_errorContainer,
    onError = md_theme_obsidian_onError,
    onErrorContainer = md_theme_obsidian_onErrorContainer,
    background = md_theme_obsidian_background,
    onBackground = md_theme_obsidian_onBackground,
    surface = md_theme_obsidian_surface,
    onSurface = md_theme_obsidian_onSurface,
    surfaceVariant = md_theme_obsidian_surfaceVariant,
    onSurfaceVariant = md_theme_obsidian_onSurfaceVariant,
    outline = md_theme_obsidian_outline
)

@Composable
fun AutoCareTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ObsidianColors,
        typography = Typography, // Uses Typography from Type.kt
        content = content
    )
}
