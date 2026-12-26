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
    const val CURRENT_RELEASE_ID = 40

    val releases: List<WhatsNewRelease> = listOf(
        WhatsNewRelease(
            releaseId = 40,
            versionLabel = "Latest Update",
            headline = "Sharper Obsidian Glass & Zero Icon Blobs",
            summary = "",
            items = listOf(
                WhatsNewItem(
                    title = "Upgraded Glass to a cleaner obsidian look with sharper edges",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Made Glass the default theme right out of the box",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Let you pick multiple allowed apps at once instead of one by one",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Added a default app icons toggle right inside Allowed Apps",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Made the Share recap image truly full-screen with no awkward top gap",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Fixed peak focus time math so 9–10 actually beats 8–9 when it should",
                    description = "",
                    category = WhatsNewCategory.FIX
                ),
                WhatsNewItem(
                    title = "Stopped Glass menus and boxes from showing everything hiding behind them",
                    description = "",
                    category = WhatsNewCategory.FIX
                ),
                WhatsNewItem(
                    title = "Fixed daily goal % on the Lock screen so it updates live while you focus",
                    description = "",
                    category = WhatsNewCategory.FIX
                ),
                WhatsNewItem(
                    title = "Fixed themed app icons that used to render as mystery solid-color squares",
                    description = "",
                    category = WhatsNewCategory.FIX
                ),
                WhatsNewItem(
                    title = "Paused background animations when your screen is off to save battery",
                    description = "",
                    category = WhatsNewCategory.FIX
                ),
                WhatsNewItem(
                    title = "Removed extra Glass and Solar line clutter across lock and stats pages",
                    description = "",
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
