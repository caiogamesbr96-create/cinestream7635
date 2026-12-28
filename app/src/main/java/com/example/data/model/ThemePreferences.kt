package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class ThemePreferences(
    val isDarkMode: Boolean = true,
    val accentColorArgb: Long = DEFAULT_DARK_ACCENT,
    val backgroundColorArgb: Long = DEFAULT_DARK_BG,
) {
    companion object {
        const val DEFAULT_DARK_ACCENT: Long = 0xFFE50914L
        const val DEFAULT_DARK_BG: Long = 0xFF09090DL
        const val DEFAULT_LIGHT_BG: Long = 0xFFF2F4F8L
    }
}

data class ThemePreset(
    val id: String,
    val name: String,
    val accentArgb: Long,
    val darkBgArgb: Long,
    val lightBgArgb: Long,
)

val THEME_PRESETS = listOf(
    ThemePreset("crimson", "Cinema", 0xFFE50914L, 0xFF09090DL, 0xFFF4F5F8L),
    ThemePreset("cyan", "Ocean", 0xFF06B6D4L, 0xFF07111AL, 0xFFF0F9FFL),
    ThemePreset("violet", "Violet", 0xFF8B5CF6L, 0xFF0D0A18L, 0xFFF5F3FFL),
    ThemePreset("emerald", "Emerald", 0xFF10B981L, 0xFF07130FL, 0xFFECFDF5L),
    ThemePreset("amber", "Amber", 0xFFF59E0BL, 0xFF141007L, 0xFFFFFBEBL),
    ThemePreset("rose", "Rose", 0xFFF43F5EL, 0xFF14090DL, 0xFFFFF1F2L),
)
