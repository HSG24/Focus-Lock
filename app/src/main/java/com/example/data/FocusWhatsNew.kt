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
    const val CURRENT_RELEASE_ID = 32

    val releases: List<WhatsNewRelease> = listOf(
        WhatsNewRelease(
            releaseId = 32,
            versionLabel = "Latest Update",
            headline = "Work Tracking, Richer Stats & Navigation Redesign",
            summary = "",
            items = listOfNotNull(
                WhatsNewItem(
                    title = "Work & subject selection on Home, Lock Screen & Schedules",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Subjects filter, donut breakdown & Focus Rhythm on Stats",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Redesigned Day / Week / Month & quick-reset date bar on Stats",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Animated nav bar icons & redesigned floating pill bar",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Streamlined minimal Settings hub with quick studio tiles",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Uniform Stats metric tiles & decluttered Subjects header",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Compact Focus Rhythm tiles",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                WhatsNewItem(
                    title = "Proportional compact floating pill bar",
                    description = "",
                    category = WhatsNewCategory.NEW
                ),
                if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                    WhatsNewItem(
                        title = "Seamless Dynamic Island collapse animation, touch priority & Quiz Cat alignment",
                        description = "",
                        category = WhatsNewCategory.FIX
                    )
                } else {
                    null
                },
                WhatsNewItem(
                    title = "Fixed Gemini first-launch closing from Essential Apps",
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
