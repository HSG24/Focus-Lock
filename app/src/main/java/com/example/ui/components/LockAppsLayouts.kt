package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.data.AllowedApp
import com.example.data.FocusSettingsRepository
import com.example.data.LockAppLayout
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
        val StealthDark = LockPalette(
            background = Color(0xFF000000),
            surface = Color(0xFF141416),
            surfaceElevated = Color(0xFF1B1B1D),
            border = Color(0xFF28282C),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFF9A9AA3),
            accent = Color(0xFFFF1E27),
            accentContent = Color(0xFFFFFFFF)
        )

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
    loadIfMissing: Boolean = false
) {
    val resolvedIcon: ImageBitmap? = if (loadIfMissing) {
        val context = LocalContext.current
        val initial = preloadedIcon ?: FocusSettingsRepository.getCachedAppIconBitmap(app.packageName)
        val asyncLoaded by produceState<ImageBitmap?>(
            initialValue = initial,
            key1 = app.packageName,
            key2 = preloadedIcon
        ) {
            if (value == null && !app.packageName.startsWith("__builtin_")) {
                value = FocusSettingsRepository.loadAppIconBitmapAsync(context, app.packageName)
            }
        }
        asyncLoaded
    } else {
        preloadedIcon ?: FocusSettingsRepository.getCachedAppIconBitmap(app.packageName)
    }

    Box(
        modifier = Modifier
            .size(containerSize)
            .clip(shape)
            .background(badgeBackground, shape),
        contentAlignment = Alignment.Center
    ) {
        if (resolvedIcon != null) {
            Image(
                bitmap = resolvedIcon,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(tint, BlendMode.SrcIn),
                modifier = Modifier.size(iconSize * 1.12f)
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
    onMoreClick: () -> Unit = {}
) {
    if (apps.isEmpty()) return
    val themePalette = LocalFocusTheme.current
    val activeTheme = themePalette.theme
    val haptics = rememberFocusHaptics()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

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

    // In-place iOS morphing state for the +N more chip
    var showMorePopup by remember { mutableStateOf(false) }
    var moreAnchorBounds by remember { mutableStateOf<IntRect?>(null) }
    val morphProgress = remember { Animatable(0f) }

    fun openMoreMenu() {
        if (remainingApps.isEmpty() || isPreview) return
        haptics.tap()
        onMoreClick()
        showMorePopup = true
        scope.launch {
            morphProgress.snapTo(0f)
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 380f
                )
            )
        }
    }

    fun closeMoreMenu(afterClose: (() -> Unit)? = null) {
        if (!showMorePopup) {
            afterClose?.invoke()
            return
        }
        scope.launch {
            morphProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            )
            showMorePopup = false
            afterClose?.invoke()
        }
    }

    LaunchedEffect(hasOverflow) {
        if (!hasOverflow && showMorePopup) {
            morphProgress.snapTo(0f)
            showMorePopup = false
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
                                    preloadedIcon = iconCache[FocusSettingsRepository.iconCacheKey(app.packageName, activeTheme)],
                                    loadIfMissing = !readFromCacheOnly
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
                            val sourceAlpha = if (showMorePopup) {
                                (1f - morphProgress.value.coerceIn(0f, 1f) * 3.5f).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(chipHeight)
                                    .onGloballyPositioned { coords ->
                                        val b = coords.boundsInRoot()
                                        moreAnchorBounds = IntRect(
                                            left = b.left.roundToInt(),
                                            top = b.top.roundToInt(),
                                            right = b.right.roundToInt(),
                                            bottom = b.bottom.roundToInt()
                                        )
                                    }
                                    .graphicsLayer { alpha = sourceAlpha }
                                    .focusGlassPanel(shape = chipShape, palette = themePalette, elevated = true)
                                    .clickable(enabled = !isPreview && !showMorePopup) {
                                        openMoreMenu()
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

    // In-place iOS morphing menu expanding strictly to the +N more button width, slightly above & below it.
    val anchorRect = moreAnchorBounds
    if (showMorePopup && !isPreview && anchorRect != null && remainingApps.isNotEmpty()) {
        val rawMenuHeightDp = (remainingApps.size * MORE_MENU_ROW_HEIGHT_DP) + (MORE_MENU_VERTICAL_PAD_DP * 2f)
        val menuTargetHeightDp = rawMenuHeightDp.coerceAtMost(MORE_MENU_MAX_HEIGHT_DP).dp
        val menuWidthDp = with(density) { anchorRect.width.toDp() }.coerceAtLeast(120.dp)
        val menuHeightPx = with(density) { menuTargetHeightDp.toPx() }.roundToInt()
        val fullScreenH = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }.roundToInt()
        val fullScreenW = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }.roundToInt()
        val marginTopPx = with(density) { 48.dp.toPx() }.roundToInt()
        val marginBottomPx = with(density) { 24.dp.toPx() }.roundToInt()

        // Full-screen overlay popup lets us draw a subtle dismissible scrim + position the morphed
        // menu at the exact X/W bounds of the +N more button (expanding ~68% above & ~32% below).
        val fullscreenPositionProvider = remember {
            object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize
                ): IntOffset = IntOffset.Zero
            }
        }

        val anchorCenterY = anchorRect.top + anchorRect.height / 2
        val targetTopPx = (anchorCenterY - (menuHeightPx * 0.68f).roundToInt())
            .coerceIn(marginTopPx, (fullScreenH - menuHeightPx - marginBottomPx).coerceAtLeast(marginTopPx))
        val targetLeftPx = anchorRect.left.coerceIn(0, (fullScreenW - anchorRect.width).coerceAtLeast(0))

        Popup(
            popupPositionProvider = fullscreenPositionProvider,
            onDismissRequest = { closeMoreMenu() },
            properties = PopupProperties(
                focusable = true,
                dismissOnBackPress = true,
                dismissOnClickOutside = true,
                clippingEnabled = false
            )
        ) {
            val rawP = morphProgress.value
            val p = rawP.coerceIn(0f, 1.12f)
            val pc = rawP.coerceIn(0f, 1f)
            val curHeightPx = (anchorRect.height + (menuHeightPx - anchorRect.height) * p)
                .coerceAtLeast(anchorRect.height.toFloat())
            val curHeightDp = with(density) { curHeightPx.toDp() }
            val curTopPx = (anchorRect.top + (targetTopPx - anchorRect.top) * p).roundToInt()
            val curCornerDp = (22f - 2f * pc).coerceIn(18f, 24f).dp
            val morphedShape = RoundedCornerShape(curCornerDp)
            val menuScrollState = rememberScrollState()
            val canScroll = rawMenuHeightDp > MORE_MENU_MAX_HEIGHT_DP

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.40f * pc))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        closeMoreMenu()
                    }
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = targetLeftPx, y = curTopPx) }
                        .width(menuWidthDp)
                        .height(curHeightDp)
                        .shadow(
                            elevation = (18f * pc).dp,
                            shape = morphedShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.55f),
                            spotColor = Color.Black.copy(alpha = 0.72f)
                        )
                        .clip(morphedShape)
                        .background(
                            color = if (themePalette.isLiquidGlass) {
                                Color(0xEC161B26)
                            } else {
                                themePalette.surfaceElevated.copy(alpha = 0.96f)
                            },
                            shape = morphedShape
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.22f * pc + 0.08f),
                                0.45f to themePalette.borderHighlight.copy(alpha = 0.55f),
                                1.0f to themePalette.border.copy(alpha = 0.45f)
                            ),
                            shape = morphedShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* Consume taps inside the menu so scrim dismiss doesn't fire */ }
                        .testTag("allowed_apps_more_menu")
                ) {
                    // Ghost +N more chip label cross-fades cleanly out at start of morph
                    val chipLabelAlpha = (1f - pc / 0.28f).coerceIn(0f, 1f)
                    if (chipLabelAlpha > 0.01f) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chipHeight)
                                .padding(horizontal = 10.dp)
                                .graphicsLayer {
                                    alpha = chipLabelAlpha
                                    scaleX = 1f - (1f - chipLabelAlpha) * 0.06f
                                    scaleY = 1f - (1f - chipLabelAlpha) * 0.06f
                                }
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
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(iconSize)
                                )
                            }
                            Text(
                                text = "+${remainingApps.size} more",
                                fontSize = labelSize,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Remaining apps ONLY (never duplicates the 3 pinned chips!)
                    val listRevealAlpha = ((pc - 0.14f) / 0.55f).coerceIn(0f, 1f)
                    if (listRevealAlpha > 0.01f) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(menuScrollState)
                                .padding(vertical = MORE_MENU_VERTICAL_PAD_DP.dp)
                        ) {
                            remainingApps.forEachIndexed { idx, app ->
                                val staggerStart = (0.14f + (idx.coerceAtMost(5) * 0.045f))
                                val rowProgress = ((pc - staggerStart) / 0.42f).coerceIn(0f, 1f)
                                val rowSlidePx = with(density) { (8f * (1f - rowProgress)).dp.toPx() }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(MORE_MENU_ROW_HEIGHT_DP.dp)
                                        .graphicsLayer {
                                            alpha = rowProgress
                                            translationY = rowSlidePx
                                            scaleX = 0.94f + 0.06f * rowProgress
                                            scaleY = 0.94f + 0.06f * rowProgress
                                        }
                                        .clickable {
                                            haptics.tap()
                                            closeMoreMenu { onAppClick(app) }
                                        }
                                        .padding(horizontal = 10.dp)
                                        .testTag("more_menu_app_${app.packageName}")
                                ) {
                                    AllowedAppIconBadge(
                                        app = app,
                                        tint = palette.accent,
                                        badgeBackground = palette.surface,
                                        iconSize = iconSize,
                                        containerSize = containerSize,
                                        shape = CircleShape,
                                        preloadedIcon = iconCache[FocusSettingsRepository.iconCacheKey(app.packageName, activeTheme)],
                                        loadIfMissing = !readFromCacheOnly
                                    )
                                    Text(
                                        text = app.label,
                                        fontSize = labelSize,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (idx < remainingApps.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = themePalette.border.copy(alpha = 0.40f * rowProgress),
                                        modifier = Modifier.padding(start = 46.dp, end = 12.dp)
                                    )
                                }
                            }
                        }

                        // Subtle edge fade cues when scrollable
                        if (canScroll && menuScrollState.canScrollBackward) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                (if (themePalette.isLiquidGlass) Color(0xEC161B26) else themePalette.surfaceElevated).copy(alpha = 0.92f * pc),
                                                Color.Transparent
                                            )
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
                                            listOf(
                                                Color.Transparent,
                                                (if (themePalette.isLiquidGlass) Color(0xEC161B26) else themePalette.surfaceElevated).copy(alpha = 0.94f * pc)
                                            )
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
