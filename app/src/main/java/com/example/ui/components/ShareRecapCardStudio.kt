package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.Session
import com.example.data.FocusSubject
import com.example.data.FocusSubjectRepository
import com.example.data.FocusXpState
import com.example.data.NotificationBlockerRepository
import com.example.ui.theme.DotGothic16
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

enum class RecapCardTheme(val label: String) {
    NOTHING_MONO("Nothing"),
    LIQUID_GLASS("Glass"),
    CRIMSON("Crimson"),
    AMBER("Amber"),
    SAGE("Sage")
}

enum class RecapTimeframe(val label: String, val days: Int) {
    TODAY("Today", 1),
    WEEK("7 Days", 7),
    MONTH("30 Days", 30),
    CUSTOM("Custom", 1)
}

@Immutable
data class RecapCardData(
    val timeframeLabel: String,
    val dateRangeLabel: String,
    val totalFocusMs: Long,
    val sessionCount: Int,
    val dailyGoalMinutes: Long,
    val goalPercent: Int,
    val currentStreak: Int,
    val longestSessionMs: Long,
    val miniHeatmapLevels: List<Int>,
    val subjectName: String = "General",
    val xpEarned: Int = 0,
    val notificationsSilenced: Int = 0,
    val lockMode: String = "MANUAL",
    val receiptCode: String = "FL-849201"
)

@Immutable
data class RecapCardOptions(
    val theme: RecapCardTheme = RecapCardTheme.NOTHING_MONO,
    val showStreakAndBest: Boolean = true,
    val showGoalProgress: Boolean = true,
    val showMiniHeatmap: Boolean = true
)

object ShareRecapCardRenderer {

    private val receiptPaperColor = Color(0xFFF3F0EA)
    private val receiptInkDark = Color(0xFF0A0A0A)
    private val receiptInkMuted = Color(0xFF5D5A54)
    private val receiptCrimson = Color(0xFFE11D48)

    fun buildRecapData(
        sessions: List<Session>,
        xpState: FocusXpState,
        dailyGoalMinutes: Long,
        timeframe: RecapTimeframe,
        customDateMs: Long? = null,
        knownSubjects: List<FocusSubject> = emptyList(),
        notificationsSilenced: Int = 0
    ): RecapCardData {
        val anchorCal = Calendar.getInstance().apply {
            if (timeframe == RecapTimeframe.CUSTOM && customDateMs != null) {
                timeInMillis = customDateMs
            }
        }
        val endDayCal = (anchorCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val spanDays = if (timeframe == RecapTimeframe.CUSTOM) 1 else timeframe.days
        val startDayCal = (anchorCal.clone() as Calendar).apply {
            add(Calendar.DATE, -(spanDays - 1))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val filtered = sessions.filter { it.startTime in startDayCal.timeInMillis..endDayCal.timeInMillis }
        val totalMs = filtered.sumOf { it.duration }
        val longestSessionMs = filtered.maxOfOrNull { it.duration } ?: 0L
        val targetMs = dailyGoalMinutes.coerceAtLeast(1L) * 60_000L * spanDays
        val goalPct = ((totalMs.toFloat() / targetMs.toFloat()) * 100f).roundToInt().coerceIn(0, 999)

        val fmt = SimpleDateFormat("MMM d", Locale.US)
        val fullDayFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
        val dateRangeLabel = if (spanDays == 1) {
            fullDayFmt.format(anchorCal.time)
        } else {
            "${fmt.format(startDayCal.time)} – ${fmt.format(anchorCal.time)}"
        }
        val timeframeChip = if (timeframe == RecapTimeframe.CUSTOM) {
            fmt.format(anchorCal.time).uppercase(Locale.US)
        } else {
            timeframe.label.uppercase(Locale.US)
        }

        val anchorMidnight = (anchorCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayTotals = mutableMapOf<Long, Long>()
        for (s in sessions) {
            val c = Calendar.getInstance().apply {
                timeInMillis = s.startTime
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            dayTotals[c.timeInMillis] = (dayTotals[c.timeInMillis] ?: 0L) + s.duration
        }
        val singleDayGoal = dailyGoalMinutes.coerceAtLeast(15L) * 60_000L
        val miniHeatmap = (34 downTo 0).map { daysAgo ->
            val cal = (anchorMidnight.clone() as Calendar).apply { add(Calendar.DATE, -daysAgo) }
            val ms = dayTotals[cal.timeInMillis] ?: 0L
            val ratio = (ms.toFloat() / singleDayGoal.toFloat()).coerceIn(0f, 1f)
            when {
                ratio >= 0.85f -> 3
                ratio >= 0.45f -> 2
                ratio > 0f -> 1
                else -> 0
            }
        }

        val topSubjectId = filtered
            .groupBy { it.subjectId?.ifBlank { "general" } ?: "general" }
            .maxByOrNull { (_, list) -> list.sumOf { it.duration } }
            ?.key ?: "general"
        val resolvedSubject = knownSubjects.firstOrNull { it.id == topSubjectId }?.name
            ?: if (topSubjectId.equals("general", ignoreCase = true)) "General" else topSubjectId

        val startKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(startDayCal.time)
        val endKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(endDayCal.time)
        val xpFromHistory = xpState.history
            .filter { it.dateKey in startKey..endKey && it.deltaXp > 0 }
            .sumOf { it.deltaXp }
        val estimatedXp = if (xpFromHistory > 0) xpFromHistory else ((totalMs / 3_600_000f) * 10f).roundToInt()

        val hashSeed = abs((totalMs + filtered.size * 7919L + anchorMidnight.timeInMillis / 86_400_000L) % 900_000L) + 100_000L
        val receiptId = "FL-${hashSeed.toString().padStart(6, '0')}"

        return RecapCardData(
            timeframeLabel = timeframeChip,
            dateRangeLabel = dateRangeLabel,
            totalFocusMs = totalMs,
            sessionCount = filtered.size,
            dailyGoalMinutes = dailyGoalMinutes,
            goalPercent = goalPct,
            currentStreak = xpState.currentStreak,
            longestSessionMs = longestSessionMs,
            miniHeatmapLevels = miniHeatmap,
            subjectName = resolvedSubject,
            xpEarned = estimatedXp,
            notificationsSilenced = notificationsSilenced.coerceAtLeast(0),
            lockMode = if (timeframe == RecapTimeframe.TODAY) "FOCUS SESSION" else timeframe.label.uppercase(Locale.US),
            receiptCode = receiptId
        )
    }

    fun formatDurationHeadline(ms: Long): String {
        val totalMins = (ms / 60_000L).coerceAtLeast(0L)
        val hrs = totalMins / 60L
        val mins = totalMins % 60L
        return if (hrs > 0L) "${hrs}h ${mins}m" else "${mins}m"
    }

    fun buildPlainTextReceipt(data: RecapCardData): String {
        val silencedLine = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
            "NOTIFICATIONS SILENCED : ${data.notificationsSilenced}"
        } else {
            "NOTIFICATIONS SILENCED : LIVE PILL MODE"
        }
        return buildString {
            appendLine("===============================")
            appendLine("          FOCUS LOCK")
            appendLine("   FOCUS RECEIPT · ${data.receiptCode}")
            appendLine("   ${data.dateRangeLabel}")
            appendLine("-------------------------------")
            appendLine("SUBJECT                : ${data.subjectName.uppercase(Locale.US)}")
            appendLine("DURATION               : ${formatDurationHeadline(data.totalFocusMs)}")
            appendLine("STREAK                 : ${data.currentStreak} ${if (data.currentStreak == 1) "DAY" else "DAYS"}")
            appendLine("XP EARNED              : +${data.xpEarned} XP")
            appendLine(silencedLine)
            appendLine("LOCK MODE              : ${data.lockMode}")
            appendLine("-------------------------------")
            appendLine("  YOUR FUTURE SELF THANKS YOU")
            appendLine("===============================")
        }
    }

    fun renderCardBitmap(
        context: Context,
        data: RecapCardData,
        options: RecapCardOptions,
        widthPx: Int = 1080,
        heightPx: Int = 1480
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = widthPx / 1080f

        val dotFace = runCatching {
            ResourcesCompat.getFont(context, R.font.dotgothic16) ?: Typeface.MONOSPACE
        }.getOrDefault(Typeface.MONOSPACE)
        val monoFace = runCatching {
            ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
        }.getOrDefault(Typeface.MONOSPACE)

        // AMOLED #0A0A0A backdrop
        canvas.drawColor(android.graphics.Color.parseColor("#0A0A0A"))

        val marginX = 96f * s
        val topY = 90f * s
        val bottomY = heightPx - 90f * s
        val paperLeft = marginX
        val paperRight = widthPx - marginX
        val toothW = 28f * s
        val toothH = 18f * s

        // Cream Thermal Receipt Paper (#F3F0EA) with serrated zig-zag top and bottom edges
        val paperPath = Path().apply {
            moveTo(paperLeft, topY + toothH)
            var x = paperLeft
            while (x < paperRight - 1f) {
                val midX = (x + toothW * 0.5f).coerceAtMost(paperRight)
                val nextX = (x + toothW).coerceAtMost(paperRight)
                lineTo(midX, topY)
                lineTo(nextX, topY + toothH)
                x = nextX
            }
            lineTo(paperRight, bottomY - toothH)
            x = paperRight
            while (x > paperLeft + 1f) {
                val midX = (x - toothW * 0.5f).coerceAtLeast(paperLeft)
                val nextX = (x - toothW).coerceAtLeast(paperLeft)
                lineTo(midX, bottomY)
                lineTo(nextX, bottomY - toothH)
                x = nextX
            }
            close()
        }

        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F3F0EA")
        }
        canvas.drawPath(paperPath, paperPaint)

        val inkDark = android.graphics.Color.parseColor("#0A0A0A")
        val inkMuted = android.graphics.Color.parseColor("#5D5A54")
        val crimson = android.graphics.Color.parseColor("#E11D48")

        val innerPad = 68f * s
        val contentLeft = paperLeft + innerPad
        val contentRight = paperRight - innerPad
        val centerX = widthPx / 2f

        // Focus Lock Geometric Emblem
        val logoY = topY + 96f * s
        val logoOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            style = Paint.Style.STROKE
            strokeWidth = 6f * s
        }
        canvas.drawCircle(centerX, logoY, 26f * s, logoOutline)
        val logoDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimson }
        canvas.drawCircle(centerX, logoY, 9f * s, logoDot)

        // Dot-Matrix Brand + Receipt Code
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 48f * s
            typeface = dotFace
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText("FOCUS LOCK", centerX, logoY + 74f * s, headerPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 24f * s
            typeface = monoFace
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("FOCUS RECEIPT · ${data.receiptCode}", centerX, logoY + 118f * s, subPaint)
        canvas.drawText(data.dateRangeLabel.uppercase(Locale.US), centerX, logoY + 154f * s, subPaint)

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#C8C2B8")
            strokeWidth = 3f * s
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(14f * s, 10f * s), 0f)
        }

        var cursorY = logoY + 196f * s
        canvas.drawLine(contentLeft, cursorY, contentRight, cursorY, dashPaint)
        cursorY += 72f * s

        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 25f * s
            typeface = monoFace
            isFakeBoldText = true
            textAlign = Paint.Align.LEFT
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 27f * s
            typeface = monoFace
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }

        val silencedLabel = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
            "${data.notificationsSilenced}"
        } else {
            "LIVE PILL"
        }
        val rows = listOf(
            "SUBJECT" to data.subjectName.uppercase(Locale.US),
            "DURATION" to formatDurationHeadline(data.totalFocusMs).uppercase(Locale.US),
            "STREAK" to "${data.currentStreak} ${if (data.currentStreak == 1) "DAY" else "DAYS"}",
            "XP EARNED" to "+${data.xpEarned} XP",
            "NOTIFICATIONS SILENCED" to silencedLabel,
            "LOCK MODE" to data.lockMode
        )

        rows.forEach { (k, v) ->
            canvas.drawText(k, contentLeft, cursorY, keyPaint)
            canvas.drawText(v, contentRight, cursorY, valPaint)
            cursorY += 66f * s
            canvas.drawLine(contentLeft, cursorY - 26f * s, contentRight, cursorY - 26f * s, dashPaint)
            cursorY += 24f * s
        }

        cursorY += 16f * s
        val signOffPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 27f * s
            typeface = dotFace
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("YOUR FUTURE SELF THANKS YOU", centerX, cursorY, signOffPaint)

        // Vertical Thermal Barcode Graphic
        val barcodeTop = cursorY + 48f * s
        val barcodeBottom = barcodeTop + 124f * s
        val barcodeLeft = contentLeft + 24f * s
        val barcodeRight = contentRight - 24f * s
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkDark }
        val seedStr = data.receiptCode.filter { it.isDigit() }.ifBlank { "849201" }
        var bx = barcodeLeft
        var bi = 0
        while (bx < barcodeRight - 6f * s) {
            val digit = seedStr[bi % seedStr.length].digitToIntOrNull() ?: 3
            val barW = ((digit % 3) + 1) * 4.5f * s
            val gapW = (((digit + bi) % 2) + 1) * 4.5f * s
            if (bx + barW <= barcodeRight) {
                canvas.drawRect(bx, barcodeTop, bx + barW, barcodeBottom, barPaint)
            }
            bx += barW + gapW
            bi++
        }

        return bmp
    }

    fun shareRecapBitmap(context: Context, bitmap: Bitmap): Result<Unit> = runCatching {
        val file = File(context.cacheDir, "focus_lock_receipt_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "My Focus Lock Receipt")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Focus Receipt"))
    }
}

private class SerratedReceiptShape(
    private val toothWidthDp: Float = 10f,
    private val toothHeightDp: Float = 6f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val tw = toothWidthDp * density.density
        val th = toothHeightDp * density.density
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, th)
            var x = 0f
            while (x < size.width - 0.5f) {
                val midX = (x + tw * 0.5f).coerceAtMost(size.width)
                val nextX = (x + tw).coerceAtMost(size.width)
                lineTo(midX, 0f)
                lineTo(nextX, th)
                x = nextX
            }
            lineTo(size.width, size.height - th)
            x = size.width
            while (x > 0.5f) {
                val midX = (x - tw * 0.5f).coerceAtLeast(0f)
                val nextX = (x - tw).coerceAtLeast(0f)
                lineTo(midX, size.height)
                lineTo(nextX, size.height - th)
                x = nextX
            }
            close()
        }
        return Outline.Generic(path)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareRecapCardStudio(
    allSessions: List<Session>,
    xpState: FocusXpState,
    dailyGoalMinutes: Long,
    scrollState: ScrollState = rememberScrollState(),
    headerContent: (@Composable () -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onOpenYourLinks: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val scope = rememberCoroutineScope()

    // Ensure full-screen edge-to-edge rendering behind status/navigation bars & display cutouts
    // whenever hosted inside a Dialog window (matching RankCardScreen).
    SideEffect {
        val dialogWindow = findRecapDialogWindow(view.parent) ?: return@SideEffect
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
        val canvasArgb = android.graphics.Color.parseColor("#0A0A0A")
        val currentBg = decorView.background as? ColorDrawable
        if (currentBg == null || currentBg.color != canvasArgb) {
            dialogWindow.setBackgroundDrawable(ColorDrawable(canvasArgb))
        }
        val attrs = dialogWindow.attributes
        val desiredCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        } else {
            0
        }
        val requiredFlags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
        if (attrs.width != ViewGroup.LayoutParams.MATCH_PARENT ||
            attrs.height != ViewGroup.LayoutParams.MATCH_PARENT ||
            attrs.gravity != Gravity.FILL ||
            (attrs.flags and requiredFlags) != requiredFlags ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && attrs.layoutInDisplayCutoutMode != desiredCutoutMode)
        ) {
            dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            dialogWindow.addFlags(requiredFlags)
            dialogWindow.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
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
        val insetsController = WindowCompat.getInsetsController(dialogWindow, decorView)
        if (insetsController.isAppearanceLightStatusBars) {
            insetsController.isAppearanceLightStatusBars = false
        }
        if (insetsController.isAppearanceLightNavigationBars) {
            insetsController.isAppearanceLightNavigationBars = false
        }
        if (needsInsetsRefresh) {
            ViewCompat.requestApplyInsets(decorView)
        }
    }

    val subjectState by FocusSubjectRepository.observe(context).collectAsStateWithLifecycle()
    val blockerState by NotificationBlockerRepository.observe(context).collectAsStateWithLifecycle()

    var timeframe by remember { mutableStateOf(RecapTimeframe.TODAY) }
    var customDateMs by remember { mutableLongStateOf(startOfLocalDay(System.currentTimeMillis())) }
    var showDatePicker by remember { mutableStateOf(false) }

    val options = remember { RecapCardOptions(theme = RecapCardTheme.NOTHING_MONO) }
    var isExporting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val todayStartMs = remember { startOfLocalDay(System.currentTimeMillis()) }
    val canStepForward = customDateMs < todayStartMs

    val recapData = remember(
        allSessions,
        xpState,
        dailyGoalMinutes,
        timeframe,
        customDateMs,
        subjectState.subjects,
        blockerState.totalBlockedCount
    ) {
        ShareRecapCardRenderer.buildRecapData(
            sessions = allSessions,
            xpState = xpState,
            dailyGoalMinutes = dailyGoalMinutes,
            timeframe = timeframe,
            customDateMs = if (timeframe == RecapTimeframe.CUSTOM) customDateMs else null,
            knownSubjects = subjectState.subjects,
            notificationsSilenced = blockerState.totalBlockedCount
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
        ) {
            if (headerContent != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    headerContent()
                }
            } else if (onBack != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .heightIn(min = 60.dp)
                        .padding(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    val backScale = rememberSpringPressScale(backInteraction, pressedScale = 0.90f)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = backScale
                                scaleY = backScale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = backInteraction,
                                indication = null,
                                onClick = {
                                    haptics.tick()
                                    onBack()
                                }
                            )
                            .testTag("share_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (palette.isLiquidGlass) {
                                        Modifier.focusGlassPanel(shape = CircleShape, palette = palette, elevated = true, showOrnaments = false)
                                    } else {
                                        Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFF14161C), CircleShape)
                                            .border(1.dp, Color(0xFF2D313E), CircleShape)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFFF7F8FA),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Text(
                        text = "Recap Card",
                        fontFamily = palette.displayFont,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = Color(0xFFF7F8FA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (onOpenYourLinks != null) {
                        val pillInteraction = remember { MutableInteractionSource() }
                        val pillScale = rememberSpringPressScale(pillInteraction, pressedScale = 0.94f)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .graphicsLayer {
                                    scaleX = pillScale
                                    scaleY = pillScale
                                }
                                .clickable(
                                    interactionSource = pillInteraction,
                                    indication = null,
                                    onClick = {
                                        haptics.segment()
                                        onOpenYourLinks()
                                    }
                                )
                                .testTag("your_links_topbar_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .then(
                                        if (palette.isLiquidGlass) {
                                            Modifier.focusGlassPanel(shape = RoundedCornerShape(50), palette = palette, elevated = true, showOrnaments = false)
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color(0xFF14161C), RoundedCornerShape(50))
                                                .border(1.dp, Color(0xFF2D313E), RoundedCornerShape(50))
                                        }
                                    )
                                    .padding(horizontal = 13.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = palette.primary
                                )
                                Text(
                                    text = "Your Links",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFF7F8FA)
                                )
                            }
                        }
                    }
                }
            }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ElasticMorphingSegmentedPill(
                segments = remember {
                    RecapTimeframe.entries.map {
                        ElasticPillSegment(it.label, "recap_timeframe_${it.name.lowercase()}")
                    }
                },
                selectedIndex = RecapTimeframe.entries.indexOf(timeframe).coerceAtLeast(0),
                onSelectIndex = { idx ->
                    haptics.segment()
                    timeframe = RecapTimeframe.entries.getOrNull(idx) ?: RecapTimeframe.TODAY
                },
                height = 42.dp,
                fontSize = 12.sp
            )

            AnimatedVisibility(visible = timeframe == RecapTimeframe.CUSTOM) {
                val formattedCustomDate = remember(customDateMs) {
                    SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(Date(customDateMs))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusGlassPanel(shape = RoundedCornerShape(50), palette = palette)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .clickable {
                                haptics.tick()
                                customDateMs = shiftLocalDays(customDateMs, -1)
                            }
                            .testTag("recap_custom_date_prev"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous Day",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptics.tap()
                                showDatePicker = true
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("recap_custom_date_picker_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Pick Date",
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = formattedCustomDate,
                            fontFamily = JetBrainsMono,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated.copy(alpha = if (canStepForward) 1f else 0.4f))
                            .clickable(enabled = canStepForward) {
                                haptics.tick()
                                val next = shiftLocalDays(customDateMs, +1)
                                customDateMs = next.coerceAtMost(todayStartMs)
                            }
                            .testTag("recap_custom_date_next"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next Day",
                            tint = if (canStepForward) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Thermal Paper Focus Receipt floating on #0A0A0A AMOLED background
            FocusReceiptLiveCard(data = recapData)

            if (statusMessage != null) {
                Text(
                    text = statusMessage!!,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Two Pill Action Buttons: Solid White Share + Dark Outlined Copy Text
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        haptics.tap()
                        isExporting = true
                        statusMessage = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                val bmp = ShareRecapCardRenderer.renderCardBitmap(context, recapData, options)
                                ShareRecapCardRenderer.shareRecapBitmap(context, bmp)
                            }
                            isExporting = false
                            if (result.isSuccess) {
                                haptics.confirm()
                            } else {
                                haptics.reject()
                                statusMessage = "Could not export receipt image."
                            }
                        }
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0A0A0A)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("share_recap_image_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF0A0A0A)
                        )
                    } else {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(7.dp))
                        Text("Share", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        haptics.confirm()
                        val text = ShareRecapCardRenderer.buildPlainTextReceipt(recapData)
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cb?.setPrimaryClip(ClipData.newPlainText("Focus Receipt", text))
                        statusMessage = "Receipt text copied to clipboard"
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFF2B2B34)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF0A0A0A),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("copy_receipt_text_button")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(7.dp))
                    Text("Copy text", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(customDateMs) { localDayToUtcMidnight(customDateMs) }
        val todayUtcMillis = remember(todayStartMs) { localDayToUtcMidnight(todayStartMs) }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtcMillis
                }
            }
        )
        val pickerColors = DatePickerDefaults.colors(
            containerColor = palette.modalSurface,
            titleContentColor = palette.textPrimary,
            headlineContentColor = palette.textPrimary,
            weekdayContentColor = palette.textSecondary,
            subheadContentColor = palette.textSecondary,
            dayContentColor = palette.textPrimary,
            selectedDayContainerColor = palette.primary,
            selectedDayContentColor = palette.onPrimary,
            todayContentColor = palette.primary,
            todayDateBorderColor = palette.primary,
            yearContentColor = palette.textPrimary,
            selectedYearContainerColor = palette.primary,
            selectedYearContentColor = palette.onPrimary,
            currentYearContentColor = palette.primary,
            navigationContentColor = palette.textPrimary,
            dividerColor = palette.border
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(28.dp),
            colors = pickerColors,
            modifier = Modifier.obsidianGlassRim(RoundedCornerShape(28.dp), palette, elevated = true),
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMs ->
                            customDateMs = utcMidnightToLocalDay(utcMs).coerceAtMost(todayStartMs)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select", color = palette.primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        ) {
            DatePicker(state = pickerState, colors = pickerColors)
        }
    }
}

@Composable
private fun FocusReceiptLiveCard(data: RecapCardData) {
    val receiptShape = remember { SerratedReceiptShape() }
    val paperBg = Color(0xFFF3F0EA)
    val inkDark = Color(0xFF0A0A0A)
    val inkMuted = Color(0xFF5D5A54)
    val crimson = Color(0xFFE11D48)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(receiptShape)
            .background(paperBg, receiptShape)
            .padding(horizontal = 20.dp, vertical = 22.dp)
            .testTag("recap_card_preview")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Focus Lock Emblem + Dot-Matrix Header
            Canvas(modifier = Modifier.size(28.dp)) {
                val r = size.minDimension * 0.42f
                drawCircle(
                    color = inkDark,
                    radius = r,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = crimson,
                    radius = 3.5.dp.toPx()
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "FOCUS LOCK",
                    fontFamily = DotGothic16,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp,
                    color = inkDark
                )
                Text(
                    text = "FOCUS RECEIPT · ${data.receiptCode}",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = inkMuted
                )
                Text(
                    text = data.dateRangeLabel.uppercase(Locale.US),
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    color = inkMuted
                )
            }

            ReceiptDashedDivider()

            val silencedLabel = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                "${data.notificationsSilenced}"
            } else {
                "LIVE PILL"
            }
            val rows = listOf(
                "SUBJECT" to data.subjectName.uppercase(Locale.US),
                "DURATION" to ShareRecapCardRenderer.formatDurationHeadline(data.totalFocusMs).uppercase(Locale.US),
                "STREAK" to "${data.currentStreak} ${if (data.currentStreak == 1) "DAY" else "DAYS"}",
                "XP EARNED" to "+${data.xpEarned} XP",
                "NOTIFICATIONS SILENCED" to silencedLabel,
                "LOCK MODE" to data.lockMode
            )

            rows.forEachIndexed { idx, (key, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = key,
                        fontFamily = JetBrainsMono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkMuted
                    )
                    Text(
                        text = value,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (key == "XP EARNED") crimson else inkDark
                    )
                }
                if (idx < rows.lastIndex) {
                    ReceiptDashedDivider()
                }
            }

            ReceiptDashedDivider()

            Text(
                text = "YOUR FUTURE SELF THANKS YOU",
                fontFamily = DotGothic16,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = inkDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Crisp Vertical Thermal Barcode
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(42.dp)
                    .padding(top = 2.dp)
            ) {
                val seed = data.receiptCode.filter { it.isDigit() }.ifBlank { "849201" }
                var bx = 0f
                var i = 0
                while (bx < size.width - 2.dp.toPx()) {
                    val d = seed[i % seed.length].digitToIntOrNull() ?: 3
                    val bw = ((d % 3) + 1) * 1.5.dp.toPx()
                    val gw = (((d + i) % 2) + 1) * 1.6.dp.toPx()
                    if (bx + bw <= size.width) {
                        drawRect(
                            color = inkDark,
                            topLeft = Offset(bx, 0f),
                            size = Size(bw, size.height)
                        )
                    }
                    bx += bw + gw
                    i++
                }
            }
        }
    }
}

@Composable
private fun ReceiptDashedDivider() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawLine(
            color = Color(0xFFC8C2B8),
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
        )
    }
}

private fun startOfLocalDay(ms: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun shiftLocalDays(ms: Long, deltaDays: Int): Long {
    return Calendar.getInstance().apply {
        timeInMillis = ms
        add(Calendar.DATE, deltaDays)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun localDayToUtcMidnight(localMs: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMs }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

private fun utcMidnightToLocalDay(utcMs: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMs }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

private tailrec fun findRecapDialogWindow(parent: ViewParent?): Window? = when (parent) {
    is DialogWindowProvider -> parent.window
    null -> null
    else -> findRecapDialogWindow(parent.parent)
}
