package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Displays tier badge progress, daily midnight penalty guard, the 3 Focus Cat Fur Skins
 * (Ginger Tabby unlocked by default; Solar Amber & Snow Cloud permanently unlocked by rank),
 * and the 6-tier ladder.
 */
@Composable
fun RankCardScreen(
    xpState: FocusXpState,
    dailyGoalMinutes: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val customization by FocusCatCustomizationRepository.observe(context).collectAsStateWithLifecycle()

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

    // Local interactive stage state so touching the preview cat animates live with any equipped skin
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
                moodCaption = customization.equippedSkin.tagline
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
                        Text(
                            text = customization.equippedSkin.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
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

                // Live Pettable Cat Preview in Selected Fur Skin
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
                        skinOverride = customization.equippedSkin,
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
                                moodCaption = "Purring in ${customization.equippedSkin.title}"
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

                // 3-Tier Fur Skin Picker Cards (Ginger Tabby default, Solar Amber Tactician, Snow Cloud Vanguard)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CatFurSkin.entries.forEach { skin ->
                        val unlocked = customization.isUnlocked(skin)
                        val equipped = customization.equippedSkin == skin
                        val skinShape = remember { RoundedCornerShape(20.dp) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(skinShape)
                                .background(
                                    when {
                                        equipped -> palette.primaryContainer.copy(alpha = 0.65f)
                                        unlocked -> palette.surfaceElevated.copy(alpha = 0.78f)
                                        else -> palette.surfaceElevated.copy(alpha = 0.38f)
                                    }
                                )
                                .border(
                                    width = if (equipped) 1.4.dp else 0.8.dp,
                                    color = when {
                                        equipped -> palette.primary
                                        unlocked -> palette.borderHighlight
                                        else -> palette.border.copy(alpha = 0.65f)
                                    },
                                    shape = skinShape
                                )
                                .clickable {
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
                                        haptics.reject()
                                        previewCatState = previewCatState.copy(
                                            moodCaption = "Reach ${skin.requiredTier} (${skin.requiredXp} XP) to unlock"
                                        )
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("cat_skin_${skin.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Crisp Coat Swatch Emblem matching fur colors
                            Canvas(
                                modifier = Modifier
                                    .size(34.dp)
                                    .graphicsLayer { alpha = if (unlocked) 1f else 0.50f }
                            ) {
                                val r = size.minDimension * 0.46f
                                val c = center
                                drawCircle(color = Color(skin.previewFurHex), radius = r, center = c)
                                drawCircle(
                                    color = Color(skin.previewBibHex),
                                    radius = r * 0.56f,
                                    center = Offset(c.x, c.y + r * 0.34f)
                                )
                                drawLine(
                                    color = Color(skin.previewStripeHex),
                                    start = Offset(c.x, c.y - r * 0.72f),
                                    end = Offset(c.x, c.y - r * 0.18f),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                )
                                drawCircle(
                                    color = Color(skin.previewOutlineHex),
                                    radius = r,
                                    center = c,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = skin.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (unlocked) palette.textPrimary else palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        equipped -> "EQUIPPED"
                                        unlocked -> "${skin.requiredTier.uppercase(Locale.US)} · UNLOCKED"
                                        else -> "REQUIRES ${skin.requiredTier.uppercase(Locale.US)} · ${skin.requiredXp} XP"
                                    },
                                    fontFamily = JetBrainsMono,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (equipped) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        equipped -> palette.primary
                                        unlocked -> palette.success
                                        else -> palette.textSecondary.copy(alpha = 0.78f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            when {
                                equipped -> Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Equipped",
                                    tint = palette.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                !unlocked -> Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Locked",
                                    tint = palette.textSecondary.copy(alpha = 0.70f),
                                    modifier = Modifier.size(17.dp)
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
