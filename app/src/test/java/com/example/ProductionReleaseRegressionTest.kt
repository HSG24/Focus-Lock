package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.data.AllowedApp
import com.example.data.BackupValidationResult
import com.example.data.FocusBackupManager
import com.example.data.FocusSettingsRepository
import com.example.data.FocusWhatsNewCatalog
import com.example.data.FocusXpState
import com.example.data.LockAppLayout
import com.example.data.ScheduledLockLayoutConfig
import com.example.data.UpdateUiState
import com.example.service.FocusCatEngine
import com.example.service.FocusCatSwatPhase
import com.example.ui.components.ManualLockScreen
import com.example.ui.components.ScenicPageVariant
import com.example.ui.components.ScheduledLockScreen
import com.example.ui.components.ShareRecapCardStudio
import com.example.ui.components.ThemeBackdropLayer
import com.example.ui.components.ThemeScenicBackdropOverlay
import com.example.ui.components.WhatsNewBottomSheet
import com.example.ui.components.scenicLineVisibility
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class ProductionReleaseRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("focus_settings", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("focus_xp_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("focus_stats_cache", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("focus_blocked_notifications", Context.MODE_PRIVATE).edit().clear().commit()
        FocusSettingsRepository.reloadFromPrefs(context)
    }

    @Test
    fun r2_themeBackdropAndScenicOverlay_renderCleanlyAcrossPagesAndPausedAnimations() {
        // Verify exact R2 line-decoration visibility rules across themes and page variants
        for (theme in listOf(AppVisualTheme.LIQUID_GLASS, AppVisualTheme.SOLAR_AMBER)) {
            assertEquals(false to false, scenicLineVisibility(theme, ScenicPageVariant.LOCK))
            assertEquals(false to false, scenicLineVisibility(theme, ScenicPageVariant.STATS))
            assertEquals(false to true, scenicLineVisibility(theme, ScenicPageVariant.SCHEDULE))
            assertEquals(false to true, scenicLineVisibility(theme, ScenicPageVariant.SHARE))
            assertEquals(true to true, scenicLineVisibility(theme, ScenicPageVariant.HOME))
            assertEquals(true to false, scenicLineVisibility(theme, ScenicPageVariant.SETTINGS))
        }
        assertEquals(true to true, scenicLineVisibility(AppVisualTheme.NOTHING_DOT, ScenicPageVariant.LOCK))
        assertEquals(true to true, scenicLineVisibility(AppVisualTheme.NOTHING_DOT, ScenicPageVariant.SCHEDULE))
        assertEquals(true to true, scenicLineVisibility(AppVisualTheme.NOTHING_DOT, ScenicPageVariant.SHARE))
        assertEquals(true to true, scenicLineVisibility(AppVisualTheme.NOTHING_DOT, ScenicPageVariant.HOME))
        assertEquals(true to false, scenicLineVisibility(AppVisualTheme.NOTHING_DOT, ScenicPageVariant.STATS))
        assertEquals(true to false, scenicLineVisibility(AppVisualTheme.NOTHING_DOT, ScenicPageVariant.SETTINGS))

        val variants = listOf(
            ScenicPageVariant.LOCK,
            ScenicPageVariant.STATS,
            ScenicPageVariant.SCHEDULE,
            ScenicPageVariant.SHARE
        )
        val themes = listOf(
            AppVisualTheme.LIQUID_GLASS,
            AppVisualTheme.SOLAR_AMBER,
            AppVisualTheme.NOTHING_DOT
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAnimationsEnabled provides false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    for (theme in themes) {
                        val palette = FocusThemePalette.from(theme)
                        ThemeBackdropLayer(palette = palette)
                        for (variant in variants) {
                            ThemeScenicBackdropOverlay(
                                variant = variant,
                                palette = palette
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun r3_manualAndScheduledLockScreens_updateLiveDailyGoalPercentDynamically() {
        var baseTodayFocusMs by mutableLongStateOf(60L * 60_000L) // 60m out of 120m = 50%
        val now = System.currentTimeMillis()
        val sessionStart30mAgo = now - 30L * 60_000L // +30m elapsed -> 90m / 120m = 75%

        composeRule.setContent {
            MyApplicationTheme(appTheme = AppVisualTheme.LIQUID_GLASS) {
                ManualLockScreen(
                    dailyGoalPercent = 50,
                    currentStreak = 4,
                    allowedApps = emptyList(),
                    appLayout = LockAppLayout.SPLIT_CHIPS,
                    sessionStartTimeMs = sessionStart30mAgo,
                    baseTodayFocusMs = baseTodayFocusMs,
                    dailyGoalMinutes = 120L
                )
            }
        }

        composeRule.waitForIdle()
        // 60m base + 30m elapsed = 90m / 120m -> 75%
        composeRule.onNodeWithText("75%").assertIsDisplayed()

        // Increase base focus to 100m -> 100m + 30m = 130m / 120m = 108% (>100% preserved)
        baseTodayFocusMs = 100L * 60_000L
        composeRule.waitForIdle()
        composeRule.onNodeWithText("108%").assertIsDisplayed()
    }

    @Test
    fun r3_scheduledLockScreen_updatesLiveGoalAndPreservesPreview82Percent() {
        var baseTodayFocusMs by mutableLongStateOf(30L * 60_000L)
        val now = System.currentTimeMillis()
        val start30mAgo = now - 30L * 60_000L
        val endIn30m = now + 30L * 60_000L

        composeRule.setContent {
            MyApplicationTheme(appTheme = AppVisualTheme.SOLAR_AMBER) {
                ScheduledLockScreen(
                    scheduleName = "Deep Focus",
                    timeRangeLabel = "10:00 AM - 11:00 AM",
                    startTimeMs = start30mAgo,
                    endTimeMs = endIn30m,
                    layoutConfig = ScheduledLockLayoutConfig(),
                    dailyGoalPercent = 25,
                    currentStreak = 3,
                    allowedApps = emptyList(),
                    appLayout = LockAppLayout.SPLIT_CHIPS,
                    isPreview = false,
                    baseTodayFocusMs = baseTodayFocusMs,
                    dailyGoalMinutes = 60L
                )
            }
        }

        composeRule.waitForIdle()
        // 30m base + 30m elapsed = 60m / 60m = 100%
        composeRule.onNode(
            hasText("100%") and hasAnyAncestor(hasTestTag("scheduled_tile_goal"))
        ).assertIsDisplayed()

        // 150m base + 30m elapsed = 180m / 60m = 300% (not capped at 100)
        baseTodayFocusMs = 150L * 60_000L
        composeRule.waitForIdle()
        composeRule.onNode(
            hasText("300%") and hasAnyAncestor(hasTestTag("scheduled_tile_goal"))
        ).assertIsDisplayed()
    }

    @Test
    fun r3_scheduledLockScreen_previewPreservesStatic82Percent() {
        val now = System.currentTimeMillis()
        composeRule.setContent {
            MyApplicationTheme(appTheme = AppVisualTheme.NOTHING_DOT) {
                ScheduledLockScreen(
                    scheduleName = "Preview Study",
                    timeRangeLabel = "9:00 AM - 10:00 AM",
                    startTimeMs = now - 45L * 60_000L,
                    endTimeMs = now + 15L * 60_000L,
                    layoutConfig = ScheduledLockLayoutConfig(),
                    dailyGoalPercent = 82,
                    currentStreak = 5,
                    allowedApps = emptyList(),
                    appLayout = LockAppLayout.SPLIT_CHIPS,
                    isPreview = true,
                    baseTodayFocusMs = 0L,
                    dailyGoalMinutes = 60L
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(
            hasText("82%") and hasAnyAncestor(hasTestTag("scheduled_tile_goal"))
        ).assertIsDisplayed()
    }

    @Test
    fun r4_screenOffAnimationGate_andBatteryLifecycleHelpersBehaveCleanly() {
        // 1. FocusCatEngine gates swats & cancels active loops when screen turns off
        FocusCatEngine.setScreenInteractive(false)
        FocusCatEngine.enqueueNotificationSwat(heldCount = false)
        assertEquals(0, FocusCatEngine.state.value.pendingSwatsInQueue)
        assertEquals(FocusCatSwatPhase.NONE, FocusCatEngine.state.value.swatPhase)
        FocusCatEngine.setScreenInteractive(true)

        val (clampedX, clampedY) = LockService.clampBubblePosition(
            x = -100,
            y = 5000,
            viewWidth = 200,
            viewHeight = 100,
            screenWidth = 1080,
            screenHeight = 2400,
            marginPx = 20
        )
        assertEquals(20, clampedX)
        assertEquals(2400 - 100 - 20, clampedY)

        // 2. LocalAnimationsEnabled = false freezes the 1s ManualLockScreen elapsed timer loop,
        //    and toggling back to true resumes live updates immediately.
        var animationsEnabled by mutableStateOf(false)
        val startMs = System.currentTimeMillis() - 10_000L
        composeRule.setContent {
            MyApplicationTheme(
                appTheme = AppVisualTheme.LIQUID_GLASS,
                animationsEnabled = animationsEnabled
            ) {
                ManualLockScreen(
                    dailyGoalPercent = 40,
                    currentStreak = 2,
                    allowedApps = emptyList(),
                    appLayout = LockAppLayout.SPLIT_CHIPS,
                    showSessionTimer = true,
                    sessionStartTimeMs = startMs,
                    baseTodayFocusMs = 20 * 60_000L,
                    dailyGoalMinutes = 100L
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_lock_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("manual_lock_elapsed_text").assertIsDisplayed()
        val frozenText = composeRule.onNodeWithTag("manual_lock_elapsed_text")
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .joinToString("") { it.text }

        // Advance both wall-clock time and Compose clock while screen is off (animationsEnabled = false)
        Thread.sleep(2_100L)
        composeRule.mainClock.advanceTimeBy(4_000L)
        composeRule.waitForIdle()
        val stillFrozenText = composeRule.onNodeWithTag("manual_lock_elapsed_text")
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .joinToString("") { it.text }
        assertEquals("Timer must stay frozen while LocalAnimationsEnabled = false", frozenText, stillFrozenText)

        // Screen turns back on -> animationsEnabled = true -> ticker immediately refreshes elapsed time
        animationsEnabled = true
        composeRule.waitForIdle()
        val resumedText = composeRule.onNodeWithTag("manual_lock_elapsed_text")
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .joinToString("") { it.text }
        assertTrue("Timer should resume advancing once LocalAnimationsEnabled = true (was $frozenText, now $resumedText)", resumedText != frozenText)
    }

    @Test
    fun r7_addAllowedApps_persistsBatchWithoutDuplicates_andRendersInSettings() {
        // Empty collection & blank package names are safely ignored
        FocusSettingsRepository.addAllowedApps(context, emptyList())
        val initialCount = FocusSettingsRepository.getCurrent(context).allowedApps.size
        FocusSettingsRepository.addAllowedApps(
            context,
            listOf(AllowedApp("app_blank", "Blank", "   ", isPreset = false))
        )
        assertEquals(initialCount, FocusSettingsRepository.getCurrent(context).allowedApps.size)

        // Batch add multiple apps at once, including duplicates within the batch and against existing apps
        val batch = listOf(
            AllowedApp("app_calc", "Calculator", "com.android.calculator2", isPreset = false),
            AllowedApp("app_notes", "Notes", "com.example.notes", isPreset = false),
            AllowedApp("app_calc_dup", "Calculator Dup", "com.android.calculator2", isPreset = false),
            AllowedApp("preset_phone_dup", "Phone Dup", FocusSettingsRepository.PRESET_PHONE_PKG, isPreset = true)
        )
        FocusSettingsRepository.addAllowedApps(context, batch)

        val saved = FocusSettingsRepository.getCurrent(context).allowedApps
        assertEquals(1, saved.count { it.packageName == "com.android.calculator2" })
        assertEquals(1, saved.count { it.packageName == "com.example.notes" })
        assertEquals(1, saved.count { it.packageName == FocusSettingsRepository.PRESET_PHONE_PKG })
        val calc = saved.first { it.packageName == "com.android.calculator2" }
        assertEquals("app_calc", calc.id)
        assertEquals("Calculator", calc.label)
        assertFalse(calc.isPreset)
        val notes = saved.first { it.packageName == "com.example.notes" }
        assertEquals("app_notes", notes.id)
        assertEquals("Notes", notes.label)
        assertFalse(notes.isPreset)

        // Verify SettingsScreen Allowed Apps sub-page displays all batch-added apps and supports removal
        composeRule.setContent {
            val observed by FocusSettingsRepository.observe(context).collectAsStateWithLifecycle()
            MyApplicationTheme(
                appTheme = AppVisualTheme.LIQUID_GLASS,
                animationsEnabled = false
            ) {
                SettingsScreen(
                    settingsState = observed,
                    installedVersion = "4.0.0",
                    updateUiState = UpdateUiState.Idle,
                    onCheckForUpdates = {},
                    onOpenUpdateSheet = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_nav_apps_layout").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Calculator").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Notes").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("add_allowed_app_button").performScrollTo().assertIsDisplayed().assertIsEnabled()

        composeRule.onNodeWithTag("remove_app_app_calc").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFalse(FocusSettingsRepository.getCurrent(context).allowedApps.any { it.id == "app_calc" })
    }

    @Test
    fun r7_shareRecapCardStudio_rendersIntegratedTopBarWithoutExternalHeader() {
        var backTapped = false
        var linksTapped = false
        composeRule.setContent {
            MyApplicationTheme(appTheme = AppVisualTheme.LIQUID_GLASS) {
                ShareRecapCardStudio(
                    allSessions = emptyList(),
                    xpState = FocusXpState(),
                    dailyGoalMinutes = 240L,
                    headerContent = null,
                    onBack = { backTapped = true },
                    onOpenYourLinks = { linksTapped = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Recap Card").assertIsDisplayed()
        composeRule.onNodeWithTag("your_links_topbar_button").assertIsDisplayed().performClick()
        assertTrue(linksTapped)
        composeRule.onNodeWithTag("share_back_button").assertIsDisplayed().performClick()
        assertTrue(backTapped)
    }

    @Test
    fun r8_defaultAppIconsPreference_persistsRoundTripsAndSeparatesCaches() {
        assertFalse(FocusSettingsRepository.getCurrent(context).useDefaultAppIcons)

        FocusSettingsRepository.setUseDefaultAppIcons(context, true)
        assertTrue(FocusSettingsRepository.getCurrent(context).useDefaultAppIcons)

        val backupJson = FocusBackupManager.exportToJson(context)
        val validation = FocusBackupManager.validateBackupJson(backupJson)
        assertTrue(validation is BackupValidationResult.Valid)

        FocusSettingsRepository.setUseDefaultAppIcons(context, false)
        assertFalse(FocusSettingsRepository.getCurrent(context).useDefaultAppIcons)

        val applyResult = FocusBackupManager.applyValidatedBackup(
            context,
            (validation as BackupValidationResult.Valid).summary
        )
        assertTrue(applyResult.isSuccess)
        assertTrue(FocusSettingsRepository.getCurrent(context).useDefaultAppIcons)

        // Verify cache keys for monochrome vs full-color never collide
        val monoKey = FocusSettingsRepository.iconCacheKey("com.whatsapp", AppVisualTheme.LIQUID_GLASS, useDefaultIcons = false)
        val colorKey = FocusSettingsRepository.iconCacheKey("com.whatsapp", AppVisualTheme.LIQUID_GLASS, useDefaultIcons = true)
        assertTrue(monoKey != colorKey)
    }

    @Test
    fun r8_monochromeIconProcessor_extractsNonSolidSilhouetteForColoredPlateAndGradientIcons() {
        // Case 1: Saturated red background plate with green center glyph of nearly identical luminance
        // (luminance-only Otsu fails here; Signal 3 border-color Euclidean distance must isolate the glyph).
        val plateBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val plateCanvas = Canvas(plateBmp)
        plateCanvas.drawColor(Color.rgb(175, 40, 40)) // lum ~82
        val glyphPaint = Paint().apply { color = Color.rgb(30, 120, 40) } // lum ~85
        plateCanvas.drawCircle(32f, 32f, 12f, glyphPaint)

        val accent = Color.WHITE
        val plateResult = FocusSettingsRepository.toMonochromeTintedBitmap(
            drawable = BitmapDrawable(context.resources, plateBmp),
            targetPx = 64,
            accentColorArgb = accent
        )
        val plateCenterAlpha = (plateResult.getPixel(32, 32) ushr 24) and 0xFF
        val plateCornerAlpha = (plateResult.getPixel(4, 4) ushr 24) and 0xFF
        assertTrue("Colored-plate center glyph should be opaque ($plateCenterAlpha)", plateCenterAlpha > 180)
        assertTrue("Colored-plate outer border should be transparent ($plateCornerAlpha)", plateCornerAlpha < 40)

        // Case 2: Smooth gradient icon with internal white emblem (must NOT produce a 100% solid filled square)
        val gradBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val gradCanvas = Canvas(gradBmp)
        val gradPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 64f, 64f,
                Color.rgb(255, 110, 64),
                Color.rgb(140, 45, 220),
                Shader.TileMode.CLAMP
            )
        }
        gradCanvas.drawRect(0f, 0f, 64f, 64f, gradPaint)
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        gradCanvas.drawRect(22f, 22f, 42f, 42f, innerPaint)

        val gradResult = FocusSettingsRepository.toMonochromeTintedBitmap(
            drawable = BitmapDrawable(context.resources, gradBmp),
            targetPx = 64,
            accentColorArgb = accent
        )
        var opaqueCount = 0
        var transparentCount = 0
        for (y in 0 until 64) {
            for (x in 0 until 64) {
                val a = (gradResult.getPixel(x, y) ushr 24) and 0xFF
                if (a > 128) opaqueCount++ else if (a < 32) transparentCount++
            }
        }
        assertTrue("Gradient icon must retain foreground pixels ($opaqueCount)", opaqueCount > 50)
        assertTrue("Gradient icon must NOT render as a solid square ($transparentCount transparent pixels)", transparentCount > 500)
    }

    @Test
    fun r10_whatsNewBottomSheet_rendersRelease40HeadingsWithoutDescriptions() {
        composeRule.setContent {
            MyApplicationTheme(appTheme = AppVisualTheme.NOTHING_DOT) {
                WhatsNewBottomSheet(
                    installedVersion = "4.0.0",
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("whats_new_bottom_sheet").assertIsDisplayed()
        val release = FocusWhatsNewCatalog.releases.first()
        assertNotNull(release)
        composeRule.onNodeWithText(release.headline).assertIsDisplayed()
        composeRule.onNodeWithTag("whats_new_section_new").assertIsDisplayed()
        composeRule.onNodeWithTag("whats_new_section_fixes").performScrollTo().assertIsDisplayed()
    }
}
