package com.tomafier.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private const val TOMATO_RED = 0xFFE64728L
private const val ON_TOMATO_RED = 0xFF1A0502L
private const val POPCORN_YELLOW = 0xFFF3D44EL
private const val ON_POPCORN_YELLOW = 0xFF241C00L

private const val LIGHT_PRIMARY = 0xFFC0341AL
private const val LIGHT_ON_PRIMARY = 0xFFFFFFFFL
private const val LIGHT_PRIMARY_CONTAINER = 0xFFFFDAD2L
private const val LIGHT_ON_PRIMARY_CONTAINER = 0xFF3E0800L
private const val LIGHT_SECONDARY = 0xFF77574EL
private const val LIGHT_ON_SECONDARY = 0xFFFFFFFFL
private const val LIGHT_SECONDARY_CONTAINER = 0xFFFFDBD1L
private const val LIGHT_ON_SECONDARY_CONTAINER = 0xFF2C150FL
private const val LIGHT_TERTIARY = 0xFF735C00L
private const val LIGHT_ON_TERTIARY = 0xFFFFFFFFL
private const val LIGHT_BACKGROUND = 0xFFFFF8F6L
private const val LIGHT_ON_BACKGROUND = 0xFF231917L
private const val LIGHT_SURFACE_VARIANT = 0xFFF5DDD8L
private const val LIGHT_ON_SURFACE_VARIANT = 0xFF53433FL
private const val LIGHT_OUTLINE = 0xFF85736EL
private const val LIGHT_OUTLINE_VARIANT = 0xFFD8C2BCL
private const val LIGHT_SURFACE_CONTAINER_LOWEST = 0xFFFFFFFFL
private const val LIGHT_SURFACE_CONTAINER_LOW = 0xFFFFF1EDL
private const val LIGHT_SURFACE_CONTAINER = 0xFFFCEAE5L
private const val LIGHT_SURFACE_CONTAINER_HIGH = 0xFFF6E4DFL
private const val LIGHT_SURFACE_CONTAINER_HIGHEST = 0xFFF1DFD9L
private const val LIGHT_ERROR = 0xFFBA1A1AL
private const val LIGHT_ON_ERROR = 0xFFFFFFFFL
private const val LIGHT_ERROR_CONTAINER = 0xFFFFDAD6L
private const val LIGHT_ON_ERROR_CONTAINER = 0xFF410002L

private const val DARK_PRIMARY = 0xFFFFB4A3L
private const val DARK_ON_PRIMARY = 0xFF631102L
private const val DARK_SECONDARY = 0xFFE7BDB2L
private const val DARK_ON_SECONDARY = 0xFF442A22L
private const val DARK_SECONDARY_CONTAINER = 0xFF5D4037L
private const val DARK_ON_SECONDARY_CONTAINER = 0xFFFFDBD1L
private const val DARK_TERTIARY_CONTAINER = 0xFF574500L
private const val DARK_ON_TERTIARY_CONTAINER = 0xFFFFE16DL
private const val DARK_BACKGROUND = 0xFF1A110FL
private const val DARK_ON_BACKGROUND = 0xFFF1DFD9L
private const val DARK_SURFACE_VARIANT = 0xFF53433FL
private const val DARK_ON_SURFACE_VARIANT = 0xFFD8C2BCL
private const val DARK_OUTLINE = 0xFFA08C87L
private const val DARK_OUTLINE_VARIANT = 0xFF53433FL
private const val DARK_SURFACE_CONTAINER_LOWEST = 0xFF140C0AL
private const val DARK_SURFACE_CONTAINER_LOW = 0xFF231917L
private const val DARK_SURFACE_CONTAINER = 0xFF271D1BL
private const val DARK_SURFACE_CONTAINER_HIGH = 0xFF322825L
private const val DARK_SURFACE_CONTAINER_HIGHEST = 0xFF3D322FL
private const val DARK_ERROR = 0xFFFFB4ABL
private const val DARK_ON_ERROR = 0xFF690005L
private const val DARK_ERROR_CONTAINER = 0xFF93000AL
private const val DARK_ON_ERROR_CONTAINER = 0xFFFFDAD6L

val TomatoRed = Color(TOMATO_RED)
val OnTomatoRed = Color(ON_TOMATO_RED)
val PopcornYellow = Color(POPCORN_YELLOW)
val OnPopcornYellow = Color(ON_POPCORN_YELLOW)

private val LightColors =
    lightColorScheme(
        primary = Color(LIGHT_PRIMARY),
        onPrimary = Color(LIGHT_ON_PRIMARY),
        primaryContainer = Color(LIGHT_PRIMARY_CONTAINER),
        onPrimaryContainer = Color(LIGHT_ON_PRIMARY_CONTAINER),
        secondary = Color(LIGHT_SECONDARY),
        onSecondary = Color(LIGHT_ON_SECONDARY),
        secondaryContainer = Color(LIGHT_SECONDARY_CONTAINER),
        onSecondaryContainer = Color(LIGHT_ON_SECONDARY_CONTAINER),
        tertiary = Color(LIGHT_TERTIARY),
        onTertiary = Color(LIGHT_ON_TERTIARY),
        tertiaryContainer = PopcornYellow,
        onTertiaryContainer = OnPopcornYellow,
        background = Color(LIGHT_BACKGROUND),
        onBackground = Color(LIGHT_ON_BACKGROUND),
        surface = Color(LIGHT_BACKGROUND),
        onSurface = Color(LIGHT_ON_BACKGROUND),
        surfaceVariant = Color(LIGHT_SURFACE_VARIANT),
        onSurfaceVariant = Color(LIGHT_ON_SURFACE_VARIANT),
        outline = Color(LIGHT_OUTLINE),
        outlineVariant = Color(LIGHT_OUTLINE_VARIANT),
        surfaceContainerLowest = Color(LIGHT_SURFACE_CONTAINER_LOWEST),
        surfaceContainerLow = Color(LIGHT_SURFACE_CONTAINER_LOW),
        surfaceContainer = Color(LIGHT_SURFACE_CONTAINER),
        surfaceContainerHigh = Color(LIGHT_SURFACE_CONTAINER_HIGH),
        surfaceContainerHighest = Color(LIGHT_SURFACE_CONTAINER_HIGHEST),
        error = Color(LIGHT_ERROR),
        onError = Color(LIGHT_ON_ERROR),
        errorContainer = Color(LIGHT_ERROR_CONTAINER),
        onErrorContainer = Color(LIGHT_ON_ERROR_CONTAINER),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(DARK_PRIMARY),
        onPrimary = Color(DARK_ON_PRIMARY),
        primaryContainer = TomatoRed,
        onPrimaryContainer = OnTomatoRed,
        secondary = Color(DARK_SECONDARY),
        onSecondary = Color(DARK_ON_SECONDARY),
        secondaryContainer = Color(DARK_SECONDARY_CONTAINER),
        onSecondaryContainer = Color(DARK_ON_SECONDARY_CONTAINER),
        tertiary = PopcornYellow,
        onTertiary = OnPopcornYellow,
        tertiaryContainer = Color(DARK_TERTIARY_CONTAINER),
        onTertiaryContainer = Color(DARK_ON_TERTIARY_CONTAINER),
        background = Color(DARK_BACKGROUND),
        onBackground = Color(DARK_ON_BACKGROUND),
        surface = Color(DARK_BACKGROUND),
        onSurface = Color(DARK_ON_BACKGROUND),
        surfaceVariant = Color(DARK_SURFACE_VARIANT),
        onSurfaceVariant = Color(DARK_ON_SURFACE_VARIANT),
        outline = Color(DARK_OUTLINE),
        outlineVariant = Color(DARK_OUTLINE_VARIANT),
        surfaceContainerLowest = Color(DARK_SURFACE_CONTAINER_LOWEST),
        surfaceContainerLow = Color(DARK_SURFACE_CONTAINER_LOW),
        surfaceContainer = Color(DARK_SURFACE_CONTAINER),
        surfaceContainerHigh = Color(DARK_SURFACE_CONTAINER_HIGH),
        surfaceContainerHighest = Color(DARK_SURFACE_CONTAINER_HIGHEST),
        error = Color(DARK_ERROR),
        onError = Color(DARK_ON_ERROR),
        errorContainer = Color(DARK_ERROR_CONTAINER),
        onErrorContainer = Color(DARK_ON_ERROR_CONTAINER),
    )

@Composable
fun TomafierTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
