package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.service.DynamicIslandManager
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlusJakartaSans
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full-screen pure white (#FFFFFF) calibration studio for Dynamic Island alignment.
 * Keeps the real pure-black alignment capsule continuously visible at the camera cutout,
 * while both the instructional header text and all 4 position/size controls sit inside
 * sleek curvy obsidian-black cards matching the app's signature curved card design.
 */
@Composable
fun DynamicIslandCalibrationScreen(
    settingsState: FocusSettingsState,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberFocusHaptics()

    BackHandler {
        haptics.tap()
        onDone()
    }

    DisposableEffect(Unit) {
        DynamicIslandManager.setPersistentCalibrationMode(context, true)
        onDispose {
            DynamicIslandManager.setPersistentCalibrationMode(context, false)
        }
    }

    val blackCardFill = Color(0xFF0A0B0F)
    val blackCardBorder = Color(0xFF232630)
    val dividerColor = Color(0xFF1E212B)
    val textOnBlack = Color(0xFFF6F7FB)
    val subTextOnBlack = Color(0xFFA2A8B8)
    val accentRed = Color(0xFFFF3B48)

    val headerCardShape = remember { RoundedCornerShape(28.dp) }
    val controlCardShape = remember { RoundedCornerShape(32.dp) }
    val statusPillShape = remember { RoundedCornerShape(50) }

    val xPercent = (settingsState.dynamicIslandOffsetXFraction * 100f).roundToInt()
    val xLabel = when {
        abs(xPercent) <= 2 -> "Center"
        xPercent < 0 -> "L ${abs(xPercent)}%"
        else -> "R ${xPercent}%"
    }
    val scalePct = (settingsState.dynamicIslandScale * 100f).roundToInt()

    var lastXBucket by remember {
        mutableIntStateOf((settingsState.dynamicIslandOffsetXFraction * 20f).roundToInt())
    }
    var lastYOffset by remember { mutableIntStateOf(settingsState.dynamicIslandTopOffsetDp) }
    var lastScalePct by remember { mutableIntStateOf(scalePct) }
    var lastHeightDp by remember { mutableIntStateOf(settingsState.dynamicIslandHeightDp) }

    Box(
        modifier = modifier
            .testTag("di_white_calibration_screen")
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Generous pure-white top zone so the black preview pill stands out sharply against white
            Spacer(modifier = Modifier.height(104.dp))

            // Curvy black card housing the calibration title & guidance text
            Surface(
                shape = headerCardShape,
                color = blackCardFill,
                border = BorderStroke(1.dp, blackCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = headerCardShape,
                        ambientColor = Color.Black.copy(alpha = 0.22f),
                        spotColor = Color.Black.copy(alpha = 0.28f)
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "Align Your Dynamic Island",
                        fontFamily = PlusJakartaSans,
                        fontSize = 18.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textOnBlack,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Center the red target ring over your front camera cutout using the sliders below.",
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.5.sp,
                        lineHeight = 17.5.sp,
                        color = subTextOnBlack,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Curvy black calibration box containing all 4 sliders + Reset + Done
            Surface(
                shape = controlCardShape,
                color = blackCardFill,
                border = BorderStroke(1.dp, blackCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = controlCardShape,
                        ambientColor = Color.Black.copy(alpha = 0.28f),
                        spotColor = Color.Black.copy(alpha = 0.36f)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Horizontal Position
                    DarkCalibrationSliderRow(
                        label = "Horizontal",
                        valueBadge = xLabel,
                        value = settingsState.dynamicIslandOffsetXFraction,
                        valueRange = -1f..1f,
                        onValueChange = { raw ->
                            val snapped = if (abs(raw) < 0.04f) 0f else raw
                            val bucket = (snapped * 20f).roundToInt()
                            if (bucket != lastXBucket) {
                                lastXBucket = bucket
                                haptics.tick()
                            }
                            FocusSettingsRepository.setDynamicIslandOffsetXFraction(context, snapped)
                        },
                        decreaseIcon = Icons.Outlined.ChevronLeft,
                        decreaseDescription = "Move island left",
                        onDecrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandOffsetXFraction - 0.04f).coerceIn(-1f, 1f)
                            FocusSettingsRepository.setDynamicIslandOffsetXFraction(
                                context,
                                if (abs(next) < 0.03f) 0f else next
                            )
                        },
                        increaseIcon = Icons.Outlined.ChevronRight,
                        increaseDescription = "Move island right",
                        onIncrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandOffsetXFraction + 0.04f).coerceIn(-1f, 1f)
                            FocusSettingsRepository.setDynamicIslandOffsetXFraction(
                                context,
                                if (abs(next) < 0.03f) 0f else next
                            )
                        },
                        testTag = "di_cal_offset_x_slider"
                    )

                    HorizontalDivider(color = dividerColor, thickness = 0.85.dp)

                    // 2. Vertical Position
                    DarkCalibrationSliderRow(
                        label = "Vertical",
                        valueBadge = "${settingsState.dynamicIslandTopOffsetDp}dp",
                        value = settingsState.dynamicIslandTopOffsetDp.toFloat(),
                        valueRange = FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP.toFloat()..
                            FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP.toFloat(),
                        onValueChange = { raw ->
                            val next = raw.roundToInt().coerceIn(
                                FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP,
                                FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP
                            )
                            if (next != lastYOffset) {
                                lastYOffset = next
                                haptics.tick()
                            }
                            FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, next)
                        },
                        decreaseIcon = Icons.Outlined.KeyboardArrowUp,
                        decreaseDescription = "Move island up",
                        onDecrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandTopOffsetDp - 1).coerceIn(
                                FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP,
                                FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP
                            )
                            FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, next)
                        },
                        increaseIcon = Icons.Outlined.KeyboardArrowDown,
                        increaseDescription = "Move island down",
                        onIncrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandTopOffsetDp + 1).coerceIn(
                                FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP,
                                FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP
                            )
                            FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, next)
                        },
                        testTag = "di_cal_offset_y_slider"
                    )

                    HorizontalDivider(color = dividerColor, thickness = 0.85.dp)

                    // 3. Width
                    DarkCalibrationSliderRow(
                        label = "Width",
                        valueBadge = "${scalePct}%",
                        value = settingsState.dynamicIslandScale.coerceIn(
                            FocusSettingsRepository.MIN_DI_SCALE,
                            FocusSettingsRepository.MAX_DI_SCALE
                        ),
                        valueRange = FocusSettingsRepository.MIN_DI_SCALE..FocusSettingsRepository.MAX_DI_SCALE,
                        onValueChange = { raw ->
                            val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(
                                FocusSettingsRepository.MIN_DI_SCALE,
                                FocusSettingsRepository.MAX_DI_SCALE
                            )
                            val pct = (stepped * 100f).roundToInt()
                            if (pct != lastScalePct) {
                                lastScalePct = pct
                                haptics.tick()
                            }
                            FocusSettingsRepository.setDynamicIslandScale(context, stepped)
                        },
                        decreaseIcon = Icons.Outlined.Remove,
                        decreaseDescription = "Decrease island width",
                        onDecrease = {
                            haptics.tick()
                            val next = (((settingsState.dynamicIslandScale - 0.05f) * 20f).roundToInt() / 20f).coerceIn(
                                FocusSettingsRepository.MIN_DI_SCALE,
                                FocusSettingsRepository.MAX_DI_SCALE
                            )
                            FocusSettingsRepository.setDynamicIslandScale(context, next)
                        },
                        increaseIcon = Icons.Outlined.Add,
                        increaseDescription = "Increase island width",
                        onIncrease = {
                            haptics.tick()
                            val next = (((settingsState.dynamicIslandScale + 0.05f) * 20f).roundToInt() / 20f).coerceIn(
                                FocusSettingsRepository.MIN_DI_SCALE,
                                FocusSettingsRepository.MAX_DI_SCALE
                            )
                            FocusSettingsRepository.setDynamicIslandScale(context, next)
                        },
                        testTag = "di_cal_width_slider"
                    )

                    HorizontalDivider(color = dividerColor, thickness = 0.85.dp)

                    // 4. Height
                    DarkCalibrationSliderRow(
                        label = "Height",
                        valueBadge = "${settingsState.dynamicIslandHeightDp}dp",
                        value = settingsState.dynamicIslandHeightDp.toFloat(),
                        valueRange = FocusSettingsRepository.MIN_DI_HEIGHT_DP.toFloat()..
                            FocusSettingsRepository.MAX_DI_HEIGHT_DP.toFloat(),
                        onValueChange = { raw ->
                            val next = raw.roundToInt().coerceIn(
                                FocusSettingsRepository.MIN_DI_HEIGHT_DP,
                                FocusSettingsRepository.MAX_DI_HEIGHT_DP
                            )
                            if (next != lastHeightDp) {
                                lastHeightDp = next
                                haptics.tick()
                            }
                            FocusSettingsRepository.setDynamicIslandHeightDp(context, next)
                        },
                        decreaseIcon = Icons.Outlined.Remove,
                        decreaseDescription = "Decrease island height",
                        onDecrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandHeightDp - 1).coerceIn(
                                FocusSettingsRepository.MIN_DI_HEIGHT_DP,
                                FocusSettingsRepository.MAX_DI_HEIGHT_DP
                            )
                            FocusSettingsRepository.setDynamicIslandHeightDp(context, next)
                        },
                        increaseIcon = Icons.Outlined.Add,
                        increaseDescription = "Increase island height",
                        onIncrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandHeightDp + 1).coerceIn(
                                FocusSettingsRepository.MIN_DI_HEIGHT_DP,
                                FocusSettingsRepository.MAX_DI_HEIGHT_DP
                            )
                            FocusSettingsRepository.setDynamicIslandHeightDp(context, next)
                        },
                        testTag = "di_cal_height_slider"
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Bottom Action Row: Reset + Done
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.confirm()
                                FocusSettingsRepository.setDynamicIslandOffsetXFraction(context, 0f)
                                FocusSettingsRepository.setDynamicIslandTopOffsetDp(
                                    context,
                                    FocusSettingsRepository.DEFAULT_DI_TOP_OFFSET_DP
                                )
                                FocusSettingsRepository.setDynamicIslandScale(
                                    context,
                                    FocusSettingsRepository.DEFAULT_DI_SCALE
                                )
                                FocusSettingsRepository.setDynamicIslandHeightDp(
                                    context,
                                    FocusSettingsRepository.DEFAULT_DI_HEIGHT_DP
                                )
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFF2D313F)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF14161D),
                                contentColor = textOnBlack
                            ),
                            modifier = Modifier
                                .testTag("di_cal_reset_button")
                                .weight(0.95f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = null,
                                tint = textOnBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reset",
                                fontFamily = PlusJakartaSans,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textOnBlack
                            )
                        }

                        Button(
                            onClick = {
                                haptics.confirm()
                                onDone()
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier
                                .testTag("di_cal_done_button")
                                .weight(1.35f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Done",
                                fontFamily = PlusJakartaSans,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Curvy black live-status pill so no text sits directly on white
            Surface(
                shape = statusPillShape,
                color = blackCardFill,
                border = BorderStroke(0.9.dp, blackCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accentRed)
                    )
                    Text(
                        text = "Preview stays live while you adjust",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.5.sp,
                        color = textOnBlack.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DarkCalibrationSliderRow(
    label: String,
    valueBadge: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    decreaseIcon: ImageVector,
    decreaseDescription: String,
    onDecrease: () -> Unit,
    increaseIcon: ImageVector,
    increaseDescription: String,
    onIncrease: () -> Unit,
    testTag: String
) {
    val textPrimary = Color(0xFFF6F7FB)
    val badgeBg = Color(0xFF191C26)
    val badgeBorder = Color(0xFF2B2F3D)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = PlusJakartaSans,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary
            )
            Text(
                text = valueBadge,
                fontFamily = JetBrainsMono,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg)
                    .border(0.75.dp, badgeBorder, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DarkStepperIconButton(
                icon = decreaseIcon,
                contentDescription = decreaseDescription,
                onClick = onDecrease
            )
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color(0xFF2B2F3C)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .testTag(testTag)
            )
            DarkStepperIconButton(
                icon = increaseIcon,
                contentDescription = increaseDescription,
                onClick = onIncrease
            )
        }
    }
}

@Composable
private fun DarkStepperIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xFF171A23))
            .border(1.dp, Color(0xFF2C3040), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(0xFFF6F7FB),
            modifier = Modifier.size(18.dp)
        )
    }
}
