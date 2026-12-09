package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.DynamicIslandTheme
import com.example.data.NotificationBlockerState
import com.example.service.CatTouchZone
import com.example.service.DynamicIslandCelebration
import com.example.service.DynamicIslandCelebrationType
import com.example.service.DynamicIslandEssentialApp
import com.example.service.DynamicIslandScheduleWarning
import com.example.service.FocusCatState
import com.example.ui.theme.DotGothic16
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun LargeFocusCatHabitatContent(
    catState: FocusCatState,
    spec: DynamicIslandVisualSpec,
    onPet: (Float) -> Unit,
    onFeed: () -> Unit,
    onSendButterflies: () -> Unit = {},
    onSendBubbles: () -> Unit = {},
    onTouchCat: ((CatTouchZone, Float, Boolean) -> Unit)? = null,
    onReleaseTouch: () -> Unit = {}
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val captionFont = if (isDot) DotGothic16 else palette.bodyFont
    val isRefill = catState.bowlActive && catState.foodLevel > 0f
    val feedAccent = if (isDot) Color(0xFFFFB86B) else palette.primary
    val butterflyAccent = Color(0xFF8BE2FF)
    val bubbleAccent = Color(0xFFE7B6FF)
    val buttonShape = RoundedCornerShape(50)

    // Fix wide kerning gap between the double 'l's in "Refill" while keeping the exact accessible string
    val refillAnnotatedLabel = remember(isRefill, isDot) {
        if (!isRefill) {
            buildAnnotatedString { append("Feed") }
        } else {
            val kernFix = if (isDot) (-2.6).sp else (-0.45).sp
            buildAnnotatedString {
                append("Refi")
                withStyle(SpanStyle(letterSpacing = kernFix)) {
                    append("l")
                }
                append("l")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GingerTabbyFullBodyStage(
            catState = catState,
            isQuizJudgeMode = false,
            onPet = onPet,
            onTouchZone = onTouchCat,
            onReleaseTouch = onReleaseTouch,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0A0E),
                            Color(0xFF040406)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = catState.moodCaption,
                fontFamily = captionFont,
                fontSize = if (isDot) 11.5.sp else 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = catState.smallActivityTag,
                fontFamily = captionFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = palette.textSecondary
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Feed / Refill kibble bowl
            Row(
                modifier = Modifier
                    .weight(0.86f)
                    .heightIn(min = 34.dp)
                    .clip(buttonShape)
                    .background(feedAccent.copy(alpha = if (isRefill) 0.22f else 0.16f), buttonShape)
                    .border(
                        width = 0.9.dp,
                        color = feedAccent.copy(alpha = if (isRefill) 0.62f else 0.44f),
                        shape = buttonShape
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (isRefill) "Refill cat food bowl" else "Feed Focus Cat"
                    ) {
                        haptics.tap()
                        onFeed()
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics {
                        contentDescription = if (isRefill) "Refill cat food bowl" else "Feed Focus Cat"
                    }
                    .testTag("focus_cat_feed_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                MiniFoodBowlIcon(
                    tint = feedAccent,
                    modifier = Modifier.size(12.5.dp)
                )
                Text(
                    text = refillAnnotatedLabel,
                    fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = feedAccent,
                    maxLines = 1
                )
            }

            // 2. Bubbles button (button-triggered watch -> exact paw tap -> pop!)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp)
                    .clip(buttonShape)
                    .background(bubbleAccent.copy(alpha = if (catState.bubblesActive) 0.24f else 0.15f), buttonShape)
                    .border(
                        width = 0.9.dp,
                        color = bubbleAccent.copy(alpha = if (catState.bubblesActive) 0.66f else 0.44f),
                        shape = buttonShape
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Send Bubbles"
                    ) {
                        haptics.tap()
                        onSendBubbles()
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics {
                        contentDescription = "Send Bubbles"
                    }
                    .testTag("focus_cat_bubble_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                MiniBubbleIcon(
                    tint = bubbleAccent,
                    modifier = Modifier.size(12.5.dp)
                )
                Text(
                    text = "Bubbles",
                    fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = bubbleAccent,
                    maxLines = 1
                )
            }

            // 3. Send Butterflies button (non-autonomous butterfly visit + head perch!)
            Row(
                modifier = Modifier
                    .weight(1.14f)
                    .heightIn(min = 34.dp)
                    .clip(buttonShape)
                    .background(butterflyAccent.copy(alpha = if (catState.mothActive) 0.24f else 0.15f), buttonShape)
                    .border(
                        width = 0.9.dp,
                        color = butterflyAccent.copy(alpha = if (catState.mothActive) 0.66f else 0.44f),
                        shape = buttonShape
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Send Butterflies"
                    ) {
                        haptics.tap()
                        onSendButterflies()
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics {
                        contentDescription = "Send Butterflies"
                    }
                    .testTag("focus_cat_butterfly_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                MiniButterflyIcon(
                    tint = butterflyAccent,
                    modifier = Modifier.size(12.5.dp)
                )
                Text(
                    text = "Butterflies",
                    fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = butterflyAccent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MiniFoodBowlIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Tiny kibble bumps peeking above bowl rim
        drawCircle(color = tint.copy(alpha = 0.85f), radius = w * 0.09f, center = Offset(w * 0.34f, h * 0.36f))
        drawCircle(color = tint, radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.30f))
        drawCircle(color = tint.copy(alpha = 0.85f), radius = w * 0.09f, center = Offset(w * 0.66f, h * 0.36f))

        // Trapezoidal pet bowl silhouette
        path.apply {
            reset()
            moveTo(w * 0.14f, h * 0.44f)
            lineTo(w * 0.86f, h * 0.44f)
            lineTo(w * 0.94f, h * 0.80f)
            quadraticTo(w * 0.50f, h * 0.90f, w * 0.06f, h * 0.80f)
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = (w * 0.11f).coerceAtLeast(1.3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Compact, symmetrical cat-ONLY Unlock Quiz Judge card with generous top & bottom headroom
 * so the cat's joyful celebration hop stays cleanly inside the rounded island.
 */
@Composable
internal fun LargeQuizJudgeCatContent(
    catState: FocusCatState,
    onPet: (Float) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        GingerTabbyFullBodyStage(
            catState = catState,
            isQuizJudgeMode = true,
            onPet = onPet,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        )
    }
}

/**
 * Expanded Quick Return card shown when tapping the Dynamic Island inside an essential app:
 * displays the full watchful Focus Cat stage + a clean Return to Focus Lock button (no app list).
 */
@Composable
internal fun LargeEssentialAppCatReturnContent(
    essentialApp: DynamicIslandEssentialApp,
    catState: FocusCatState,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    onPet: (Float) -> Unit,
    onReturnToLock: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val captionFont = if (isDot) DotGothic16 else palette.bodyFont
    val timerText = if (essentialApp.isScheduled && essentialApp.scheduledEndMs != null) {
        val remain = (essentialApp.scheduledEndMs - nowMs).coerceAtLeast(0L)
        formatShortCountdown(remain)
    } else {
        val elapsed = (nowMs - essentialApp.sessionStartMs).coerceAtLeast(0L)
        formatCompactElapsed(elapsed)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GingerTabbyFullBodyStage(
            catState = catState,
            isEssentialReturnMode = true,
            onPet = onPet,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0A0E),
                            Color(0xFF040406)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = catState.moodCaption.ifBlank { "Focus screen is waiting" },
                fontFamily = captionFont,
                fontSize = if (isDot) 12.sp else 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = timerText,
                fontFamily = if (isDot) DotGothic16 else JetBrainsMono,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary,
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        Button(
            onClick = {
                haptics.confirm()
                onReturnToLock()
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDot) Color.White else palette.primary,
                contentColor = if (isDot) Color.Black else palette.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("essential_island_return_lock_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Return to Focus Lock",
                fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun LargeScheduleWarningCardContent(
    warning: DynamicIslandScheduleWarning,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    onStartNow: () -> Unit,
    onDelayTenMin: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val totalLeadMs = (warning.warningMinutesBefore.coerceAtLeast(1) * 60_000L).toFloat()
    val remainingMs = (warning.startTimeMs - nowMs).coerceAtLeast(0L)
    val progress = (1f - (remainingMs.toFloat() / totalLeadMs)).coerceIn(0f, 1f)
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val amberAccent = Color(0xFFFFC145)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(amberAccent.copy(alpha = 0.16f))
                .border(0.9.dp, amberAccent.copy(alpha = 0.42f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isDot) {
                DotMatrixGlyphIcon(
                    glyph = DotMatrixGlyph.CLOCK,
                    tint = amberAccent,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = amberAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (warning.alreadyDelayed) {
                    if (isDot) "DELAYED · STARTING SOON" else "Delayed +10m · Starting soon"
                } else {
                    if (isDot) "SESSION HEADS-UP" else "Session Heads-Up"
                },
                fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (isDot) 0.8.sp else 0.1.sp,
                color = amberAccent
            )
            Text(
                text = warning.scheduleName,
                fontFamily = if (isDot) DotGothic16 else palette.displayFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = spec.largeCardSubFill,
        border = BorderStroke(0.85.dp, palette.border.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Starts in",
                        fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = formatShortCountdown(remainingMs),
                        fontFamily = if (isDot) DotGothic16 else palette.numeralFont,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Window",
                        fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "${timeFmt.format(Date(warning.startTimeMs))} → ${timeFmt.format(Date(warning.endTimeMs))}",
                        fontFamily = if (isDot) DotGothic16 else JetBrainsMono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }
            }

            if (isDot) {
                DotMatrixProgressBar(
                    progress = progress,
                    activeColor = amberAccent,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    dotCount = 26
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.border.copy(alpha = 0.55f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.04f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(amberAccent)
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Strictly ONE-TIME per occurrence: hidden once already delayed!
        if (!warning.alreadyDelayed) {
            OutlinedButton(
                onClick = {
                    haptics.tap()
                    onDelayTenMin()
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, palette.borderHighlight.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .testTag("island_delay_10_min_button")
                    .weight(1f)
                    .height(46.dp)
            ) {
                if (isDot) {
                    DotMatrixGlyphIcon(
                        glyph = DotMatrixGlyph.SNOOZE,
                        tint = palette.textPrimary,
                        contentDescription = null,
                        unlitAlpha = 0f,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Snooze,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Delay 10 min",
                    fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1
                )
            }
        }

        Button(
            onClick = {
                haptics.confirm()
                onStartNow()
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = Modifier
                .testTag("island_start_schedule_now_button")
                .weight(if (!warning.alreadyDelayed) 1.15f else 1f)
                .height(46.dp)
        ) {
            if (isDot) {
                DotMatrixGlyphIcon(
                    glyph = DotMatrixGlyph.LOCK,
                    tint = palette.onPrimary,
                    contentDescription = null,
                    unlitAlpha = 0f,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Start Now",
                fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (warning.alreadyDelayed) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
internal fun LargeNotificationSummaryCardContent(
    blockerState: NotificationBlockerState,
    spec: DynamicIslandVisualSpec,
    onOkDismiss: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val listMaxHeight = (screenHeightDp * 0.42f).coerceIn(210f, 360f).dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER && blockerState.totalBlockedCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0A0A0A))
                    .border(0.85.dp, Color(0xFFE11D48).copy(alpha = 0.34f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.cat_notif_summary_header),
                    contentDescription = "Focus Cat guarding silenced notifications",
                    modifier = Modifier.size(64.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "ALERTS CONQUERED",
                        fontFamily = JetBrainsMono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = Color(0xFFE11D48)
                    )
                    Text(
                        text = "${blockerState.totalBlockedCount} distraction${if (blockerState.totalBlockedCount == 1) "" else "s"} held back during your focus block.",
                        fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
            }
        }

        BlockedNotificationSummaryContent(
            blockerState = blockerState,
            palette = palette,
            maxListHeight = listMaxHeight,
            headerIconSize = 36.dp,
            trailingHeaderAction = null
        )
    }

    Button(
        onClick = {
            haptics.confirm()
            onOkDismiss()
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.onPrimary
        ),
        modifier = Modifier
            .testTag("island_missed_alerts_ok_button")
            .fillMaxWidth()
            .height(46.dp)
    ) {
        if (isDot) {
            DotMatrixGlyphIcon(
                glyph = DotMatrixGlyph.CHECK,
                tint = palette.onPrimary,
                contentDescription = null,
                unlitAlpha = 0f,
                modifier = Modifier.size(16.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "OK",
            fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp
        )
    }
}

@Composable
internal fun LargeCelebrationCardContent(
    celebration: DynamicIslandCelebration,
    spec: DynamicIslandVisualSpec,
    onDismiss: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val isDot = spec.theme == DynamicIslandTheme.DOT
    val accent = celebrationAccentColor(celebration.type, palette)
    val icon = celebrationIcon(celebration.type)
    val dotGlyph = celebrationDotGlyph(celebration.type)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f))
                .border(0.9.dp, accent.copy(alpha = 0.42f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isDot) {
                DotMatrixGlyphIcon(
                    glyph = dotGlyph,
                    tint = accent,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = celebration.badgeText,
                fontFamily = if (isDot) DotGothic16 else JetBrainsMono,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = accent
            )
            Text(
                text = celebration.title,
                fontFamily = if (isDot) DotGothic16 else palette.displayFont,
                fontSize = 18.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = celebration.subtitle,
                fontFamily = palette.bodyFont,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = spec.largeCardSubFill,
        border = BorderStroke(0.85.dp, accent.copy(alpha = 0.34f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IslandStatChip(label = "RANK", value = celebration.rankTitle.ifBlank { "Initiate" }, color = palette.primary, isDot = isDot)
            IslandStatChip(label = "STREAK", value = "${celebration.streakDays}d", color = palette.warning, isDot = isDot)
            IslandStatChip(label = "TODAY", value = "${celebration.goalPercent}%", color = palette.success, isDot = isDot)
            if (celebration.xpDeltaText.isNotBlank()) {
                IslandStatChip(label = "XP", value = celebration.xpDeltaText, color = accent, isDot = isDot)
            }
        }
    }

    Button(
        onClick = {
            haptics.confirm()
            onDismiss()
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = Color.Black
        ),
        modifier = Modifier
            .testTag("island_celebration_dismiss_button")
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Text(
            text = "Keep Going",
            fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun LargeSettingsPreviewCardContent(
    spec: DynamicIslandVisualSpec,
    onCollapse: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val isDot = spec.theme == DynamicIslandTheme.DOT

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.18f))
                    .border(0.9.dp, palette.primary.copy(alpha = 0.42f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isDot) {
                    DotMatrixGlyphIcon(
                        glyph = DotMatrixGlyph.SPARKLE,
                        tint = palette.primary,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = if (isDot) "DOT MATRIX ISLAND" else "MATERIAL YOU ISLAND",
                    fontFamily = if (isDot) DotGothic16 else JetBrainsMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = palette.primary
                )
                Text(
                    text = "Live Expanded Preview",
                    fontFamily = if (isDot) DotGothic16 else palette.displayFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = spec.largeCardSubFill,
            border = BorderStroke(0.85.dp, palette.border.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Swipe down on any island to expand smoothly below your camera cutout, or swipe up to collapse it back.",
                fontFamily = palette.bodyFont,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(14.dp)
            )
        }

        Button(
            onClick = {
                haptics.tap()
                onCollapse()
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary
            ),
            modifier = Modifier
                .testTag("island_preview_collapse_button")
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Text(
                text = "Done Previewing",
                fontFamily = if (isDot) DotGothic16 else palette.bodyFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun IslandStatChip(label: String, value: String, color: Color, isDot: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = if (isDot) DotGothic16 else JetBrainsMono,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
            color = Color(0xFF9898A6)
        )
        Text(
            text = value,
            fontFamily = if (isDot) DotGothic16 else JetBrainsMono,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

internal fun celebrationAccentColor(
    type: DynamicIslandCelebrationType,
    palette: FocusThemePalette
): Color = when (type) {
    DynamicIslandCelebrationType.RANK_UP -> palette.primary
    DynamicIslandCelebrationType.DAILY_GOAL -> palette.success
    DynamicIslandCelebrationType.STREAK -> palette.warning
}

internal fun celebrationIcon(type: DynamicIslandCelebrationType) = when (type) {
    DynamicIslandCelebrationType.RANK_UP -> Icons.Outlined.Bolt
    DynamicIslandCelebrationType.DAILY_GOAL -> Icons.Outlined.EmojiEvents
    DynamicIslandCelebrationType.STREAK -> Icons.Outlined.LocalFireDepartment
}

internal fun celebrationDotGlyph(type: DynamicIslandCelebrationType): DotMatrixGlyph = when (type) {
    DynamicIslandCelebrationType.RANK_UP -> DotMatrixGlyph.BOLT
    DynamicIslandCelebrationType.DAILY_GOAL -> DotMatrixGlyph.TROPHY
    DynamicIslandCelebrationType.STREAK -> DotMatrixGlyph.FLAME
}

internal fun formatShortCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        hours > 0 -> String.format(Locale.US, "%dh %02dm", hours, mins)
        else -> String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

internal fun formatCompactCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        hours > 0 -> String.format(Locale.US, "%dh%02d", hours, mins)
        else -> String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

internal fun formatCompactElapsed(elapsedMs: Long): String {
    val totalSec = elapsedMs.coerceAtLeast(0L) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return if (mins >= 60L) {
        val hours = mins / 60L
        val remMins = mins % 60L
        String.format(Locale.US, "%dh%02d", hours, remMins)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
