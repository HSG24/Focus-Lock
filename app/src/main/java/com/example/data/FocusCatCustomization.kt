package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Unlockable Focus Cat fur skins tied to Focus XP Tiers.
 *
 * - [GINGER_TABBY] is unlocked by default.
 * - [SOLAR_GOLD] unlocks permanently upon reaching [FocusRank.TACTICIAN].
 * - [SNOW_CLOUD] unlocks permanently upon reaching [FocusRank.VANGUARD].
 *
 * Once a skin's required rank has been reached, its ID is persisted permanently in
 * [FocusCatCustomizationRepository] so it stays unlocked even if XP later drops below
 * the required rank threshold.
 */
enum class CatFurSkin(
    val id: String,
    val title: String,
    val requiredRank: FocusRank,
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
        requiredRank = FocusRank.INITIATE,
        requiredXp = FocusRank.INITIATE.minXp,
        requiredTier = FocusRank.INITIATE.title,
        tagline = "Warm golden coat & cream bib",
        previewFurHex = 0xFFF5AF55L,
        previewBibHex = 0xFFFFF4E0L,
        previewStripeHex = 0xFFDA7624L,
        previewOutlineHex = 0xFF452411L
    ),
    SOLAR_GOLD(
        id = "solar_gold",
        title = "Solar Amber",
        requiredRank = FocusRank.TACTICIAN,
        requiredXp = FocusRank.TACTICIAN.minXp,
        requiredTier = FocusRank.TACTICIAN.title,
        tagline = "Sunlit marigold coat & ochre stripes",
        previewFurHex = 0xFFFFBD38L,
        previewBibHex = 0xFFFFF7E3L,
        previewStripeHex = 0xFFD96B16L,
        previewOutlineHex = 0xFF452411L
    ),
    SNOW_CLOUD(
        id = "snow_cloud",
        title = "Snow Cloud",
        requiredRank = FocusRank.VANGUARD,
        requiredXp = FocusRank.VANGUARD.minXp,
        requiredTier = FocusRank.VANGUARD.title,
        tagline = "Silver-white cloud coat & frost stripes",
        previewFurHex = 0xFFEBF0F6L,
        previewBibHex = 0xFFFFFFFFL,
        previewStripeHex = 0xFFB8C4D4L,
        previewOutlineHex = 0xFF3A4659L
    );

    val isDefaultUnlocked: Boolean get() = this == GINGER_TABBY

    fun isRankReached(currentRank: FocusRank): Boolean = currentRank.ordinal >= requiredRank.ordinal

    fun isTierReached(currentXp: Int): Boolean = isRankReached(FocusRank.forXp(currentXp))

    fun isUnlocked(unlockedSkinIds: Set<String>): Boolean =
        isDefaultUnlocked || id in unlockedSkinIds

    fun isUnlockedForXp(currentXp: Int, unlockedSkinIds: Set<String>): Boolean =
        isDefaultUnlocked || id in unlockedSkinIds || isTierReached(currentXp)

    companion object {
        fun fromId(raw: String?): CatFurSkin =
            entries.firstOrNull { it.id == raw } ?: GINGER_TABBY
    }
}

@Immutable
data class FocusCatCustomizationState(
    val equippedSkin: CatFurSkin = CatFurSkin.GINGER_TABBY,
    val unlockedSkinIds: Set<String> = setOf(CatFurSkin.GINGER_TABBY.id)
) {
    fun isUnlocked(skin: CatFurSkin): Boolean = skin.isUnlocked(unlockedSkinIds)

    val unlockedCount: Int get() = CatFurSkin.entries.count { isUnlocked(it) }
}

object FocusCatCustomizationRepository {
    private const val PREFS_NAME = "focus_cat_customization_prefs"
    private const val KEY_SKIN = "equipped_cat_skin"
    private const val KEY_UNLOCKED_SKINS = "unlocked_cat_skins"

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

    /**
     * Permanently unlocks any fur skin whose required rank has been reached by [currentXp].
     * Already-unlocked skins are never removed even if XP later drops below the threshold.
     */
    @Synchronized
    fun syncUnlocksForXp(context: Context, currentXp: Int): FocusCatCustomizationState {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentRank = FocusRank.forXp(currentXp)
        val existing = readUnlockedIds(prefs)
        val newlyUnlocked = CatFurSkin.entries
            .filter { it.isDefaultUnlocked || it.isRankReached(currentRank) }
            .map { it.id }
            .toSet()
        val merged = existing + newlyUnlocked
        if (merged != existing) {
            prefs.edit().putStringSet(KEY_UNLOCKED_SKINS, merged).apply()
        }
        val next = readState(prefs)
        _state?.value = next
        return next
    }

    @Synchronized
    fun equipSkin(context: Context, skin: CatFurSkin, currentXp: Int): Boolean {
        val appCtx = context.applicationContext
        val currentState = syncUnlocksForXp(appCtx, currentXp)
        if (!currentState.isUnlocked(skin)) return false
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_SKIN, skin.id)
            .apply()
        val next = readState(prefs)
        _state?.value = next
        return true
    }

    private fun readUnlockedIds(prefs: SharedPreferences): Set<String> {
        val validIds = CatFurSkin.entries.map { it.id }.toSet()
        val stored = prefs.getStringSet(KEY_UNLOCKED_SKINS, null).orEmpty()
        return (stored.filter { it in validIds } + CatFurSkin.GINGER_TABBY.id).toSet()
    }

    private fun readState(prefs: SharedPreferences): FocusCatCustomizationState {
        val unlockedIds = readUnlockedIds(prefs)
        val storedSkin = CatFurSkin.fromId(prefs.getString(KEY_SKIN, null))
        val safeEquipped = if (storedSkin.isUnlocked(unlockedIds)) storedSkin else CatFurSkin.GINGER_TABBY
        return FocusCatCustomizationState(
            equippedSkin = safeEquipped,
            unlockedSkinIds = unlockedIds
        )
    }
}
