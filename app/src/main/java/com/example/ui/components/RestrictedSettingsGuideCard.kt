package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme

/**
 * 3-step visual guide explaining how to unblock Android 13+ "Restricted setting"
 * toggles (Accessibility / Notification Listener) in App Info.
 */
@Composable
fun RestrictedSettingsVisualGuideCard(
    modifier: Modifier = Modifier,
    defaultExpanded: Boolean = true
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    var expanded by rememberSaveable { mutableStateOf(defaultExpanded) }

    val cardBg = if (palette.isLiquidGlass) palette.modalSurface else Color(0xFF101014)
    val innerBg = if (palette.isLiquidGlass) palette.modalSurfaceElevated else Color(0xFF16161B)
    val accent = palette.primary
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary
    val cardBorder = accent.copy(alpha = 0.28f)
    val innerBorder = palette.borderHighlight.copy(alpha = 0.45f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(0.75.dp, cardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ALLOW RESTRICTED SETTINGS GUIDE",
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                    color = accent
                )
                Text(
                    text = "If Android blocks Accessibility or Alerts",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Visual mini wireframe of Android App Info top-right 3-dots menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(innerBg)
                        .border(if (palette.isNothingDot) 1.dp else 0.6.dp, innerBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppInfoMenuWireframe(
                        accent = accent,
                        frameBg = palette.background,
                        frameBorder = palette.borderHighlight,
                        popupBg = palette.surfaceElevated,
                        lineColor = textPrimary
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "WHY IS ⋮ HIDDEN AT FIRST?",
                            fontFamily = JetBrainsMono,
                            fontSize = 9.sp,
                            letterSpacing = 0.9.sp,
                            color = textSecondary
                        )
                        Text(
                            text = "Android only reveals \"Allow restricted settings\" under the App Info top-right ⋮ menu AFTER you tap a blocked permission toggle once.",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = textPrimary.copy(alpha = 0.88f)
                        )
                    }
                }

                RestrictedStepRow(
                    step = "01",
                    accent = accent,
                    title = "Tap the permission toggle first",
                    detail = "When \"Restricted setting\" pops up, tap OK so Android unlocks the App Info option."
                )
                RestrictedStepRow(
                    step = "02",
                    accent = accent,
                    title = "Open App Info -> tap top-right ⋮",
                    detail = "Look at the very top-right corner of the App Info screen (next to the title bar)."
                )
                RestrictedStepRow(
                    step = "03",
                    accent = accent,
                    title = "Tap \"Allow restricted settings\"",
                    detail = "Confirm your PIN or fingerprint, then return and flip the permission toggle ON."
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable {
                            runCatching {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Open App Info",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun RestrictedStepRow(
    step: String,
    accent: Color,
    title: String,
    detail: String
) {
    val palette = LocalFocusTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(0.6.dp, accent.copy(alpha = 0.40f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step,
                fontFamily = JetBrainsMono,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = detail,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun AppInfoMenuWireframe(
    accent: Color,
    frameBg: Color,
    frameBorder: Color,
    popupBg: Color,
    lineColor: Color
) {
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 74.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(frameBg)
            .border(0.75.dp, frameBorder.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Header bar line
            drawLine(
                color = lineColor.copy(alpha = 0.14f),
                start = Offset(0f, h * 0.30f),
                end = Offset(w, h * 0.30f),
                strokeWidth = 1.dp.toPx()
            )
            // Back arrow placeholder & "App info" pill
            drawRoundRect(
                color = lineColor.copy(alpha = 0.22f),
                topLeft = Offset(w * 0.12f, h * 0.11f),
                size = Size(w * 0.42f, h * 0.08f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Highlighted red ring around top-right 3 dots
            val menuCenter = Offset(w * 0.83f, h * 0.15f)
            drawCircle(
                color = accent.copy(alpha = 0.22f),
                radius = 9.dp.toPx(),
                center = menuCenter
            )
            drawCircle(
                color = accent,
                radius = 9.dp.toPx(),
                center = menuCenter,
                style = Stroke(width = 1.2.dp.toPx())
            )
            // Popup dropdown preview
            drawRoundRect(
                color = popupBg,
                topLeft = Offset(w * 0.24f, h * 0.34f),
                size = Size(w * 0.68f, h * 0.32f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.65f),
                topLeft = Offset(w * 0.24f, h * 0.34f),
                size = Size(w * 0.68f, h * 0.32f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 0.9.dp.toPx())
            )
            drawRoundRect(
                color = lineColor.copy(alpha = 0.82f),
                topLeft = Offset(w * 0.31f, h * 0.46f),
                size = Size(w * 0.52f, h * 0.08f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = null,
            tint = accent,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 6.dp)
                .size(13.dp)
        )
    }
}
