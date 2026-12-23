package com.example.ui.screens

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CatFurSkin
import com.example.data.FocusCatCustomizationRepository
import com.example.data.FocusRank
import com.example.data.FocusXpState
import com.example.service.CatTouchZone
import com.example.service.FocusCatExpression
import com.example.service.FocusCatMood
import com.example.service.FocusCatPose
import com.example.service.FocusCatState
import com.example.ui.components.GingerTabbyFullBodyStage
import com.example.ui.components.ScenicPageVariant
import com.example.ui.components.ThemeBackdropLayer
import com.example.ui.components.ThemeScenicBackdropOverlay
import com.example.ui.components.ThemedDivider
import com.example.ui.components.focusGlassPanel
import com.example.ui.components.rankBadgeDrawableRes
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Full-screen standalone XP Tier & Companion Fur Skins page opened from the Home / Stats XP cards.
 * Displays tier badge progress, daily midnight penalty guard, the 5 Focus Cat Fur Skins
 * (Ginger Tabby default; Lilac Mist, Strawberry Cream, Snow Cloud & Matcha Mochi permanently
 * unlocked by rank, with live locked-skin previewing), and the 6-tier ladder.
 */
@Composable
fun RankCardScreen(
    xpState: FocusXpState,
    dailyGoalMinutes: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val customization by FocusCatCustomizationRepository.observe(context).collectAsStateWithLifecycle()

    val bgColorArgb = palette.background.toArgb()
    val useLightSystemBars = palette.background.luminance() > 0.5f

    // Force the hosting Compose Dialog window to be true edge-to-edge fullscreen so the
    // underlying screen never peeks through behind the status bar, cutout, or theme padding.
    SideEffect {
        val dialogWindow = findDialogWindow(view.parent) ?: return@SideEffect
        var needsInsetsRefresh = false

        val decorView = dialogWindow.decorView
        if (decorView.paddingLeft != 0 || decorView.paddingTop != 0 ||
            decorView.paddingRight != 0 || decorView.paddingBottom != 0
        ) {
            decorView.setPadding(0, 0, 0, 0)
            needsInsetsRefresh = true
        }
        val contentView = dialogWindow.findViewById<View>(android.R.id.content)
        if (contentView != null && (
                contentView.paddingLeft != 0 || contentView.paddingTop != 0 ||
                    contentView.paddingRight != 0 || contentView.paddingBottom != 0
                )
        ) {
            contentView.setPadding(0, 0, 0, 0)
            needsInsetsRefresh = true
        }

        val currentBg = decorView.background as? ColorDrawable
        if (currentBg == null || currentBg.color != bgColorArgb) {
            dialogWindow.setBackgroundDrawable(ColorDrawable(bgColorArgb))
        }

        val attrs = dialogWindow.attributes
        val desiredCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        } else {
            0
        }
        val hasDimFlag = (attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0
        val requiredFlags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
        val missingRequiredFlags = (attrs.flags and requiredFlags) != requiredFlags
        val needsCutoutUpdate = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            attrs.layoutInDisplayCutoutMode != desiredCutoutMode
        val needsAttrsUpdate = attrs.width != ViewGroup.LayoutParams.MATCH_PARENT ||
            attrs.height != ViewGroup.LayoutParams.MATCH_PARENT ||
            attrs.gravity != Gravity.FILL ||
            attrs.x != 0 ||
            attrs.y != 0 ||
            attrs.horizontalMargin != 0f ||
            attrs.verticalMargin != 0f ||
            attrs.dimAmount != 0f ||
            hasDimFlag ||
            missingRequiredFlags ||
            needsCutoutUpdate

        if (needsAttrsUpdate) {
            dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            dialogWindow.addFlags(requiredFlags)
            dialogWindow.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialogWindow.setGravity(Gravity.FILL)
            dialogWindow.attributes = dialogWindow.attributes.apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                height = ViewGroup.LayoutParams.MATCH_PARENT
                gravity = Gravity.FILL
                x = 0
                y = 0
                horizontalMargin = 0f
                verticalMargin = 0f
                dimAmount = 0f
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = desiredCutoutMode
                }
            }
            WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
            needsInsetsRefresh = true
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            @Suppress("DEPRECATION")
            if (dialogWindow.statusBarColor != android.graphics.Color.TRANSPARENT) {
                @Suppress("DEPRECATION")
                dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
            }
            @Suppress("DEPRECATION")
            if (dialogWindow.navigationBarColor != android.graphics.Color.TRANSPARENT) {
                @Suppress("DEPRECATION")
                dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (dialogWindow.isStatusBarContrastEnforced) {
                dialogWindow.isStatusBarContrastEnforced = false
            }
            if (dialogWindow.isNavigationBarContrastEnforced) {
                dialogWindow.isNavigationBarContrastEnforced = false
            }
        }

        val insetsController = WindowCompat.getInsetsController(dialogWindow, decorView)
        if (insetsController.isAppearanceLightStatusBars != useLightSystemBars) {
            insetsController.isAppearanceLightStatusBars = useLightSystemBars
        }
        if (insetsController.isAppearanceLightNavigationBars != useLightSystemBars) {
            insetsController.isAppearanceLightNavigationBars = useLightSystemBars
        }
        if (needsInsetsRefresh) {
            ViewCompat.requestApplyInsets(decorView)
        }
    }

    LaunchedEffect(xpState.totalXp) {
        FocusCatCustomizationRepository.syncUnlocksForXp(context, xpState.totalXp)
    }

    val nextRank = remember(xpState.rank) {
        val entries = FocusRank.entries
        val idx = entries.indexOf(xpState.rank)
        if (idx >= 0 && idx < entries.lastIndex) entries[idx + 1] else null
    }

    val goalMs = dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
    val remainingMs = (goalMs - xpState.todayFocusMs).coerceAtLeast(0L)
    val goalSafe = remainingMs == 0L

    val animatedXpProgress by animateFloatAsState(
        targetValue = xpState.progressToNextRank.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "rank_screen_xp_progress"
    )
    val barBrush = remember(palette) {
        Brush.horizontalGradient(listOf(palette.primaryDeep, palette.primary))
    }

    // Local preview skin lets users inspect locked coats on the live stage without equipping them.
    var previewedSkin by remember { mutableStateOf(customization.equippedSkin) }
    val isPreviewedUnlocked = customization.isUnlocked(previewedSkin)
    val isPreviewedEquipped = customization.equippedSkin == previewedSkin

    // Local interactive stage state so touching the preview cat animates live with any previewed skin
    var previewCatState by remember {
        mutableStateOf(
            FocusCatState(
                mood = FocusCatMood.CALM,
                pose = FocusCatPose.SITTING,
                expression = FocusCatExpression.NEUTRAL,
                pupilDilation = 0.64f,
                moodCaption = "Tap to pet your companion"
            )
        )
    }
    LaunchedEffect(previewCatState.heartBurstSeq, previewCatState.tailPuffedUntilMs, previewCatState.pawPullUntilMs, previewCatState.bellyGuardUntilMs) {
        if (previewCatState.mood != FocusCatMood.CALM || previewCatState.pose != FocusCatPose.SITTING || previewCatState.headBendAmount > 0f) {
            delay(2_100L)
            previewCatState = previewCatState.copy(
                mood = FocusCatMood.CALM,
                pose = FocusCatPose.SITTING,
                expression = FocusCatExpression.NEUTRAL,
                headBendAmount = 0f,
                backArchAmount = 0f,
                tailPuffedUntilMs = 0L,
                bellyGuardUntilMs = 0L,
                pawPullUntilMs = 0L,
                moodCaption = if (isPreviewedUnlocked) previewedSkin.tagline else "Preview only · not equipped"
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("rank_card_screen")
    ) {
        ThemeBackdropLayer(palette = palette)
        ThemeScenicBackdropOverlay(
            palette = palette,
            variant = ScenicPageVariant.STATS,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 14.dp, end = 20.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(0.8.dp, palette.border, CircleShape)
                            .clickable {
                                haptics.tick()
                                onBack()
                            }
                            .testTag("rank_screen_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "FOCUS TIER",
                            fontFamily = palette.displayFont,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Rank progression & companion coats",
                            fontSize = 11.5.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${xpState.totalXp} XP",
                            fontFamily = palette.numeralFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary
                        )
                    }
                }
            }

            // Hero Tier & XP Progress Card
            val cardShape = remember { RoundedCornerShape(28.dp) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGlassPanel(shape = cardShape, palette = palette, elevated = false)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(palette.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = rankBadgeDrawableRes(xpState.rank)),
                                contentDescription = xpState.rank.title,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = xpState.rank.title.uppercase(Locale.US),
                                fontFamily = palette.displayFont,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${xpState.rank.badgeCode} · ${xpState.currentStreak}D STREAK",
                                fontFamily = JetBrainsMono,
                                fontSize = 10.5.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.surfaceElevated)
                    ) {
                        if (animatedXpProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        scaleX = animatedXpProgress.coerceAtLeast(0.03f)
                                    }
                                    .clip(RoundedCornerShape(50))
                                    .background(barBrush)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (nextRank != null) {
                                "${xpState.xpToNextRank} XP to ${nextRank.title}"
                            } else {
                                "MAX TIER ACHIEVED"
                            },
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "+10 XP/hr • +100 goal",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (goalSafe) palette.success.copy(alpha = 0.14f) else palette.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_goal_penalty_status")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (goalSafe) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (goalSafe) palette.success else palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        val remainingMins = (remainingMs / 60_000L).coerceAtLeast(1L)
                        val remHrs = remainingMins / 60L
                        val remMins = remainingMins % 60L
                        val remStr = if (remHrs > 0) "${remHrs}h ${remMins}m" else "${remMins}m"

                        Text(
                            text = if (goalSafe) {
                                "SAFE • Today's Goal Met (+100 XP bonus)"
                            } else {
                                "$remStr left before -150 XP midnight penalty"
                            },
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (goalSafe) palette.success else palette.primary
                        )
                    }
                }
            }

            // Fur Skins Showcase & Live Companion Coat Stage
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGlassPanel(shape = cardShape, palette = palette, elevated = false)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "COMPANION FUR SKINS",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp,
                            color = palette.textSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = previewedSkin.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when {
                                    isPreviewedEquipped -> palette.primary.copy(alpha = 0.16f)
                                    isPreviewedUnlocked -> palette.success.copy(alpha = 0.14f)
                                    else -> palette.surfaceElevated
                                }
                            ) {
                                Text(
                                    text = when {
                                        isPreviewedEquipped -> "EQUIPPED"
                                        isPreviewedUnlocked -> "UNLOCKED"
                                        else -> "LOCKED"
                                    },
                                    fontFamily = JetBrainsMono,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isPreviewedEquipped -> palette.primary
                                        isPreviewedUnlocked -> palette.success
                                        else -> palette.textSecondary
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${customization.unlockedCount}/${CatFurSkin.entries.size} UNLOCKED",
                            fontFamily = JetBrainsMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Live Pettable Cat Preview in Selected Fur Skin (supports previewing locked coats safely)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0B0C10), Color(0xFF040507))
                            )
                        )
                        .border(0.8.dp, palette.border.copy(alpha = 0.55f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    GingerTabbyFullBodyStage(
                        catState = previewCatState,
                        skinOverride = previewedSkin,
                        onPet = { normX ->
                            haptics.tick()
                            val now = System.currentTimeMillis()
                            previewCatState = previewCatState.copy(
                                mood = FocusCatMood.PURRING,
                                expression = FocusCatExpression.HAPPY_SQUINT,
                                headBendAmount = 0.85f,
                                heartBurstSeq = previewCatState.heartBurstSeq + 1L,
                                purrUntilMs = now + 1_900L,
                                lookX = ((normX - 0.5f) * 1.4f).coerceIn(-0.7f, 0.7f),
                                moodCaption = "Purring in ${previewedSkin.title}"
                            )
                        },
                        onTouchZone = { zone, normX, _ ->
                            haptics.tick()
                            val now = System.currentTimeMillis()
                            previewCatState = when (zone) {
                                CatTouchZone.HEAD, CatTouchZone.CHIN -> previewCatState.copy(
                                    mood = FocusCatMood.PURRING,
                                    expression = FocusCatExpression.HAPPY_SQUINT,
                                    headBendAmount = 0.88f,
                                    backArchAmount = 0f,
                                    heartBurstSeq = previewCatState.heartBurstSeq + 1L,
                                    purrUntilMs = now + 2_000L,
                                    lookX = ((normX - 0.5f) * 1.3f).coerceIn(-0.6f, 0.6f),
                                    moodCaption = "Purring happily"
                                )
                                CatTouchZone.BACK -> previewCatState.copy(
                                    mood = FocusCatMood.PURRING,
                                    expression = FocusCatExpression.HAPPY_SQUINT,
                                    backArchAmount = 0.85f,
                                    headBendAmount = 0f,
                                    heartBurstSeq = previewCatState.heartBurstSeq + 1L,
                                    purrUntilMs = now + 1_900L,
                                    moodCaption = "Comfy back pets"
                                )
                                CatTouchZone.TAIL -> previewCatState.copy(
                                    mood = FocusCatMood.SUSPICIOUS,
                                    expression = FocusCatExpression.CRINGE,
                                    tailPuffedUntilMs = now + 2_000L,
                                    moodCaption = "Hey! Tail off!"
                                )
                                CatTouchZone.PAW -> previewCatState.copy(
                                    mood = FocusCatMood.ALERT,
                                    expression = FocusCatExpression.SUSPICIOUS,
                                    pawPullUntilMs = now + 1_900L,
                                    pulledLeftPaw = normX < 0.5f,
                                    moodCaption = "No touching the beans!"
                                )
                                CatTouchZone.BELLY -> previewCatState.copy(
                                    mood = FocusCatMood.ALERT,
                                    expression = FocusCatExpression.STARTLED,
                                    bellyGuardUntilMs = now + 1_900L,
                                    moodCaption = "Belly trap!"
                                )
                                CatTouchZone.NONE -> previewCatState
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!isPreviewedUnlocked) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xCC111318),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, start = 10.dp, end = 10.dp)
                                .border(0.9.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                                .testTag("cat_skin_locked_preview_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Locked",
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "LOCKED · ${previewedSkin.requiredTier.uppercase(Locale.US)} (${previewedSkin.requiredXp} XP)",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = previewCatState.moodCaption,
                            fontFamily = JetBrainsMono,
                            fontSize = 9.5.sp,
                            color = Color.White.copy(alpha = 0.64f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                // Compact Horizontal Scrollable Coat Gallery (tap any coat to preview; unlocked coats also equip)
                val galleryScrollState = rememberScrollState()
                val tileShape = remember { RoundedCornerShape(20.dp) }
                val swatchTileShape = remember { RoundedCornerShape(14.dp) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(galleryScrollState)
                        .testTag("cat_skin_gallery"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CatFurSkin.entries.forEach { skin ->
                        val unlocked = customization.isUnlocked(skin)
                        val equipped = customization.equippedSkin == skin
                        val selectedForPreview = previewedSkin == skin

                        Column(
                            modifier = Modifier
                                .width(100.dp)
                                .clip(tileShape)
                                .background(
                                    when {
                                        selectedForPreview && equipped -> palette.primaryContainer.copy(alpha = 0.72f)
                                        selectedForPreview -> palette.surfaceElevated.copy(alpha = 0.96f)
                                        unlocked -> palette.surfaceElevated.copy(alpha = 0.68f)
                                        else -> palette.surfaceElevated.copy(alpha = 0.42f)
                                    }
                                )
                                .border(
                                    width = if (selectedForPreview) 1.6.dp else 0.8.dp,
                                    color = when {
                                        selectedForPreview -> palette.primary
                                        equipped -> palette.primary.copy(alpha = 0.55f)
                                        unlocked -> palette.borderHighlight
                                        else -> palette.border.copy(alpha = 0.65f)
                                    },
                                    shape = tileShape
                                )
                                .clickable {
                                    previewedSkin = skin
                                    if (unlocked) {
                                        haptics.segment()
                                        FocusCatCustomizationRepository.equipSkin(context, skin, xpState.totalXp)
                                        previewCatState = previewCatState.copy(
                                            mood = FocusCatMood.PURRING,
                                            expression = FocusCatExpression.HAPPY_SQUINT,
                                            heartBurstSeq = previewCatState.heartBurstSeq + 1L,
                                            purrUntilMs = System.currentTimeMillis() + 1_600L,
                                            moodCaption = "Equipped ${skin.title}!"
                                        )
                                    } else {
                                        haptics.tick()
                                        previewCatState = previewCatState.copy(
                                            mood = FocusCatMood.CALM,
                                            expression = FocusCatExpression.NEUTRAL,
                                            headBendAmount = 0f,
                                            backArchAmount = 0f,
                                            moodCaption = "Preview only · not equipped"
                                        )
                                    }
                                }
                                .padding(8.dp)
                                .testTag("cat_skin_${skin.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // Tonal Swatch Stage Tile with cute stylized cat-ear medallion & corner badge
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clip(swatchTileShape)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(skin.previewFurHex).copy(alpha = if (unlocked) 0.22f else 0.13f),
                                                palette.background.copy(alpha = 0.45f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .graphicsLayer { alpha = if (unlocked) 1f else 0.72f }
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    val cx = w * 0.5f
                                    val cy = h * 0.58f
                                    val r = minOf(w, h) * 0.36f
                                    val furColor = Color(skin.previewFurHex)
                                    val bibColor = Color(skin.previewBibHex)
                                    val stripeColor = Color(skin.previewStripeHex)
                                    val outlineColor = Color(skin.previewOutlineHex)
                                    val strokeW = 1.4.dp.toPx()

                                    // Cute pointed ears tucked seamlessly into the circular head
                                    val leftEar = Path().apply {
                                        moveTo(cx - r * 0.80f, cy - r * 0.24f)
                                        lineTo(cx - r * 0.68f, cy - r * 1.18f)
                                        lineTo(cx - r * 0.14f, cy - r * 0.78f)
                                        close()
                                    }
                                    val rightEar = Path().apply {
                                        moveTo(cx + r * 0.80f, cy - r * 0.24f)
                                        lineTo(cx + r * 0.68f, cy - r * 1.18f)
                                        lineTo(cx + r * 0.14f, cy - r * 0.78f)
                                        close()
                                    }
                                    drawPath(leftEar, color = furColor)
                                    drawPath(
                                        leftEar,
                                        color = outlineColor,
                                        style = Stroke(width = strokeW, join = StrokeJoin.Round)
                                    )
                                    drawPath(rightEar, color = furColor)
                                    drawPath(
                                        rightEar,
                                        color = outlineColor,
                                        style = Stroke(width = strokeW, join = StrokeJoin.Round)
                                    )

                                    // Circular coat medallion head
                                    drawCircle(color = furColor, radius = r, center = Offset(cx, cy))
                                    // Cream bib / muzzle patch
                                    drawCircle(
                                        color = bibColor,
                                        radius = r * 0.54f,
                                        center = Offset(cx, cy + r * 0.34f)
                                    )
                                    // Forehead tabby stripe
                                    drawLine(
                                        color = stripeColor,
                                        start = Offset(cx, cy - r * 0.74f),
                                        end = Offset(cx, cy - r * 0.20f),
                                        strokeWidth = 2.6.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawCircle(
                                        color = outlineColor,
                                        radius = r,
                                        center = Offset(cx, cy),
                                        style = Stroke(width = strokeW)
                                    )
                                }

                                // Corner status badge: check when equipped on island, lock when locked
                                if (equipped || !unlocked) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (equipped) palette.primary else Color(0xBF121419)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (equipped) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                                            contentDescription = if (equipped) "Equipped" else "Locked",
                                            tint = if (equipped) palette.onPrimary else Color.White.copy(alpha = 0.88f),
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = skin.title,
                                fontSize = 11.sp,
                                fontWeight = if (selectedForPreview || equipped) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (unlocked || selectedForPreview) palette.textPrimary else palette.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 13.sp,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.height(26.dp)
                            )

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when {
                                    equipped -> palette.primary.copy(alpha = 0.16f)
                                    unlocked -> palette.success.copy(alpha = 0.14f)
                                    else -> palette.background.copy(alpha = 0.55f)
                                }
                            ) {
                                Text(
                                    text = when {
                                        equipped -> "EQUIPPED"
                                        skin.isDefaultUnlocked -> "DEFAULT"
                                        unlocked -> skin.requiredRank.badgeCode
                                        else -> "${skin.requiredXp} XP"
                                    },
                                    fontFamily = JetBrainsMono,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        equipped -> palette.primary
                                        unlocked -> palette.success
                                        else -> palette.textSecondary
                                    },
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                )
                            }
                        }
                    }
                }
            }

            ThemedDivider(palette = palette)

            // 6-Tier Rank Progression Ladder
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "RANK LADDER • 6 TIERS",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.1.sp,
                    color = palette.textSecondary
                )

                val currentOrdinal = xpState.rank.ordinal
                val ladderShape = remember { RoundedCornerShape(28.dp) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusGlassPanel(shape = ladderShape, palette = palette, elevated = true)
                ) {
                    FocusRank.entries.forEachIndexed { index, tier ->
                        val isCurrent = tier == xpState.rank
                        val isPast = index < currentOrdinal
                        val thresholdLabel = if (tier.nextTierXp != null) {
                            "${tier.minXp} – ${tier.nextTierXp - 1} XP"
                        } else {
                            "${tier.minXp}+ XP"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCurrent) palette.primaryContainer.copy(alpha = 0.7f) else Color.Transparent
                                )
                                .then(if (isPast) Modifier.graphicsLayer { alpha = 0.45f } else Modifier)
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("rank_tier_${tier.name.lowercase(Locale.US)}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isCurrent -> Icons.Outlined.MilitaryTech
                                        isPast -> Icons.Outlined.CheckCircle
                                        else -> Icons.Outlined.Lock
                                    },
                                    contentDescription = null,
                                    tint = if (isCurrent) palette.primary else palette.textSecondary.copy(alpha = 0.65f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = tier.title.uppercase(Locale.US),
                                            fontFamily = palette.displayFont,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) palette.textPrimary else palette.textSecondary
                                        )
                                        if (isCurrent) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = palette.primary
                                            ) {
                                                Text(
                                                    text = "CURRENT",
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = tier.badgeCode,
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            Text(
                                text = thresholdLabel,
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) palette.primary else palette.textSecondary
                            )
                        }

                        if (index < FocusRank.entries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.5.dp)
                                    .background(palette.border.copy(alpha = 0.75f))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private tailrec fun findDialogWindow(parent: ViewParent?): Window? = when (parent) {
    is DialogWindowProvider -> parent.window
    null -> null
    else -> findDialogWindow(parent.parent)
}
