package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.service.FocusCatMood
import com.example.service.FocusCatPose
import com.example.service.FocusCatState
import com.example.service.FocusCatSwatPhase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Plush, velvety painterly 3D warm caramel-ginger tabby palette inspired by the user's reference cat:
 * soft honey-caramel sunlit fur, warm sienna depth shadows, softly feathered cocoa-taupe mackerel stripes,
 * creamy ivory muzzle/chest ruff/mittens, dusty rose inner ears & nose, and warm glossy hazel-amber eyes.
 * Zero harsh comic ink outlines — depth is sculpted through volumetric gradients, soft rim lights,
 * ambient-occlusion contact shadows, and fine fur-tuft strokes.
 */
private object GingerTabbyPalette {
    val FurSunlit = Color(0xFFF6D7B2)
    val FurHighlight = Color(0xFFECBE8C)
    val FurBase = Color(0xFFDF9E66)
    val FurMid = Color(0xFFCA854C)
    val FurShadow = Color(0xFFA86435)
    val FurDeep = Color(0xFF7D4724)
    val FurEdgeSoft = Color(0xFF5D341B)

    val StripeFeather = Color(0xFF9C7258)
    val StripeMain = Color(0xFF7A533E)
    val StripeDeep = Color(0xFF5E3C2B)

    val CreamSunlit = Color(0xFFFFFBF4)
    val CreamLight = Color(0xFFFAF0E2)
    val CreamWarm = Color(0xFFEFD9BE)
    val CreamShadow = Color(0xFFD6BA98)

    val InnerEarLight = Color(0xFFF3B7B2)
    val InnerEarPink = Color(0xFFE39A96)
    val InnerEarDeep = Color(0xFFC47775)
    val CheekBlush = Color(0xFFE88F88)
    val NoseLight = Color(0xFFFFC1C2)
    val NosePink = Color(0xFFDF7E82)
    val NoseShadow = Color(0xFFA85458)
    val TonguePink = Color(0xFFF4959E)
    val TongueDeep = Color(0xFFD66C78)

    val EyeDark = Color(0xFF1F120A)
    val EyeAmberDeep = Color(0xFFA9621E)
    val EyeAmberMid = Color(0xFFDE963B)
    val EyeAmberBright = Color(0xFFF7CB72)
    val LashDark = Color(0xFF3E2314)
    val WhiskerLight = Color(0xFFFFF6EB)
    val WhiskerShadow = Color(0xFF7D553C)

    val HeartCoral = Color(0xFFFF6E8D)
    val StarGold = Color(0xFFFFD86B)
    val SweatBlue = Color(0xFF8BD3FF)
    val SweatHighlight = Color(0xFFE6F6FF)
    val AlertCoral = Color(0xFFFF6258)

    // Realistic ceramic stoneware food bowl + roasted kibble colors
    val BowlHighlight = Color(0xFFFFFBF5)
    val BowlLight = Color(0xFFEDE3D6)
    val BowlMid = Color(0xFFD2C3B2)
    val BowlShadow = Color(0xFF9B8C7D)
    val BowlTrim = Color(0xFFC96F55)
    val BowlTrimDark = Color(0xFF8E4633)
    val BowlInsideTop = Color(0xFF382C26)
    val BowlInsideDeep = Color(0xFF1B1411)
    val KibbleLight = Color(0xFFA66B3E)
    val KibbleMid = Color(0xFF7F4C28)
    val KibbleDark = Color(0xFF543017)
    val KibbleSpec = Color(0xFFC98F60)
}

/**
 * Reusable zero-allocation Path scratchpad so 60fps Canvas drawing allocates zero GC objects per frame.
 */
private class CatPathCache {
    val body = Path()
    val tail = Path()
    val earOuter = Path()
    val earInner = Path()
    val head = Path()
    val leg = Path()
    val detail = Path()
    val secondary = Path()
}

private const val TWO_PI = (2.0 * PI).toFloat()

/**
 * Precomputed deterministic kibble pellet layout inside the food bowl (sorted bottom-to-top
 * so decreasing [FocusCatState.foodLevel] smoothly removes upper kibble pieces first!).
 */
private data class KibblePellet(
    val x: Float,
    val y: Float,
    val rx: Float,
    val ry: Float,
    val rotDeg: Float,
    val shade: Int,
    val threshold: Float
)

private val KIBBLE_MOUND: List<KibblePellet> = listOf(
    // Bottom layer (remains until almost finished)
    KibblePellet(-8.0f, -6.2f, 2.5f, 1.8f, -12f, 0, 0.04f),
    KibblePellet(-3.8f, -5.8f, 2.7f, 1.9f, 8f, 1, 0.08f),
    KibblePellet(0.8f, -5.6f, 2.6f, 1.8f, -5f, 2, 0.12f),
    KibblePellet(5.2f, -5.9f, 2.5f, 1.8f, 14f, 0, 0.16f),
    KibblePellet(8.3f, -6.3f, 2.3f, 1.7f, -18f, 1, 0.20f),
    KibblePellet(-6.2f, -7.2f, 2.6f, 1.8f, 10f, 2, 0.25f),
    KibblePellet(-1.6f, -7.0f, 2.8f, 1.9f, -9f, 0, 0.30f),
    KibblePellet(3.0f, -7.1f, 2.7f, 1.9f, 12f, 1, 0.35f),
    KibblePellet(6.9f, -7.4f, 2.4f, 1.7f, -6f, 2, 0.40f),
    // Middle layer
    KibblePellet(-7.1f, -8.3f, 2.4f, 1.7f, -15f, 1, 0.45f),
    KibblePellet(-3.5f, -8.2f, 2.7f, 1.9f, 7f, 2, 0.50f),
    KibblePellet(0.4f, -8.3f, 2.8f, 2.0f, -4f, 0, 0.55f),
    KibblePellet(4.4f, -8.2f, 2.6f, 1.8f, 16f, 1, 0.60f),
    KibblePellet(7.4f, -8.5f, 2.3f, 1.7f, -11f, 0, 0.65f),
    // Upper mound
    KibblePellet(-5.2f, -9.4f, 2.5f, 1.8f, 9f, 0, 0.70f),
    KibblePellet(-1.8f, -9.6f, 2.7f, 1.9f, -8f, 1, 0.75f),
    KibblePellet(1.9f, -9.5f, 2.7f, 1.9f, 11f, 2, 0.80f),
    KibblePellet(5.2f, -9.4f, 2.4f, 1.7f, -14f, 0, 0.85f),
    // Crown peak
    KibblePellet(-3.1f, -10.7f, 2.5f, 1.8f, -6f, 2, 0.89f),
    KibblePellet(0.2f, -11.0f, 2.7f, 1.9f, 5f, 1, 0.93f),
    KibblePellet(3.1f, -10.6f, 2.4f, 1.8f, -10f, 0, 0.96f),
    KibblePellet(-0.4f, -12.1f, 2.4f, 1.7f, 12f, 2, 0.985f)
)

/**
 * Calm, natural intermittent tail sway:
 * rests quietly for ~9.5s, then does one gentle slow flick over ~2.5s.
 */
private fun calmIntermittentTailSway(clockFraction: Float): Float {
    val window = (clockFraction * 3f) % 1f
    val activeSpan = 0.22f
    if (window >= activeSpan) return 0f
    val u = window / activeSpan
    val env = 0.5f * (1f - cos(u * TWO_PI))
    return sin(u * TWO_PI) * env
}

/**
 * Compact volumetric Ginger Tabby face used in:
 * - Left wing of Small Focus Lock Cat Island
 * - Left wing of Quick Return (Essential App Mode) island with watchful suspicious gaze
 */
@Composable
fun GingerTabbyFaceCanvas(
    catState: FocusCatState,
    modifier: Modifier = Modifier,
    isSuspiciousMode: Boolean = false
) {
    val cache = remember { CatPathCache() }
    val infinite = rememberInfiniteTransition(label = "cat_face_anim")
    val masterCycle = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 12_000, easing = LinearEasing)),
        label = "face_master"
    )

    val desc = if (isSuspiciousMode) {
        "Focus Cat watching closely"
    } else {
        "Focus Cat companion: ${catState.moodCaption}"
    }

    Canvas(
        modifier = modifier
            .testTag(if (isSuspiciousMode) "focus_cat_suspicious_face" else "focus_cat_small_face")
            .semantics { contentDescription = desc }
    ) {
        val cycle = masterCycle.value
        val sleepFloat = cycle * TWO_PI * 2f

        val minDim = size.minDimension
        val cx = size.width * 0.5f
        val cy = size.height * 0.56f
        val headRadius = minDim * 0.36f

        drawVolumetricFrontHead(
            center = Offset(cx, cy),
            radius = headRadius,
            catState = catState,
            isSuspiciousMode = isSuspiciousMode,
            isMiniIcon = true,
            lickPhase = 0f,
            cache = cache
        )

        if (!isSuspiciousMode && catState.isSleeping) {
            val drift = (sin(sleepFloat) * 0.5f + 0.5f)
            val zx = cx + headRadius * 0.84f
            val zy = cy - headRadius * (0.70f + drift * 0.24f)
            drawTinySleepZ(
                center = Offset(zx, zy),
                sizePx = headRadius * 0.24f,
                color = Color(0xFFD6E4FF).copy(alpha = 0.85f - drift * 0.35f),
                path = cache.detail
            )
        }

        if (isSuspiciousMode && catState.essentialAngerLevel >= 0.72f) {
            val pulse = 0.88f + 0.14f * sin(sleepFloat * 2f)
            drawAngryVeinMark(
                center = Offset(cx + headRadius * 0.84f, cy - headRadius * 0.72f),
                radius = headRadius * 0.22f * pulse,
                color = Color(0xFFFF5A52).copy(alpha = ((catState.essentialAngerLevel - 0.65f) / 0.35f).coerceIn(0f, 1f))
            )
        }
    }
}

/**
 * Right wing of the Small Focus Lock Cat Island:
 * Live mood icon + subtle animated purr wave.
 */
@Composable
fun CatMoodAndPurrWaveBadge(
    catState: FocusCatState,
    isDotTheme: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val cache = remember { CatPathCache() }
    val infinite = rememberInfiniteTransition(label = "cat_purr_wave")
    val waveClock = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 12_000, easing = LinearEasing)),
        label = "wave_clock"
    )

    val moodColor = when (catState.mood) {
        FocusCatMood.PURRING -> GingerTabbyPalette.HeartCoral
        FocusCatMood.CELEBRATING, FocusCatMood.PROUD -> GingerTabbyPalette.StarGold
        FocusCatMood.SLEEPY -> Color(0xFF9AC5FF)
        FocusCatMood.PLAYFUL -> Color(0xFFFFA55C)
        FocusCatMood.SUSPICIOUS -> Color(0xFFFF645C)
        else -> accentColor
    }

    Canvas(
        modifier = modifier
            .testTag("focus_cat_mood_purr_wave")
            .semantics { contentDescription = "Cat mood and purr indicator: ${catState.moodCaption}" }
    ) {
        val cyclesPerLoop = when {
            catState.isPurring || catState.mood == FocusCatMood.CELEBRATING -> 11f
            catState.isSleeping -> 3f
            else -> 6f
        }
        val wavePhase = waveClock.value * TWO_PI * cyclesPerLoop

        val h = size.height
        val w = size.width
        val cy = h * 0.5f

        val iconCenter = Offset(w * 0.24f, cy)
        val iconSize = (h * 0.56f).coerceAtMost(w * 0.36f)
        if (isDotTheme) {
            drawDotMatrixMoodGlyph(
                mood = catState.mood,
                isSleeping = catState.isSleeping,
                center = iconCenter,
                sizePx = iconSize,
                color = moodColor
            )
        } else {
            drawSmoothMoodGlyph(
                mood = catState.mood,
                isSleeping = catState.isSleeping,
                center = iconCenter,
                sizePx = iconSize,
                color = moodColor,
                path = cache.detail
            )
        }

        val waveStartX = w * 0.52f
        val waveWidth = w * 0.44f
        val barCount = 4
        val stepX = waveWidth / barCount
        val amplitudeBoost = when {
            catState.isPurring -> 1.0f
            catState.mood == FocusCatMood.CELEBRATING || catState.mood == FocusCatMood.PLAYFUL -> 0.92f
            catState.isSleeping -> 0.34f
            else -> 0.62f
        }

        for (i in 0 until barCount) {
            val phaseOffset = i * 0.95f
            val waveNorm = (0.35f + 0.65f * ((sin(wavePhase + phaseOffset) + 1f) * 0.5f)) * amplitudeBoost
            val barX = waveStartX + stepX * (i + 0.5f)

            if (isDotTheme) {
                val maxDots = 4
                val activeDots = (waveNorm * maxDots).toInt().coerceIn(1, maxDots)
                val dotRadius = (h * 0.072f).coerceIn(1.1f, 2.2f)
                val dotSpacing = dotRadius * 2.55f
                val stackHeight = (maxDots - 1) * dotSpacing
                val bottomY = cy + stackHeight * 0.5f
                for (d in 0 until maxDots) {
                    val y = bottomY - d * dotSpacing
                    val lit = d < activeDots
                    drawCircle(
                        color = if (lit) moodColor.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.14f),
                        radius = dotRadius,
                        center = Offset(barX, y)
                    )
                }
            } else {
                val maxBarH = h * 0.62f
                val barH = (maxBarH * waveNorm).coerceAtLeast(h * 0.16f)
                val barW = (stepX * 0.46f).coerceIn(2f, 4.5f)
                drawRoundRect(
                    color = moodColor.copy(alpha = 0.85f),
                    topLeft = Offset(barX - barW * 0.5f, cy - barH * 0.5f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                )
            }
        }
    }
}

/**
 * Interactive Full-Body Soft-Fur Volumetric Ginger Tabby Habitat Stage for:
 * - Expanded Focus Lock Cat Island (anatomical walking/trotting, plush curled sleeping & loafing,
 *   graceful play-bow stretching, realistic ceramic food bowl + eating animation via Feed button,
 *   instant tap/drag petting + purr hearts, and blocked notification swatting)
 * - Expanded Essential App Return Card (watchful cat keeping an eye on you)
 * - Compact Symmetrical Cat-Only Unlock Quiz Judge Island (generous top headroom for joyful jumps)
 */
@Composable
fun GingerTabbyFullBodyStage(
    catState: FocusCatState,
    isQuizJudgeMode: Boolean = false,
    isEssentialReturnMode: Boolean = false,
    onPet: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cache = remember { CatPathCache() }

    // ONE unified battery-friendly 36-second animation clock read ONLY inside Canvas DrawScope!
    val infinite = rememberInfiniteTransition(label = "cat_full_body_clock")
    val masterClock = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 36_000, easing = LinearEasing)),
        label = "master_clock"
    )

    val heartProgress = remember { Animatable(1f) }
    LaunchedEffect(catState.heartBurstSeq) {
        if (catState.heartBurstSeq > 0L) {
            heartProgress.snapTo(0f)
            heartProgress.animateTo(1f, animationSpec = tween(1150, easing = FastOutSlowInEasing))
        }
    }

    val interactiveModifier = if (isQuizJudgeMode || isEssentialReturnMode) {
        modifier
            .testTag(if (isQuizJudgeMode) "focus_cat_quiz_judge_stage" else "focus_cat_essential_stage")
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { pos ->
                        val normX = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                        onPet(normX)
                    }
                )
            }
    } else {
        modifier
            .testTag("focus_cat_expanded_stage")
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { pos ->
                        val normX = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.1f, 0.9f)
                        onPet(normX)
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, _ ->
                        val normX = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.10f, 0.90f)
                        if (abs(change.position.x - change.previousPosition.x) > 1.8f) {
                            onPet(normX)
                        }
                    }
                )
            }
    }

    Box(modifier = interactiveModifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Ginger Tabby Focus Cat" }
        ) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val t = masterClock.value
            val breathPhase = t * TWO_PI * (if (catState.isSleeping) 5f else 8f)
            val stridePhase = t * TWO_PI * when (catState.pose) {
                FocusCatPose.RUNNING_TO_FOOD -> 56f
                FocusCatPose.EATING -> 68f
                FocusCatPose.QUIZ_HAPPY -> 48f
                FocusCatPose.QUIZ_WRONG -> 60f
                else -> 26f
            }

            // Calm intermittent tail flick (1 gentle sway every ~12s when relaxed)
            val tailSway = when {
                catState.pose == FocusCatPose.QUIZ_HAPPY || catState.mood == FocusCatMood.CELEBRATING ->
                    sin(t * TWO_PI * 52f)
                catState.pose == FocusCatPose.QUIZ_WRONG ->
                    sin(t * TWO_PI * 64f) * 0.45f
                catState.pose == FocusCatPose.RUNNING_TO_FOOD ->
                    sin(t * TWO_PI * 44f) * 0.72f
                catState.pose == FocusCatPose.EATING ->
                    sin(t * TWO_PI * 14f) * 0.32f
                isEssentialReturnMode || catState.mood == FocusCatMood.SUSPICIOUS ->
                    calmIntermittentTailSway((t * 1.5f) % 1f) * 1.15f
                catState.isSleeping ->
                    calmIntermittentTailSway(t) * 0.22f
                else ->
                    calmIntermittentTailSway(t)
            }

            // Balanced middle size with symmetric quiz headroom
            val floorY = when {
                isQuizJudgeMode -> h * 0.82f
                isEssentialReturnMode -> h * 0.86f
                else -> h * 0.86f
            }
            val catScale = when {
                isQuizJudgeMode -> minOf(h / 92f, w / 118f)
                isEssentialReturnMode -> minOf(h / 96f, w / 156f)
                else -> minOf(h / 100f, w / 162f)
            }

            val safeMarginX = (44f * catScale).coerceAtMost(w * 0.26f)
            fun normToStageX(normX: Float): Float {
                val n = ((normX - 0.18f) / 0.64f).coerceIn(0f, 1f)
                return safeMarginX + (w - safeMarginX * 2f) * n
            }

            val catX = if (isQuizJudgeMode || isEssentialReturnMode) {
                w * 0.50f
            } else {
                normToStageX(catState.positionX)
            }

            // Soft warm ambient studio glow on the dark floor
            val spotRadius = (56f * catScale).coerceAtMost(w * 0.48f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GingerTabbyPalette.FurSunlit.copy(alpha = 0.13f),
                        GingerTabbyPalette.FurBase.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(catX, floorY),
                    radius = spotRadius
                ),
                topLeft = Offset(catX - spotRadius, floorY - spotRadius * 0.28f),
                size = Size(spotRadius * 2f, spotRadius * 0.54f)
            )

            // Compute realistic ceramic food bowl canvas coordinates (exact alignment when eating!)
            val showBowl = !isQuizJudgeMode && !isEssentialReturnMode && catState.bowlActive && catState.bowlAlpha > 0.01f
            val bowlCanvasX = if (showBowl) {
                val flip = if (catState.facingRight) 1f else -1f
                if (catState.pose == FocusCatPose.EATING) {
                    (catX + flip * 31.5f * catScale).coerceIn(22f * catScale, w - 22f * catScale)
                } else {
                    normToStageX(catState.bowlX).coerceIn(22f * catScale, w - 22f * catScale)
                }
            } else {
                0f
            }

            // Draw food bowl back/shadow layer slightly behind the cat's nose when eating,
            // then draw bowl front rim in front of the muzzle tip for genuine 3D depth!
            if (showBowl) {
                drawRealisticFoodBowl(
                    center = Offset(bowlCanvasX, floorY + 1.2f * catScale),
                    scale = catScale,
                    foodLevel = catState.foodLevel,
                    alpha = catState.bowlAlpha,
                    drawFrontRimOnly = false,
                    cache = cache
                )
            }

            // Blocked notification bubble if swatting
            if (!isQuizJudgeMode && !isEssentialReturnMode && catState.swatPhase != FocusCatSwatPhase.NONE) {
                drawSneakyNotificationBubble(
                    catX = catX,
                    floorY = floorY,
                    stageW = w,
                    stageH = h,
                    scale = catScale,
                    catState = catState
                )
            }

            // Draw soft-fur volumetric full-body Ginger Tabby
            drawVolumetricGingerTabby(
                anchor = Offset(catX, floorY),
                scale = catScale,
                catState = catState,
                isSuspiciousMode = isEssentialReturnMode || catState.mood == FocusCatMood.SUSPICIOUS,
                breathPhase = breathPhase,
                motionPhase = stridePhase,
                tailSway = tailSway,
                cache = cache
            )

            // Front lip overlay of the bowl + tiny crunch crumbs when actively eating!
            if (showBowl && catState.pose == FocusCatPose.EATING) {
                drawRealisticFoodBowl(
                    center = Offset(bowlCanvasX, floorY + 1.2f * catScale),
                    scale = catScale,
                    foodLevel = catState.foodLevel,
                    alpha = catState.bowlAlpha,
                    drawFrontRimOnly = true,
                    cache = cache
                )
                if (!catState.isLickingLips && catState.foodLevel > 0.03f) {
                    drawEatingCrumbs(
                        bowlCenter = Offset(bowlCanvasX, floorY - 10f * catScale),
                        scale = catScale,
                        phase = stridePhase,
                        facingRight = catState.facingRight
                    )
                }
            }

            // Floating hearts when petted, fed, proud, or celebrating
            val hp = heartProgress.value
            if (catState.heartBurstSeq > 0L && hp < 0.99f) {
                val baseX = if (isQuizJudgeMode || isEssentialReturnMode) {
                    catX
                } else {
                    normToStageX(catState.heartOriginX)
                }
                val alpha = (1f - hp).coerceIn(0f, 1f)
                val rise = hp * h * 0.34f
                val sway = sin(hp * PI.toFloat() * 2.1f) * 6f * catScale
                drawHeartShape(
                    center = Offset(baseX + 20f * catScale + sway, floorY - 48f * catScale - rise),
                    sizePx = (8.8f + 2.0f * (1f - hp)) * catScale,
                    color = GingerTabbyPalette.HeartCoral.copy(alpha = alpha),
                    path = cache.detail
                )
                if (hp > 0.14f) {
                    val hp2 = ((hp - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    drawHeartShape(
                        center = Offset(baseX - 18f * catScale - sway * 0.7f, floorY - 44f * catScale - hp2 * h * 0.28f),
                        sizePx = 7.0f * catScale,
                        color = Color(0xFFFF9FB4).copy(alpha = (1f - hp2) * 0.9f),
                        path = cache.detail
                    )
                }
            }

            // Floating Zzz when sleeping
            if (catState.isSleeping && !isQuizJudgeMode) {
                val t1 = ((breathPhase / TWO_PI) % 1f + 1f) % 1f
                val t2 = (t1 + 0.48f) % 1f
                drawTinySleepZ(
                    center = Offset(catX + 26f * catScale + t1 * 9f * catScale, floorY - 38f * catScale - t1 * 20f * catScale),
                    sizePx = 6.5f * catScale,
                    color = Color(0xFFBBD6FF).copy(alpha = sin(t1 * PI.toFloat()).coerceIn(0f, 0.9f)),
                    path = cache.detail
                )
                drawTinySleepZ(
                    center = Offset(catX + 34f * catScale + t2 * 11f * catScale, floorY - 44f * catScale - t2 * 23f * catScale),
                    sizePx = 4.8f * catScale,
                    color = Color(0xFF9AC5FF).copy(alpha = sin(t2 * PI.toFloat()).coerceIn(0f, 0.75f)),
                    path = cache.detail
                )
            }

            // Celebration sparkles for Quiz Happy, Proud Swat, or 1h Milestone
            if (catState.pose == FocusCatPose.QUIZ_HAPPY ||
                catState.mood == FocusCatMood.CELEBRATING ||
                catState.swatPhase == FocusCatSwatPhase.PROUD_GLOW
            ) {
                val twinkle = 0.65f + 0.35f * sin(stridePhase * 1.4f)
                drawFourPointStar(
                    center = Offset(catX - 30f * catScale, floorY - 52f * catScale),
                    radius = 5.2f * catScale * twinkle,
                    color = GingerTabbyPalette.StarGold.copy(alpha = 0.94f),
                    path = cache.detail
                )
                drawFourPointStar(
                    center = Offset(catX + 31f * catScale, floorY - 48f * catScale),
                    radius = 4.3f * catScale * (1.28f - twinkle * 0.36f),
                    color = Color(0xFFFFF0B8).copy(alpha = 0.88f),
                    path = cache.detail
                )
            }

            // Grounded wrong-answer reaction marks (sweat drop + coral `!` pop)
            if (catState.pose == FocusCatPose.QUIZ_WRONG) {
                val popPulse = 0.90f + 0.14f * sin(stridePhase * 1.5f)
                drawSweatDrop(
                    center = Offset(catX + 26f * catScale, floorY - 48f * catScale + sin(stridePhase) * 1.8f * catScale),
                    sizePx = 7.4f * catScale * popPulse,
                    path = cache.detail
                )
                drawExclamationPop(
                    center = Offset(catX - 26f * catScale, floorY - 51f * catScale),
                    scale = catScale * popPulse
                )
            }
        }
    }
}

private fun DrawScope.drawVolumetricGingerTabby(
    anchor: Offset,
    scale: Float,
    catState: FocusCatState,
    isSuspiciousMode: Boolean,
    breathPhase: Float,
    motionPhase: Float,
    tailSway: Float,
    cache: CatPathCache
) {
    val flipX = if (catState.facingRight) 1f else -1f
    val breath = sin(breathPhase)
    val pose = catState.pose

    // Soft grounded ambient occlusion shadow directly beneath body/paws
    val shadowW = when (pose) {
        FocusCatPose.SLEEPING, FocusCatPose.FLOPPED_NAP, FocusCatPose.LOAFING -> 66f * scale
        FocusCatPose.STRETCHING -> 74f * scale
        FocusCatPose.WALKING, FocusCatPose.RUNNING_TO_FOOD, FocusCatPose.CROUCHING -> 60f * scale
        FocusCatPose.EATING -> 56f * scale
        else -> 48f * scale
    }
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.25f), Color.Transparent),
            center = Offset(anchor.x, anchor.y + 0.8f * scale),
            radius = shadowW * 0.56f
        ),
        topLeft = Offset(anchor.x - shadowW * 0.56f, anchor.y - 4.2f * scale),
        size = Size(shadowW * 1.12f, 9.5f * scale)
    )

    withTransform({
        translate(left = anchor.x, top = anchor.y)
        scale(scaleX = flipX, scaleY = 1f, pivot = Offset.Zero)
    }) {
        val tailInFront = pose == FocusCatPose.SLEEPING || pose == FocusCatPose.FLOPPED_NAP || pose == FocusCatPose.LOAFING
        if (!tailInFront) {
            drawPlushFurryTail(
                pose = pose,
                scale = scale,
                tailSway = tailSway,
                cache = cache
            )
        }

        when (pose) {
            FocusCatPose.SLEEPING, FocusCatPose.FLOPPED_NAP -> {
                drawVolumetricCurledBody(
                    scale = scale,
                    breath = breath * 0.65f,
                    isLoafAwake = false,
                    tailSway = tailSway,
                    cache = cache
                )
                drawVolumetricFrontHead(
                    center = Offset(14.5f * scale, -18.0f * scale),
                    radius = 15.8f * scale,
                    catState = catState,
                    isSuspiciousMode = false,
                    isMiniIcon = false,
                    lickPhase = 0f,
                    cache = cache
                )
            }

            FocusCatPose.LOAFING -> {
                drawVolumetricCurledBody(
                    scale = scale,
                    breath = breath * 0.55f,
                    isLoafAwake = true,
                    tailSway = tailSway,
                    cache = cache
                )
                drawVolumetricFrontHead(
                    center = Offset(13.8f * scale, -27.2f * scale),
                    radius = 16.4f * scale,
                    catState = catState,
                    isSuspiciousMode = isSuspiciousMode,
                    isMiniIcon = false,
                    lickPhase = 0f,
                    cache = cache
                )
            }

            FocusCatPose.STRETCHING -> {
                drawVolumetricStretchPose(
                    scale = scale,
                    breath = breath,
                    catState = catState,
                    cache = cache
                )
            }

            FocusCatPose.WALKING, FocusCatPose.RUNNING_TO_FOOD, FocusCatPose.CROUCHING -> {
                drawVolumetricQuadrupedPose(
                    pose = pose,
                    scale = scale,
                    motionPhase = motionPhase,
                    catState = catState,
                    cache = cache
                )
            }

            FocusCatPose.EATING -> {
                drawVolumetricEatingPose(
                    scale = scale,
                    motionPhase = motionPhase,
                    catState = catState,
                    cache = cache
                )
            }

            FocusCatPose.SWATTING -> {
                val strike = if (catState.swatPhase == FocusCatSwatPhase.PAW_STRIKE) {
                    sin(catState.swatProgress * PI.toFloat()).coerceIn(0f, 1f)
                } else {
                    (1f - catState.swatProgress) * 0.5f
                }
                drawVolumetricSittingBody(
                    scale = scale,
                    breath = 0f,
                    hideRightFrontLeg = true,
                    cache = cache
                )
                // Tapered furry swiping foreleg + plush cream paw
                drawTaperedLimbPath(
                    p0 = Offset(5.5f * scale, -20f * scale),
                    ctrl = Offset((14f + strike * 9f) * scale, (-19f - strike * 5f) * scale),
                    p1 = Offset((22f + strike * 21f) * scale, (-23f - strike * 9f) * scale),
                    startHalfW = 4.5f * scale,
                    endHalfW = 3.0f * scale,
                    topColor = GingerTabbyPalette.FurSunlit,
                    midColor = GingerTabbyPalette.FurBase,
                    shadowColor = GingerTabbyPalette.FurShadow,
                    path = cache.leg
                )
                val pawTip = Offset((22f + strike * 21f) * scale, (-23f - strike * 9f) * scale)
                drawSoftPlushPaw(
                    center = pawTip,
                    rx = 4.6f * scale,
                    ry = 4.2f * scale,
                    scale = scale,
                    showPinkPads = true
                )
                drawVolumetricFrontHead(
                    center = Offset((4f + strike * 2.5f) * scale, -39f * scale),
                    radius = 16.4f * scale,
                    catState = catState,
                    isSuspiciousMode = false,
                    isMiniIcon = false,
                    lickPhase = 0f,
                    cache = cache
                )
            }

            FocusCatPose.QUIZ_WRONG -> {
                drawVolumetricSittingBody(
                    scale = scale,
                    breath = 0f,
                    cache = cache
                )
                drawVolumetricFrontHead(
                    center = Offset(2.2f * scale, -38.8f * scale),
                    radius = 16.8f * scale,
                    catState = catState,
                    isSuspiciousMode = false,
                    isMiniIcon = false,
                    lickPhase = 0f,
                    cache = cache
                )
            }

            else -> {
                // SITTING, SUSPICIOUS, or QUIZ_HAPPY
                val isHappy = pose == FocusCatPose.QUIZ_HAPPY || catState.mood == FocusCatMood.CELEBRATING
                val hopY = if (isHappy) abs(sin(motionPhase)) * -5.2f * scale else 0f
                val tapPaw = if (isSuspiciousMode && !isHappy) abs(sin(motionPhase * 0.85f)) * -2.2f * scale else 0f
                val lickWave = if (catState.isLickingLips) (sin(motionPhase * 1.6f) * 0.5f + 0.5f) else 0f
                withTransform({ translate(top = hopY) }) {
                    drawVolumetricSittingBody(
                        scale = scale,
                        breath = breath * 0.5f,
                        rightPawLiftY = tapPaw,
                        cache = cache
                    )
                    drawVolumetricFrontHead(
                        center = Offset(2.2f * scale, -39.5f * scale),
                        radius = 16.8f * scale,
                        catState = catState,
                        isSuspiciousMode = isSuspiciousMode,
                        isMiniIcon = false,
                        lickPhase = lickWave,
                        cache = cache
                    )
                }
            }
        }
    }
}

// =================================================================================================
// VOLUMETRIC SOFT-FUR SITTING BODY (Anatomically integrated forelegs emerging naturally from chest!)
// =================================================================================================

private fun DrawScope.drawVolumetricSittingBody(
    scale: Float,
    breath: Float,
    rightPawLiftY: Float = 0f,
    hideRightFrontLeg: Boolean = false,
    cache: CatPathCache
) {
    val expand = breath * 0.42f * scale

    // 1. Back / Haunch / Seated Torso (seamless organic feline pear curve)
    val bodyPath = cache.body.apply {
        reset()
        moveTo(-7.2f * scale, -32.5f * scale)
        cubicTo(-16.5f * scale - expand, -27.5f * scale, -22.5f * scale - expand, -14.5f * scale, -19.5f * scale, -3.5f * scale)
        cubicTo(-17.5f * scale, 0.4f * scale, -7f * scale, 0.6f * scale, 2f * scale, -0.4f * scale)
        cubicTo(11f * scale, -0.4f * scale, 16f * scale, -2.5f * scale, 16.5f * scale, -8.5f * scale)
        cubicTo(17.2f * scale + expand, -16.5f * scale, 14.5f * scale + expand, -26.5f * scale, 9.2f * scale, -32.5f * scale)
        close()
    }

    drawPath(
        path = bodyPath,
        brush = Brush.radialGradient(
            colors = listOf(
                GingerTabbyPalette.FurSunlit,
                GingerTabbyPalette.FurHighlight,
                GingerTabbyPalette.FurBase,
                GingerTabbyPalette.FurMid,
                GingerTabbyPalette.FurShadow
            ),
            center = Offset(3f * scale, -25f * scale),
            radius = 30f * scale
        )
    )

    clipPath(bodyPath) {
        // Feathered warm taupe tabby stripes wrapping gently around the rounded haunch/back
        for (i in 0..3) {
            val sy = (-24.5f + i * 5.6f) * scale
            val p = cache.detail.apply {
                reset()
                moveTo(-22.5f * scale, sy)
                quadraticTo(-14.5f * scale, sy + 2.0f * scale, -7.8f * scale, sy + 0.4f * scale)
            }
            drawFeatheredStripe(p, width = 3.2f * scale, scale = scale)
        }

        // Soft volumetric folded hind thigh highlight + shadow crease on the left side
        val thighPath = cache.secondary.apply {
            reset()
            moveTo(-18.5f * scale, -4f * scale)
            cubicTo(-20.5f * scale, -12.5f * scale, -14.5f * scale, -18.5f * scale, -8.2f * scale, -14.5f * scale)
            cubicTo(-5.5f * scale, -12.5f * scale, -6.8f * scale, -3.5f * scale, -11f * scale, -1.5f * scale)
            close()
        }
        drawPath(
            path = thighPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    GingerTabbyPalette.FurHighlight.copy(alpha = 0.72f),
                    GingerTabbyPalette.FurBase.copy(alpha = 0.28f),
                    GingerTabbyPalette.FurDeep.copy(alpha = 0.28f)
                ),
                center = Offset(-13.5f * scale, -11.5f * scale),
                radius = 10.5f * scale
            )
        )
        // Soft curved shadow tucking thigh neatly into side
        val crease = cache.detail.apply {
            reset()
            moveTo(-8.0f * scale, -14.2f * scale)
            quadraticTo(-6.2f * scale, -8.5f * scale, -9.2f * scale, -2.5f * scale)
        }
        drawPath(
            path = crease,
            color = GingerTabbyPalette.FurDeep.copy(alpha = 0.34f),
            style = Stroke(width = 1.6f * scale, cap = StrokeCap.Round)
        )

        // Lush soft cream chest ruff & upper belly
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    GingerTabbyPalette.CreamSunlit,
                    GingerTabbyPalette.CreamLight,
                    GingerTabbyPalette.CreamWarm.copy(alpha = 0.85f),
                    Color.Transparent
                ),
                center = Offset(3.5f * scale, -23.5f * scale),
                radius = 14.5f * scale
            ),
            topLeft = Offset(-8f * scale, -34f * scale),
            size = Size(23f * scale, 22f * scale)
        )

        // Ambient occlusion shadow beneath the chin onto the chest ruff
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.FurDeep.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(2.2f * scale, -31.5f * scale),
                radius = 11.5f * scale
            ),
            topLeft = Offset(-9.5f * scale, -36f * scale),
            size = Size(23f * scale, 10f * scale)
        )

        // Soft bottom underside shadow for 3D grounding
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, GingerTabbyPalette.FurDeep.copy(alpha = 0.36f)),
                startY = -7f * scale,
                endY = 1f * scale
            ),
            topLeft = Offset(-22f * scale, -7f * scale),
            size = Size(40f * scale, 8f * scale)
        )
    }

    // Subtle sunlit fur-tuft edge wisps along the left hip & shoulder
    drawFurEdgeWisps(
        points = listOf(
            Offset(-17.8f * scale, -18f * scale) to Offset(-19.6f * scale, -16.2f * scale),
            Offset(-19.5f * scale, -11.5f * scale) to Offset(-21.2f * scale, -9.8f * scale),
            Offset(14.5f * scale, -21f * scale) to Offset(16.2f * scale, -19.2f * scale)
        ),
        color = GingerTabbyPalette.FurHighlight.copy(alpha = 0.65f),
        width = 1.05f * scale
    )

    // Soft tucked hind foot peeking smoothly at bottom-left of thigh
    drawSoftPlushPaw(
        center = Offset(-14.2f * scale, -1.7f * scale),
        rx = 4.6f * scale,
        ry = 2.6f * scale,
        scale = scale,
        isShaded = true
    )

    // 2. ANATOMICALLY INTEGRATED FORELEG COLUMNS emerging seamlessly from chest/shoulders!
    // Soft ambient shadow pocket nestled between the two forelegs
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                GingerTabbyPalette.FurDeep.copy(alpha = 0.38f),
                GingerTabbyPalette.FurDeep.copy(alpha = 0.46f)
            ),
            startY = -20f * scale,
            endY = -1f * scale
        ),
        topLeft = Offset(0.2f * scale, -20f * scale),
        size = Size(4.6f * scale, 19.5f * scale)
    )

    // Left foreground foreleg: smoothly tapers from shoulder/chest fur down into grounded cushioned paw
    drawIntegratedSeatedForeleg(
        topCenter = Offset(-2.6f * scale, -21.5f * scale),
        pawCenter = Offset(-2.0f * scale, -1.8f * scale),
        topHalfW = 4.5f * scale,
        wristHalfW = 3.1f * scale,
        scale = scale,
        isRightSide = false,
        cache = cache
    )

    // Right foreground foreleg (with optional suspicious impatient paw tap!)
    if (!hideRightFrontLeg) {
        drawIntegratedSeatedForeleg(
            topCenter = Offset(7.6f * scale, -21.5f * scale + rightPawLiftY * 0.35f),
            pawCenter = Offset(7.2f * scale, -1.8f * scale + rightPawLiftY),
            topHalfW = 4.5f * scale,
            wristHalfW = 3.1f * scale,
            scale = scale,
            isRightSide = true,
            cache = cache
        )
    }

    // Fluffy chest ruff tufts overlapping top of the forelegs for true seamless fur continuity!
    val ruffCenter = Offset(2.6f * scale, -22.5f * scale)
    val ruffPath = cache.detail.apply {
        reset()
        moveTo(ruffCenter.x - 7.5f * scale, ruffCenter.y - 4.5f * scale)
        quadraticTo(ruffCenter.x - 4.5f * scale, ruffCenter.y + 2.5f * scale, ruffCenter.x - 2.2f * scale, ruffCenter.y + 0.5f * scale)
        quadraticTo(ruffCenter.x, ruffCenter.y + 4.4f * scale, ruffCenter.x + 2.5f * scale, ruffCenter.y + 0.6f * scale)
        quadraticTo(ruffCenter.x + 5.0f * scale, ruffCenter.y + 2.6f * scale, ruffCenter.x + 7.5f * scale, ruffCenter.y - 4.5f * scale)
        close()
    }
    drawPath(
        path = ruffPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                GingerTabbyPalette.CreamSunlit.copy(alpha = 0.0f),
                GingerTabbyPalette.CreamLight.copy(alpha = 0.92f),
                GingerTabbyPalette.CreamWarm.copy(alpha = 0.85f)
            ),
            startY = ruffCenter.y - 5f * scale,
            endY = ruffCenter.y + 4.5f * scale
        )
    )
}

/**
 * Draws a sculpted, naturally integrated feline foreleg flowing seamlessly down from the chest/shoulder
 * into a soft 3D cushioned paw with fur-shaded toe clefts (ZERO pasted-on ovals!).
 */
private fun DrawScope.drawIntegratedSeatedForeleg(
    topCenter: Offset,
    pawCenter: Offset,
    topHalfW: Float,
    wristHalfW: Float,
    scale: Float,
    isRightSide: Boolean,
    cache: CatPathCache
) {
    val legPath = cache.leg.apply {
        reset()
        moveTo(topCenter.x - topHalfW, topCenter.y)
        cubicTo(
            topCenter.x - topHalfW * 0.95f, (topCenter.y + pawCenter.y) * 0.52f,
            pawCenter.x - wristHalfW * 1.15f, pawCenter.y - 5.2f * scale,
            pawCenter.x - wristHalfW * 1.32f, pawCenter.y - 0.8f * scale
        )
        // Soft cushioned paw base curve
        cubicTo(
            pawCenter.x - wristHalfW * 1.25f, pawCenter.y + 2.1f * scale,
            pawCenter.x + wristHalfW * 1.25f, pawCenter.y + 2.1f * scale,
            pawCenter.x + wristHalfW * 1.32f, pawCenter.y - 0.8f * scale
        )
        cubicTo(
            pawCenter.x + wristHalfW * 1.15f, pawCenter.y - 5.2f * scale,
            topCenter.x + topHalfW * 0.95f, (topCenter.y + pawCenter.y) * 0.52f,
            topCenter.x + topHalfW, topCenter.y
        )
        close()
    }

    // Seamless fur gradient blending from upper caramel shoulder fur into soft cream sock/paw!
    drawPath(
        path = legPath,
        brush = Brush.verticalGradient(
            0.0f to (if (isRightSide) GingerTabbyPalette.FurHighlight else GingerTabbyPalette.FurBase).copy(alpha = 0.0f),
            0.22f to if (isRightSide) GingerTabbyPalette.FurHighlight else GingerTabbyPalette.FurBase,
            0.66f to GingerTabbyPalette.CreamWarm,
            0.88f to GingerTabbyPalette.CreamLight,
            1.0f to GingerTabbyPalette.CreamShadow,
            startY = topCenter.y,
            endY = pawCenter.y + 2.2f * scale
        )
    )

    // Subtle cylindrical 3D side shading along each leg so it looks round & voluminous
    clipPath(legPath) {
        drawRect(
            brush = Brush.horizontalGradient(
                0.0f to GingerTabbyPalette.FurDeep.copy(alpha = if (isRightSide) 0.24f else 0.14f),
                0.35f to GingerTabbyPalette.CreamSunlit.copy(alpha = 0.18f),
                0.78f to Color.Transparent,
                1.0f to GingerTabbyPalette.FurDeep.copy(alpha = if (isRightSide) 0.14f else 0.26f),
                startX = pawCenter.x - topHalfW,
                endX = pawCenter.x + topHalfW
            ),
            topLeft = Offset(pawCenter.x - topHalfW * 1.3f, topCenter.y),
            size = Size(topHalfW * 2.6f, (pawCenter.y - topCenter.y) + 4f * scale)
        )

        // Subtle tabby ankle bracelet stripes on upper foreleg
        val bandY = topCenter.y + (pawCenter.y - topCenter.y) * 0.36f
        val bandPath = cache.detail.apply {
            reset()
            moveTo(topCenter.x - topHalfW * 0.9f, bandY)
            quadraticTo(topCenter.x, bandY + 1.0f * scale, topCenter.x + topHalfW * 0.9f, bandY - 0.3f * scale)
        }
        drawPath(
            path = bandPath,
            color = GingerTabbyPalette.StripeMain.copy(alpha = 0.34f),
            style = Stroke(width = 1.9f * scale, cap = StrokeCap.Round)
        )
    }

    // Delicate fur-shaded toe clefts at the paw tip
    val toeStroke = (0.85f * scale).coerceAtLeast(0.75f)
    val toeColor = GingerTabbyPalette.FurShadow.copy(alpha = 0.55f)
    drawLine(
        color = toeColor,
        start = Offset(pawCenter.x - 1.35f * scale, pawCenter.y - 1.2f * scale),
        end = Offset(pawCenter.x - 1.5f * scale, pawCenter.y + 1.4f * scale),
        strokeWidth = toeStroke,
        cap = StrokeCap.Round
    )
    drawLine(
        color = toeColor,
        start = Offset(pawCenter.x + 1.35f * scale, pawCenter.y - 1.2f * scale),
        end = Offset(pawCenter.x + 1.5f * scale, pawCenter.y + 1.4f * scale),
        strokeWidth = toeStroke,
        cap = StrokeCap.Round
    )
}

// =================================================================================================
// VOLUMETRIC SOFT-FUR CURLED BODY (Sleeping & Loafing matching reference cat!)
// =================================================================================================

private fun DrawScope.drawVolumetricCurledBody(
    scale: Float,
    breath: Float,
    isLoafAwake: Boolean,
    tailSway: Float,
    cache: CatPathCache
) {
    val domeH = (if (isLoafAwake) 29.0f else 26.8f) * scale + breath * 0.75f * scale
    val bodyPath = cache.body.apply {
        reset()
        // Plush organic curled croissant silhouette matching bottom-right of user's reference image
        moveTo(-27.8f * scale, -3.2f * scale)
        cubicTo(-32.2f * scale, -16.5f * scale, -24.2f * scale, -domeH * 1.07f, -6.0f * scale, -domeH)
        cubicTo(11.5f * scale, -domeH * 0.96f, 24.5f * scale, -domeH * 0.54f, 25.0f * scale, -7.2f * scale)
        cubicTo(25.4f * scale, -1.2f * scale, 15.5f * scale, -0.4f * scale, 0f, -0.4f * scale)
        cubicTo(-15.5f * scale, -0.4f * scale, -25.8f * scale, -0.4f * scale, -27.8f * scale, -3.2f * scale)
        close()
    }

    drawPath(
        path = bodyPath,
        brush = Brush.radialGradient(
            colors = listOf(
                GingerTabbyPalette.FurSunlit,
                GingerTabbyPalette.FurHighlight,
                GingerTabbyPalette.FurBase,
                GingerTabbyPalette.FurMid,
                GingerTabbyPalette.FurShadow
            ),
            center = Offset(-6.5f * scale, -domeH * 0.76f),
            radius = 40f * scale
        )
    )

    clipPath(bodyPath) {
        // Warm sunlit ridge along the upper curved spine
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.CreamSunlit.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(-7f * scale, -domeH * 0.92f),
                radius = 22f * scale
            ),
            topLeft = Offset(-28f * scale, -domeH * 1.15f),
            size = Size(42f * scale, 18f * scale)
        )

        // Plush cream front chest/belly curve
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    GingerTabbyPalette.CreamSunlit,
                    GingerTabbyPalette.CreamLight,
                    GingerTabbyPalette.CreamWarm.copy(alpha = 0.75f),
                    Color.Transparent
                ),
                center = Offset(14.5f * scale, -9f * scale),
                radius = 15f * scale
            ),
            topLeft = Offset(1f * scale, -22f * scale),
            size = Size(26f * scale, 22f * scale)
        )

        // Feathered taupe-brown mackerel tabby stripes curving organically down the plush back
        val xs = floatArrayOf(-20.5f, -12.2f, -3.8f, 4.8f)
        for (i in xs.indices) {
            val sx = xs[i] * scale
            val p = cache.detail.apply {
                reset()
                moveTo(sx, -domeH * 1.06f)
                quadraticTo(sx - 4.4f * scale, -domeH * 0.54f, sx - 1.6f * scale, -domeH * 0.16f)
            }
            drawFeatheredStripe(p, width = (3.4f - i * 0.15f) * scale, scale = scale)
        }

        // Deep velvety ambient occlusion shadow underneath the curled body & under the head
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, GingerTabbyPalette.FurDeep.copy(alpha = 0.50f)),
                startY = -10.5f * scale,
                endY = 0.5f * scale
            ),
            topLeft = Offset(-30f * scale, -10.5f * scale),
            size = Size(58f * scale, 11.5f * scale)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.FurDeep.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(14f * scale, -12f * scale),
                radius = 12f * scale
            ),
            topLeft = Offset(2f * scale, -20f * scale),
            size = Size(24f * scale, 16f * scale)
        )
    }

    // Soft velvety fur-edge wisps along left rump & top back
    drawFurEdgeWisps(
        points = listOf(
            Offset(-26.5f * scale, -13f * scale) to Offset(-28.4f * scale, -11.4f * scale),
            Offset(-22.5f * scale, -21f * scale) to Offset(-24.2f * scale, -22.2f * scale),
            Offset(-11f * scale, -domeH * 0.99f) to Offset(-12.5f * scale, -domeH * 1.04f)
        ),
        color = GingerTabbyPalette.FurSunlit.copy(alpha = 0.58f),
        width = 1.0f * scale
    )

    // Plush curled striped tail wrapping warmly around the lower front edge (matching reference!)
    val tipWagY = tailSway * 1.6f * scale
    val tailPath = cache.tail.apply {
        reset()
        moveTo(-25.8f * scale, -7.8f * scale)
        cubicTo(-28.8f * scale, -2.0f * scale, -21.0f * scale, 1.4f * scale, -7.2f * scale, 0.8f * scale)
        cubicTo(3.2f * scale, 0.5f * scale, 11.4f * scale, -1.5f * scale + tipWagY, 10.6f * scale, -5.2f * scale + tipWagY)
        cubicTo(9.8f * scale, -8.4f * scale + tipWagY, 2.5f * scale, -7.0f * scale, -7.6f * scale, -6.5f * scale)
        cubicTo(-17.8f * scale, -6.0f * scale, -22.8f * scale, -9.2f * scale, -25.8f * scale, -7.8f * scale)
        close()
    }
    // Soft shadow cast by curled tail onto the belly
    drawPath(
        path = tailPath,
        color = GingerTabbyPalette.FurDeep.copy(alpha = 0.34f),
        style = Stroke(width = 2.4f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = tailPath,
        brush = Brush.verticalGradient(
            colors = listOf(GingerTabbyPalette.FurHighlight, GingerTabbyPalette.FurBase, GingerTabbyPalette.FurShadow),
            startY = -9f * scale,
            endY = 2f * scale
        )
    )
    clipPath(tailPath) {
        for (i in 0..3) {
            val bx = (-19f + i * 7.6f) * scale
            val band = cache.detail.apply {
                reset()
                moveTo(bx, -9.5f * scale)
                quadraticTo(bx - 1.4f * scale, -3.5f * scale, bx + 0.5f * scale, 2f * scale)
            }
            drawFeatheredStripe(band, width = 2.6f * scale, scale = scale)
        }
        // Soft creamy fluffy tail tip
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.CreamLight, GingerTabbyPalette.CreamWarm, Color.Transparent),
                center = Offset(9.2f * scale, -4.6f * scale + tipWagY),
                radius = 4.8f * scale
            ),
            radius = 4.8f * scale,
            center = Offset(9.2f * scale, -4.6f * scale + tipWagY)
        )
    }

    // Two cozy tucked cream paws peeking warmly underneath the head
    drawSoftPlushPaw(
        center = Offset(9.5f * scale, -2.0f * scale),
        rx = 5.4f * scale,
        ry = 3.1f * scale,
        scale = scale
    )
    drawSoftPlushPaw(
        center = Offset(19.2f * scale, -2.0f * scale),
        rx = 5.4f * scale,
        ry = 3.1f * scale,
        scale = scale
    )
}

// =================================================================================================
// VOLUMETRIC QUADRUPED WALKING / RUNNING / CROUCHING (True feline limbs & torso, ZERO sticks!)
// =================================================================================================

private fun DrawScope.drawVolumetricQuadrupedPose(
    pose: FocusCatPose,
    scale: Float,
    motionPhase: Float,
    catState: FocusCatState,
    cache: CatPathCache
) {
    val isRun = pose == FocusCatPose.RUNNING_TO_FOOD
    val isCrouch = pose == FocusCatPose.CROUCHING
    val stride = sin(motionPhase)
    val oppStride = sin(motionPhase + PI.toFloat())
    val frontOffset = sin(motionPhase + 1.15f)
    val oppFrontOffset = sin(motionPhase + 1.15f + PI.toFloat())

    val strideAmp = when {
        isCrouch -> 0f
        isRun -> 9.2f * scale
        else -> 6.0f * scale
    }
    val liftAmp = when {
        isCrouch -> 0f
        isRun -> 4.2f * scale
        else -> 2.4f * scale
    }
    val bounceY = when {
        isCrouch -> 4.6f * scale
        isRun -> -abs(stride) * 2.6f * scale
        else -> -abs(stride) * 1.1f * scale
    }
    val torsoY = (if (isCrouch) -16.5f else -21.8f) * scale + bounceY

    // 1. Far-side anatomical hind & front legs (shaded deeper for 3D depth separation)
    val farHindSwing = oppStride * strideAmp
    val farHindLift = if (cos(motionPhase + PI.toFloat()) > 0f) abs(cos(motionPhase + PI.toFloat())) * liftAmp else 0f
    drawAnatomicalHindLeg(
        hip = Offset(-13.8f * scale, torsoY + 4.5f * scale),
        paw = Offset(-15.2f * scale + farHindSwing, -1.6f * scale - farHindLift),
        scale = scale,
        isFarLeg = true,
        cache = cache
    )

    val farFrontSwing = oppFrontOffset * strideAmp
    val farFrontLift = if (cos(motionPhase + 1.15f + PI.toFloat()) > 0f) abs(cos(motionPhase + 1.15f + PI.toFloat())) * liftAmp else 0f
    drawAnatomicalFrontLeg(
        shoulder = Offset(10.8f * scale, torsoY + 4.5f * scale),
        paw = Offset(11.6f * scale + farFrontSwing, -1.6f * scale - farFrontLift),
        scale = scale,
        isFarLeg = true,
        cache = cache
    )

    // 2. Sculpted organic feline torso (natural shoulder blade arch, supple back, gently tucked flank)
    val torsoPath = cache.body.apply {
        reset()
        // Start at upper rump, sweep smoothly over lower back to slightly elevated shoulders, down rounded chest
        moveTo(-21.2f * scale, torsoY + 2.5f * scale)
        cubicTo(-22.2f * scale, torsoY - 8.5f * scale, -12.5f * scale, torsoY - 12.2f * scale, -1.5f * scale, torsoY - 10.6f * scale)
        cubicTo(6.5f * scale, torsoY - 9.4f * scale, 13.5f * scale, torsoY - 11.4f * scale, 18.8f * scale, torsoY - 6.8f * scale)
        cubicTo(22.4f * scale, torsoY - 3.2f * scale, 22.0f * scale, torsoY + 5.8f * scale, 17.5f * scale, torsoY + 9.8f * scale)
        cubicTo(11.5f * scale, torsoY + 13.2f * scale, 2.5f * scale, torsoY + 12.5f * scale, -6.5f * scale, torsoY + 10.8f * scale)
        cubicTo(-15.5f * scale, torsoY + 9.2f * scale, -20.5f * scale, torsoY + 8.8f * scale, -21.2f * scale, torsoY + 2.5f * scale)
        close()
    }

    drawPath(
        path = torsoPath,
        brush = Brush.verticalGradient(
            0.0f to GingerTabbyPalette.FurSunlit,
            0.28f to GingerTabbyPalette.FurHighlight,
            0.62f to GingerTabbyPalette.FurBase,
            0.88f to GingerTabbyPalette.FurMid,
            1.0f to GingerTabbyPalette.FurShadow,
            startY = torsoY - 12f * scale,
            endY = torsoY + 13f * scale
        )
    )

    clipPath(torsoPath) {
        // Soft sunlit topline rim along the spine
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.CreamSunlit.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(0f, torsoY - 10.5f * scale),
                radius = 18f * scale
            ),
            topLeft = Offset(-18f * scale, torsoY - 15f * scale),
            size = Size(36f * scale, 10f * scale)
        )

        // Warm plush cream underbelly & chest slope
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(
                    GingerTabbyPalette.CreamLight.copy(alpha = 0.0f),
                    GingerTabbyPalette.CreamLight.copy(alpha = 0.90f),
                    GingerTabbyPalette.CreamShadow.copy(alpha = 0.85f)
                ),
                startY = torsoY + 2.5f * scale,
                endY = torsoY + 13.5f * scale
            ),
            topLeft = Offset(-14f * scale, torsoY + 2.5f * scale),
            size = Size(35f * scale, 11.5f * scale)
        )

        // Feathered curved mackerel tabby flank stripes
        val xs = floatArrayOf(-15.5f, -8.5f, -1.2f, 6.0f, 12.2f)
        for (i in xs.indices) {
            val sx = xs[i] * scale
            val p = cache.detail.apply {
                reset()
                moveTo(sx, torsoY - 12.2f * scale)
                quadraticTo(sx - 2.6f * scale, torsoY - 4.2f * scale, sx - 0.8f * scale, torsoY + 3.2f * scale)
            }
            drawFeatheredStripe(p, width = 2.7f * scale, scale = scale)
        }
    }

    // 3. Near-side anatomical hind & front legs (blending seamlessly out of hip & shoulder!)
    val nearHindSwing = stride * strideAmp
    val nearHindLift = if (cos(motionPhase) > 0f) abs(cos(motionPhase)) * liftAmp else 0f
    drawAnatomicalHindLeg(
        hip = Offset(-11.2f * scale, torsoY + 3.8f * scale),
        paw = Offset(-12.5f * scale + nearHindSwing, -1.6f * scale - nearHindLift),
        scale = scale,
        isFarLeg = false,
        cache = cache
    )

    val nearFrontSwing = frontOffset * strideAmp
    val nearFrontLift = if (cos(motionPhase + 1.15f) > 0f) abs(cos(motionPhase + 1.15f)) * liftAmp else 0f
    drawAnatomicalFrontLeg(
        shoulder = Offset(13.8f * scale, torsoY + 3.6f * scale),
        paw = Offset(14.8f * scale + nearFrontSwing, -1.6f * scale - nearFrontLift),
        scale = scale,
        isFarLeg = false,
        cache = cache
    )

    // Fluffy chest-front fur tufts
    drawFurEdgeWisps(
        points = listOf(
            Offset(19.5f * scale, torsoY + 2f * scale) to Offset(21.6f * scale, torsoY + 3.8f * scale),
            Offset(18.0f * scale, torsoY + 6.5f * scale) to Offset(19.8f * scale, torsoY + 8.4f * scale)
        ),
        color = GingerTabbyPalette.CreamLight.copy(alpha = 0.85f),
        width = 1.15f * scale
    )

    // 4. Natural 3/4 side-profile head looking straight ahead in direction of motion!
    val headCenter = Offset(
        (if (isRun) 22.8f else 21.4f) * scale,
        (if (isCrouch) -22.2f else -30.5f) * scale + bounceY * 0.45f
    )
    drawVolumetricProfileHead(
        center = headCenter,
        radius = 15.0f * scale,
        catState = catState,
        headTiltDeg = if (isRun) 4f else 0f,
        isEatingChew = false,
        lickPhase = 0f,
        cache = cache
    )
}

/**
 * Draws an anatomically realistic feline hind leg:
 * broad muscular thigh -> angled backward hock joint -> slender lower ankle -> plush cream paw!
 */
private fun DrawScope.drawAnatomicalHindLeg(
    hip: Offset,
    paw: Offset,
    scale: Float,
    isFarLeg: Boolean,
    cache: CatPathCache
) {
    // Natural feline hock sits slightly behind the hip-to-paw midpoint
    val hock = Offset(
        x = (hip.x * 0.62f + paw.x * 0.38f) - 4.4f * scale,
        y = hip.y * 0.45f + paw.y * 0.55f
    )
    val thighTopW = 6.2f * scale
    val hockHalfW = 3.1f * scale
    val ankleHalfW = 2.2f * scale

    val legPath = cache.leg.apply {
        reset()
        // Front contour of thigh -> knee -> shin -> front of paw
        moveTo(hip.x + thighTopW * 0.78f, hip.y - 4.0f * scale)
        cubicTo(
            hip.x + thighTopW * 0.92f, hip.y + 3.2f * scale,
            hock.x + hockHalfW * 1.35f, hock.y - 1.5f * scale,
            paw.x + ankleHalfW * 1.1f, paw.y - 2.4f * scale
        )
        // Forward-resting cushioned paw silhouette
        cubicTo(
            paw.x + 5.2f * scale, paw.y - 2.2f * scale,
            paw.x + 5.5f * scale, paw.y + 1.8f * scale,
            paw.x + 1.5f * scale, paw.y + 1.9f * scale
        )
        lineTo(paw.x - 2.4f * scale, paw.y + 1.8f * scale)
        // Back contour: heel -> backward-jutting hock -> sweeping hamstrings up into hip
        cubicTo(
            paw.x - ankleHalfW * 1.25f, paw.y - 2.0f * scale,
            hock.x - hockHalfW * 1.15f, hock.y + 1.6f * scale,
            hock.x - hockHalfW * 0.95f, hock.y - 1.8f * scale
        )
        cubicTo(
            hip.x - thighTopW * 1.05f, hip.y + 2.5f * scale,
            hip.x - thighTopW * 0.95f, hip.y - 3.5f * scale,
            hip.x - thighTopW * 0.4f, hip.y - 5.2f * scale
        )
        close()
    }

    val topCol = if (isFarLeg) GingerTabbyPalette.FurShadow else GingerTabbyPalette.FurBase
    val midCol = if (isFarLeg) GingerTabbyPalette.FurDeep else GingerTabbyPalette.FurMid
    val pawCol = if (isFarLeg) GingerTabbyPalette.CreamShadow else GingerTabbyPalette.CreamLight

    drawPath(
        path = legPath,
        brush = Brush.verticalGradient(
            0.0f to topCol.copy(alpha = if (isFarLeg) 0.95f else 0.0f),
            0.22f to topCol,
            0.66f to midCol,
            0.85f to pawCol,
            1.0f to GingerTabbyPalette.CreamShadow,
            startY = hip.y - 5f * scale,
            endY = paw.y + 2f * scale
        )
    )

    // Subtle sunlit thigh contour highlight on near leg
    if (!isFarLeg) {
        clipPath(legPath) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(GingerTabbyPalette.FurSunlit.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(hip.x + 1.5f * scale, hip.y + 1f * scale),
                    radius = 7f * scale
                ),
                topLeft = Offset(hip.x - 5.5f * scale, hip.y - 5f * scale),
                size = Size(14f * scale, 12f * scale)
            )
        }
    }
}

/**
 * Draws an anatomically realistic feline front leg:
 * tapered shoulder/upper arm -> slight elbow bend -> slender forearm -> soft forward-facing cream paw!
 */
private fun DrawScope.drawAnatomicalFrontLeg(
    shoulder: Offset,
    paw: Offset,
    scale: Float,
    isFarLeg: Boolean,
    cache: CatPathCache
) {
    val elbow = Offset(
        x = (shoulder.x * 0.58f + paw.x * 0.42f) - 1.6f * scale,
        y = shoulder.y * 0.52f + paw.y * 0.48f
    )
    val topHalfW = 4.4f * scale
    val wristHalfW = 2.2f * scale

    val legPath = cache.leg.apply {
        reset()
        moveTo(shoulder.x + topHalfW * 0.85f, shoulder.y - 3.5f * scale)
        cubicTo(
            elbow.x + topHalfW * 0.72f, elbow.y,
            paw.x + wristHalfW * 1.15f, paw.y - 3.2f * scale,
            paw.x + wristHalfW * 1.05f, paw.y - 2.0f * scale
        )
        // Cushioned forward-facing paw
        cubicTo(
            paw.x + 5.0f * scale, paw.y - 1.8f * scale,
            paw.x + 5.2f * scale, paw.y + 1.8f * scale,
            paw.x + 1.4f * scale, paw.y + 1.9f * scale
        )
        lineTo(paw.x - 2.2f * scale, paw.y + 1.8f * scale)
        cubicTo(
            paw.x - wristHalfW * 1.2f, paw.y - 2.0f * scale,
            elbow.x - topHalfW * 0.68f, elbow.y + 0.5f * scale,
            shoulder.x - topHalfW * 0.9f, shoulder.y - 3.2f * scale
        )
        close()
    }

    val topCol = if (isFarLeg) GingerTabbyPalette.FurShadow else GingerTabbyPalette.FurHighlight
    val midCol = if (isFarLeg) GingerTabbyPalette.FurDeep else GingerTabbyPalette.FurBase
    val pawCol = if (isFarLeg) GingerTabbyPalette.CreamShadow else GingerTabbyPalette.CreamLight

    drawPath(
        path = legPath,
        brush = Brush.verticalGradient(
            0.0f to topCol.copy(alpha = if (isFarLeg) 0.95f else 0.0f),
            0.22f to topCol,
            0.68f to midCol,
            0.86f to pawCol,
            1.0f to GingerTabbyPalette.CreamShadow,
            startY = shoulder.y - 4f * scale,
            endY = paw.y + 2f * scale
        )
    )
}

// =================================================================================================
// VOLUMETRIC PLAY-BOW STRETCHING POSE (Graceful high haunch, dipping spine, outstretched forelegs!)
// =================================================================================================

private fun DrawScope.drawVolumetricStretchPose(
    scale: Float,
    breath: Float,
    catState: FocusCatState,
    cache: CatPathCache
) {
    val dip = breath * 0.6f * scale

    // 1. Far hind leg & far outstretched foreleg (shaded deeper for genuine 3D depth)
    drawAnatomicalHindLeg(
        hip = Offset(-20.5f * scale, -22.5f * scale),
        paw = Offset(-23.5f * scale, -1.6f * scale),
        scale = scale,
        isFarLeg = true,
        cache = cache
    )
    drawTaperedLimbPath(
        p0 = Offset(10f * scale, -12.5f * scale + dip),
        ctrl = Offset(21f * scale, -6.5f * scale),
        p1 = Offset(33.5f * scale, -2.2f * scale),
        startHalfW = 3.8f * scale,
        endHalfW = 2.3f * scale,
        topColor = GingerTabbyPalette.FurShadow,
        midColor = GingerTabbyPalette.FurDeep,
        shadowColor = GingerTabbyPalette.CreamShadow,
        path = cache.leg
    )
    drawSoftPlushPaw(
        center = Offset(35.2f * scale, -1.8f * scale),
        rx = 4.2f * scale,
        ry = 2.2f * scale,
        scale = scale,
        isShaded = true
    )

    // 2. Graceful swooping play-bow feline torso (high rounded rump swooping smoothly to lowered chest)
    val stretchBody = cache.body.apply {
        reset()
        moveTo(-25.5f * scale, -18.5f * scale)
        cubicTo(-26.8f * scale, -33.5f * scale, -13.5f * scale, -36.5f * scale, -5.0f * scale, -29.2f * scale)
        cubicTo(2.0f * scale, -23.0f * scale + dip, 6.5f * scale, -17.5f * scale + dip, 14.5f * scale, -15.5f * scale + dip)
        cubicTo(20.5f * scale, -14.0f * scale + dip, 21.5f * scale, -6.5f * scale, 15.8f * scale, -4.0f * scale)
        cubicTo(8.5f * scale, -1.5f * scale, 0.5f * scale, -8.5f * scale + dip * 0.5f, -8.5f * scale, -12.5f * scale)
        cubicTo(-16.0f * scale, -15.5f * scale, -24.5f * scale, -13.0f * scale, -25.5f * scale, -18.5f * scale)
        close()
    }

    drawPath(
        path = stretchBody,
        brush = Brush.linearGradient(
            colors = listOf(
                GingerTabbyPalette.FurSunlit,
                GingerTabbyPalette.FurHighlight,
                GingerTabbyPalette.FurBase,
                GingerTabbyPalette.FurMid,
                GingerTabbyPalette.FurShadow
            ),
            start = Offset(-16f * scale, -36f * scale),
            end = Offset(10f * scale, -2f * scale)
        )
    )

    clipPath(stretchBody) {
        // Warm cream under-chest & tummy curve
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.CreamLight, GingerTabbyPalette.CreamWarm, Color.Transparent),
                center = Offset(8f * scale, -7.5f * scale),
                radius = 15f * scale
            ),
            topLeft = Offset(-6f * scale, -16f * scale),
            size = Size(28f * scale, 15f * scale)
        )
        // Soft feathered stripes hugging the swooping spine
        val xs = floatArrayOf(-19.5f, -12.0f, -4.5f, 3.0f)
        for (i in xs.indices) {
            val sx = xs[i] * scale
            val topY = (-35.5f + i * 3.8f) * scale
            val p = cache.detail.apply {
                reset()
                moveTo(sx, topY)
                quadraticTo(sx - 2.6f * scale, topY + 8.5f * scale, sx - 0.5f * scale, topY + 14.5f * scale)
            }
            drawFeatheredStripe(p, width = 2.9f * scale, scale = scale)
        }
    }

    // 3. Near anatomical hind leg emerging seamlessly from the high rump
    drawAnatomicalHindLeg(
        hip = Offset(-17.2f * scale, -22.2f * scale),
        paw = Offset(-19.8f * scale, -1.6f * scale),
        scale = scale,
        isFarLeg = false,
        cache = cache
    )

    // 4. Near outstretched front leg extending cleanly along the floor into a relaxed cream paw
    drawTaperedLimbPath(
        p0 = Offset(11.5f * scale, -11.8f * scale + dip),
        ctrl = Offset(21.5f * scale, -4.5f * scale),
        p1 = Offset(30.5f * scale, -1.8f * scale),
        startHalfW = 4.1f * scale,
        endHalfW = 2.5f * scale,
        topColor = GingerTabbyPalette.FurHighlight,
        midColor = GingerTabbyPalette.FurBase,
        shadowColor = GingerTabbyPalette.CreamLight,
        path = cache.leg
    )
    drawSoftPlushPaw(
        center = Offset(32.5f * scale, -1.7f * scale),
        rx = 4.8f * scale,
        ry = 2.4f * scale,
        scale = scale
    )

    // 5. Relaxed forward-looking 3/4 head with soft happy stretch expression!
    drawVolumetricProfileHead(
        center = Offset(16.8f * scale, -20.8f * scale + dip * 0.5f),
        radius = 14.6f * scale,
        catState = catState.copy(blinkAmount = 0.82f), // Blissful cozy half-closed stretch eyes!
        headTiltDeg = 6f,
        isEatingChew = false,
        lickPhase = 0f,
        cache = cache
    )
}

// =================================================================================================
// VOLUMETRIC REALISTIC EATING POSE + 3D CERAMIC FOOD BOWL & PROGRESSIVE KIBBLE MOUND
// =================================================================================================

private fun DrawScope.drawVolumetricEatingPose(
    scale: Float,
    motionPhase: Float,
    catState: FocusCatState,
    cache: CatPathCache
) {
    val licking = catState.isLickingLips
    // Natural realistic feline munching motion: gentle rhythmic dip-and-chew over the kibble!
    val nibbleWave = if (licking) 0f else (sin(motionPhase * 1.15f) * 0.5f + 0.5f)
    val chewBobY = if (licking) -4.2f * scale else nibbleWave * 2.8f * scale
    val chewTilt = if (licking) 10f else (26f + nibbleWave * 7.5f)
    val lickWave = if (licking) (sin(motionPhase * 1.5f) * 0.5f + 0.5f) else 0f

    // 1. Far grounded front leg slightly behind chest
    drawAnatomicalFrontLeg(
        shoulder = Offset(9.5f * scale, -14.5f * scale),
        paw = Offset(11.8f * scale, -1.6f * scale),
        scale = scale,
        isFarLeg = true,
        cache = cache
    )

    // 2. Cozy crouched/hunched eating body (rounded back leaning softly forward toward the bowl)
    val eatBody = cache.body.apply {
        reset()
        moveTo(-24.5f * scale, -4.5f * scale)
        cubicTo(-28.0f * scale, -18.5f * scale, -17.5f * scale, -30.5f * scale, -2.5f * scale, -28.5f * scale)
        cubicTo(9.5f * scale, -26.8f * scale, 18.2f * scale, -20.0f * scale, 18.2f * scale, -10.5f * scale)
        cubicTo(18.2f * scale, -3.5f * scale, 11.5f * scale, -0.8f * scale, -1.5f * scale, -0.8f * scale)
        cubicTo(-15.5f * scale, -0.8f * scale, -23.0f * scale, -0.8f * scale, -24.5f * scale, -4.5f * scale)
        close()
    }

    drawPath(
        path = eatBody,
        brush = Brush.radialGradient(
            colors = listOf(
                GingerTabbyPalette.FurSunlit,
                GingerTabbyPalette.FurHighlight,
                GingerTabbyPalette.FurBase,
                GingerTabbyPalette.FurMid,
                GingerTabbyPalette.FurShadow
            ),
            center = Offset(-3f * scale, -22f * scale),
            radius = 34f * scale
        )
    )

    clipPath(eatBody) {
        // Warm cream chest underside
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.CreamLight, GingerTabbyPalette.CreamWarm, Color.Transparent),
                center = Offset(10f * scale, -9f * scale),
                radius = 14f * scale
            ),
            topLeft = Offset(-2f * scale, -18f * scale),
            size = Size(24f * scale, 18f * scale)
        )
        // Feathered tabby stripes curving down the rounded eating back
        val xs = floatArrayOf(-18f, -10.5f, -2.5f, 5.2f)
        for (i in xs.indices) {
            val sx = xs[i] * scale
            val p = cache.detail.apply {
                reset()
                moveTo(sx, -30f * scale)
                quadraticTo(sx - 3.6f * scale, -18f * scale, sx - 1.2f * scale, -7.5f * scale)
            }
            drawFeatheredStripe(p, width = 3.1f * scale, scale = scale)
        }
        // Subtle tucked hind haunch shading
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.FurHighlight.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(-15.5f * scale, -12.5f * scale),
                radius = 11f * scale
            ),
            topLeft = Offset(-25f * scale, -22f * scale),
            size = Size(20f * scale, 19f * scale)
        )
    }

    // Soft tucked hind paw + grounded near foreleg planted neatly right beside the bowl rim
    drawSoftPlushPaw(
        center = Offset(-18.5f * scale, -1.7f * scale),
        rx = 5.0f * scale,
        ry = 2.6f * scale,
        scale = scale,
        isShaded = true
    )
    drawAnatomicalFrontLeg(
        shoulder = Offset(12.2f * scale, -14.2f * scale),
        paw = Offset(14.5f * scale, -1.6f * scale),
        scale = scale,
        isFarLeg = false,
        cache = cache
    )

    // 3. Lowered 3/4 head dipping directly over the kibble bowl with rhythmic chew & lip-lick!
    val headCenter = Offset(
        x = (if (licking) 21.8f else 24.4f) * scale,
        y = (-21.0f * scale) + chewBobY
    )
    drawVolumetricProfileHead(
        center = headCenter,
        radius = 14.5f * scale,
        catState = catState.copy(blinkAmount = 1f), // Blissful closed happy eating eyes!
        headTiltDeg = chewTilt,
        isEatingChew = !licking,
        chewFactor = nibbleWave,
        lickPhase = lickWave,
        cache = cache
    )
}

/**
 * Draws a realistic 3D stoneware ceramic pet food bowl filled with textured crunchy kibble pellets
 * that progressively vanish piece-by-piece as [foodLevel] decreases from 1f -> 0f.
 */
private fun DrawScope.drawRealisticFoodBowl(
    center: Offset,
    scale: Float,
    foodLevel: Float,
    alpha: Float,
    drawFrontRimOnly: Boolean,
    cache: CatPathCache
) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.01f) return

    val topRx = 12.6f * scale
    val topRy = 4.2f * scale
    val botRx = 14.8f * scale
    val bowlH = 10.6f * scale
    val rimY = center.y - bowlH

    if (!drawFrontRimOnly) {
        // Soft grounded contact shadow beneath bowl
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.56f * a), Color.Transparent),
                center = Offset(center.x, center.y + 0.5f * scale),
                radius = botRx * 1.25f
            ),
            topLeft = Offset(center.x - botRx * 1.25f, center.y - 3.2f * scale),
            size = Size(botRx * 2.5f, 7.2f * scale)
        )

        // Sloped 3D stoneware ceramic exterior shell
        val bowlBody = cache.secondary.apply {
            reset()
            moveTo(center.x - topRx, rimY)
            lineTo(center.x - botRx, center.y - 1.5f * scale)
            cubicTo(
                center.x - botRx * 0.96f, center.y + 3.2f * scale,
                center.x + botRx * 0.96f, center.y + 3.2f * scale,
                center.x + botRx, center.y - 1.5f * scale
            )
            lineTo(center.x + topRx, rimY)
            close()
        }
        drawPath(
            path = bowlBody,
            brush = Brush.horizontalGradient(
                0.0f to GingerTabbyPalette.BowlShadow.copy(alpha = a),
                0.22f to GingerTabbyPalette.BowlHighlight.copy(alpha = a),
                0.48f to GingerTabbyPalette.BowlLight.copy(alpha = a),
                0.78f to GingerTabbyPalette.BowlMid.copy(alpha = a),
                1.0f to GingerTabbyPalette.BowlShadow.copy(alpha = a),
                startX = center.x - botRx,
                endX = center.x + botRx
            )
        )

        clipPath(bowlBody) {
            // Warm terracotta decorative band near the base of the bowl
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        GingerTabbyPalette.BowlTrimDark.copy(alpha = a),
                        GingerTabbyPalette.BowlTrim.copy(alpha = a),
                        GingerTabbyPalette.BowlTrimDark.copy(alpha = a)
                    ),
                    startX = center.x - botRx,
                    endX = center.x + botRx
                ),
                topLeft = Offset(center.x - botRx, center.y - 3.6f * scale),
                size = Size(botRx * 2f, 2.4f * scale)
            )
            // Soft ceramic glossy vertical specular reflection
            drawOval(
                color = Color.White.copy(alpha = 0.42f * a),
                topLeft = Offset(center.x - topRx * 0.68f, rimY + 1.5f * scale),
                size = Size(3.6f * scale, bowlH * 0.65f)
            )
        }

        // Tiny subtle embossed paw emblem centered on the ceramic front
        val emblemY = center.y - 5.6f * scale
        val emblemCol = GingerTabbyPalette.BowlTrimDark.copy(alpha = 0.62f * a)
        drawCircle(color = emblemCol, radius = 1.25f * scale, center = Offset(center.x, emblemY + 0.5f * scale))
        drawCircle(color = emblemCol, radius = 0.55f * scale, center = Offset(center.x - 1.3f * scale, emblemY - 0.8f * scale))
        drawCircle(color = emblemCol, radius = 0.55f * scale, center = Offset(center.x, emblemY - 1.25f * scale))
        drawCircle(color = emblemCol, radius = 0.55f * scale, center = Offset(center.x + 1.3f * scale, emblemY - 0.8f * scale))

        // Ceramic upper rim oval
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    GingerTabbyPalette.BowlMid.copy(alpha = a),
                    GingerTabbyPalette.BowlHighlight.copy(alpha = a),
                    GingerTabbyPalette.BowlMid.copy(alpha = a)
                ),
                startX = center.x - topRx,
                endX = center.x + topRx
            ),
            topLeft = Offset(center.x - topRx, rimY - topRy),
            size = Size(topRx * 2f, topRy * 2f)
        )

        // Deep shadowed ceramic bowl interior
        val innerRx = topRx * 0.86f
        val innerRy = topRy * 0.78f
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(
                    GingerTabbyPalette.BowlInsideDeep.copy(alpha = a),
                    GingerTabbyPalette.BowlInsideTop.copy(alpha = a)
                ),
                startY = rimY - innerRy,
                endY = rimY + innerRy
            ),
            topLeft = Offset(center.x - innerRx, rimY - innerRy),
            size = Size(innerRx * 2f, innerRy * 2f)
        )

        // Progressive textured kibble mound: pellets vanish from top peak downward as foodLevel drops!
        val clampedFood = foodLevel.coerceIn(0f, 1f)
        if (clampedFood > 0.015f) {
            for (p in KIBBLE_MOUND) {
                if (clampedFood < p.threshold) continue
                // Smooth shrink of the very topmost active pellet being eaten right now
                val popScale = ((clampedFood - p.threshold) / 0.06f).coerceIn(0.35f, 1f)
                val px = center.x + p.x * scale
                val py = center.y + (p.y - 2.6f) * scale
                val rx = p.rx * scale * popScale
                val ry = p.ry * scale * popScale

                val baseColor = when (p.shade) {
                    0 -> GingerTabbyPalette.KibbleLight
                    1 -> GingerTabbyPalette.KibbleMid
                    else -> GingerTabbyPalette.KibbleDark
                }
                withTransform({
                    rotate(degrees = p.rotDeg, pivot = Offset(px, py))
                }) {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GingerTabbyPalette.KibbleSpec.copy(alpha = 0.85f * a),
                                baseColor.copy(alpha = a),
                                GingerTabbyPalette.KibbleDark.copy(alpha = a)
                            ),
                            center = Offset(px - rx * 0.25f, py - ry * 0.25f),
                            radius = rx * 1.35f
                        ),
                        topLeft = Offset(px - rx, py - ry),
                        size = Size(rx * 2f, ry * 2f)
                    )
                }
            }
        }
    }

    // Crisp glossy front lip arc drawn on top so kibble (and cat's nose while eating) sit cleanly INSIDE the bowl!
    val frontRim = cache.detail.apply {
        reset()
        moveTo(center.x - topRx, rimY)
        cubicTo(
            center.x - topRx * 0.72f, rimY + topRy * 1.18f,
            center.x + topRx * 0.72f, rimY + topRy * 1.18f,
            center.x + topRx, rimY
        )
    }
    drawPath(
        path = frontRim,
        color = GingerTabbyPalette.BowlHighlight.copy(alpha = 0.92f * a),
        style = Stroke(width = 1.65f * scale, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawEatingCrumbs(
    bowlCenter: Offset,
    scale: Float,
    phase: Float,
    facingRight: Boolean
) {
    val dir = if (facingRight) 1f else -1f
    for (i in 0..2) {
        val local = ((phase / TWO_PI * 1.6f + i * 0.33f) % 1f + 1f) % 1f
        val alpha = sin(local * PI.toFloat()).coerceIn(0f, 0.85f)
        val cx = bowlCenter.x + dir * (2.5f + i * 2.8f + local * 5.2f) * scale
        val cy = bowlCenter.y - (3.0f + sin(local * PI.toFloat()) * (6.2f + i * 1.6f)) * scale
        drawCircle(
            color = GingerTabbyPalette.KibbleLight.copy(alpha = alpha),
            radius = (1.1f - local * 0.35f) * scale,
            center = Offset(cx, cy)
        )
    }
}

// =================================================================================================
// VOLUMETRIC PLUSH STRIPED TAIL
// =================================================================================================

private fun DrawScope.drawPlushFurryTail(
    pose: FocusCatPose,
    scale: Float,
    tailSway: Float,
    cache: CatPathCache
) {
    val isPuffedWrong = pose == FocusCatPose.QUIZ_WRONG
    val isWalk = pose == FocusCatPose.WALKING || pose == FocusCatPose.RUNNING_TO_FOOD || pose == FocusCatPose.CROUCHING
    val isStretch = pose == FocusCatPose.STRETCHING
    val isEat = pose == FocusCatPose.EATING

    val baseX = when {
        isWalk -> -19.5f * scale
        isStretch -> -22.5f * scale
        isEat -> -22.8f * scale
        else -> -15.5f * scale
    }
    val baseY = when {
        isWalk -> -20.5f * scale
        isStretch -> -29.5f * scale
        isEat -> -14.5f * scale
        else -> -9.5f * scale
    }

    val swayX = tailSway * (if (isPuffedWrong) 2.8f else 4.8f) * scale
    val swayY = abs(tailSway) * 1.6f * scale

    val c1 = when {
        isStretch -> Offset(baseX - 9f * scale, baseY - 12f * scale)
        isWalk -> Offset(baseX - 11f * scale, baseY - 4f * scale)
        isEat -> Offset(baseX - 10f * scale, baseY - 7f * scale)
        else -> Offset(baseX - 14f * scale, baseY - 2f * scale)
    }
    val c2 = when {
        isStretch -> Offset(baseX - 13f * scale + swayX, baseY - 24f * scale)
        isWalk -> Offset(baseX - 16f * scale + swayX, baseY - 17f * scale)
        isEat -> Offset(baseX - 15f * scale + swayX, baseY - 19f * scale)
        else -> Offset(baseX - 18f * scale + swayX, baseY - 19f * scale)
    }
    val tip = when {
        isStretch -> Offset(baseX - 5f * scale + swayX * 1.2f, baseY - 29f * scale + swayY)
        isWalk -> Offset(baseX - 9f * scale + swayX * 1.2f, baseY - 24f * scale + swayY)
        isEat -> Offset(baseX - 9.5f * scale + swayX * 1.1f, baseY - 25.5f * scale + swayY)
        isPuffedWrong -> Offset(baseX - 14f * scale + swayX, baseY - 28f * scale)
        else -> Offset(baseX - 12.5f * scale + swayX * 1.2f, baseY - 28.5f * scale + swayY)
    }

    val tailW = if (isPuffedWrong) 9.8f * scale else 6.8f * scale
    val tailPath = cache.tail.apply {
        reset()
        moveTo(baseX, baseY)
        cubicTo(c1.x, c1.y, c2.x, c2.y, tip.x, tip.y)
    }

    // Soft ambient shadow pass behind tail for volumetric depth
    drawPath(
        path = tailPath,
        color = GingerTabbyPalette.FurDeep.copy(alpha = 0.45f),
        style = Stroke(width = tailW + 1.4f * scale, cap = StrokeCap.Round)
    )
    // Main warm caramel tail fur
    drawPath(
        path = tailPath,
        brush = Brush.linearGradient(
            colors = listOf(GingerTabbyPalette.FurShadow, GingerTabbyPalette.FurBase, GingerTabbyPalette.FurHighlight),
            start = Offset(baseX, baseY),
            end = tip
        ),
        style = Stroke(width = tailW, cap = StrokeCap.Round)
    )
    // Sunlit top-edge fur sheen
    drawPath(
        path = tailPath,
        color = GingerTabbyPalette.FurSunlit.copy(alpha = 0.45f),
        style = Stroke(width = tailW * 0.36f, cap = StrokeCap.Round)
    )

    // Soft feathered tabby rings along the tail
    val ringTs = floatArrayOf(0.30f, 0.54f, 0.76f)
    for (rt in ringTs) {
        val pt = cubicPoint(Offset(baseX, baseY), c1, c2, tip, rt)
        drawCircle(
            color = GingerTabbyPalette.StripeMain.copy(alpha = 0.52f),
            radius = tailW * 0.44f,
            center = pt
        )
    }
    // Fluffy cream tail tip
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GingerTabbyPalette.CreamLight, GingerTabbyPalette.CreamWarm, Color.Transparent),
            center = tip,
            radius = tailW * 0.58f
        ),
        radius = tailW * 0.58f,
        center = tip
    )

    // Bristled fur tufts when puffed up on wrong quiz answer
    if (isPuffedWrong) {
        val pMid = cubicPoint(Offset(baseX, baseY), c1, c2, tip, 0.55f)
        drawFurEdgeWisps(
            points = listOf(
                pMid to Offset(pMid.x - 6.5f * scale, pMid.y - 2.5f * scale),
                pMid to Offset(pMid.x + 5.8f * scale, pMid.y - 3.2f * scale),
                tip to Offset(tip.x - 4.5f * scale, tip.y - 5.2f * scale),
                tip to Offset(tip.x + 4.5f * scale, tip.y - 4.8f * scale)
            ),
            color = GingerTabbyPalette.FurSunlit.copy(alpha = 0.85f),
            width = 1.35f * scale
        )
    }
}

// =================================================================================================
// VOLUMETRIC SOFT-FUR FRONT HEAD (Sleeping, Loafing, Sitting, Quiz, Mini Icon — ZERO flat outlines!)
// =================================================================================================

private fun DrawScope.drawVolumetricFrontHead(
    center: Offset,
    radius: Float,
    catState: FocusCatState,
    isSuspiciousMode: Boolean,
    isMiniIcon: Boolean,
    lickPhase: Float,
    cache: CatPathCache
) {
    val scale = radius / 16.5f
    val rx = radius * 1.15f
    val ry = radius * 0.96f
    val isWrong = catState.pose == FocusCatPose.QUIZ_WRONG
    val isHappy = catState.pose == FocusCatPose.QUIZ_HAPPY || catState.mood == FocusCatMood.CELEBRATING

    // 1. Plush volumetric ears (soft fur outside, dusty-rose interior, wispy cream ear tufts)
    val leftEarAngle = if (isWrong) -36f else (-14f - catState.earTwitch * 9f)
    val rightEarAngle = if (isWrong) 36f else (14f + catState.earTwitch * 6f)
    drawVolumetricEar(
        base = Offset(center.x - rx * 0.56f, center.y - ry * 0.66f),
        radius = radius,
        angleDeg = leftEarAngle,
        isLeft = true,
        cache = cache
    )
    drawVolumetricEar(
        base = Offset(center.x + rx * 0.56f, center.y - ry * 0.66f),
        radius = radius,
        angleDeg = rightEarAngle,
        isLeft = false,
        cache = cache
    )

    // 2. Sculpted organic soft-cheeked feline head silhouette (with plush cheek fluff!)
    val headPath = cache.head.apply {
        reset()
        moveTo(center.x, center.y - ry * 1.00f)
        cubicTo(
            center.x + rx * 0.72f, center.y - ry * 1.00f,
            center.x + rx * 1.04f, center.y - ry * 0.34f,
            center.x + rx * 1.05f, center.y + ry * 0.14f
        )
        // Soft fluffy cheek swell tapering into a dainty cream chin
        cubicTo(
            center.x + rx * 1.00f, center.y + ry * 0.74f,
            center.x + rx * 0.50f, center.y + ry * 1.02f,
            center.x, center.y + ry * 1.00f
        )
        cubicTo(
            center.x - rx * 0.50f, center.y + ry * 1.02f,
            center.x - rx * 1.00f, center.y + ry * 0.74f,
            center.x - rx * 1.05f, center.y + ry * 0.14f
        )
        cubicTo(
            center.x - rx * 1.04f, center.y - ry * 0.34f,
            center.x - rx * 0.72f, center.y - ry * 1.00f,
            center.x, center.y - ry * 1.00f
        )
        close()
    }

    // Multi-stop studio-lit volumetric caramel fur fill
    drawPath(
        path = headPath,
        brush = Brush.radialGradient(
            colors = listOf(
                GingerTabbyPalette.FurSunlit,
                GingerTabbyPalette.FurHighlight,
                GingerTabbyPalette.FurBase,
                GingerTabbyPalette.FurMid,
                GingerTabbyPalette.FurShadow
            ),
            center = Offset(center.x - rx * 0.16f, center.y - ry * 0.44f),
            radius = rx * 1.48f
        )
    )

    clipPath(headPath) {
        // Soft luminous crown highlight
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.CreamSunlit.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(center.x, center.y - ry * 0.78f),
                radius = rx * 0.65f
            ),
            topLeft = Offset(center.x - rx * 0.65f, center.y - ry * 1.15f),
            size = Size(rx * 1.3f, ry * 0.75f)
        )

        // Feathered tabby cheek stripes (left & right)
        for (side in intArrayOf(-1, 1)) {
            for (k in 0..1) {
                val sy = center.y + (-0.06f + k * 0.25f) * ry
                val p = cache.detail.apply {
                    reset()
                    moveTo(center.x + side * rx * 1.04f, sy)
                    quadraticTo(center.x + side * rx * 0.74f, sy + ry * 0.04f, center.x + side * rx * 0.56f, sy + ry * 0.09f)
                }
                drawFeatheredStripe(p, width = 2.0f * scale, scale = scale)
            }
        }

        // Authentic soft feathered forehead tabby 'M' marking (exact signature of ginger tabbies!)
        val mTop = center.y - ry * 0.88f
        val mBot = center.y - ry * 0.46f
        val mPath = cache.detail.apply {
            reset()
            moveTo(center.x - rx * 0.28f, mBot)
            lineTo(center.x - rx * 0.17f, mTop + ry * 0.08f)
            lineTo(center.x, mBot - ry * 0.07f)
            lineTo(center.x + rx * 0.17f, mTop + ry * 0.08f)
            lineTo(center.x + rx * 0.28f, mBot)
        }
        drawPath(
            path = mPath,
            color = GingerTabbyPalette.StripeFeather.copy(alpha = 0.42f),
            style = Stroke(width = 2.7f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = mPath,
            color = GingerTabbyPalette.StripeDeep.copy(alpha = 0.78f),
            style = Stroke(width = 1.45f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Plush cream lower face, muzzle pads & chin (softly blended — NO hard edge!)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    GingerTabbyPalette.CreamSunlit,
                    GingerTabbyPalette.CreamLight,
                    GingerTabbyPalette.CreamWarm.copy(alpha = 0.90f),
                    Color.Transparent
                ),
                center = Offset(center.x, center.y + ry * 0.46f),
                radius = rx * 0.86f
            ),
            topLeft = Offset(center.x - rx * 0.88f, center.y - ry * 0.06f),
            size = Size(rx * 1.76f, ry * 1.14f)
        )

        // Subtle rosy cheek blush glow
        val blushAlpha = if (catState.isPurring || isHappy) 0.42f else 0.24f
        for (side in intArrayOf(-1, 1)) {
            val bc = Offset(center.x + side * rx * 0.56f, center.y + ry * 0.30f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(GingerTabbyPalette.CheekBlush.copy(alpha = blushAlpha), Color.Transparent),
                    center = bc,
                    radius = rx * 0.24f
                ),
                topLeft = Offset(bc.x - rx * 0.24f, bc.y - ry * 0.16f),
                size = Size(rx * 0.48f, ry * 0.32f)
            )
        }
    }

    // Soft cheek fluff fur wisps on both sides of the face so cheeks look genuinely furry!
    if (!isMiniIcon) {
        drawFurEdgeWisps(
            points = listOf(
                Offset(center.x - rx * 0.96f, center.y + ry * 0.14f) to Offset(center.x - rx * 1.12f, center.y + ry * 0.08f),
                Offset(center.x - rx * 0.94f, center.y + ry * 0.34f) to Offset(center.x - rx * 1.10f, center.y + ry * 0.36f),
                Offset(center.x + rx * 0.96f, center.y + ry * 0.14f) to Offset(center.x + rx * 1.12f, center.y + ry * 0.08f),
                Offset(center.x + rx * 0.94f, center.y + ry * 0.34f) to Offset(center.x + rx * 1.10f, center.y + ry * 0.36f)
            ),
            color = GingerTabbyPalette.CreamLight.copy(alpha = 0.72f),
            width = 1.05f * scale
        )
    }

    // 3. Expressive lifelike eyes (glossy amber-hazel iris, corneal speculars, soft lashes)
    val eyeY = center.y + ry * 0.02f
    val eyeSpread = rx * 0.39f
    val eyeR = radius * 0.24f
    val gazeX = catState.lookX.coerceIn(-1f, 1f) * eyeR * 0.28f
    val gazeY = catState.lookY.coerceIn(-1f, 1f) * eyeR * 0.24f

    for (side in intArrayOf(-1, 1)) {
        val ec = Offset(center.x + side * eyeSpread, eyeY)
        when {
            isWrong -> {
                // Dismayed `> <` cringe squint eyes
                val p = cache.detail.apply {
                    reset()
                    if (side < 0) {
                        moveTo(ec.x - eyeR * 0.88f, ec.y - eyeR * 0.56f)
                        lineTo(ec.x + eyeR * 0.65f, ec.y)
                        lineTo(ec.x - eyeR * 0.88f, ec.y + eyeR * 0.56f)
                    } else {
                        moveTo(ec.x + eyeR * 0.88f, ec.y - eyeR * 0.56f)
                        lineTo(ec.x - eyeR * 0.65f, ec.y)
                        lineTo(ec.x + eyeR * 0.88f, ec.y + eyeR * 0.56f)
                    }
                }
                drawPath(p, color = GingerTabbyPalette.LashDark, style = Stroke(width = 2.0f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            catState.isPurring || isHappy || catState.isLickingLips -> {
                // Blissful happy upward curved smile crescents
                val p = cache.detail.apply {
                    reset()
                    moveTo(ec.x - eyeR * 0.92f, ec.y + eyeR * 0.15f)
                    quadraticTo(ec.x, ec.y - eyeR * 0.78f, ec.x + eyeR * 0.92f, ec.y + eyeR * 0.15f)
                }
                drawPath(p, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.9f * scale, cap = StrokeCap.Round))
            }

            catState.isSleeping || catState.blinkAmount > 0.78f -> {
                // Peaceful gently downturned sleeping lash curves (matching reference cat!)
                val p = cache.detail.apply {
                    reset()
                    moveTo(ec.x - eyeR * 0.96f, ec.y - eyeR * 0.06f)
                    quadraticTo(ec.x, ec.y + eyeR * 0.58f, ec.x + eyeR * 0.96f, ec.y - eyeR * 0.06f)
                }
                drawPath(p, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.85f * scale, cap = StrokeCap.Round))
            }

            else -> {
                // Glossy lifelike multi-layered hazel-amber feline eye!
                // Soft warm orbital fur rim
                drawCircle(
                    color = GingerTabbyPalette.CreamLight.copy(alpha = 0.62f),
                    radius = eyeR * 1.14f,
                    center = ec
                )
                // Golden-amber iris gradient
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GingerTabbyPalette.EyeAmberBright,
                            GingerTabbyPalette.EyeAmberMid,
                            GingerTabbyPalette.EyeAmberDeep
                        ),
                        center = Offset(ec.x + gazeX * 0.5f, ec.y + eyeR * 0.25f + gazeY * 0.5f),
                        radius = eyeR * 1.1f
                    ),
                    radius = eyeR,
                    center = ec
                )
                // Deep dark feline pupil (slightly vertically oval for realism)
                val pupilRx = eyeR * (if (isSuspiciousMode) 0.44f else 0.54f)
                val pupilRy = eyeR * 0.68f
                drawOval(
                    color = GingerTabbyPalette.EyeDark,
                    topLeft = Offset(ec.x + gazeX - pupilRx, ec.y + gazeY - pupilRy),
                    size = Size(pupilRx * 2f, pupilRy * 2f)
                )
                // Soft upper eyelid cast shadow across top of eye
                drawArc(
                    color = GingerTabbyPalette.EyeDark.copy(alpha = 0.34f),
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = true,
                    topLeft = Offset(ec.x - eyeR, ec.y - eyeR),
                    size = Size(eyeR * 2f, eyeR * 1.15f)
                )
                // Crisp dual corneal light catchlights
                drawCircle(
                    color = Color.White,
                    radius = eyeR * 0.30f,
                    center = Offset(ec.x - eyeR * 0.28f + gazeX * 0.3f, ec.y - eyeR * 0.26f + gazeY * 0.3f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f),
                    radius = eyeR * 0.13f,
                    center = Offset(ec.x + eyeR * 0.26f + gazeX * 0.3f, ec.y + eyeR * 0.24f + gazeY * 0.3f)
                )
                // Delicate dark upper lash liner
                val lash = cache.detail.apply {
                    reset()
                    moveTo(ec.x - eyeR * 1.02f, ec.y - eyeR * 0.08f)
                    quadraticTo(ec.x, ec.y - eyeR * 1.16f, ec.x + eyeR * 1.02f, ec.y - eyeR * 0.08f)
                }
                drawPath(lash, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.45f * scale, cap = StrokeCap.Round))

                // Suspicious narrowed hooded eyelid in Essential App mode
                if (isSuspiciousMode) {
                    val anger = catState.essentialAngerLevel.coerceIn(0.18f, 1f)
                    val hoodH = eyeR * (0.72f + anger * 0.56f)
                    val lidPath = cache.secondary.apply {
                        reset()
                        moveTo(ec.x - eyeR * 1.15f, ec.y - eyeR * 1.12f)
                        lineTo(ec.x + eyeR * 1.15f, ec.y - eyeR * 1.12f)
                        lineTo(ec.x + eyeR * 1.15f, ec.y - eyeR + hoodH + (if (side < 0) anger * 2.2f * scale else -anger * 0.6f * scale))
                        lineTo(ec.x - eyeR * 1.15f, ec.y - eyeR + hoodH + (if (side > 0) anger * 2.2f * scale else -anger * 0.6f * scale))
                        close()
                    }
                    drawPath(lidPath, color = GingerTabbyPalette.FurBase)
                    drawLine(
                        color = GingerTabbyPalette.LashDark,
                        start = Offset(ec.x - eyeR * 1.05f, ec.y - eyeR + hoodH + (if (side > 0) anger * 2.1f * scale else -anger * 0.5f * scale)),
                        end = Offset(ec.x + eyeR * 1.05f, ec.y - eyeR + hoodH + (if (side < 0) anger * 2.1f * scale else -anger * 0.5f * scale)),
                        strokeWidth = 1.55f * scale,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }

    // 4. Sculpted soft pink feline nose + dainty `:3` muzzle smile (and optional satisfied lip-lick tongue!)
    val noseY = center.y + ry * 0.28f
    val nosePath = cache.detail.apply {
        reset()
        moveTo(center.x - 2.3f * scale, noseY - 1.1f * scale)
        quadraticTo(center.x, noseY - 1.7f * scale, center.x + 2.3f * scale, noseY - 1.1f * scale)
        cubicTo(center.x + 1.9f * scale, noseY + 0.6f * scale, center.x + 0.6f * scale, noseY + 1.45f * scale, center.x, noseY + 1.45f * scale)
        cubicTo(center.x - 0.6f * scale, noseY + 1.45f * scale, center.x - 1.9f * scale, noseY + 0.6f * scale, center.x - 2.3f * scale, noseY - 1.1f * scale)
        close()
    }
    drawPath(
        path = nosePath,
        brush = Brush.radialGradient(
            colors = listOf(GingerTabbyPalette.NoseLight, GingerTabbyPalette.NosePink, GingerTabbyPalette.NoseShadow),
            center = Offset(center.x - 0.6f * scale, noseY - 0.5f * scale),
            radius = 2.8f * scale
        )
    )

    val mouthStroke = (1.15f * scale).coerceAtLeast(0.95f)
    val mouthColor = GingerTabbyPalette.LashDark.copy(alpha = 0.84f)
    if (isWrong) {
        val frown = cache.secondary.apply {
            reset()
            moveTo(center.x - 3.6f * scale, noseY + 4.4f * scale)
            quadraticTo(center.x, noseY + 1.9f * scale, center.x + 3.6f * scale, noseY + 4.4f * scale)
        }
        drawPath(frown, color = mouthColor, style = Stroke(width = mouthStroke, cap = StrokeCap.Round))
    } else {
        val smile = cache.secondary.apply {
            reset()
            moveTo(center.x, noseY + 1.4f * scale)
            lineTo(center.x, noseY + 2.7f * scale)
            moveTo(center.x - 3.8f * scale, noseY + 3.2f * scale)
            quadraticTo(center.x - 1.9f * scale, noseY + 5.1f * scale, center.x, noseY + 2.7f * scale)
            quadraticTo(center.x + 1.9f * scale, noseY + 5.1f * scale, center.x + 3.8f * scale, noseY + 3.2f * scale)
        }
        drawPath(smile, color = mouthColor, style = Stroke(width = mouthStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Cute curved glossy pink tongue gently licking its lip after finishing food!
        if (catState.isLickingLips && !isMiniIcon) {
            val sweep = sin(lickPhase * PI.toFloat())
            val tx = center.x + (1.2f + sweep * 1.4f) * scale
            val ty = noseY + (3.6f - sweep * 1.5f) * scale
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFBCC3), GingerTabbyPalette.TonguePink, GingerTabbyPalette.TongueDeep),
                    center = Offset(tx - 0.4f * scale, ty - 0.5f * scale),
                    radius = 2.8f * scale
                ),
                topLeft = Offset(tx - 2.0f * scale, ty - 1.6f * scale),
                size = Size(4.0f * scale, 3.2f * scale)
            )
        }
    }

    // 5. Fine, natural tapering feline whiskers
    if (!isMiniIcon) {
        val wStroke = (0.78f * scale).coerceAtLeast(0.65f)
        for (side in intArrayOf(-1, 1)) {
            for (k in -1..1) {
                val start = Offset(center.x + side * rx * 0.64f, center.y + ry * (0.24f + k * 0.14f))
                val end = Offset(center.x + side * rx * 1.38f, center.y + ry * (0.16f + k * 0.24f))
                val ctrl = Offset((start.x + end.x) * 0.5f, start.y - 0.9f * scale + k * 0.8f * scale)
                val wp = cache.detail.apply {
                    reset()
                    moveTo(start.x, start.y)
                    quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
                }
                drawPath(wp, color = GingerTabbyPalette.WhiskerLight.copy(alpha = 0.72f), style = Stroke(width = wStroke, cap = StrokeCap.Round))
            }
        }
    }
}

// =================================================================================================
// VOLUMETRIC 3/4 SIDE-PROFILE FELINE HEAD (Walking, Running to Food, Stretching, Eating!)
// =================================================================================================

private fun DrawScope.drawVolumetricProfileHead(
    center: Offset,
    radius: Float,
    catState: FocusCatState,
    headTiltDeg: Float,
    isEatingChew: Boolean,
    chewFactor: Float = 0f,
    lickPhase: Float = 0f,
    cache: CatPathCache
) {
    val scale = radius / 15.2f
    val rx = radius * 1.12f
    val ry = radius * 0.95f

    withTransform({
        rotate(degrees = headTiltDeg, pivot = center)
    }) {
        // 1. Far ear (slightly further forward & shaded deeper for genuine 3D perspective)
        drawVolumetricEar(
            base = Offset(center.x + rx * 0.22f, center.y - ry * 0.72f),
            radius = radius * 0.90f,
            angleDeg = 14f,
            isLeft = false,
            isFar = true,
            cache = cache
        )

        // 2. Sculpted 3/4 feline head silhouette with natural forehead-to-muzzle bridge & chin
        val headPath = cache.head.apply {
            reset()
            // Back of skull curving over crown to gentle nose bridge and soft protruding feline muzzle
            moveTo(center.x - rx * 0.92f, center.y - ry * 0.10f)
            cubicTo(
                center.x - rx * 0.90f, center.y - ry * 0.88f,
                center.x - rx * 0.10f, center.y - ry * 1.06f,
                center.x + rx * 0.58f, center.y - ry * 0.68f
            )
            cubicTo(
                center.x + rx * 0.84f, center.y - ry * 0.48f,
                center.x + rx * 0.98f, center.y - ry * 0.14f,
                center.x + rx * 1.18f, center.y + ry * 0.16f
            )
            // Snout tip -> soft chin (subtle jaw motion while chewing!)
            val jawDrop = if (isEatingChew) chewFactor * 1.8f * scale else 0f
            cubicTo(
                center.x + rx * 1.24f, center.y + ry * 0.44f + jawDrop * 0.4f,
                center.x + rx * 1.02f, center.y + ry * 0.76f + jawDrop,
                center.x + rx * 0.62f, center.y + ry * 0.86f + jawDrop * 0.7f
            )
            cubicTo(
                center.x + rx * 0.08f, center.y + ry * 0.98f,
                center.x - rx * 0.68f, center.y + ry * 0.78f,
                center.x - rx * 0.92f, center.y + ry * 0.34f
            )
            close()
        }

        drawPath(
            path = headPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    GingerTabbyPalette.FurSunlit,
                    GingerTabbyPalette.FurHighlight,
                    GingerTabbyPalette.FurBase,
                    GingerTabbyPalette.FurMid,
                    GingerTabbyPalette.FurShadow
                ),
                center = Offset(center.x - rx * 0.12f, center.y - ry * 0.42f),
                radius = rx * 1.48f
            )
        )

        clipPath(headPath) {
            // Soft warm cream muzzle, lower cheek & chin
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GingerTabbyPalette.CreamSunlit,
                        GingerTabbyPalette.CreamLight,
                        GingerTabbyPalette.CreamWarm.copy(alpha = 0.88f),
                        Color.Transparent
                    ),
                    center = Offset(center.x + rx * 0.78f, center.y + ry * 0.44f),
                    radius = rx * 0.78f
                ),
                topLeft = Offset(center.x + rx * 0.04f, center.y - ry * 0.08f),
                size = Size(rx * 1.38f, ry * 1.18f)
            )

            // Feathered tabby crown & cheek stripes
            for (i in 0..2) {
                val sx = center.x + (-0.42f + i * 0.28f) * rx
                val sp = cache.detail.apply {
                    reset()
                    moveTo(sx, center.y - ry * 1.02f)
                    quadraticTo(sx - 1.8f * scale, center.y - ry * 0.62f, sx - 0.5f * scale, center.y - ry * 0.36f)
                }
                drawFeatheredStripe(sp, width = 2.0f * scale, scale = scale)
            }
            for (k in 0..1) {
                val sy = center.y + (0.04f + k * 0.24f) * ry
                val cp = cache.detail.apply {
                    reset()
                    moveTo(center.x - rx * 0.95f, sy)
                    quadraticTo(center.x - rx * 0.48f, sy + ry * 0.04f, center.x - rx * 0.18f, sy + ry * 0.10f)
                }
                drawFeatheredStripe(cp, width = 1.9f * scale, scale = scale)
            }

            // Soft rosy cheek glow
            val bc = Offset(center.x + rx * 0.24f, center.y + ry * 0.30f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(GingerTabbyPalette.CheekBlush.copy(alpha = 0.28f), Color.Transparent),
                    center = bc,
                    radius = rx * 0.22f
                ),
                topLeft = Offset(bc.x - rx * 0.22f, bc.y - ry * 0.15f),
                size = Size(rx * 0.44f, ry * 0.30f)
            )
        }

        // 3. Near ear (placed slightly behind center with warm cream inner ear fluff!)
        drawVolumetricEar(
            base = Offset(center.x - rx * 0.34f, center.y - ry * 0.64f),
            radius = radius * 1.02f,
            angleDeg = -18f,
            isLeft = true,
            isFar = false,
            cache = cache
        )

        // 4. Expressive forward-looking side-profile eye
        val ec = Offset(center.x + rx * 0.40f, center.y - ry * 0.04f)
        val eyeR = radius * 0.23f
        if (catState.blinkAmount > 0.72f || catState.isSleeping || catState.isLickingLips) {
            val happyCurve = cache.detail.apply {
                reset()
                moveTo(ec.x - eyeR * 0.90f, ec.y + eyeR * 0.14f)
                quadraticTo(ec.x, ec.y - eyeR * 0.65f, ec.x + eyeR * 0.85f, ec.y + eyeR * 0.14f)
            }
            drawPath(happyCurve, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.8f * scale, cap = StrokeCap.Round))
        } else {
            // Soft cream orbital highlight + warm amber iris + dark forward-looking pupil + catchlight
            drawCircle(color = GingerTabbyPalette.CreamLight.copy(alpha = 0.56f), radius = eyeR * 1.15f, center = ec)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GingerTabbyPalette.EyeAmberBright, GingerTabbyPalette.EyeAmberMid, GingerTabbyPalette.EyeAmberDeep),
                    center = Offset(ec.x + eyeR * 0.18f, ec.y + eyeR * 0.18f),
                    radius = eyeR * 1.1f
                ),
                radius = eyeR,
                center = ec
            )
            drawOval(
                color = GingerTabbyPalette.EyeDark,
                topLeft = Offset(ec.x - eyeR * 0.32f, ec.y - eyeR * 0.66f),
                size = Size(eyeR * 0.96f, eyeR * 1.32f)
            )
            drawCircle(color = Color.White, radius = eyeR * 0.30f, center = Offset(ec.x - eyeR * 0.16f, ec.y - eyeR * 0.26f))
            val lash = cache.detail.apply {
                reset()
                moveTo(ec.x - eyeR * 1.0f, ec.y - eyeR * 0.12f)
                quadraticTo(ec.x + eyeR * 0.06f, ec.y - eyeR * 1.14f, ec.x + eyeR * 0.96f, ec.y - eyeR * 0.08f)
            }
            drawPath(lash, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.45f * scale, cap = StrokeCap.Round))
        }

        // 5. Realistic pink profile nose leather + mouth (chewing / smiling / lip-lick tongue!)
        val noseCenter = Offset(center.x + rx * 1.14f, center.y + ry * 0.17f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.NoseLight, GingerTabbyPalette.NosePink, GingerTabbyPalette.NoseShadow),
                center = Offset(noseCenter.x - 0.5f * scale, noseCenter.y - 0.4f * scale),
                radius = 2.6f * scale
            ),
            topLeft = Offset(noseCenter.x - 2.1f * scale, noseCenter.y - 1.5f * scale),
            size = Size(3.6f * scale, 2.8f * scale)
        )

        if (isEatingChew) {
            // Subtle open-and-close chewing mouth right over the kibble
            val chewOpen = chewFactor * 2.2f * scale
            if (chewOpen > 0.6f * scale) {
                drawOval(
                    color = GingerTabbyPalette.TongueDeep.copy(alpha = 0.85f),
                    topLeft = Offset(center.x + rx * 0.72f, center.y + ry * 0.48f),
                    size = Size(4.2f * scale, chewOpen + 1.2f * scale)
                )
            }
            val mp = cache.detail.apply {
                reset()
                moveTo(center.x + rx * 1.05f, center.y + ry * 0.36f)
                quadraticTo(center.x + rx * 0.86f, center.y + ry * 0.58f + chewOpen * 0.5f, center.x + rx * 0.64f, center.y + ry * 0.48f)
            }
            drawPath(mp, color = GingerTabbyPalette.LashDark.copy(alpha = 0.82f), style = Stroke(width = 1.1f * scale, cap = StrokeCap.Round))
        } else {
            val mp = cache.detail.apply {
                reset()
                moveTo(center.x + rx * 1.06f, center.y + ry * 0.36f)
                quadraticTo(center.x + rx * 0.88f, center.y + ry * 0.56f, center.x + rx * 0.68f, center.y + ry * 0.46f)
            }
            drawPath(mp, color = GingerTabbyPalette.LashDark.copy(alpha = 0.82f), style = Stroke(width = 1.1f * scale, cap = StrokeCap.Round))

            // Cute pink tongue licking up toward nose during eating swallow pauses!
            if (catState.isLickingLips) {
                val sweep = sin(lickPhase * PI.toFloat())
                val tonguePath = cache.secondary.apply {
                    reset()
                    moveTo(center.x + rx * 0.86f, center.y + ry * 0.52f)
                    cubicTo(
                        center.x + rx * (1.16f + sweep * 0.14f), center.y + ry * (0.56f - sweep * 0.16f),
                        center.x + rx * (1.28f + sweep * 0.08f), center.y + ry * (0.28f - sweep * 0.16f),
                        center.x + rx * 1.08f, center.y + ry * (0.22f - sweep * 0.08f)
                    )
                    quadraticTo(center.x + rx * 0.94f, center.y + ry * 0.40f, center.x + rx * 0.86f, center.y + ry * 0.52f)
                    close()
                }
                drawPath(
                    path = tonguePath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFC1C7), GingerTabbyPalette.TonguePink, GingerTabbyPalette.TongueDeep),
                        center = Offset(center.x + rx * 1.12f, center.y + ry * 0.34f),
                        radius = 4.2f * scale
                    )
                )
            }
        }

        // 6. Fine luminous profile whiskers sweeping naturally backward from muzzle
        val wStroke = (0.75f * scale).coerceAtLeast(0.65f)
        for (k in -1..1) {
            val start = Offset(center.x + rx * 0.88f, center.y + ry * (0.30f + k * 0.13f))
            val end = Offset(center.x + rx * 0.24f, center.y + ry * (0.24f + k * 0.24f))
            val wp = cache.detail.apply {
                reset()
                moveTo(start.x, start.y)
                quadraticTo((start.x + end.x) * 0.5f, start.y - 0.8f * scale + k * 0.7f * scale, end.x, end.y)
            }
            drawPath(wp, color = GingerTabbyPalette.WhiskerLight.copy(alpha = 0.72f), style = Stroke(width = wStroke, cap = StrokeCap.Round))
        }
    }
}

// =================================================================================================
// VOLUMETRIC FUR HELPERS (Ears, Feathered Stripes, Tapered Limbs, Plush Paws, Wisps)
// =================================================================================================

private fun DrawScope.drawVolumetricEar(
    base: Offset,
    radius: Float,
    angleDeg: Float,
    isLeft: Boolean,
    isFar: Boolean = false,
    cache: CatPathCache
) {
    val scale = radius / 16.5f
    val earW = radius * 0.50f
    val earH = radius * 0.64f

    withTransform({
        rotate(degrees = angleDeg, pivot = base)
    }) {
        val outer = cache.earOuter.apply {
            reset()
            moveTo(base.x - earW * 0.62f, base.y + earH * 0.24f)
            cubicTo(
                base.x - earW * 0.52f, base.y - earH * 0.42f,
                base.x - earW * 0.16f, base.y - earH * 0.98f,
                base.x, base.y - earH * 0.94f
            )
            cubicTo(
                base.x + earW * 0.18f, base.y - earH * 0.96f,
                base.x + earW * 0.54f, base.y - earH * 0.40f,
                base.x + earW * 0.62f, base.y + earH * 0.24f
            )
            close()
        }
        drawPath(
            path = outer,
            brush = Brush.verticalGradient(
                colors = if (isFar) {
                    listOf(GingerTabbyPalette.FurMid, GingerTabbyPalette.FurShadow)
                } else {
                    listOf(GingerTabbyPalette.FurSunlit, GingerTabbyPalette.FurBase, GingerTabbyPalette.FurMid)
                },
                startY = base.y - earH,
                endY = base.y + earH * 0.25f
            )
        )

        // Dusty-rose plush inner ear cavity
        val inner = cache.earInner.apply {
            reset()
            moveTo(base.x - earW * 0.34f, base.y + earH * 0.10f)
            quadraticTo(base.x, base.y - earH * 0.72f, base.x + earW * 0.34f, base.y + earH * 0.10f)
            close()
        }
        drawPath(
            path = inner,
            brush = Brush.verticalGradient(
                colors = if (isFar) {
                    listOf(GingerTabbyPalette.InnerEarDeep, GingerTabbyPalette.FurShadow)
                } else {
                    listOf(GingerTabbyPalette.InnerEarLight, GingerTabbyPalette.InnerEarPink, GingerTabbyPalette.InnerEarDeep)
                },
                startY = base.y - earH * 0.65f,
                endY = base.y + earH * 0.12f
            )
        )

        // Wispy cream ear-furnishing fur tufts overlapping inner ear edge (key realism detail!)
        if (!isFar) {
            val dir = if (isLeft) 1f else -1f
            drawFurEdgeWisps(
                points = listOf(
                    Offset(base.x - dir * earW * 0.30f, base.y - earH * 0.04f) to Offset(base.x + dir * earW * 0.06f, base.y - earH * 0.14f),
                    Offset(base.x - dir * earW * 0.26f, base.y - earH * 0.22f) to Offset(base.x + dir * earW * 0.04f, base.y - earH * 0.30f)
                ),
                color = GingerTabbyPalette.CreamLight.copy(alpha = 0.85f),
                width = (1.05f * scale).coerceAtLeast(0.8f)
            )
        }
    }
}

/**
 * Paints a soft feathered tabby stripe using two concentric translucent passes so it blends
 * smoothly into the caramel fur rather than looking like a hard flat marker line.
 */
private fun DrawScope.drawFeatheredStripe(
    path: Path,
    width: Float,
    scale: Float
) {
    drawPath(
        path = path,
        color = GingerTabbyPalette.StripeFeather.copy(alpha = 0.34f),
        style = Stroke(width = width * 1.48f, cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        color = GingerTabbyPalette.StripeMain.copy(alpha = 0.68f),
        style = Stroke(width = width * 0.82f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawTaperedLimbPath(
    p0: Offset,
    ctrl: Offset,
    p1: Offset,
    startHalfW: Float,
    endHalfW: Float,
    topColor: Color,
    midColor: Color,
    shadowColor: Color,
    path: Path
) {
    // Approximate perpendicular normal for clean anatomical taper from shoulder to wrist
    val dx = p1.x - p0.x
    val dy = p1.y - p0.y
    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val midHalfW = (startHalfW + endHalfW) * 0.52f

    path.apply {
        reset()
        moveTo(p0.x + nx * startHalfW, p0.y + ny * startHalfW)
        quadraticTo(ctrl.x + nx * midHalfW, ctrl.y + ny * midHalfW, p1.x + nx * endHalfW, p1.y + ny * endHalfW)
        lineTo(p1.x - nx * endHalfW, p1.y - ny * endHalfW)
        quadraticTo(ctrl.x - nx * midHalfW, ctrl.y - ny * midHalfW, p0.x - nx * startHalfW, p0.y - ny * startHalfW)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(topColor, midColor, shadowColor),
            start = p0,
            end = p1
        )
    )
}

private fun DrawScope.drawSoftPlushPaw(
    center: Offset,
    rx: Float,
    ry: Float,
    scale: Float,
    isShaded: Boolean = false,
    showPinkPads: Boolean = false
) {
    val topCol = if (isShaded) GingerTabbyPalette.CreamWarm else GingerTabbyPalette.CreamSunlit
    val midCol = if (isShaded) GingerTabbyPalette.CreamShadow else GingerTabbyPalette.CreamLight
    val botCol = if (isShaded) GingerTabbyPalette.FurMid else GingerTabbyPalette.CreamShadow

    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(topCol, midCol, botCol),
            center = Offset(center.x - rx * 0.18f, center.y - ry * 0.25f),
            radius = rx * 1.25f
        ),
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    if (showPinkPads) {
        drawCircle(
            color = GingerTabbyPalette.InnerEarPink.copy(alpha = 0.88f),
            radius = rx * 0.36f,
            center = Offset(center.x + rx * 0.12f, center.y + ry * 0.12f)
        )
    } else {
        // Subtle fur-shaded toe clefts
        val toeStroke = (0.78f * scale).coerceAtLeast(0.65f)
        val toeColor = GingerTabbyPalette.FurShadow.copy(alpha = if (isShaded) 0.42f else 0.50f)
        drawLine(
            color = toeColor,
            start = Offset(center.x - rx * 0.30f, center.y - ry * 0.15f),
            end = Offset(center.x - rx * 0.34f, center.y + ry * 0.78f),
            strokeWidth = toeStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = toeColor,
            start = Offset(center.x + rx * 0.28f, center.y - ry * 0.15f),
            end = Offset(center.x + rx * 0.32f, center.y + ry * 0.78f),
            strokeWidth = toeStroke,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawFurEdgeWisps(
    points: List<Pair<Offset, Offset>>,
    color: Color,
    width: Float
) {
    for ((start, end) in points) {
        drawLine(
            color = color,
            start = start,
            end = end,
            strokeWidth = width,
            cap = StrokeCap.Round
        )
    }
}

private fun cubicPoint(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    val x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x
    val y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
    return Offset(x, y)
}

// =================================================================================================
// INTERACTIVE PROPS & AMBIENT BADGE GLYPHS (Swat Bubble, Hearts, Zzz, Sparkles, Mood Icons)
// =================================================================================================

private fun DrawScope.drawSneakyNotificationBubble(
    catX: Float,
    floorY: Float,
    stageW: Float,
    stageH: Float,
    scale: Float,
    catState: FocusCatState
) {
    val fromRight = catState.swatFromRight
    val p = catState.swatProgress.coerceIn(0f, 1f)
    val startEdgeX = if (fromRight) stageW + 18f * scale else -18f * scale
    val targetPeekX = if (fromRight) (catX + 42f * scale).coerceAtMost(stageW - 22f * scale) else (catX - 42f * scale).coerceAtLeast(22f * scale)
    val baseY = floorY - 34f * scale

    val (bx, by, alpha) = when (catState.swatPhase) {
        FocusCatSwatPhase.BUBBLE_PEEKING -> {
            val x = startEdgeX + (targetPeekX - startEdgeX) * p
            Triple(x, baseY, p.coerceIn(0.25f, 1f))
        }
        FocusCatSwatPhase.PAW_STRIKE -> {
            Triple(targetPeekX, baseY - sin(p * PI.toFloat()) * 4f * scale, 1f)
        }
        FocusCatSwatPhase.BUBBLE_FLYING_AWAY -> {
            val flyDir = if (fromRight) 1f else -1f
            val x = targetPeekX + flyDir * p * (stageW * 0.55f)
            val y = baseY - p * (stageH * 0.45f)
            Triple(x, y, (1f - p).coerceIn(0f, 1f))
        }
        else -> return
    }

    val r = 10.5f * scale
    drawCircle(color = Color(0xFFFF4655).copy(alpha = 0.25f * alpha), radius = r * 1.45f, center = Offset(bx, by))
    drawCircle(color = Color(0xFF1A1B24).copy(alpha = 0.94f * alpha), radius = r, center = Offset(bx, by))
    drawCircle(color = Color(0xFFFF4D5A).copy(alpha = 0.85f * alpha), radius = r, center = Offset(bx, by), style = Stroke(width = 1.4f * scale))
    // Tiny bell/exclamation mark inside sneaking notification bubble
    drawLine(
        color = Color.White.copy(alpha = 0.92f * alpha),
        start = Offset(bx, by - r * 0.42f),
        end = Offset(bx, by + r * 0.08f),
        strokeWidth = 1.7f * scale,
        cap = StrokeCap.Round
    )
    drawCircle(color = Color.White.copy(alpha = 0.92f * alpha), radius = 1.15f * scale, center = Offset(bx, by + r * 0.38f))
}

private fun DrawScope.drawHeartShape(
    center: Offset,
    sizePx: Float,
    color: Color,
    path: Path
) {
    val s = sizePx * 0.5f
    path.apply {
        reset()
        moveTo(center.x, center.y + s * 0.82f)
        cubicTo(center.x - s * 1.15f, center.y + s * 0.12f, center.x - s * 1.05f, center.y - s * 0.88f, center.x, center.y - s * 0.30f)
        cubicTo(center.x + s * 1.05f, center.y - s * 0.88f, center.x + s * 1.15f, center.y + s * 0.12f, center.x, center.y + s * 0.82f)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawTinySleepZ(
    center: Offset,
    sizePx: Float,
    color: Color,
    path: Path
) {
    val h = sizePx * 0.5f
    path.apply {
        reset()
        moveTo(center.x - h, center.y - h)
        lineTo(center.x + h, center.y - h)
        lineTo(center.x - h, center.y + h)
        lineTo(center.x + h, center.y + h)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = (sizePx * 0.24f).coerceAtLeast(1.1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
    path: Path
) {
    val inner = radius * 0.30f
    path.apply {
        reset()
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.5f, center.y - inner * 0.5f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.5f, center.y + inner * 0.5f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.5f, center.y + inner * 0.5f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.5f, center.y - inner * 0.5f, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawSweatDrop(
    center: Offset,
    sizePx: Float,
    path: Path
) {
    val r = sizePx * 0.45f
    path.apply {
        reset()
        moveTo(center.x, center.y - r * 1.45f)
        cubicTo(center.x + r * 0.95f, center.y - r * 0.1f, center.x + r * 1.0f, center.y + r * 1.0f, center.x, center.y + r * 1.0f)
        cubicTo(center.x - r * 1.0f, center.y + r * 1.0f, center.x - r * 0.95f, center.y - r * 0.1f, center.x, center.y - r * 1.45f)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(GingerTabbyPalette.SweatHighlight, GingerTabbyPalette.SweatBlue),
            startY = center.y - r * 1.4f,
            endY = center.y + r
        )
    )
}

private fun DrawScope.drawExclamationPop(
    center: Offset,
    scale: Float
) {
    drawLine(
        color = GingerTabbyPalette.AlertCoral,
        start = Offset(center.x, center.y - 6.2f * scale),
        end = Offset(center.x, center.y + 0.6f * scale),
        strokeWidth = 2.2f * scale,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = GingerTabbyPalette.AlertCoral,
        radius = 1.4f * scale,
        center = Offset(center.x, center.y + 3.8f * scale)
    )
}

private fun DrawScope.drawAngryVeinMark(
    center: Offset,
    radius: Float,
    color: Color
) {
    val sw = (radius * 0.34f).coerceAtLeast(1.1f)
    val d = radius * 0.55f
    val s = radius * 0.25f
    for ((sx, sy) in listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f)) {
        drawLine(color, Offset(center.x + sx * d, center.y + sy * s), Offset(center.x + sx * s, center.y + sy * s), sw, StrokeCap.Round)
        drawLine(color, Offset(center.x + sx * s, center.y + sy * s), Offset(center.x + sx * s, center.y + sy * d), sw, StrokeCap.Round)
    }
}

private fun DrawScope.drawSmoothMoodGlyph(
    mood: FocusCatMood,
    isSleeping: Boolean,
    center: Offset,
    sizePx: Float,
    color: Color,
    path: Path
) {
    when {
        isSleeping -> drawTinySleepZ(center, sizePx * 0.82f, color, path)
        mood == FocusCatMood.PURRING -> drawHeartShape(center, sizePx * 0.96f, color, path)
        mood == FocusCatMood.CELEBRATING || mood == FocusCatMood.PROUD -> drawFourPointStar(center, sizePx * 0.56f, color, path)
        mood == FocusCatMood.PLAYFUL -> {
            drawCircle(color = color, radius = sizePx * 0.32f, center = center)
            drawCircle(color = color.copy(alpha = 0.42f), radius = sizePx * 0.50f, center = center, style = Stroke(width = 1.2f))
        }
        else -> {
            // Tiny dainty cat paw glyph for calm/alert focus
            val pr = sizePx * 0.22f
            drawCircle(color = color, radius = pr, center = Offset(center.x, center.y + pr * 0.55f))
            drawCircle(color = color, radius = pr * 0.52f, center = Offset(center.x - pr * 1.1f, center.y - pr * 0.55f))
            drawCircle(color = color, radius = pr * 0.56f, center = Offset(center.x, center.y - pr * 1.05f))
            drawCircle(color = color, radius = pr * 0.52f, center = Offset(center.x + pr * 1.1f, center.y - pr * 0.55f))
        }
    }
}

private fun DrawScope.drawDotMatrixMoodGlyph(
    mood: FocusCatMood,
    isSleeping: Boolean,
    center: Offset,
    sizePx: Float,
    color: Color
) {
    val grid: Array<String> = when {
        isSleeping -> arrayOf(
            "11111",
            "00010",
            "00100",
            "01000",
            "11111"
        )
        mood == FocusCatMood.PURRING -> arrayOf(
            "01010",
            "11111",
            "11111",
            "01110",
            "00100"
        )
        mood == FocusCatMood.CELEBRATING || mood == FocusCatMood.PROUD -> arrayOf(
            "00100",
            "01110",
            "11111",
            "01110",
            "00100"
        )
        else -> arrayOf(
            "10101",
            "00000",
            "01110",
            "11111",
            "01110"
        )
    }
    val cell = sizePx / 5f
    val dotR = (cell * 0.36f).coerceIn(0.85f, 1.8f)
    val startX = center.x - sizePx * 0.5f + cell * 0.5f
    val startY = center.y - sizePx * 0.5f + cell * 0.5f
    for (r in grid.indices) {
        val row = grid[r]
        for (c in row.indices) {
            if (row[c] == '1') {
                drawCircle(
                    color = color,
                    radius = dotR,
                    center = Offset(startX + c * cell, startY + r * cell)
                )
            }
        }
    }
}
