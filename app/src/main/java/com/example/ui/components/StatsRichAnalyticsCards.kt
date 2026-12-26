package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.Session
import com.example.data.FocusStatsRepository
import com.example.data.FocusSubject
import com.example.data.FocusXpState
import com.example.data.SubjectBreakdownItem
import com.example.data.TimeOfDayDistribution
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsSubjectFilterStrip(
    subjects: List<FocusSubject>,
    breakdown: List<SubjectBreakdownItem>,
    selectedSubjectId: String?,
    onSelectSubjectFilter: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val breakdownMap = remember(breakdown) { breakdown.associateBy { it.subjectId } }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val allSelected = selectedSubjectId == null
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .then(
                    if (palette.isLiquidGlass && !allSelected) {
                        Modifier.focusGlassPanel(shape = RoundedCornerShape(50), palette = palette, elevated = false, showOrnaments = false)
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (allSelected) palette.primary else palette.surfaceElevated.copy(alpha = 0.78f))
                            .border(
                                0.8.dp,
                                if (allSelected) palette.primary else palette.border.copy(alpha = 0.75f),
                                RoundedCornerShape(50)
                            )
                    }
                )
                .clickable {
                    haptics.tick()
                    onSelectSubjectFilter(null)
                }
                .padding(horizontal = 13.dp, vertical = 7.dp)
                .testTag("stats_filter_all_subjects")
        ) {
            Icon(
                imageVector = Icons.Outlined.Layers,
                contentDescription = null,
                tint = if (allSelected) palette.onPrimary else palette.textSecondary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "All",
                fontSize = 11.5.sp,
                fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (allSelected) palette.onPrimary else palette.textSecondary
            )
        }

        subjects.forEach { sub ->
            val selected = selectedSubjectId == sub.id
            val subColor = remember(sub.colorHex) { Color(sub.colorHex) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) subColor.copy(alpha = 0.22f)
                        else palette.surfaceElevated.copy(alpha = 0.72f)
                    )
                    .border(
                        0.85.dp,
                        if (selected) subColor else palette.border.copy(alpha = 0.65f),
                        RoundedCornerShape(50)
                    )
                    .clickable {
                        haptics.tick()
                        onSelectSubjectFilter(if (selected) null else sub.id)
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("stats_filter_subject_${sub.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(subColor)
                )
                Text(
                    text = sub.name,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) palette.textPrimary else palette.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun StatsSubjectBreakdownCard(
    breakdown: List<SubjectBreakdownItem>,
    totalUnfilteredMs: Long,
    selectedSubjectId: String?,
    onSelectSubjectFilter: (String?) -> Unit,
    onManageSubjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val cardShape = remember { RoundedCornerShape(26.dp) }

    val sweepAnim = remember { Animatable(0f) }
    LaunchedEffect(breakdown, totalUnfilteredMs) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = EaseOutCubic)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .focusGlassPanel(shape = cardShape, palette = palette, elevated = false)
            .padding(18.dp)
            .testTag("stats_subject_breakdown_card"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "SUBJECTS",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = palette.textSecondary
                )
                Text(
                    text = if (breakdown.isEmpty()) "No subject sessions in this period"
                    else "${breakdown.size} tracked · ${FocusStatsRepository.formatDurationShort(totalUnfilteredMs)} total",
                    fontSize = 12.sp,
                    color = palette.textPrimary.copy(alpha = 0.88f)
                )
            }
        }

        if (breakdown.isNotEmpty()) {
            val activeHighlight = breakdown.firstOrNull { it.subjectId == selectedSubjectId }
                ?: breakdown.first()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Multi-segment Animated Donut Ring
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(104.dp)) {
                        val strokeW = 11.dp.toPx()
                        val pad = strokeW / 2f + 3.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        val topLeft = Offset(pad, pad)

                        drawCircle(
                            color = palette.surfaceElevated,
                            radius = arcSize.width / 2f,
                            center = center,
                            style = Stroke(width = strokeW)
                        )

                        var startAngle = -90f
                        val gapDeg = if (breakdown.size > 1) 4.5f else 0f
                        val usableDeg = (360f - gapDeg * breakdown.size).coerceAtLeast(180f)
                        val reveal = sweepAnim.value

                        breakdown.forEach { item ->
                            val sliceSweep = (item.shareFraction * usableDeg * reveal).coerceAtLeast(2f)
                            val isFocused = selectedSubjectId == null || selectedSubjectId == item.subjectId
                            drawArc(
                                color = Color(item.colorHex).copy(alpha = if (isFocused) 1f else 0.24f),
                                startAngle = startAngle,
                                sweepAngle = sliceSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = if (selectedSubjectId == item.subjectId) strokeW * 1.15f else strokeW, cap = StrokeCap.Round)
                            )
                            startAngle += sliceSweep + gapDeg
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(activeHighlight.shareFraction * 100f).toInt()}%",
                            fontFamily = palette.numeralFont,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(activeHighlight.colorHex)
                        )
                        Text(
                            text = activeHighlight.subjectName,
                            fontSize = 9.5.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact top subject legends & proportional bars
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    breakdown.take(4).forEach { item ->
                        val subColor = remember(item.colorHex) { Color(item.colorHex) }
                        val isFocused = selectedSubjectId == item.subjectId
                        val rowFrac = (item.shareFraction * sweepAnim.value).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.tick()
                                    onSelectSubjectFilter(if (isFocused) null else item.subjectId)
                                }
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = subjectIconForKey(item.iconKey),
                                        contentDescription = null,
                                        tint = subColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = item.subjectName,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${FocusStatsRepository.formatDurationShort(item.totalMs)} · ${(item.shareFraction * 100f).toInt()}%",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 10.5.sp,
                                    color = subColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.background.copy(alpha = 0.55f))
                            ) {
                                if (rowFrac > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(rowFrac.coerceAtLeast(0.05f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(subColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsRankProgressionCard(
    xpState: FocusXpState,
    onOpenRankSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val cardShape = remember { RoundedCornerShape(24.dp) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale = rememberSpringPressScale(interaction, pressedScale = 0.98f)
    val nextRank = remember(xpState.totalXp) { xpState.rank.nextRank() }
    val animatedFill by animateFloatAsState(
        targetValue = xpState.progressToNextRank.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "stats_rank_bar_fill"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .focusGlassPanel(
                shape = cardShape,
                palette = palette,
                elevated = true,
                isPressed = pressed,
                highlightAccent = palette.primary.copy(alpha = 0.34f),
                showOrnaments = false
            )
            .clickable(interactionSource = interaction, indication = null) {
                haptics.tap()
                onOpenRankSheet()
            }
            .padding(16.dp)
            .testTag("top_bar_rank_xp_pill"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.primary.copy(alpha = 0.16f))
                        .border(0.8.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Bolt,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = xpState.rank.title.uppercase(Locale.US),
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${xpState.totalXp} XP",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary
                        )
                    }
                    Text(
                        text = if (nextRank != null) {
                            "${xpState.xpToNextRank} XP needed for ${nextRank.title}"
                        } else {
                            "Highest discipline rank unlocked"
                        },
                        fontSize = 11.5.sp,
                        color = palette.textSecondary
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open rank ladder",
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.background.copy(alpha = 0.65f))
                .border(0.6.dp, palette.border.copy(alpha = 0.5f), RoundedCornerShape(50))
        ) {
            if (animatedFill > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFill.coerceAtLeast(0.04f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.primaryDeep, palette.primary, palette.primarySecondary)
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun StatsTimeOfDayRhythmCard(
    distribution: TimeOfDayDistribution,
    peakWindowLabel: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val cardShape = remember { RoundedCornerShape(26.dp) }
    val total = distribution.totalMs.coerceAtLeast(1L).toFloat()

    val reveal = remember { Animatable(0f) }
    LaunchedEffect(distribution) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(600, easing = EaseOutCubic))
    }

    val slots = listOf(
        Triple("Morning", distribution.morningMs, Icons.Outlined.WbTwilight),
        Triple("Afternoon", distribution.afternoonMs, Icons.Outlined.LightMode),
        Triple("Evening", distribution.eveningMs, Icons.Outlined.WbSunny),
        Triple("Night", distribution.nightMs, Icons.Outlined.NightsStay)
    )
    val maxBucketMs = maxOf(
        distribution.morningMs,
        distribution.afternoonMs,
        distribution.eveningMs,
        distribution.nightMs
    )
    val tileShape = remember { RoundedCornerShape(22.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .focusGlassPanel(shape = cardShape, palette = palette)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FOCUS RHYTHM",
                fontFamily = JetBrainsMono,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = palette.textSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "Peak $peakWindowLabel",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slots.chunked(2).forEach { pairRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pairRow.forEach { (title, ms, icon) ->
                        val share = if (distribution.totalMs > 0L) (ms / total).coerceIn(0f, 1f) else 0f
                        val isDominant = distribution.totalMs > 0L && ms == maxBucketMs
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(92.dp)
                                .then(
                                    if (palette.isLiquidGlass) {
                                        Modifier.focusGlassPanel(
                                            shape = tileShape,
                                            palette = palette,
                                            elevated = isDominant,
                                            highlightAccent = if (isDominant) palette.primary.copy(alpha = 0.55f) else null,
                                            showOrnaments = false
                                        )
                                    } else {
                                        Modifier
                                            .clip(tileShape)
                                            .background(
                                                if (isDominant) palette.primary.copy(alpha = 0.12f)
                                                else palette.surfaceElevated.copy(alpha = 0.68f)
                                            )
                                            .border(
                                                0.85.dp,
                                                if (isDominant) palette.primary.copy(alpha = 0.48f) else palette.border.copy(alpha = 0.55f),
                                                tileShape
                                            )
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isDominant) palette.primary else palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${(share * 100 * reveal.value).toInt()}%",
                                fontFamily = palette.numeralFont,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDominant) palette.primary else palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = title,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = FocusStatsRepository.formatDurationShort(ms),
                                fontFamily = JetBrainsMono,
                                fontSize = 9.5.sp,
                                color = if (isDominant) palette.primary else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsRecentSessionsTimelineCard(
    sessions: List<Session>,
    knownSubjects: List<FocusSubject>,
    modifier: Modifier = Modifier
) {
    if (sessions.isEmpty()) return
    val palette = LocalFocusTheme.current
    val cardShape = remember { RoundedCornerShape(26.dp) }
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .focusGlassPanel(shape = cardShape, palette = palette)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SESSION TIMELINE",
                fontFamily = JetBrainsMono,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = palette.textSecondary
            )
            Text(
                text = "Latest ${sessions.size}",
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                color = palette.textSecondary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            sessions.take(5).forEach { session ->
                val segs = FocusStatsRepository.resolveEffectiveSegments(session, knownSubjects)
                val primarySeg = segs.firstOrNull()
                val dotColor = Color(primarySeg?.colorHex ?: palette.primary.value.toLong())
                val startStr = timeFmt.format(Date(session.startTime))
                val endStr = timeFmt.format(Date(session.startTime + session.duration))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceElevated.copy(alpha = 0.64f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$startStr → $endStr",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            segs.forEachIndexed { idx, seg ->
                                val c = Color(seg.colorHex)
                                if (idx > 0) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(c.copy(alpha = 0.14f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                    )
                                    Text(
                                        text = if (segs.size > 1) {
                                            "${seg.subjectName} ${FocusStatsRepository.formatDurationShort(seg.durationMs)}"
                                        } else {
                                            seg.subjectName
                                        },
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = FocusStatsRepository.formatDurationHero(session.duration),
                        fontFamily = palette.numeralFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}
