package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Unlockable Nano Banana Cat fur skins tied to Focus XP Tiers.
 *
 * NOTE: Tier progression metadata (`requiredXp`, `requiredTier`) stays intact while
 * [isUnlocked] currently returns `true` across every skin so users can preview & test
 * all coats immediately across every cat interaction.
 */
enum class CatFurSkin(
    val id: String,
    val title: String,
    val requiredXp: Int,
    val requiredTier: String,
    val tagline: String,
    val previewFurHex: Long,
    val previewBibHex: Long,
    val previewStripeHex: Long,
    val previewOutlineHex: Long
) {
    GINGER_TABBY(
        id = "ginger_tabby",
        title = "Ginger Tabby",
        requiredXp = 0,
        requiredTier = "Initiate",
        tagline = "Warm golden coat & cream bib",
        previewFurHex = 0xFFF5AF55L,
        previewBibHex = 0xFFFFF4E0L,
        previewStripeHex = 0xFFDA7624L,
        previewOutlineHex = 0xFF452411L
    ),
    OBSIDIAN_TUXEDO(
        id = "obsidian_tuxedo",
        title = "Obsidian Tuxedo",
        requiredXp = 250,
        requiredTier = "Apprentice",
        tagline = "Jet charcoal coat & snow-white bib",
        previewFurHex = 0xFF2E3036L,
        previewBibHex = 0xFFFFFFFFL,
        previewStripeHex = 0xFF1A1C22L,
        previewOutlineHex = 0xFF121318L
    ),
    SNOW_CLOUD(
        id = "snow_cloud",
        title = "Snow Cloud",
        requiredXp = 800,
        requiredTier = "Tactician",
        tagline = "Silver-white cloud coat & frost stripes",
        previewFurHex = 0xFFEBF0F6L,
        previewBibHex = 0xFFFFFFFFL,
        previewStripeHex = 0xFFB8C4D4L,
        previewOutlineHex = 0xFF3A4659L
    ),
    SOLAR_GOLD(
        id = "solar_gold",
        title = "Solar Amber",
        requiredXp = 1800,
        requiredTier = "Vanguard",
        tagline = "Sunlit marigold coat & ochre stripes",
        previewFurHex = 0xFFFFBD38L,
        previewBibHex = 0xFFFFF7E3L,
        previewStripeHex = 0xFFD96B16L,
        previewOutlineHex = 0xFF452411L
    );

    /** Tier check preserved for progression badges & UI indicators. */
    fun isTierReached(currentXp: Int): Boolean = currentXp >= requiredXp

    /** All fur skins are currently marked unlocked for immediate testing. */
    fun isUnlocked(currentXp: Int): Boolean = true

    companion object {
        fun fromId(raw: String?): CatFurSkin =
            entries.firstOrNull { it.id == raw } ?: GINGER_TABBY
    }
}

@Immutable
data class FocusCatCustomizationState(
    val equippedSkin: CatFurSkin = CatFurSkin.GINGER_TABBY
)

object FocusCatCustomizationRepository {
    private const val PREFS_NAME = "focus_cat_customization_prefs"
    private const val KEY_SKIN = "equipped_cat_skin"

    @Volatile
    private var _state: MutableStateFlow<FocusCatCustomizationState>? = null

    fun observe(context: Context): StateFlow<FocusCatCustomizationState> {
        val appCtx = context.applicationContext
        _state?.let { return it.asStateFlow() }
        synchronized(this) {
            _state?.let { return it.asStateFlow() }
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val flow = MutableStateFlow(readState(prefs))
            _state = flow
            return flow.asStateFlow()
        }
    }

    fun getCurrent(context: Context): FocusCatCustomizationState {
        return readState(context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
    }

    fun equipSkin(context: Context, skin: CatFurSkin, currentXp: Int): Boolean {
        if (!skin.isUnlocked(currentXp)) return false
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKIN, skin.id)
            .apply()
        val next = getCurrent(appCtx)
        _state?.value = next
        return true
    }

    private fun readState(prefs: SharedPreferences): FocusCatCustomizationState {
        return FocusCatCustomizationState(
            equippedSkin = CatFurSkin.fromId(prefs.getString(KEY_SKIN, null))
        )
    }
}
