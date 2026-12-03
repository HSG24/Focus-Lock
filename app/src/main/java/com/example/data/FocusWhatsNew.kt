package com.example.data

import android.content.Context
import android.content.pm.PackageInfo
import android.os.Build
import androidx.compose.runtime.Immutable
import com.example.BuildConfig

enum class WhatsNewCategory {
    NEW,
    FIX
}

@Immutable
data class WhatsNewItem(
    val title: String,
    val description: String,
    val category: WhatsNewCategory = WhatsNewCategory.NEW
)

@Immutable
data class WhatsNewRelease(
    val releaseId: Int,
    val versionLabel: String,
    val headline: String,
    val summary: String,
    val items: List<WhatsNewItem>
)

/**
 * Plain-language release notes shown automatically after an app update and kept
 * permanently accessible in Settings -> App Updates -> What's New.
 *
 * Maintenance rule: Whenever a new app update is prepared, update the active
 * [WhatsNewRelease] in [releases] with categorized NEW and FIX highlights
 * and increment [CURRENT_RELEASE_ID].
 */
object FocusWhatsNewCatalog {
    const val CURRENT_RELEASE_ID = 26

    val releases: List<WhatsNewRelease> = listOf(
        WhatsNewRelease(
            releaseId = 26,
            versionLabel = "Latest Update",
            headline = "Meet Focus Cat & Dynamic Island 2.0",
            summary = "A living ginger tabby companion on your lock screen and unlock quiz, sharper Dot and Material You islands, smooth swipe gestures, and a pure-white alignment studio.",
            items = listOf(
                WhatsNewItem(
                    title = "Live Focus Cat Companion",
                    description = "A realistic ginger tabby now keeps you company inside Dynamic Island during focus sessions. Tap or swipe to pet it for soft purring vibrations, tap Feed to set out a bowl of kibble and watch it run over and eat every bite, watch it swat sneaking blocked notifications, and see a compact cat-only judge react live to every right or wrong answer in the Unlock Quiz.",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Sharper Dot & Material You Islands + Swipe Gestures",
                    description = "Every island has been redesigned with crisper typography, cleaner colors, and real dot-matrix icons and pixel timers in the Dot style. Expand smoothly on tap or swipe-down and collapse with swipe-up—with zero cutout artifacts and all tiny arrows removed.",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Quick Return & One-Time 10-Min Delay",
                    description = "While using an allowed essential app, tap Quick Return to jump straight back to Focus Lock under your cat's watchful gaze. Upcoming Session Heads-Up cards also include a one-time Delay 10 min button.",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "White Calibration Screen, Simpler Names & Welcome Setup",
                    description = "Tap Customize in Dynamic Island Settings to open a bright white alignment screen with an always-visible black cutout guide and sleek curvy black cards for instructions and sliders. Islands now use simple everyday names (Focus Cat, Quick Return, Session Heads-Up, Focus Wins, Missed Alerts), and first-time setup includes a dedicated Dynamic Island step.",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Smoother Settings Scrolling & Missed Alerts OK Fix",
                    description = "Fixed sluggish scrolling in Settings, removed the distracting circles around the Welcome icon, and made the OK button inside Missed Alerts fully clear your summary so it never pops up again inside the app.",
                    category = WhatsNewCategory.FIX
                )
            )
        )
    )
}

object FocusWhatsNewRepository {
    private const val PREFS_NAME = "focus_whats_new_prefs"
    private const val KEY_LAST_SEEN_RELEASE_ID = "last_seen_release_id"
    private const val KEY_LAST_SEEN_VERSION_NAME = "last_seen_version_name"
    private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"

    fun getInstalledVersionCode(context: Context): Long {
        val pkgInfo: PackageInfo? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()
        return if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
        } else {
            BuildConfig.VERSION_CODE.toLong()
        }
    }

    /**
     * Returns true when the app has updated since the user last dismissed the What's New sheet:
     * either the installed app version/code changed or [FocusWhatsNewCatalog.CURRENT_RELEASE_ID] advanced.
     */
    fun shouldShowAutoWhatsNew(
        context: Context,
        installedVersionName: String,
        installedVersionCode: Long = getInstalledVersionCode(context),
        currentReleaseId: Int = FocusWhatsNewCatalog.CURRENT_RELEASE_ID
    ): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenReleaseId = prefs.getInt(KEY_LAST_SEEN_RELEASE_ID, 0)
        if (seenReleaseId < currentReleaseId) {
            return true
        }
        val seenVersionName = prefs.getString(KEY_LAST_SEEN_VERSION_NAME, null)
        val seenVersionCode = prefs.getLong(KEY_LAST_SEEN_VERSION_CODE, -1L)
        if (seenVersionName != null && seenVersionName != installedVersionName.trim()) {
            return true
        }
        if (seenVersionCode >= 0L && seenVersionCode != installedVersionCode) {
            return true
        }
        return false
    }

    fun markWhatsNewSeen(
        context: Context,
        installedVersionName: String,
        installedVersionCode: Long = getInstalledVersionCode(context),
        currentReleaseId: Int = FocusWhatsNewCatalog.CURRENT_RELEASE_ID
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_SEEN_RELEASE_ID, currentReleaseId)
            .putString(KEY_LAST_SEEN_VERSION_NAME, installedVersionName.trim())
            .putLong(KEY_LAST_SEEN_VERSION_CODE, installedVersionCode)
            .apply()
    }
}
