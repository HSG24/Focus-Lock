package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

enum class AppVisualTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val badgeTag: String
) {
    NOTHING_DOT(
        id = "nothing_dot",
        displayName = "Dot",
        subtitle = "Minimal dot matrix & red telemetry",
        badgeTag = "DOT"
    ),
    LIQUID_GLASS(
        id = "liquid_glass",
        displayName = "Glass",
        subtitle = "Smoked obsidian optics & quiet mist horizon",
        badgeTag = "GLASS"
    ),
    SOLAR_AMBER(
        id = "solar_amber",
        displayName = "Solar Amber",
        subtitle = "Warm dusk horizon & sunlit instrument",
        badgeTag = "CHRONO"
    );

    companion object {
        fun fromIdOrName(raw: String?): AppVisualTheme {
            if (raw.isNullOrBlank()) return LIQUID_GLASS
            val normalized = raw.trim().lowercase()
            return when (normalized) {
                "nothing_crimson", "nothingcrimson" -> NOTHING_DOT
                "nordic_sage", "nordicsage",
                "emerald_terminal", "cyber_ice", "ultraviolet_pulse" -> LIQUID_GLASS
                else -> entries.firstOrNull {
                    it.name.equals(normalized, ignoreCase = true) ||
                        it.id.equals(normalized, ignoreCase = true)
                } ?: LIQUID_GLASS
            }
        }
    }
}

@Immutable
data class FocusThemePalette(
    val theme: AppVisualTheme,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val modalSurface: Color = surface,
    val modalSurfaceElevated: Color = surfaceElevated,
    val modalScrim: Color = Color(0x94000000),
    val pillGlassFill: Color,
    val border: Color,
    val borderHighlight: Color,
    val primary: Color,
    val primarySecondary: Color,
    val primaryDeep: Color,
    val primaryGlow: Color,
    val primaryContainer: Color,
    val primaryBorderTint: Color,
    val onPrimary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val warning: Color,
    val error: Color = Color(0xFFFF4D57),
    val displayFont: FontFamily,
    val numeralFont: FontFamily,
    val bodyFont: FontFamily,
    val useDottedDividers: Boolean = false,
    val isLiquidGlass: Boolean = false,
    val useChronographTicks: Boolean = false
) {
    val isNothingDot: Boolean get() = theme == AppVisualTheme.NOTHING_DOT
    val isSolarAmber: Boolean get() = theme == AppVisualTheme.SOLAR_AMBER

    companion object {
        val NothingDot = FocusThemePalette(
            theme = AppVisualTheme.NOTHING_DOT,
            background = Color(0xFF000000),
            surface = Color(0xFF101015),
            surfaceElevated = Color(0xFF181820),
            modalSurface = Color(0xFF101015),
            modalSurfaceElevated = Color(0xFF181820),
            modalScrim = Color(0x94000000),
            pillGlassFill = Color(0xE8111117),
            border = Color(0xFF282832),
            borderHighlight = Color(0xFF3E3E4C),
            primary = Color(0xFFD71921),
            primarySecondary = Color(0xFFFF3B44),
            primaryDeep = Color(0xFF8C1016),
            primaryGlow = Color(0xFF290609),
            primaryContainer = Color(0xFF230A0D),
            primaryBorderTint = Color(0x52D71921),
            onPrimary = Color(0xFFFFFFFF),
            textPrimary = Color(0xFFF6F6F9),
            textSecondary = Color(0xFFA0A0AE),
            success = Color(0xFF22D399),
            warning = Color(0xFFF6B13A),
            displayFont = DotGothic16,
            numeralFont = DotGothic16,
            bodyFont = PlusJakartaSans,
            useDottedDividers = true
        )

        val LiquidGlass = FocusThemePalette(
            theme = AppVisualTheme.LIQUID_GLASS,
            background = Color(0xFF010203),
            surface = Color(0x9407090D),
            surfaceElevated = Color(0xBA0B0E14),
            modalSurface = Color(0xF2080A0F),
            modalSurfaceElevated = Color(0xF70C0F16),
            modalScrim = Color(0xB3000000),
            pillGlassFill = Color(0x88090B10),
            border = Color(0x28FFFFFF),
            borderHighlight = Color(0x70FFFFFF),
            primary = Color(0xFFE6ECF7),
            primarySecondary = Color(0xFF9EA8B8),
            primaryDeep = Color(0xFF3E4756),
            primaryGlow = Color(0xFF0F131B),
            primaryContainer = Color(0xFF131720),
            primaryBorderTint = Color(0x4DFFFFFF),
            onPrimary = Color(0xFF050608),
            textPrimary = Color(0xFFF7F9FC),
            textSecondary = Color(0xFFA0A8B6),
            success = Color(0xFF4EE0B5),
            warning = Color(0xFFF0C674),
            displayFont = PlusJakartaSans,
            numeralFont = JetBrainsMono,
            bodyFont = PlusJakartaSans,
            isLiquidGlass = true
        )

        val SolarAmber = FocusThemePalette(
            theme = AppVisualTheme.SOLAR_AMBER,
            background = Color(0xFF070604),
            surface = Color(0xFF13110C),
            surfaceElevated = Color(0xFF1E1A12),
            modalSurface = Color(0xF716130D),
            modalSurfaceElevated = Color(0xFA221D14),
            modalScrim = Color(0x94000000),
            pillGlassFill = Color(0xEE14110C),
            border = Color(0xFF2D271C),
            borderHighlight = Color(0xFF473D2C),
            primary = Color(0xFFFFB71B),
            primarySecondary = Color(0xFFFF961A),
            primaryDeep = Color(0xFF946100),
            primaryGlow = Color(0xFF291B04),
            primaryContainer = Color(0xFF2A1E08),
            primaryBorderTint = Color(0x4DFFB71B),
            onPrimary = Color(0xFF140D00),
            textPrimary = Color(0xFFFFFBF2),
            textSecondary = Color(0xFFB5A790),
            success = Color(0xFF2ED47A),
            warning = Color(0xFFFFC13B),
            displayFont = ChakraPetch,
            numeralFont = ChakraPetch,
            bodyFont = PlusJakartaSans,
            useChronographTicks = true
        )

        fun from(theme: AppVisualTheme): FocusThemePalette = when (theme) {
            AppVisualTheme.NOTHING_DOT -> NothingDot
            AppVisualTheme.LIQUID_GLASS -> LiquidGlass
            AppVisualTheme.SOLAR_AMBER -> SolarAmber
        }
    }
}

val LocalFocusTheme = staticCompositionLocalOf { FocusThemePalette.LiquidGlass }
val LocalAnimationsEnabled = compositionLocalOf { true }
