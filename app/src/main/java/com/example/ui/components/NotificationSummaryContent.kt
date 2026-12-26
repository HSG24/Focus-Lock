package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockedAppGroup
import com.example.data.BlockedNotificationItem
import com.example.data.FocusSettingsRepository
import com.example.data.NotificationBlockerState
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val COLLAPSED_NOTIFICATION_LIMIT = 3

/**
 * Minimal, aesthetic blocked-notification digest shared between [BlockedSummaryBottomSheet]
 * and the expanded Dynamic Island Notification Summary card. Features an interactive per-app
 * filter strip, tappable collapsible app cards, and a crisp timeline notification feed.
 */
@Composable
fun BlockedNotificationSummaryContent(
    blockerState: NotificationBlockerState,
    palette: FocusThemePalette = LocalFocusTheme.current,
    maxListHeight: Dp = 420.dp,
    headerIconSize: Dp = 38.dp,
    trailingHeaderAction: (@Composable () -> Unit)? = null,
    useDefaultAppIcons: Boolean = FocusSettingsRepository.observe(LocalContext.current).collectAsState().value.useDefaultAppIcons
) {
    val haptics = rememberFocusHaptics()
    val groups = blockerState.groupedLastSummary
    val totalCount = blockerState.totalBlockedCount
    var selectedFilterPkg by remember(groups) { mutableStateOf<String?>(null) }
    var expandedPackages by remember { mutableStateOf(emptySet<String>()) }

    val visibleGroups = remember(groups, selectedFilterPkg) {
        if (selectedFilterPkg == null) groups
        else groups.filter { it.packageName == selectedFilterPkg }
    }

    // 1. Minimal header row
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(headerIconSize)
                .clip(CircleShape)
                .background(palette.primary.copy(alpha = 0.16f))
                .border(0.8.dp, palette.primary.copy(alpha = 0.34f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size((headerIconSize.value * 0.48f).dp)
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "Silenced Digest",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = palette.displayFont,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$totalCount alert${if (totalCount == 1) "" else "s"} · ${groups.size} app${if (groups.size == 1) "" else "s"}",
                fontFamily = JetBrainsMono,
                fontSize = 10.5.sp,
                color = palette.textSecondary,
                modifier = Modifier.testTag("blocked_summary_total_badge")
            )
        }

        if (trailingHeaderAction != null) {
            trailingHeaderAction()
        }
    }

    // 2. Interactive app filter pill strip (only when 2+ apps have alerts)
    if (groups.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChipPill(
                label = "All",
                count = totalCount,
                selected = selectedFilterPkg == null,
                palette = palette,
                onClick = {
                    haptics.tick()
                    selectedFilterPkg = null
                },
                testTag = "summary_filter_all"
            )
            groups.forEach { group ->
                val isSelected = selectedFilterPkg == group.packageName
                FilterChipPill(
                    label = group.appLabel,
                    count = group.count,
                    selected = isSelected,
                    palette = palette,
                    onClick = {
                        haptics.tick()
                        selectedFilterPkg = if (isSelected) null else group.packageName
                    },
                    testTag = "summary_filter_${group.packageName}"
                )
            }
        }
    }

    // 3. Clean minimal scrollable grouped feed
    if (visibleGroups.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.surfaceElevated.copy(alpha = 0.65f))
                .border(0.75.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No silenced notifications from this session.",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = palette.bodyFont,
                fontSize = 12.5.sp,
                color = palette.textSecondary
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxListHeight),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = visibleGroups,
                key = { it.packageName }
            ) { group ->
                // Auto-expand when filtered to a single specific app for effortless reading
                val isExpanded = (selectedFilterPkg == group.packageName) || (group.packageName in expandedPackages)
                BlockedAppGroupCard(
                    group = group,
                    palette = palette,
                    isExpanded = isExpanded,
                    useDefaultAppIcons = useDefaultAppIcons,
                    onToggleExpand = {
                        haptics.tick()
                        expandedPackages = if (group.packageName in expandedPackages) {
                            expandedPackages - group.packageName
                        } else {
                            expandedPackages + group.packageName
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    count: Int,
    selected: Boolean,
    palette: FocusThemePalette,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) palette.primary else palette.surfaceElevated.copy(alpha = 0.72f)
            )
            .border(
                width = 0.75.dp,
                color = if (selected) palette.primary else palette.border.copy(alpha = 0.65f),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            fontFamily = palette.bodyFont,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.onPrimary else palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$count",
            fontFamily = JetBrainsMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) palette.onPrimary.copy(alpha = 0.85f) else palette.textSecondary
        )
    }
}

@Composable
fun BlockedAppGroupCard(
    group: BlockedAppGroup,
    palette: FocusThemePalette = LocalFocusTheme.current,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    useDefaultAppIcons: Boolean = FocusSettingsRepository.observe(LocalContext.current).collectAsState().value.useDefaultAppIcons
) {
    val context = LocalContext.current
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = FocusSettingsRepository.getCachedAppIconBitmap(
            packageName = group.packageName,
            theme = palette.theme,
            useDefaultIcons = useDefaultAppIcons
        ),
        key1 = group.packageName,
        key2 = palette.theme,
        key3 = useDefaultAppIcons
    ) {
        value = FocusSettingsRepository.getCachedAppIconBitmap(
            packageName = group.packageName,
            theme = palette.theme,
            useDefaultIcons = useDefaultAppIcons
        ) ?: FocusSettingsRepository.loadAppIconBitmapAsync(
            context = context,
            packageName = group.packageName,
            theme = palette.theme,
            useDefaultIcons = useDefaultAppIcons
        )
    }

    val previewItems = remember(group.items) { group.items.take(COLLAPSED_NOTIFICATION_LIMIT) }
    val extraItems = remember(group.items) {
        if (group.items.size > COLLAPSED_NOTIFICATION_LIMIT) {
            group.items.drop(COLLAPSED_NOTIFICATION_LIMIT)
        } else {
            emptyList()
        }
    }

    val cardShape = remember { RoundedCornerShape(22.dp) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(palette.surfaceElevated.copy(alpha = 0.72f))
            .border(0.75.dp, palette.border.copy(alpha = 0.58f), cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Minimal app header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (extraItems.isNotEmpty()) Modifier.clickable(onClick = onToggleExpand)
                    else Modifier
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.surface.copy(alpha = 0.9f))
                    .border(0.6.dp, palette.border.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap!!,
                        contentDescription = group.appLabel,
                        contentScale = ContentScale.Crop,
                        colorFilter = if (useDefaultAppIcons) null else ColorFilter.tint(palette.primary, BlendMode.SrcIn),
                        modifier = Modifier.size(if (useDefaultAppIcons) 20.dp else 18.dp).clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = group.appLabel,
                        tint = palette.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Text(
                text = group.appLabel,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = palette.bodyFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${group.count}",
                fontFamily = JetBrainsMono,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        // Crisp timeline message items
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            previewItems.forEach { item ->
                NotificationSummaryItemRow(
                    item = item,
                    timeFormat = timeFormat,
                    palette = palette
                )
            }

            if (extraItems.isNotEmpty()) {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        extraItems.forEach { item ->
                            NotificationSummaryItemRow(
                                item = item,
                                timeFormat = timeFormat,
                                palette = palette
                            )
                        }
                    }
                }

                // Minimal, unobtrusive inline expand/collapse control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(palette.surface.copy(alpha = 0.55f))
                        .clickable(onClick = onToggleExpand)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("expand_notifications_toggle_${group.packageName}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isExpanded) {
                            "Show less"
                        } else {
                            "+${extraItems.size} more"
                        },
                        fontFamily = JetBrainsMono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (isExpanded) {
                            Icons.Outlined.KeyboardArrowUp
                        } else {
                            Icons.Outlined.KeyboardArrowDown
                        },
                        contentDescription = if (isExpanded) "Collapse notifications" else "Expand all notifications",
                        tint = palette.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationSummaryItemRow(
    item: BlockedNotificationItem,
    timeFormat: SimpleDateFormat,
    palette: FocusThemePalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Subtle vertical timeline hairline accent
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .width(2.dp)
                .height(if (item.snippet.isNotBlank() && item.snippet != item.title) 28.dp else 13.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.primary.copy(alpha = 0.45f))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    fontFamily = palette.bodyFont,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = timeFormat.format(Date(item.timestampMs)),
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    color = palette.textSecondary.copy(alpha = 0.85f)
                )
            }
            if (item.snippet.isNotBlank() && item.snippet != item.title) {
                Text(
                    text = item.snippet,
                    fontFamily = palette.bodyFont,
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    color = palette.textSecondary.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
