package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemePreferences
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor

val CineStreamShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun CineStreamTheme(
    themePrefs: ThemePreferences = ThemePreferences(),
    language: AppLanguage = AppLanguage.PT_BR,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(themePrefs) {
        val accent = Color(themePrefs.accentColorArgb.toInt())
        val bg = Color(themePrefs.backgroundColorArgb.toInt())
        val onAccent = if (accent.luminance() > 0.55f) Color(0xFF0A0A0E) else Color.White

        if (themePrefs.isDarkMode) {
            val surface = lerp(bg, Color(0xFF1A2030), 0.36f)
            val surfaceVariant = lerp(bg, Color(0xFF232A3D), 0.45f)
            val cardSurface = lerp(bg, Color(0xFF2B344B), 0.48f)
            val outline = lerp(bg, Color(0xFF64748B), 0.48f)
            val outlineVariant = lerp(bg, Color(0xFF475569), 0.38f)

            darkColorScheme(
                primary = accent,
                onPrimary = onAccent,
                primaryContainer = accent.copy(alpha = 0.22f),
                onPrimaryContainer = Color.White,
                secondary = SkyStream,
                onSecondary = ObsidianBlack,
                secondaryContainer = surfaceVariant,
                onSecondaryContainer = Color(0xFFE2E8F0),
                tertiary = ImdbGold,
                onTertiary = ObsidianBlack,
                background = bg,
                onBackground = Color.White,
                surface = surface,
                onSurface = Color.White,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = Color(0xFF94A3B8),
                surfaceContainerLowest = bg,
                surfaceContainerLow = surface,
                surfaceContainer = surfaceVariant,
                surfaceContainerHigh = cardSurface,
                surfaceContainerHighest = lerp(cardSurface, Color.White, 0.08f),
                outline = outline,
                outlineVariant = outlineVariant,
                error = ErrorRed,
                onError = PureWhite,
                errorContainer = ErrorRedSoft,
                onErrorContainer = Color(0xFFFCA5A5),
            )
        } else {
            val surface = lerp(bg, Color.White, 0.65f)
            val surfaceVariant = lerp(bg, Color(0xFFE2E8F0), 0.55f)
            val cardSurface = Color.White
            val outline = Color(0xFF94A3B8)
            val outlineVariant = Color(0xFFCBD5E1)

            lightColorScheme(
                primary = accent,
                onPrimary = onAccent,
                primaryContainer = accent.copy(alpha = 0.14f),
                onPrimaryContainer = Color(0xFF0F172A),
                secondary = Color(0xFF0284C7),
                onSecondary = Color.White,
                secondaryContainer = surfaceVariant,
                onSecondaryContainer = Color(0xFF0F172A),
                tertiary = Color(0xFFD97706),
                onTertiary = Color.White,
                background = bg,
                onBackground = Color(0xFF0F172A),
                surface = surface,
                onSurface = Color(0xFF0F172A),
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = Color(0xFF475569),
                surfaceContainerLowest = bg,
                surfaceContainerLow = surface,
                surfaceContainer = surfaceVariant,
                surfaceContainerHigh = cardSurface,
                surfaceContainerHighest = Color(0xFFE2E8F0),
                outline = outline,
                outlineVariant = outlineVariant,
                error = Color(0xFFDC2626),
                onError = Color.White,
                errorContainer = Color(0xFFFEE2E2),
                onErrorContainer = Color(0xFF991B1B),
            )
        }
    }

    val localizedStrings = remember(language) { stringsFor(language) }

    CompositionLocalProvider(LocalAppStrings provides localizedStrings) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CineStreamTypography,
            shapes = CineStreamShapes,
            content = content,
        )
    }
}

