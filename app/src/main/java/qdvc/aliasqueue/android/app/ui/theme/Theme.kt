package qdvc.aliasqueue.android.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import qdvc.aliasqueue.android.app.data.ThemeMode
import qdvc.aliasqueue.android.app.data.ThemeSpec

private fun String.toColor(): Color {
    val hex = removePrefix("#")
    val v = hex.toLongOrNull(16) ?: return Color.Magenta
    return when (hex.length) {
        6 -> Color(0xFF000000 or v)
        8 -> Color(v)
        else -> Color.Magenta
    }
}

/**
 * A Compose [ColorScheme] from a theme file (spec B5).
 *
 * The files name only a handful of roles. Material 3 components also read the
 * container roles (dialogs, menus, the navigation bar's selection pill), whose
 * defaults are the baseline purple palette, so those are derived from the
 * theme's own surface and primary colours instead of being left to clash.
 */
private fun ThemeSpec.colorScheme(): ColorScheme {
    fun c(key: String, fallback: Color) = colors[key]?.toColor() ?: fallback
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val surface = c("surface", base.surface)
    val surfaceVariant = c("surfaceVariant", base.surfaceVariant)
    val onBackground = c("onBackground", base.onBackground)
    val primary = c("primary", base.primary)
    return base.copy(
        background = c("background", base.background),
        surface = surface,
        surfaceVariant = surfaceVariant,
        onBackground = onBackground,
        onSurface = onBackground, // spec B5: text reads correctly on both
        onSurfaceVariant = c("onSurfaceVariant", base.onSurfaceVariant),
        outline = c("outline", base.outline),
        outlineVariant = lerp(surface, c("outline", base.outline), 0.6f),
        primary = primary,
        onPrimary = c("onPrimary", base.onPrimary),
        secondary = c("secondary", base.secondary),
        onSecondary = c("onSecondary", base.onSecondary),
        error = c("error", base.error),
        surfaceTint = primary,
        surfaceContainerLowest = surface,
        surfaceContainerLow = lerp(surface, surfaceVariant, 0.25f),
        surfaceContainer = lerp(surface, surfaceVariant, 0.45f),
        surfaceContainerHigh = lerp(surface, surfaceVariant, 0.65f),
        surfaceContainerHighest = surfaceVariant,
        primaryContainer = lerp(surface, primary, 0.22f),
        onPrimaryContainer = onBackground,
        secondaryContainer = lerp(surface, primary, 0.18f),
        onSecondaryContainer = onBackground,
    )
}

/** Resolve whether the app is dark, from the chosen mode. */
@Composable
fun resolveDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.AUTOMATIC -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * The app theme. System-bar handling is deliberately not here: from Android 15
 * the window colours are ignored, so MainActivity sets transparent bar styles
 * instead and the app's own bars supply the colour (see MainActivity).
 */
@Composable
fun QDVCTheme(
    spec: ThemeSpec?,
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val scheme = spec?.colorScheme()
        ?: if (darkTheme) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
        content = content,
    )
}
