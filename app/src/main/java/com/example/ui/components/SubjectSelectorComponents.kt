package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FocusStatsRepository
import com.example.data.FocusSubject
import com.example.data.FocusSubjectRepository
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme

fun subjectIconForKey(iconKey: String): ImageVector = when (iconKey.trim().lowercase()) {
    "school" -> Icons.Outlined.School
    "code" -> Icons.Outlined.Code
    "menu_book" -> Icons.AutoMirrored.Outlined.MenuBook
    "edit_note" -> Icons.Outlined.EditNote
    "calculate" -> Icons.Outlined.Calculate
    "science" -> Icons.Outlined.Science
    "palette" -> Icons.Outlined.Palette
    "work" -> Icons.Outlined.WorkOutline
    "layers" -> Icons.Outlined.Layers
    else -> Icons.Outlined.Bolt
}

/**
 * Tactile pill displaying the currently chosen work/subject before or during Focus Lock.
 */
@Composable
fun ActiveSubjectSelectorPill(
    subject: FocusSubject,
    todaySubjectMs: Long = 0L,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberSpringPressScale(interaction, pressedScale = 0.96f)
    val subColor = remember(subject.colorHex) { Color(subject.colorHex) }
    val shape = remember { RoundedCornerShape(50) }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .focusGlassPanel(
                shape = shape,
                palette = palette,
                elevated = true,
                highlightAccent = if (palette.isLiquidGlass) subColor.copy(alpha = 0.32f) else subColor.copy(alpha = 0.55f),
                showOrnaments = false
            )
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                haptics.tap()
                onClick()
            }
            .padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 7.dp else 9.dp
            )
            .testTag("active_subject_selector_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 20.dp else 22.dp)
                .clip(CircleShape)
                .background(if (palette.isLiquidGlass) Color(0xCC06080C) else subColor.copy(alpha = 0.18f))
                .border(
                    width = if (palette.isLiquidGlass) 0.85.dp else 0.75.dp,
                    brush = if (palette.isLiquidGlass) {
                        Brush.linearGradient(
                            0.0f to subColor.copy(alpha = 0.85f),
                            0.5f to Color.White.copy(alpha = 0.18f),
                            1.0f to subColor.copy(alpha = 0.45f)
                        )
                    } else {
                        SolidColor(subColor.copy(alpha = 0.55f))
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = subjectIconForKey(subject.iconKey),
                contentDescription = null,
                tint = subColor,
                modifier = Modifier.size(if (compact) 12.dp else 13.dp)
            )
        }
        Text(
            text = subject.name,
            fontFamily = palette.bodyFont,
            fontSize = if (compact) 12.5.sp else 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = if (compact) Icons.Outlined.SwapHoriz else Icons.Outlined.ExpandMore,
            contentDescription = "Switch work or subject",
            tint = palette.textSecondary,
            modifier = Modifier.size(15.dp)
        )
    }
}

/**
 * Rich Bottom Sheet for picking, creating, editing, and managing Focus Subjects / Work tags.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectQuickPickerSheet(
    subjects: List<FocusSubject>,
    activeSubjectId: String,
    todayPerSubjectMs: Map<String, Long> = emptyMap(),
    onSelectSubject: (FocusSubject) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showCreator by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<FocusSubject?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.modalSurface,
        contentColor = palette.textPrimary,
        scrimColor = palette.modalScrim,
        modifier = Modifier.obsidianGlassRim(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), palette, elevated = true),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.borderHighlight)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showCreator || editingSubject != null) {
                        if (editingSubject != null) "Edit Subject" else "New Subject"
                    } else {
                        "Focus Work & Subjects"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = palette.displayFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!showCreator && editingSubject == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.primary.copy(alpha = 0.14f))
                            .border(0.8.dp, palette.primary.copy(alpha = 0.42f), RoundedCornerShape(50))
                            .clickable {
                                haptics.tap()
                                showCreator = true
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("add_subject_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "New subject",
                            tint = palette.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "New",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary
                        )
                    }
                }
            }

            if (showCreator || editingSubject != null) {
                SubjectEditorInlineForm(
                    palette = palette,
                    initialSubject = editingSubject,
                    onCancel = {
                        showCreator = false
                        editingSubject = null
                    },
                    onSave = { name, colorHex, iconKey, dailyTargetMin ->
                        val saved = FocusSubjectRepository.upsertSubject(
                            context = context,
                            id = editingSubject?.id,
                            name = name,
                            colorHex = colorHex,
                            iconKey = iconKey,
                            dailyTargetMinutes = dailyTargetMin
                        )
                        haptics.confirm()
                        showCreator = false
                        editingSubject = null
                        onSelectSubject(saved)
                    },
                    onDelete = editingSubject?.takeIf { it.id != FocusSubjectRepository.GENERAL_SUBJECT_ID }?.let { sub ->
                        {
                            FocusSubjectRepository.archiveOrDeleteSubject(context, sub.id)
                            haptics.tick()
                            editingSubject = null
                        }
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(subjects, key = { it.id }) { subject ->
                        val isSelected = subject.id == activeSubjectId
                        val subColor = remember(subject.colorHex) { Color(subject.colorHex) }
                        val todayMs = todayPerSubjectMs[subject.id] ?: 0L
                        val rowShape = RoundedCornerShape(18.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(palette.modalSurfaceElevated, rowShape)
                                .then(
                                    if (isSelected) {
                                        Modifier.background(subColor.copy(alpha = 0.11f), rowShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.85.dp,
                                    color = if (isSelected) subColor else palette.border,
                                    shape = rowShape
                                )
                                .clickable {
                                    haptics.segment()
                                    onSelectSubject(subject)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("subject_option_${subject.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(subColor.copy(alpha = 0.16f))
                                    .border(0.85.dp, subColor.copy(alpha = 0.48f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = subjectIconForKey(subject.iconKey),
                                    contentDescription = null,
                                    tint = subColor,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.name,
                                    fontFamily = palette.bodyFont,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                                val subCaption = buildString {
                                    if (todayMs > 0L) {
                                        append(FocusStatsRepository.formatDurationShort(todayMs))
                                        append(" today")
                                    } else {
                                        append("Ready")
                                    }
                                    if (subject.dailyTargetMinutes > 0L) {
                                        append(" · Target ${subject.dailyTargetMinutes}m")
                                    }
                                }
                                Text(
                                    text = subCaption,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    color = palette.textSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    editingSubject = subject
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit ${subject.name}",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(subColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = Color.Black,
                                        modifier = Modifier.size(13.dp)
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
private fun SubjectEditorInlineForm(
    palette: FocusThemePalette,
    initialSubject: FocusSubject?,
    onCancel: () -> Unit,
    onSave: (name: String, colorHex: Long, iconKey: String, dailyTargetMinutes: Long) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val haptics = rememberFocusHaptics()
    var name by remember(initialSubject) { mutableStateOf(initialSubject?.name ?: "") }
    var colorHex by remember(initialSubject) {
        mutableLongStateOf(initialSubject?.colorHex ?: FocusSubjectRepository.SUBJECT_COLOR_SWATCHES.first())
    }
    var iconKey by remember(initialSubject) {
        mutableStateOf(initialSubject?.iconKey ?: FocusSubjectRepository.SUBJECT_ICON_KEYS.first())
    }
    var targetMinutes by remember(initialSubject) {
        mutableLongStateOf(initialSubject?.dailyTargetMinutes ?: 0L)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Name input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.modalSurfaceElevated)
                .border(1.dp, Color(colorHex).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = subjectIconForKey(iconKey),
                contentDescription = null,
                tint = Color(colorHex),
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (name.isEmpty()) {
                    Text(
                        text = "e.g., Mathematics, Physics, Deep Work",
                        fontSize = 14.sp,
                        color = palette.textSecondary.copy(alpha = 0.65f)
                    )
                }
                BasicTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = palette.bodyFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(Color(colorHex)),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Color swatches
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "ACCENT COLOR",
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FocusSubjectRepository.SUBJECT_COLOR_SWATCHES.forEach { hex ->
                    val swatch = Color(hex)
                    val selected = colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .then(
                                if (selected) {
                                    Modifier.border(2.5.dp, palette.textPrimary, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                haptics.tick()
                                colorHex = hex
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Icon chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "ICON",
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FocusSubjectRepository.SUBJECT_ICON_KEYS.forEach { key ->
                    val selected = iconKey == key
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) Color(colorHex).copy(alpha = 0.22f)
                                else palette.modalSurfaceElevated
                            )
                            .border(
                                0.85.dp,
                                if (selected) Color(colorHex) else palette.border,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                haptics.tick()
                                iconKey = key
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = subjectIconForKey(key),
                            contentDescription = key,
                            tint = if (selected) Color(colorHex) else palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Daily Target chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "OPTIONAL DAILY TARGET",
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = palette.textSecondary
            )
            val options = listOf(0L to "Off", 30L to "30m", 60L to "1h", 120L to "2h", 180L to "3h")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (mins, label) ->
                    val selected = targetMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) Color(colorHex)
                                else palette.modalSurfaceElevated
                            )
                            .border(
                                width = if (selected) 0.dp else 1.dp,
                                color = if (selected) Color.Transparent else palette.border,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable {
                                haptics.tick()
                                targetMinutes = mins
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.Black else palette.textSecondary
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
            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(palette.error.copy(alpha = 0.14f))
                        .border(0.8.dp, palette.error.copy(alpha = 0.45f), CircleShape)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete subject",
                        tint = palette.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(50))
                    .border(0.85.dp, palette.borderHighlight, RoundedCornerShape(50))
                    .clickable {
                        haptics.tap()
                        onCancel()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Cancel",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary
                )
            }
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(trimmed, colorHex, iconKey, targetMinutes)
                    }
                },
                enabled = name.trim().isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary
                ),
                modifier = Modifier
                    .weight(1.3f)
                    .height(46.dp)
            ) {
                Text(
                    text = "Save Subject",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Overlay-safe in-tree modal switcher for changing the active Focus Subject mid-session inside LockService
 * without launching a separate Popup/BottomSheet window.
 */
@Composable
fun InLockSubjectSwitcherOverlay(
    visible: Boolean,
    activeSubject: FocusSubject,
    subjects: List<FocusSubject>,
    onSelectSubject: (FocusSubject) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
            scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
            scaleOut(targetScale = 0.94f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.modalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            val cardShape = remember { RoundedCornerShape(26.dp) }
            val activeAccent = Color(activeSubject.colorHex)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = cardShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.6f),
                        spotColor = Color.Black.copy(alpha = 0.78f)
                    )
                    .focusFrostedModalPanel(
                        shape = cardShape,
                        palette = palette,
                        elevated = true,
                        highlightAccent = activeAccent,
                        showOrnaments = false
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Switch Focus Work",
                            fontFamily = palette.displayFont,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Previous minutes stay saved to ${activeSubject.name}",
                            fontSize = 11.5.sp,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjects.forEach { sub ->
                        val isCurrent = sub.id == activeSubject.id
                        val subColor = remember(sub.colorHex) { Color(sub.colorHex) }
                        val highlightAlpha by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (isCurrent) 0.16f else 0f,
                            label = "lock_sub_alpha"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.modalSurfaceElevated)
                                .then(
                                    if (highlightAlpha > 0f) {
                                        Modifier.background(subColor.copy(alpha = highlightAlpha))
                                    } else {
                                        Modifier
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (isCurrent) subColor else palette.border,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptics.segment()
                                    onSelectSubject(sub)
                                    onDismiss()
                                }
                                .padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(subColor.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = subjectIconForKey(sub.iconKey),
                                    contentDescription = null,
                                    tint = subColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = sub.name,
                                fontFamily = palette.bodyFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isCurrent) {
                                Text(
                                    text = "ACTIVE",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = subColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
