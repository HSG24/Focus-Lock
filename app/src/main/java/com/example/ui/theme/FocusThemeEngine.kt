package com.example.ui.theme

import androidx.compose.runtime.Immutable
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
            if (raw.isNullOrBlank()) return NOTHING_DOT
            val normalized = raw.trim().lowercase()
            return when (normalized) {
                "nothing_crimson", "nothingcrimson" -> NOTHING_DOT
                "nordic_sage", "nordicsage",
                "emerald_terminal", "cyber_ice", "ultraviolet_pulse" -> LIQUID_GLASS
                else -> entries.firstOrNull {
                    it.name.equals(normalized, ignoreCase = true) ||
                        it.id.equals(normalized, ignoreCase = true)
                } ?: NOTHING_DOT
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
    val error: Color = Color(0xFFFF4557),
    val info: Color = Color(0xFF38BDF8),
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
            surface = Color(0xFF0C0C0F),
            surfaceElevated = Color(0xFF15151B),
            pillGlassFill = Color(0xF20D0D11),
            border = Color(0xFF23232C),
            borderHighlight = Color(0xFF3B3B48),
            primary = Color(0xFFFF2438),
            primarySecondary = Color(0xFFFF6673),
            primaryDeep = Color(0xFF99121F),
            primaryGlow = Color(0xFF2E070B),
            primaryContainer = Color(0xFF220A0D),
            primaryBorderTint = Color(0x5EFF2438),
            onPrimary = Color(0xFFFFFFFF),
            textPrimary = Color(0xFFFAFAFC),
            textSecondary = Color(0xFF9393A0),
            success = Color(0xFF22E59B),
            warning = Color(0xFFFFB020),
            error = Color(0xFFFF4557),
            info = Color(0xFF38BDF8),
            displayFont = DotGothic16,
            numeralFont = DotGothic16,
            bodyFont = PlusJakartaSans,
            useDottedDividers = true
        )

        val LiquidGlass = FocusThemePalette(
            theme = AppVisualTheme.LIQUID_GLASS,
            background = Color(0xFF04060D),
            surface = Color(0xFF0D1322),
            surfaceElevated = Color(0xFF162038),
            pillGlassFill = Color(0x8E10192D),
            border = Color(0x2E9CC5FF),
            borderHighlight = Color(0x66B8D8FF),
            primary = Color(0xFF38BDF8),
            primarySecondary = Color(0xFF818CF8),
            primaryDeep = Color(0xFF0369A1),
            primaryGlow = Color(0xFF0C1E33),
            primaryContainer = Color(0xFF11233E),
            primaryBorderTint = Color(0x5238BDF8),
            onPrimary = Color(0xFF031526),
            textPrimary = Color(0xFFF3F7FF),
            textSecondary = Color(0xFF96A7C6),
            success = Color(0xFF22E59B),
            warning = Color(0xFFFFB020),
            error = Color(0xFFFF5C70),
            info = Color(0xFF60A5FA),
            displayFont = PlusJakartaSans,
            numeralFont = JetBrainsMono,
            bodyFont = PlusJakartaSans,
            isLiquidGlass = true
        )

        val SolarAmber = FocusThemePalette(
            theme = AppVisualTheme.SOLAR_AMBER,
            background = Color(0xFF090705),
            surface = Color(0xFF14100C),
            surfaceElevated = Color(0xFF211A13),
            pillGlassFill = Color(0xF015100B),
            border = Color(0xFF2E241A),
            borderHighlight = Color(0xFF543F29),
            primary = Color(0xFFFFA31A),
            primarySecondary = Color(0xFFFF7A1A),
            primaryDeep = Color(0xFF995A00),
            primaryGlow = Color(0xFF2D1B04),
            primaryContainer = Color(0xFF2B1D07),
            primaryBorderTint = Color(0x59FFA31A),
            onPrimary = Color(0xFF170D00),
            textPrimary = Color(0xFFFCF7EE),
            textSecondary = Color(0xFFA89986),
            success = Color(0xFF22E59B),
            warning = Color(0xFFFFB020),
            error = Color(0xFFFF5252),
            info = Color(0xFF38BDF8),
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

val LocalFocusTheme = staticCompositionLocalOf { FocusThemePalette.NothingDot }
