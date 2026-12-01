package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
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

private const val COLLAPSED_NOTIFICATION_LIMIT = 4

/**
 * Shared blocked-notification summary body used by both [BlockedSummaryBottomSheet]
 * and the Dynamic Island Notification Summary Large Island so the layout, per-app grouping,
 * expand toggles, and scrollable list stay 100% consistent.
 */
@Composable
fun BlockedNotificationSummaryContent(
    blockerState: NotificationBlockerState,
    palette: FocusThemePalette = LocalFocusTheme.current,
    maxListHeight: Dp = 420.dp,
    headerIconSize: Dp = 44.dp
) {
    val haptics = rememberFocusHaptics()
    val groups = blockerState.groupedLastSummary
    val totalCount = blockerState.totalBlockedCount
    var expandedPackages by remember { mutableStateOf(emptySet<String>()) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(headerIconSize)
                .clip(CircleShape)
                .background(palette.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size((headerIconSize.value * 0.48f).dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "While You Were Focused",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = palette.displayFont,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$totalCount distraction${if (totalCount == 1) "" else "s"} silenced across ${groups.size} app${if (groups.size == 1) "" else "s"}",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = palette.bodyFont,
                color = palette.textSecondary
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = palette.primaryContainer
        ) {
            Text(
                text = "$totalCount",
                fontFamily = JetBrainsMono,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primary,
                modifier = Modifier
                    .padding(horizontal = 11.dp, vertical = 4.dp)
                    .testTag("blocked_summary_total_badge")
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = palette.surfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PhoneInTalk,
                contentDescription = null,
                tint = palette.success,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Incoming phone calls and alarms remained allowed.",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = palette.bodyFont,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
        }
    }

    if (groups.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "No blocked notifications logged from your last session.",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = palette.bodyFont,
                color = palette.textSecondary,
                modifier = Modifier.padding(18.dp)
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxListHeight),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = groups,
                key = { it.packageName }
            ) { group ->
                val isExpanded = group.packageName in expandedPackages
                BlockedAppGroupCard(
                    group = group,
                    palette = palette,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        haptics.tick()
                        expandedPackages = if (isExpanded) {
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
fun BlockedAppGroupCard(
    group: BlockedAppGroup,
    palette: FocusThemePalette = LocalFocusTheme.current,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val context = LocalContext.current
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = FocusSettingsRepository.getCachedAppIconBitmap(group.packageName),
        key1 = group.packageName
    ) {
        if (value == null) {
            value = FocusSettingsRepository.loadAppIconBitmapAsync(context, group.packageName)
        }
    }

    val previewItems = remember(group.items) { group.items.take(COLLAPSED_NOTIFICATION_LIMIT) }
    val extraItems = remember(group.items) {
        if (group.items.size > COLLAPSED_NOTIFICATION_LIMIT) {
            group.items.drop(COLLAPSED_NOTIFICATION_LIMIT)
        } else {
            emptyList()
        }
    }

    val cardShape = remember { RoundedCornerShape(24.dp) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .focusGlassPanel(shape = cardShape, palette = palette, elevated = true)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.surface),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap!!,
                            contentDescription = group.appLabel,
                            contentScale = ContentScale.Crop,
                            colorFilter = ColorFilter.tint(palette.primary, BlendMode.SrcIn),
                            modifier = Modifier.size(22.dp).clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsOff,
                            contentDescription = group.appLabel,
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = group.appLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = palette.bodyFont,
                    fontSize = 14.5.sp,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.primaryContainer
                ) {
                    Text(
                        text = "${group.count}",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            ThemedDivider(palette = palette)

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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(palette.primaryContainer.copy(alpha = 0.78f))
                        .clickable(onClick = onToggleExpand)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("expand_notifications_toggle_${group.packageName}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isExpanded) {
                            "Show less"
                        } else {
                            "+${extraItems.size} more notification${if (extraItems.size == 1) "" else "s"}"
                        },
                        fontFamily = JetBrainsMono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary
                    )
                    Icon(
                        imageVector = if (isExpanded) {
                            Icons.Outlined.KeyboardArrowUp
                        } else {
                            Icons.Outlined.KeyboardArrowDown
                        },
                        contentDescription = if (isExpanded) {
                            "Collapse notifications"
                        } else {
                            "Expand all notifications"
                        },
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp)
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
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = palette.bodyFont,
                fontSize = 12.5.sp,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = timeFormat.format(Date(item.timestampMs)),
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                color = palette.textSecondary
            )
        }
        if (item.snippet.isNotBlank() && item.snippet != item.title) {
            Text(
                text = item.snippet,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = palette.bodyFont,
                fontSize = 12.sp,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
