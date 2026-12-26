package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AllowedApp
import com.example.data.FocusSettingsRepository
import com.example.data.LockAppLayout
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Shared exact lock-screen tray width metrics used by ManualLockScreen,
 * ScheduledLockScreen, and previews.
 */
object LockAppsTrayMetrics {
    const val OUTER_HORIZONTAL_PADDING_DP = 22f
    const val MAX_CONTENT_WIDTH_DP = 400f
    const val TRAY_INNER_HORIZONTAL_PADDING_DP = 16f

    fun computeLockTrayContentWidthDp(screenWidthDp: Float): Float {
        val containerW = minOf(screenWidthDp - (OUTER_HORIZONTAL_PADDING_DP * 2f), MAX_CONTENT_WIDTH_DP)
        return (containerW - (TRAY_INNER_HORIZONTAL_PADDING_DP * 2f)).coerceAtLeast(180f)
    }
}

@Immutable
data class LockPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val accentContent: Color
) {
    companion object {
        val StealthDark = fromFocusTheme(FocusThemePalette.NothingDot)

        fun fromFocusTheme(theme: FocusThemePalette): LockPalette = LockPalette(
            background = theme.background,
            surface = theme.surface,
            surfaceElevated = theme.surfaceElevated,
            border = theme.border,
            primaryText = theme.textPrimary,
            secondaryText = theme.textSecondary,
            accent = theme.primary,
            accentContent = theme.onPrimary
        )

        @Composable
        fun fromMaterialTheme(): LockPalette = fromFocusTheme(LocalFocusTheme.current)
    }
}

@Composable
fun AllowedAppIconBadge(
    app: AllowedApp,
    tint: Color,
    badgeBackground: Color,
    iconSize: Dp = 18.dp,
    containerSize: Dp = 32.dp,
    shape: RoundedCornerShape = CircleShape,
    preloadedIcon: ImageBitmap? = null,
    loadIfMissing: Boolean = false,
    useDefaultAppIcons: Boolean = FocusSettingsRepository.observe(LocalContext.current).collectAsState().value.useDefaultAppIcons
) {
    val context = LocalContext.current
    val activeTheme = LocalFocusTheme.current.theme
    val isPreset = app.packageName.startsWith("__builtin_")
    val effectiveDefaultIcon = useDefaultAppIcons && !isPreset
    val fullColorCache by FocusSettingsRepository.fullColorAppIconsState.collectAsState()
    val monoCache by FocusSettingsRepository.appIconsState.collectAsState()

    val resolvedIcon: ImageBitmap? = if (isPreset) {
        null
    } else if (effectiveDefaultIcon) {
        val key = FocusSettingsRepository.iconCacheKey(app.packageName, activeTheme, useDefaultIcons = true)
        val initial = fullColorCache[key]
            ?: FocusSettingsRepository.getCachedAppIconBitmap(app.packageName, activeTheme, useDefaultIcons = true)
        val asyncLoaded by produceState<ImageBitmap?>(
            initialValue = initial,
            key1 = app.packageName,
            key2 = activeTheme,
            key3 = effectiveDefaultIcon
        ) {
            value = fullColorCache[key]
                ?: FocusSettingsRepository.getCachedAppIconBitmap(app.packageName, activeTheme, useDefaultIcons = true)
                ?: if (loadIfMissing) {
                    FocusSettingsRepository.loadAppIconBitmapAsync(
                        context = context,
                        packageName = app.packageName,
                        theme = activeTheme,
                        useDefaultIcons = true
                    )
                } else {
                    null
                }
        }
        asyncLoaded ?: initial
    } else if (loadIfMissing) {
        val key = FocusSettingsRepository.iconCacheKey(app.packageName, activeTheme, useDefaultIcons = false)
        val initial = preloadedIcon
            ?: monoCache[key]
            ?: FocusSettingsRepository.getCachedAppIconBitmap(app.packageName, activeTheme, useDefaultIcons = false)
        val asyncLoaded by produceState<ImageBitmap?>(
            initialValue = initial,
            key1 = app.packageName,
            key2 = preloadedIcon,
            key3 = activeTheme
        ) {
            if (value == null) {
                value = FocusSettingsRepository.loadAppIconBitmapAsync(
                    context = context,
                    packageName = app.packageName,
                    theme = activeTheme,
                    useDefaultIcons = false
                )
            }
        }
        asyncLoaded
    } else {
        preloadedIcon
            ?: monoCache[FocusSettingsRepository.iconCacheKey(app.packageName, activeTheme, useDefaultIcons = false)]
            ?: FocusSettingsRepository.getCachedAppIconBitmap(app.packageName, activeTheme, useDefaultIcons = false)
    }

    val isLiquidGlass = LocalFocusTheme.current.isLiquidGlass
    Box(
        modifier = Modifier
            .size(containerSize)
            .clip(shape)
            .background(
                if (isLiquidGlass) {
                    Brush.verticalGradient(
                        listOf(Color(0xD910141C), Color(0xEB040508))
                    )
                } else {
                    Brush.verticalGradient(listOf(badgeBackground, badgeBackground))
                },
                shape
            )
            .then(
                if (isLiquidGlass) {
                    Modifier.border(
                        width = 0.9.dp,
                        brush = Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.72f),
                            0.38f to Color.White.copy(alpha = 0.14f),
                            0.62f to Color.White.copy(alpha = 0.08f),
                            1.0f to Color.White.copy(alpha = 0.44f)
                        ),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (resolvedIcon != null) {
            Image(
                bitmap = resolvedIcon,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                colorFilter = if (effectiveDefaultIcon) null else ColorFilter.tint(tint, BlendMode.SrcIn),
                modifier = if (effectiveDefaultIcon) {
                    Modifier.size(iconSize * 1.18f).clip(shape)
                } else {
                    Modifier.size(iconSize * 1.12f)
                }
            )
        } else {
            Icon(
                imageVector = presetIconFor(app.packageName),
                contentDescription = app.label,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

fun presetIconFor(packageName: String): ImageVector = when (packageName) {
    FocusSettingsRepository.PRESET_PHONE_PKG -> Icons.Outlined.Phone
    FocusSettingsRepository.PRESET_GOOGLE_PKG -> Icons.Outlined.Search
    FocusSettingsRepository.PRESET_XIAOMI_PKG -> Icons.Outlined.Home
    else -> Icons.Outlined.Apps
}

private fun testTagForApp(app: AllowedApp): String = when (app.packageName) {
    FocusSettingsRepository.PRESET_PHONE_PKG -> "phone_button"
    FocusSettingsRepository.PRESET_GOOGLE_PKG -> "google_button"
    FocusSettingsRepository.PRESET_XIAOMI_PKG -> "xiaomi_home_button"
    else -> "allowed_app_${app.packageName}"
}

private sealed interface SplitChipSlot {
    data class AppSlot(val app: AllowedApp) : SplitChipSlot
    data class MoreSlot(val remainingApps: List<AllowedApp>) : SplitChipSlot
}

private const val MORE_MENU_ROW_HEIGHT_DP = 44f
private const val MORE_MENU_VERTICAL_PAD_DP = 6f
private const val MORE_MENU_MAX_HEIGHT_DP = 224f

/**
 * Same-window controller for the in-place expanding `+N more` capsule menu.
 * Eliminates Compose `Popup` windows completely so opening/closing causes zero
 * system-bar inset flicker and zero whole-screen bounce.
 */
@Stable
class MoreAppsMorphController internal constructor(
    private val scope: CoroutineScope
) {
    var rootOriginInRoot by mutableStateOf(Offset.Zero)
    var rootSizePx by mutableStateOf(Offset.Zero) // x=width, y=height
    var anchorRectInRoot by mutableStateOf<Rect?>(null)
    var remainingApps by mutableStateOf<List<AllowedApp>>(emptyList())
    var isOpen by mutableStateOf(false)
        private set
    var isClosing by mutableStateOf(false)
        private set

    internal val morphProgress = Animatable(0f)
    internal val scrimProgress = Animatable(0f)
    internal val rowsProgress = Animatable(0f)

    fun open(apps: List<AllowedApp>) {
        if (isOpen || apps.isEmpty() || anchorRectInRoot == null) return
        remainingApps = apps
        isClosing = false
        isOpen = true
        scope.launch {
            morphProgress.snapTo(0f)
            scrimProgress.snapTo(0f)
            rowsProgress.snapTo(0f)
            coroutineScope {
                // Smooth, velvety symmetric expansion upward & downward (no harsh snap or wobble)
                launch {
                    morphProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = 225f
                        )
                    )
                }
                launch {
                    scrimProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 360,
                            easing = CubicBezierEasing(0.18f, 1.0f, 0.30f, 1.0f)
                        )
                    )
                }
                launch {
                    rowsProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 420,
                            easing = CubicBezierEasing(0.18f, 0.96f, 0.28f, 1.0f)
                        )
                    )
                }
            }
        }
    }

    fun close(afterClose: (() -> Unit)? = null) {
        if (!isOpen || isClosing) return
        isClosing = true
        scope.launch {
            coroutineScope {
                // App rows tuck back toward the center line first
                launch {
                    rowsProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = 190,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
                // Capsule top & bottom edges glide smoothly back onto the exact +N more button
                launch {
                    morphProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = 320,
                            easing = CubicBezierEasing(0.38f, 0.0f, 0.16f, 1.0f)
                        )
                    )
                }
                launch {
                    scrimProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = 300,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            }
            isClosing = false
            isOpen = false
            afterClose?.invoke()
        }
    }

    fun forceReset() {
        if (!isOpen) return
        scope.launch {
            morphProgress.snapTo(0f)
            scrimProgress.snapTo(0f)
            rowsProgress.snapTo(0f)
        }
        isClosing = false
        isOpen = false
    }
}

@Composable
fun rememberMoreAppsMorphController(): MoreAppsMorphController {
    val scope = rememberCoroutineScope()
    return remember(scope) { MoreAppsMorphController(scope) }
}

@Composable
fun LockAllowedAppsSection(
    apps: List<AllowedApp>,
    @Suppress("UNUSED_PARAMETER") layout: LockAppLayout = LockAppLayout.SPLIT_CHIPS,
    palette: LockPalette,
    onAppClick: (AllowedApp) -> Unit,
    modifier: Modifier = Modifier,
    isPreview: Boolean = false,
    @Suppress("UNUSED_PARAMETER") pillButtonSizeDp: Int = FocusSettingsRepository.DEFAULT_PILL_BUTTON_SIZE_DP,
    iconCache: Map<String, ImageBitmap> = emptyMap(),
    readFromCacheOnly: Boolean = true,
    onRowCountMeasured: ((Int) -> Unit)? = null,
    morphController: MoreAppsMorphController? = null,
    onMoreClick: () -> Unit = {},
    useDefaultAppIcons: Boolean = FocusSettingsRepository.observe(LocalContext.current).collectAsState().value.useDefaultAppIcons
) {
    if (apps.isEmpty()) return
    val themePalette = LocalFocusTheme.current
    val activeTheme = themePalette.theme
    val haptics = rememberFocusHaptics()

    val hasOverflow = apps.size > 4
    val remainingApps = remember(apps) { if (apps.size > 4) apps.drop(3) else emptyList() }
    val slots: List<SplitChipSlot> = if (hasOverflow) {
        apps.take(3).map { SplitChipSlot.AppSlot(it) } + SplitChipSlot.MoreSlot(remainingApps)
    } else {
        apps.map { SplitChipSlot.AppSlot(it) }
    }
    val rows = slots.chunked(2)
    val chipShape = RoundedCornerShape(50)
    val chipHeight = if (isPreview) 34.dp else 44.dp
    val iconSize = if (isPreview) 14.dp else 16.dp
    val containerSize = if (isPreview) 22.dp else 28.dp
    val labelSize = if (isPreview) 11.sp else 13.sp

    LaunchedEffect(hasOverflow) {
        if (!hasOverflow) {
            morphController?.forceReset()
        }
    }

    if (onRowCountMeasured != null) {
        LaunchedEffect(rows.size) {
            onRowCountMeasured(rows.size)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { slot ->
                    when (slot) {
                        is SplitChipSlot.AppSlot -> {
                            val app = slot.app
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(chipHeight)
                                    .focusGlassPanel(shape = chipShape, palette = themePalette, elevated = true)
                                    .clickable(enabled = !isPreview) {
                                        haptics.tap()
                                        onAppClick(app)
                                    }
                                    .padding(horizontal = 10.dp)
                                    .testTag(testTagForApp(app))
                            ) {
                                AllowedAppIconBadge(
                                    app = app,
                                    tint = palette.accent,
                                    badgeBackground = palette.surface,
                                    iconSize = iconSize,
                                    containerSize = containerSize,
                                    shape = CircleShape,
                                    preloadedIcon = iconCache[FocusSettingsRepository.iconCacheKey(app.packageName, activeTheme, useDefaultAppIcons)],
                                    loadIfMissing = !readFromCacheOnly,
                                    useDefaultAppIcons = useDefaultAppIcons
                                )
                                Text(
                                    text = app.label,
                                    fontSize = labelSize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        is SplitChipSlot.MoreSlot -> {
                            val isReplacedByOverlay = morphController?.isOpen == true
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(chipHeight)
                                    .onGloballyPositioned { coords ->
                                        if (morphController != null && !isPreview && !isReplacedByOverlay) {
                                            morphController.anchorRectInRoot = coords.boundsInRoot()
                                        }
                                    }
                                    // Instant seamless handoff to the identical expanding capsule in the same window
                                    .graphicsLayer { alpha = if (isReplacedByOverlay) 0f else 1f }
                                    .focusGlassPanel(shape = chipShape, palette = themePalette, elevated = true)
                                    .clickable(enabled = !isPreview && !isReplacedByOverlay) {
                                        haptics.tap()
                                        onMoreClick()
                                        morphController?.open(slot.remainingApps)
                                    }
                                    .padding(horizontal = 10.dp)
                                    .testTag("allowed_apps_more_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(containerSize)
                                        .clip(CircleShape)
                                        .background(palette.accent.copy(alpha = 0.16f), CircleShape)
                                        .border(0.6.dp, palette.accent.copy(alpha = 0.32f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Apps,
                                        contentDescription = "+${slot.remainingApps.size} more apps",
                                        tint = palette.accent,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }
                                Text(
                                    text = "+${slot.remainingApps.size} more",
                                    fontSize = labelSize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Same-window liquid morph overlay rendered directly inside the lock screen root `Box`.
 * ZERO `Popup` window -> zero inset flicker, zero whole-screen bounce, 100% pixel-locked handoff
 * where the exact `+N more` pill stretches symmetrically up & down into the remaining-apps list.
 */
@Composable
fun MoreAppsMorphOverlay(
    controller: MoreAppsMorphController,
    palette: FocusThemePalette,
    lockPalette: LockPalette,
    iconCache: Map<String, ImageBitmap>,
    onAppClick: (AllowedApp) -> Unit,
    modifier: Modifier = Modifier,
    useDefaultAppIcons: Boolean = FocusSettingsRepository.observe(LocalContext.current).collectAsState().value.useDefaultAppIcons
) {
    if (!controller.isOpen) return
    val anchor = controller.anchorRectInRoot ?: return
    val remaining = controller.remainingApps
    if (remaining.isEmpty()) return

    val density = LocalDensity.current
    val haptics = rememberFocusHaptics()
    val activeTheme = palette.theme

    val mp = controller.morphProgress.value.coerceIn(0f, 1.08f)
    val mpc = mp.coerceIn(0f, 1f)
    val sc = controller.scrimProgress.value.coerceIn(0f, 1f)
    val rc = controller.rowsProgress.value.coerceIn(0f, 1f)

    // Convert chip bounds into the root Box's exact local coordinate space (0.0px drift!)
    val chipLeftPx = anchor.left - controller.rootOriginInRoot.x
    val chipTopPx = anchor.top - controller.rootOriginInRoot.y
    val chipWidthPx = anchor.width.coerceAtLeast(1f)
    val chipHeightPx = anchor.height.coerceAtLeast(1f)
    val chipCenterYPx = chipTopPx + chipHeightPx * 0.5f

    val rootHeightPx = controller.rootSizePx.y.takeIf { it > 1f }
        ?: with(density) { 800.dp.toPx() }

    val rawMenuHeightDp = (remaining.size * MORE_MENU_ROW_HEIGHT_DP) + (MORE_MENU_VERTICAL_PAD_DP * 2f)
    val targetMenuHeightDp = rawMenuHeightDp.coerceAtMost(MORE_MENU_MAX_HEIGHT_DP).dp
    val targetMenuHeightPx = with(density) { targetMenuHeightDp.toPx() }
    val safeTopPx = with(density) { 52.dp.toPx() }
    val safeBottomPx = with(density) { 28.dp.toPx() }

    // Symmetrical expansion up & down around the exact +N more button center
    val idealTopPx = chipCenterYPx - targetMenuHeightPx * 0.5f
    val targetTopPx = idealTopPx.coerceIn(safeTopPx, (rootHeightPx - targetMenuHeightPx - safeBottomPx).coerceAtLeast(safeTopPx))
    val targetBottomPx = targetTopPx + targetMenuHeightPx

    val curTopPx = chipTopPx + (targetTopPx - chipTopPx) * mp
    val curBottomPx = (chipTopPx + chipHeightPx) + (targetBottomPx - (chipTopPx + chipHeightPx)) * mp
    val curHeightPx = (curBottomPx - curTopPx).coerceAtLeast(chipHeightPx)

    val chipWidthDp = with(density) { chipWidthPx.toDp() }
    val curHeightDp = with(density) { curHeightPx.toDp() }
    val cornerRadiusDp = 22.dp
    val morphedShape = RoundedCornerShape(cornerRadiusDp)

    val canScroll = rawMenuHeightDp > MORE_MENU_MAX_HEIGHT_DP
    val menuScrollState = rememberScrollState()
    val glassBase = palette.modalSurface
    val rowHeightPx = with(density) { MORE_MENU_ROW_HEIGHT_DP.dp.toPx() }
    val menuCenterLocalY = curHeightPx * 0.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.modalScrim.copy(alpha = palette.modalScrim.alpha * sc))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                controller.close()
            }
    ) {
        // The ONE continuous liquid capsule expanding straight out of the +N more button bounds
        Box(
            modifier = Modifier
                .offset { IntOffset(x = chipLeftPx.roundToInt(), y = curTopPx.roundToInt()) }
                .width(chipWidthDp)
                .height(curHeightDp)
                .shadow(
                    elevation = (18f * sc).dp,
                    shape = morphedShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.56f * sc),
                    spotColor = Color.Black.copy(alpha = 0.72f * sc)
                )
                .focusFrostedModalPanel(
                    shape = morphedShape,
                    palette = palette,
                    elevated = false,
                    showOrnaments = false
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* Consume taps inside the menu */ }
                .testTag("allowed_apps_more_menu")
        ) {
            // Subtle sweeping optical sheen gliding cleanly across the glass during expansion
            val sheenAlpha = sin(sc * PI.toFloat()).coerceAtLeast(0f) * 0.16f
            if (sheenAlpha > 0.005f) {
                val sheenOffset = (-0.35f + sc * 1.40f) * curHeightPx
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationY = sheenOffset }
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.45f to Color.White.copy(alpha = sheenAlpha),
                                0.62f to Color(0xFFDDEEFF).copy(alpha = sheenAlpha * 0.55f),
                                1.0f to Color.Transparent
                            )
                        )
                )
            }

            // Original +N more content stays centered & dissolves smoothly as rows unfold outward
            val labelAlpha = (1f - rc / 0.34f).coerceIn(0f, 1f)
            if (labelAlpha > 0.01f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 10.dp)
                        .graphicsLayer {
                            alpha = labelAlpha
                            val s = 0.90f + 0.10f * labelAlpha
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(lockPalette.accent.copy(alpha = 0.16f), CircleShape)
                            .border(0.6.dp, lockPalette.accent.copy(alpha = 0.32f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = null,
                            tint = lockPalette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "+${remaining.size} more",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = lockPalette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Remaining apps unfold symmetrically OUTWARD from the capsule center line!
            val listAlpha = ((rc - 0.06f) / 0.58f).coerceIn(0f, 1f)
            if (listAlpha > 0.01f) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(menuScrollState)
                        .padding(vertical = MORE_MENU_VERTICAL_PAD_DP.dp)
                ) {
                    val midIdx = (remaining.lastIndex) * 0.5f
                    remaining.forEachIndexed { idx, app ->
                        val distFromMid = abs(idx - midIdx).coerceAtMost(3f)
                        val stagger = 0.06f + distFromMid * 0.055f
                        val rowP = ((rc - stagger) / 0.52f).coerceIn(0f, 1f)
                        val rowCenterTarget = (idx + 0.5f) * rowHeightPx
                        val pullFromCenterY = (menuCenterLocalY - rowCenterTarget) * 0.34f * (1f - rowP)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(MORE_MENU_ROW_HEIGHT_DP.dp)
                                .graphicsLayer {
                                    alpha = rowP
                                    translationY = pullFromCenterY
                                    val s = 0.92f + 0.08f * rowP
                                    scaleX = s
                                    scaleY = s
                                }
                                .clickable(enabled = !controller.isClosing) {
                                    haptics.tap()
                                    controller.close { onAppClick(app) }
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("more_menu_app_${app.packageName}")
                        ) {
                            AllowedAppIconBadge(
                                app = app,
                                tint = lockPalette.accent,
                                badgeBackground = lockPalette.surface,
                                iconSize = 16.dp,
                                containerSize = 28.dp,
                                shape = CircleShape,
                                preloadedIcon = iconCache[FocusSettingsRepository.iconCacheKey(app.packageName, activeTheme, useDefaultAppIcons)],
                                loadIfMissing = true,
                                useDefaultAppIcons = useDefaultAppIcons
                            )
                            Text(
                                text = app.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = lockPalette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (idx < remaining.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = Color.White.copy(alpha = 0.09f * rowP),
                                modifier = Modifier.padding(start = 46.dp, end = 12.dp)
                            )
                        }
                    }
                }

                // Subtle scrollable edge fade cues
                if (canScroll && menuScrollState.canScrollBackward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(18.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(glassBase.copy(alpha = 0.92f * sc), Color.Transparent)
                                )
                            )
                    )
                }
                if (canScroll && menuScrollState.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(22.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, glassBase.copy(alpha = 0.94f * sc))
                                )
                            )
                    )
                }
            }
        }
    }
}
