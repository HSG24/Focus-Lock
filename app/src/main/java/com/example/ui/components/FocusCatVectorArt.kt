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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CatFurSkin
import com.example.data.FocusCatCustomizationRepository
import com.example.service.FocusCatEngine
import com.example.ui.theme.LocalAnimationsEnabled
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.unit.sp
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.service.CatTouchZone
import com.example.service.FocusCatExpression
import com.example.service.FocusCatMood
import com.example.service.FocusCatPose
import com.example.service.FocusCatProp
import com.example.service.FocusCatState
import com.example.service.FocusCatSwatPhase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Plush, velvety painterly 3D warm caramel-ginger tabby palette with distinct hair-by-hair fur tones:
 * dark umber undercoat hairs, honey-caramel mid coat, sunlit golden guard hairs, softly feathered
 * cocoa-taupe mackerel stripes, creamy ivory muzzle/chest ruff/mittens, dusty rose inner ears & nose,
 * and glossy hazel-amber eyes with radial iris fibers.
 */
private enum class CatCoatPreset(
    val isTuxedoMask: Boolean,
    val furSunlit: Color,
    val furHighlight: Color,
    val furBase: Color,
    val furMid: Color,
    val furShadow: Color,
    val furDeep: Color,
    val furEdgeSoft: Color,
    val stripeFeather: Color,
    val stripeMain: Color,
    val stripeDeep: Color,
    val creamSunlit: Color,
    val creamLight: Color,
    val creamWarm: Color,
    val creamShadow: Color,
    val innerEarLight: Color,
    val innerEarPink: Color,
    val innerEarDeep: Color,
    val cheekBlush: Color,
    val eyeAmberDeep: Color,
    val eyeAmberMid: Color,
    val eyeAmberBright: Color,
    val eyeIrisGold: Color,
    val lashDark: Color
) {
    GINGER_TABBY(
        isTuxedoMask = false,
        furSunlit = Color(0xFFF9DFBE),
        furHighlight = Color(0xFFEFBF88),
        furBase = Color(0xFFDF9B60),
        furMid = Color(0xFFC57D43),
        furShadow = Color(0xFF9F5B2D),
        furDeep = Color(0xFF723E1D),
        furEdgeSoft = Color(0xFF542C14),
        stripeFeather = Color(0xFF9A6F52),
        stripeMain = Color(0xFF754D37),
        stripeDeep = Color(0xFF563423),
        creamSunlit = Color(0xFFFFFDF8),
        creamLight = Color(0xFFFAF0E1),
        creamWarm = Color(0xFFEDD5B6),
        creamShadow = Color(0xFFD0B08B),
        innerEarLight = Color(0xFFF5BDB8),
        innerEarPink = Color(0xFFE49B96),
        innerEarDeep = Color(0xFFC0716F),
        cheekBlush = Color(0xFFEA8D86),
        eyeAmberDeep = Color(0xFF9E5818),
        eyeAmberMid = Color(0xFFDE9538),
        eyeAmberBright = Color(0xFFFBD47C),
        eyeIrisGold = Color(0xFFFFEBA0),
        lashDark = Color(0xFF391F11)
    ),
    STRAWBERRY_CREAM(
        isTuxedoMask = false,
        furSunlit = Color(0xFFFFDFE5),
        furHighlight = Color(0xFFFAC8D2),
        furBase = Color(0xFFF3B5C1),
        furMid = Color(0xFFE598A8),
        furShadow = Color(0xFFC97587),
        furDeep = Color(0xFF914A5A),
        furEdgeSoft = Color(0xFF5A2E38),
        stripeFeather = Color(0xFFE28A9E),
        stripeMain = Color(0xFFD97288),
        stripeDeep = Color(0xFFB05067),
        creamSunlit = Color(0xFFFFFFFF),
        creamLight = Color(0xFFFFF8F2),
        creamWarm = Color(0xFFFAEAE0),
        creamShadow = Color(0xFFE4CCC0),
        innerEarLight = Color(0xFFFFCCD5),
        innerEarPink = Color(0xFFF09EB0),
        innerEarDeep = Color(0xFFCA7287),
        cheekBlush = Color(0xFFF48BA0),
        eyeAmberDeep = Color(0xFF9A5C2C),
        eyeAmberMid = Color(0xFFD89248),
        eyeAmberBright = Color(0xFFFBD088),
        eyeIrisGold = Color(0xFFFFEAB5),
        lashDark = Color(0xFF5A2E38)
    ),
    MATCHA_MOCHI(
        isTuxedoMask = false,
        furSunlit = Color(0xFFDAEBD1),
        furHighlight = Color(0xFFC5DCB9),
        furBase = Color(0xFFAECBA2),
        furMid = Color(0xFF90B284),
        furShadow = Color(0xFF6D9162),
        furDeep = Color(0xFF476342),
        furEdgeSoft = Color(0xFF2D422B),
        stripeFeather = Color(0xFF82A87A),
        stripeMain = Color(0xFF6B9463),
        stripeDeep = Color(0xFF4B6F46),
        creamSunlit = Color(0xFFFFFEF9),
        creamLight = Color(0xFFFAF6EB),
        creamWarm = Color(0xFFEDE6D4),
        creamShadow = Color(0xFFD1C9B2),
        innerEarLight = Color(0xFFFCD9C8),
        innerEarPink = Color(0xFFF2B69E),
        innerEarDeep = Color(0xFFCC8B74),
        cheekBlush = Color(0xFFF4A894),
        eyeAmberDeep = Color(0xFF8C621E),
        eyeAmberMid = Color(0xFFCFA042),
        eyeAmberBright = Color(0xFFF7D57E),
        eyeIrisGold = Color(0xFFFFEEB0),
        lashDark = Color(0xFF2D422B)
    ),
    LILAC_MIST(
        isTuxedoMask = false,
        furSunlit = Color(0xFFE7DFFA),
        furHighlight = Color(0xFFD7CAF0),
        furBase = Color(0xFFC5B4E3),
        furMid = Color(0xFFA993CE),
        furShadow = Color(0xFF8A72B5),
        furDeep = Color(0xFF5A4780),
        furEdgeSoft = Color(0xFF3A2C54),
        stripeFeather = Color(0xFFA48CCB),
        stripeMain = Color(0xFF8C72B8),
        stripeDeep = Color(0xFF674F90),
        creamSunlit = Color(0xFFFFFFFF),
        creamLight = Color(0xFFF8F5FF),
        creamWarm = Color(0xFFECE6FA),
        creamShadow = Color(0xFFD2C8E8),
        innerEarLight = Color(0xFFFCD0E0),
        innerEarPink = Color(0xFFF0A9C4),
        innerEarDeep = Color(0xFFC97F9C),
        cheekBlush = Color(0xFFF4A2C2),
        eyeAmberDeep = Color(0xFF5D76A8),
        eyeAmberMid = Color(0xFFA8B8D8),
        eyeAmberBright = Color(0xFFF7DC94),
        eyeIrisGold = Color(0xFFFFF0C2),
        lashDark = Color(0xFF3A2C54)
    ),
    SNOW_CLOUD(
        isTuxedoMask = false,
        furSunlit = Color(0xFFFFFFFF),
        furHighlight = Color(0xFFF6F9FD),
        furBase = Color(0xFFEAEFF6),
        furMid = Color(0xFFD8E0EB),
        furShadow = Color(0xFFBEC9D9),
        furDeep = Color(0xFF8997AD),
        furEdgeSoft = Color(0xFF5B6980),
        stripeFeather = Color(0xFFC8D2E2),
        stripeMain = Color(0xFFA7B5CA),
        stripeDeep = Color(0xFF7D8DA6),
        creamSunlit = Color(0xFFFFFFFF),
        creamLight = Color(0xFFFCFDFF),
        creamWarm = Color(0xFFF1F5FB),
        creamShadow = Color(0xFFD5DFED),
        innerEarLight = Color(0xFFFAC7CF),
        innerEarPink = Color(0xFFF0A2AF),
        innerEarDeep = Color(0xFFC97887),
        cheekBlush = Color(0xFFF6A0AF),
        eyeAmberDeep = Color(0xFF7B4C2B),
        eyeAmberMid = Color(0xFFC27F48),
        eyeAmberBright = Color(0xFFEAB977),
        eyeIrisGold = Color(0xFFFFDFAA),
        lashDark = Color(0xFF2D221E)
    );

    companion object {
        fun forSkin(skin: CatFurSkin): CatCoatPreset = when (skin) {
            CatFurSkin.GINGER_TABBY -> GINGER_TABBY
            CatFurSkin.STRAWBERRY_CREAM -> STRAWBERRY_CREAM
            CatFurSkin.MATCHA_MOCHI -> MATCHA_MOCHI
            CatFurSkin.LILAC_MIST -> LILAC_MIST
            CatFurSkin.SNOW_CLOUD -> SNOW_CLOUD
        }
    }
}

private object GingerTabbyPalette {
    @Volatile
    var activeCoat: CatCoatPreset = CatCoatPreset.GINGER_TABBY

    val FurSunlit: Color get() = activeCoat.furSunlit
    val FurHighlight: Color get() = activeCoat.furHighlight
    val FurBase: Color get() = activeCoat.furBase
    val FurMid: Color get() = activeCoat.furMid
    val FurShadow: Color get() = activeCoat.furShadow
    val FurDeep: Color get() = activeCoat.furDeep
    val FurEdgeSoft: Color get() = activeCoat.furEdgeSoft

    val StripeFeather: Color get() = activeCoat.stripeFeather
    val StripeMain: Color get() = activeCoat.stripeMain
    val StripeDeep: Color get() = activeCoat.stripeDeep

    val CreamSunlit: Color get() = activeCoat.creamSunlit
    val CreamLight: Color get() = activeCoat.creamLight
    val CreamWarm: Color get() = activeCoat.creamWarm
    val CreamShadow: Color get() = activeCoat.creamShadow

    val InnerEarLight: Color get() = activeCoat.innerEarLight
    val InnerEarPink: Color get() = activeCoat.innerEarPink
    val InnerEarDeep: Color get() = activeCoat.innerEarDeep
    val CheekBlush: Color get() = activeCoat.cheekBlush
    val NoseLight = Color(0xFFFFC8C9)
    val NosePink = Color(0xFFE07B80)
    val NoseShadow = Color(0xFFA24D52)
    val TonguePink = Color(0xFFF696A0)
    val TongueDeep = Color(0xFFD16472)
    val MouthInterior = Color(0xFF6B2832)

    val EyeDark = Color(0xFF1A0F08)
    val EyeAmberDeep: Color get() = activeCoat.eyeAmberDeep
    val EyeAmberMid: Color get() = activeCoat.eyeAmberMid
    val EyeAmberBright: Color get() = activeCoat.eyeAmberBright
    val EyeIrisGold: Color get() = activeCoat.eyeIrisGold
    val LashDark: Color get() = activeCoat.lashDark
    val WhiskerLight = Color(0xFFFFF8EF)
    val WhiskerShadow = Color(0xFF7D553C)

    val HeartCoral = Color(0xFFFF6E8D)
    val StarGold = Color(0xFFFFD86B)
    val SweatBlue = Color(0xFF8BD3FF)
    val SweatHighlight = Color(0xFFE6F6FF)
    val AlertCoral = Color(0xFFFF6258)

    // Yarn ball & Firefly toy colors
    val YarnHighlight = Color(0xFFFF8BA7)
    val YarnBase = Color(0xFFE95679)
    val YarnShadow = Color(0xFFB03052)
    val YarnDeep = Color(0xFF7A1C37)
    val FireflyCore = Color(0xFFFFF8B8)
    val FireflyGlow = Color(0xFFFFD24D)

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
 * Deterministic precomputed single-hair strand for crisp hair-by-hair fur realism with zero GC churn.
 * Coordinates are in local normalized units (multiplied by `scale` at draw time).
 */
private data class FurHairStrand(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val tone: Int, // 0=deep undercoat, 1=mid caramel, 2=sunlit guard hair, 3=cream hair, 4=stripe dark hair
    val widthFactor: Float,
    val alpha: Float
)

/**
 * Precomputed procedural fur-coat strand tables per anatomical region so every pose renders
 * hundreds of visibly distinct individual hairs at 60fps with zero runtime allocations.
 */
private object CatFurMaps {
    private fun buildFurField(
        seed: Int,
        count: Int,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        baseAngleRad: Float,
        angleSpread: Float,
        radialFlow: Boolean,
        minLen: Float,
        maxLen: Float,
        isCreamRegion: Boolean = false
    ): Array<FurHairStrand> {
        var s = seed.toLong() and 0x7FFFFFFFL
        fun nextFloat(): Float {
            s = (s * 1664525L + 1013904223L) and 0xFFFFFFFFL
            return ((s ushr 8) and 0xFFFFFFL).toFloat() / 0x1000000L.toFloat()
        }

        return Array(count) { i ->
            val u = nextFloat() * 2f - 1f
            val v = nextFloat() * 2f - 1f
            // Elliptical rejection-like mapping with golden distribution
            val ang = nextFloat() * TWO_PI
            val radFrac = kotlin.math.sqrt(nextFloat()) * 0.94f
            val px = cx + cos(ang) * rx * radFrac
            val py = cy + sin(ang) * ry * radFrac

            val flowAngle = if (radialFlow) {
                kotlin.math.atan2((py - cy).toDouble(), (px - cx).toDouble()).toFloat() + (u * 0.24f)
            } else {
                baseAngleRad + v * angleSpread
            }
            val len = minLen + nextFloat() * (maxLen - minLen)
            val toneRoll = nextFloat()
            val tone = if (isCreamRegion) {
                when {
                    toneRoll < 0.25f -> 1
                    toneRoll < 0.55f -> 2
                    else -> 3
                }
            } else {
                when {
                    toneRoll < 0.26f -> 0
                    toneRoll < 0.62f -> 1
                    toneRoll < 0.92f -> 2
                    else -> 4
                }
            }
            val wf = 0.42f + nextFloat() * 0.44f
            val alpha = 0.34f + nextFloat() * 0.36f
            FurHairStrand(
                x1 = px,
                y1 = py,
                x2 = px + cos(flowAngle) * len,
                y2 = py + sin(flowAngle) * len,
                tone = tone,
                widthFactor = wf,
                alpha = alpha
            )
        }
    }

    // Front-facing head hairs (normalized to radius = 16.5f): radiates naturally from nose bridge!
    val FRONT_HEAD_CROWN = buildFurField(
        seed = 101, count = 135, cx = 0f, cy = -3.8f, rx = 16.2f, ry = 10.6f,
        baseAngleRad = -PI.toFloat() * 0.5f, angleSpread = 0.55f, radialFlow = true,
        minLen = 1.6f, maxLen = 3.3f
    )
    val FRONT_HEAD_CHEEKS = buildFurField(
        seed = 202, count = 110, cx = 0f, cy = 4.5f, rx = 17.5f, ry = 8.4f,
        baseAngleRad = 0f, angleSpread = 0.42f, radialFlow = true,
        minLen = 1.7f, maxLen = 3.4f, isCreamRegion = true
    )
    // 3/4 Side-profile round head hairs (normalized to radius = 15.2f)
    val PROFILE_HEAD_HAIRS = buildFurField(
        seed = 303, count = 145, cx = -1.2f, cy = -1.5f, rx = 15.2f, ry = 13.0f,
        baseAngleRad = PI.toFloat(), angleSpread = 0.48f, radialFlow = false,
        minLen = 1.6f, maxLen = 3.2f
    )
    // Sitting body & haunches fur strands (reduced density & symmetrically centered for sitting pose)
    val SITTING_BODY_HAIRS = buildFurField(
        seed = 404, count = 88, cx = 0f, cy = -15.0f, rx = 18.0f, ry = 14.0f,
        baseAngleRad = PI.toFloat() * 0.5f, angleSpread = 0.28f, radialFlow = false,
        minLen = 1.7f, maxLen = 3.2f
    )
    val SITTING_CHEST_HAIRS = buildFurField(
        seed = 505, count = 32, cx = 0f, cy = -23.0f, rx = 8.2f, ry = 7.5f,
        baseAngleRad = PI.toFloat() * 0.5f, angleSpread = 0.22f, radialFlow = false,
        minLen = 1.7f, maxLen = 3.0f, isCreamRegion = true
    )
    val SITTING_FORELEG_HAIRS = buildFurField(
        seed = 454, count = 16, cx = 0f, cy = 0f, rx = 2.8f, ry = 9.0f,
        baseAngleRad = PI.toFloat() * 0.5f, angleSpread = 0.18f, radialFlow = false,
        minLen = 1.5f, maxLen = 2.6f
    )
    // Curled loaf / sleeping dome fur strands
    val CURLED_BODY_HAIRS = buildFurField(
        seed = 606, count = 185, cx = -2.0f, cy = -13.5f, rx = 25.0f, ry = 13.0f,
        baseAngleRad = PI.toFloat() * 0.84f, angleSpread = 0.30f, radialFlow = false,
        minLen = 2.0f, maxLen = 4.1f
    )
    // Quadruped walking/running torso fur strands (relative to torsoY = 0)
    val QUADRUPED_TORSO_HAIRS = buildFurField(
        seed = 707, count = 175, cx = -0.5f, cy = 0f, rx = 19.5f, ry = 9.5f,
        baseAngleRad = PI.toFloat() * 0.94f, angleSpread = 0.26f, radialFlow = false,
        minLen = 1.9f, maxLen = 3.8f
    )
    // Stretch pose torso fur strands
    val STRETCH_BODY_HAIRS = buildFurField(
        seed = 808, count = 155, cx = -4.0f, cy = -19.0f, rx = 19.0f, ry = 11.5f,
        baseAngleRad = PI.toFloat() * 0.72f, angleSpread = 0.34f, radialFlow = false,
        minLen = 2.0f, maxLen = 3.9f
    )
    // Eating pose hunched body fur strands
    val EATING_BODY_HAIRS = buildFurField(
        seed = 909, count = 160, cx = -4.0f, cy = -14.5f, rx = 20.5f, ry = 12.0f,
        baseAngleRad = PI.toFloat() * 0.85f, angleSpread = 0.30f, radialFlow = false,
        minLen = 2.0f, maxLen = 3.8f
    )
}

private fun furToneColor(tone: Int): Color = when (tone) {
    0 -> GingerTabbyPalette.FurDeep
    1 -> GingerTabbyPalette.FurMid
    2 -> GingerTabbyPalette.FurSunlit
    3 -> GingerTabbyPalette.CreamSunlit
    else -> GingerTabbyPalette.StripeMain
}

private fun DrawScope.drawDistinctFurStrands(
    strands: Array<FurHairStrand>,
    originX: Float,
    originY: Float,
    scale: Float,
    alphaScale: Float = 1f
) {
    for (i in strands.indices) {
        val h = strands[i]
        drawLine(
            color = furToneColor(h.tone).copy(alpha = (h.alpha * alphaScale).coerceIn(0f, 1f)),
            start = Offset(originX + h.x1 * scale, originY + h.y1 * scale),
            end = Offset(originX + h.x2 * scale, originY + h.y2 * scale),
            strokeWidth = (h.widthFactor * scale).coerceAtLeast(0.45f),
            cap = StrokeCap.Round
        )
    }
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
 * - Left wing of Small Focus Lock Cat Island (active, expressive, living cat face!)
 * - Left wing of Quick Return (Essential App Mode) island with watchful suspicious gaze
 */
@Composable
fun GingerTabbyFaceCanvas(
    catState: FocusCatState,
    modifier: Modifier = Modifier,
    isSuspiciousMode: Boolean = false,
    skinOverride: CatFurSkin? = null
) {
    val context = LocalContext.current
    val customization by FocusCatCustomizationRepository.observe(context).collectAsStateWithLifecycle()
    val coat = CatCoatPreset.forSkin(skinOverride ?: customization.equippedSkin)
    val cache = remember { CatPathCache() }
    val animationsEnabled = LocalAnimationsEnabled.current
    val masterCycle = if (animationsEnabled) {
        val infinite = rememberInfiniteTransition(label = "cat_face_anim")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 12_000, easing = LinearEasing)),
            label = "face_master"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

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
        val exprPhase = ((cycle * 6f) % 1f + 1f) % 1f
        val breathBob = sin(cycle * TWO_PI * 3f) * size.minDimension * 0.014f

        val minDim = size.minDimension
        val cx = size.width * 0.5f
        val cy = size.height * 0.56f + breathBob
        val headRadius = minDim * 0.36f
        GingerTabbyPalette.activeCoat = coat

        drawVolumetricFrontHead(
            center = Offset(cx, cy),
            radius = headRadius,
            catState = catState,
            isSuspiciousMode = isSuspiciousMode,
            isMiniIcon = true,
            lickPhase = exprPhase,
            exprPhase = exprPhase,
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
        } else if (!isSuspiciousMode && catState.isPurring) {
            val heartPulse = (sin(sleepFloat * 1.5f) * 0.5f + 0.5f)
            drawHeartShape(
                center = Offset(cx + headRadius * 0.88f, cy - headRadius * (0.64f + heartPulse * 0.22f)),
                sizePx = headRadius * 0.26f,
                color = GingerTabbyPalette.HeartCoral.copy(alpha = 0.90f - heartPulse * 0.35f),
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
 * Static, non-animated cat face portrait rendered with the exact volumetric head art
 * for companion fur skin selector cards.
 */
@Composable
fun CatSkinStaticFaceBadge(
    skin: CatFurSkin,
    modifier: Modifier = Modifier
) {
    val coat = remember(skin) { CatCoatPreset.forSkin(skin) }
    val cache = remember { CatPathCache() }
    val staticState = remember {
        FocusCatState(
            mood = FocusCatMood.CALM,
            pose = FocusCatPose.SITTING,
            expression = FocusCatExpression.NEUTRAL,
            pupilDilation = 0.62f,
            blinkAmount = 0f,
            earTwitch = 0f,
            lookX = 0f,
            lookY = 0f
        )
    }

    Canvas(
        modifier = modifier.semantics { contentDescription = "${skin.title} cat face preview" }
    ) {
        val minDim = size.minDimension
        val cx = size.width * 0.5f
        val cy = size.height * 0.57f
        val headRadius = minDim * 0.365f
        GingerTabbyPalette.activeCoat = coat

        drawVolumetricFrontHead(
            center = Offset(cx, cy),
            radius = headRadius,
            catState = staticState,
            isSuspiciousMode = false,
            isMiniIcon = true,
            lickPhase = 0f,
            exprPhase = 0f,
            cache = cache
        )
    }
}

/**
 * Right wing of the Small Focus Lock Cat Island:
 * Crisp, unmistakable animated cat-activity icon (paw print / heart / yarn / bowl / moon)
 * paired with a clear 1-word status indicator (NO timer, NO ambiguous equalizer bars).
 */
@Composable
fun CatMoodAndPurrWaveBadge(
    catState: FocusCatState,
    isDotTheme: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val cache = remember { CatPathCache() }
    val animationsEnabled = LocalAnimationsEnabled.current
    val animClock = if (animationsEnabled) {
        val infinite = rememberInfiniteTransition(label = "cat_activity_wing")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 8_000, easing = LinearEasing)),
            label = "wing_clock"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val activityColor = when {
        catState.swatPhase != FocusCatSwatPhase.NONE || catState.isTailIrritated || catState.isBellyGuarded -> Color(0xFFFF645C)
        catState.isPurring -> GingerTabbyPalette.HeartCoral
        catState.bubblesActive -> Color(0xFF8BE2FF)
        catState.pose == FocusCatPose.STUDYING_DESK || catState.activeProp == FocusCatProp.DESK_NOTEBOOK -> GingerTabbyPalette.StarGold
        catState.pose == FocusCatPose.COZY_SIP || catState.activeProp == FocusCatProp.WARM_MUG -> Color(0xFFFFB8C6)
        catState.pose == FocusCatPose.COMPUTER_KEYBOARD || catState.activeProp == FocusCatProp.COMPUTER_SETUP -> Color(0xFF7BE8C6)
        catState.pose == FocusCatPose.EATING || catState.pose == FocusCatPose.RUNNING_TO_FOOD -> Color(0xFFFFBA6B)
        catState.mood == FocusCatMood.CELEBRATING || catState.mood == FocusCatMood.PROUD -> GingerTabbyPalette.StarGold
        catState.isSleeping -> Color(0xFF9AC5FF)
        catState.pose == FocusCatPose.WATCHING_MOTH || catState.mothActive || catState.expression == FocusCatExpression.CHIRP -> Color(0xFFFFE078)
        else -> accentColor
    }

    val tagText = catState.smallActivityTag

    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .testTag("focus_cat_mood_purr_wave")
            .semantics { contentDescription = "Focus Cat status: $tagText" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End
    ) {
        Canvas(
            modifier = Modifier
                .weight(0.38f, fill = false)
                .fillMaxSize(0.76f)
        ) {
            val h = size.height
            val w = size.width
            val s = minOf(w, h)
            val center = Offset(w * 0.5f, h * 0.5f)
            val pulse = 0.90f + 0.12f * sin(animClock.value * TWO_PI * 4f)

            when {
                catState.isPurring -> {
                    drawHeartShape(
                        center = center,
                        sizePx = s * 0.72f * pulse,
                        color = activityColor,
                        path = cache.detail
                    )
                }
                catState.isSleeping -> {
                    drawTinySleepZ(
                        center = center,
                        sizePx = s * 0.62f * pulse,
                        color = activityColor,
                        path = cache.detail
                    )
                }
                catState.bubblesActive -> {
                    drawCircle(
                        color = activityColor,
                        radius = s * 0.34f * pulse,
                        center = center,
                        style = Stroke(width = 1.4f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = s * 0.10f,
                        center = Offset(center.x - s * 0.10f, center.y - s * 0.10f)
                    )
                }
                catState.pose == FocusCatPose.EATING || catState.pose == FocusCatPose.RUNNING_TO_FOOD -> {
                    // Mini kibble bowl glyph
                    val bw = s * 0.78f
                    val bh = s * 0.42f
                    val p = cache.detail.apply {
                        reset()
                        moveTo(center.x - bw * 0.38f, center.y - bh * 0.1f)
                        lineTo(center.x + bw * 0.38f, center.y - bh * 0.1f)
                        lineTo(center.x + bw * 0.50f, center.y + bh * 0.55f)
                        lineTo(center.x - bw * 0.50f, center.y + bh * 0.55f)
                        close()
                    }
                    drawPath(p, color = activityColor)
                    drawCircle(color = GingerTabbyPalette.FurSunlit, radius = s * 0.09f, center = Offset(center.x - s * 0.10f, center.y - bh * 0.25f))
                    drawCircle(color = GingerTabbyPalette.FurSunlit, radius = s * 0.09f, center = Offset(center.x + s * 0.10f, center.y - bh * 0.25f))
                }
                else -> {
                    // Cute 4-toe-bean cat paw print with gentle breathing pulse!
                    val pr = s * 0.20f * pulse
                    drawOval(
                        color = activityColor,
                        topLeft = Offset(center.x - pr * 1.15f, center.y - pr * 0.1f),
                        size = Size(pr * 2.3f, pr * 1.75f)
                    )
                    val beanColor = activityColor.copy(alpha = 0.94f)
                    drawCircle(color = beanColor, radius = pr * 0.52f, center = Offset(center.x - pr * 1.35f, center.y - pr * 0.55f))
                    drawCircle(color = beanColor, radius = pr * 0.56f, center = Offset(center.x - pr * 0.48f, center.y - pr * 1.25f))
                    drawCircle(color = beanColor, radius = pr * 0.56f, center = Offset(center.x + pr * 0.48f, center.y - pr * 1.25f))
                    drawCircle(color = beanColor, radius = pr * 0.52f, center = Offset(center.x + pr * 1.35f, center.y - pr * 0.55f))
                }
            }
        }
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(0.06f, fill = false))
        androidx.compose.material3.Text(
            text = tagText,
            fontFamily = if (isDotTheme) com.example.ui.theme.DotGothic16 else com.example.ui.theme.JetBrainsMono,
            fontSize = if (isDotTheme) 9.5.sp else 9.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            letterSpacing = if (isDotTheme) 0.4.sp else 0.5.sp,
            color = activityColor,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Clip
        )
    }
}

/**
 * Interactive Full-Body Soft-Fur Volumetric Ginger Tabby Habitat Stage for:
 * - Expanded Focus Lock Cat Island (hair-by-hair fur realism, anatomical 4-beat walking gait,
 *   plush curled sleeping & loafing, grooming paw-wash, biscuit kneading, box peek, studying at desk,
 *   computer + keyboard sarcastic typing, button-triggered butterfly perch, accurate soap bubble tap & pop,
 *   body-part touch physics, ceramic food bowl + eating, notification swatting)
 * - Expanded Essential App Return Card (watchful cat keeping an eye on you)
 * - Compact Symmetrical Cat-Only Unlock Quiz Judge Island
 */
@Composable
fun GingerTabbyFullBodyStage(
    catState: FocusCatState,
    isQuizJudgeMode: Boolean = false,
    isEssentialReturnMode: Boolean = false,
    skinOverride: CatFurSkin? = null,
    onPet: (Float) -> Unit = {},
    onTouchZone: ((CatTouchZone, Float, Boolean) -> Unit)? = null,
    onReleaseTouch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customization by FocusCatCustomizationRepository.observe(context).collectAsStateWithLifecycle()
    val coat = CatCoatPreset.forSkin(skinOverride ?: customization.equippedSkin)
    val cache = remember { CatPathCache() }
    val latestCatState = androidx.compose.runtime.rememberUpdatedState(catState)

    // ONE unified battery-friendly 36-second animation clock read ONLY inside Canvas DrawScope!
    val animationsEnabled = LocalAnimationsEnabled.current
    val masterClock = if (animationsEnabled) {
        val infinite = rememberInfiniteTransition(label = "cat_full_body_clock")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 36_000, easing = LinearEasing)),
            label = "master_clock"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val heartProgress = remember { Animatable(1f) }
    LaunchedEffect(catState.heartBurstSeq) {
        if (catState.heartBurstSeq > 0L) {
            heartProgress.snapTo(0f)
            heartProgress.animateTo(1f, animationSpec = tween(1150, easing = FastOutSlowInEasing))
        }
    }

    val brushProgress = remember { Animatable(1f) }
    LaunchedEffect(catState.brushBurstSeq) {
        if (catState.brushBurstSeq > 0L) {
            brushProgress.snapTo(0f)
            brushProgress.animateTo(1f, animationSpec = tween(1400, easing = FastOutSlowInEasing))
        }
    }

    val interactiveModifier = if (isQuizJudgeMode || isEssentialReturnMode) {
        modifier
            .testTag(if (isQuizJudgeMode) "focus_cat_quiz_judge_stage" else "focus_cat_essential_stage")
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { pos ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val zone = detectCatTouchZone(
                            px = pos.x,
                            py = pos.y,
                            w = w,
                            h = h,
                            catState = latestCatState.value,
                            isQuizJudgeMode = isQuizJudgeMode,
                            isEssentialReturnMode = isEssentialReturnMode
                        )
                        if (zone != CatTouchZone.NONE) {
                            val normX = (pos.x / w.coerceAtLeast(1f)).coerceIn(0.1f, 0.9f)
                            if (onTouchZone != null) {
                                onTouchZone.invoke(zone, normX, false)
                            } else {
                                onPet(normX)
                            }
                        }
                    }
                )
            }
    } else {
        modifier
            .testTag("focus_cat_expanded_stage")
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { pos ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val zone = detectCatTouchZone(
                            px = pos.x,
                            py = pos.y,
                            w = w,
                            h = h,
                            catState = latestCatState.value,
                            isQuizJudgeMode = false,
                            isEssentialReturnMode = false
                        )
                        if (zone != CatTouchZone.NONE) {
                            val normX = (pos.x / w.coerceAtLeast(1f)).coerceIn(0.1f, 0.9f)
                            if (onTouchZone != null) {
                                onTouchZone.invoke(zone, normX, false)
                            } else {
                                onPet(normX)
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startPos ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val zone = detectCatTouchZone(
                            px = startPos.x,
                            py = startPos.y,
                            w = w,
                            h = h,
                            catState = latestCatState.value,
                            isQuizJudgeMode = false,
                            isEssentialReturnMode = false
                        )
                        if (zone != CatTouchZone.NONE) {
                            val normX = (startPos.x / w.coerceAtLeast(1f)).coerceIn(0.10f, 0.90f)
                            if (onTouchZone != null) {
                                onTouchZone.invoke(zone, normX, true)
                            } else {
                                onPet(normX)
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val zone = detectCatTouchZone(
                            px = change.position.x,
                            py = change.position.y,
                            w = w,
                            h = h,
                            catState = latestCatState.value,
                            isQuizJudgeMode = false,
                            isEssentialReturnMode = false
                        )
                        if (zone != CatTouchZone.NONE && abs(change.position.x - change.previousPosition.x) + abs(change.position.y - change.previousPosition.y) > 1.5f) {
                            val normX = (change.position.x / w.coerceAtLeast(1f)).coerceIn(0.10f, 0.90f)
                            if (onTouchZone != null) {
                                onTouchZone.invoke(zone, normX, true)
                            } else {
                                onPet(normX)
                            }
                        }
                    },
                    onDragEnd = { onReleaseTouch() },
                    onDragCancel = { onReleaseTouch() }
                )
            }
    }

    Box(modifier = interactiveModifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Focus Cat" }
        ) {
            GingerTabbyPalette.activeCoat = coat
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val t = masterClock.value
            val breathPhase = t * TWO_PI * (if (catState.isSleeping) 5f else 8f)
            val exprPhase = ((t * 16f) % 1f + 1f) % 1f
            val stridePhase = t * TWO_PI * when (catState.pose) {
                FocusCatPose.RUNNING_TO_FOOD -> 54f
                FocusCatPose.EATING -> 64f
                FocusCatPose.QUIZ_HAPPY -> 48f
                FocusCatPose.QUIZ_WRONG -> 60f
                else -> 22f
            }

            val tailSway = when {
                catState.isTailIrritated -> sin(t * TWO_PI * 74f) * 1.25f
                catState.isBellyGuarded -> sin(t * TWO_PI * 56f) * 0.85f
                catState.pose == FocusCatPose.QUIZ_HAPPY || catState.mood == FocusCatMood.CELEBRATING ->
                    sin(t * TWO_PI * 52f)
                catState.pose == FocusCatPose.QUIZ_WRONG ->
                    sin(t * TWO_PI * 64f) * 0.45f
                catState.pose == FocusCatPose.RUNNING_TO_FOOD ->
                    sin(t * TWO_PI * 44f) * 0.85f
                catState.pose == FocusCatPose.WATCHING_MOTH ->
                    sin(t * TWO_PI * 36f) * 0.65f
                catState.pose == FocusCatPose.EATING ->
                    sin(t * TWO_PI * 16f) * 0.36f
                isEssentialReturnMode || catState.mood == FocusCatMood.SUSPICIOUS ->
                    calmIntermittentTailSway((t * 1.5f) % 1f) * 1.15f
                catState.isSleeping ->
                    calmIntermittentTailSway(t) * 0.22f
                else ->
                    calmIntermittentTailSway(t)
            }

            val floorY = when {
                isQuizJudgeMode -> h * 0.80f
                isEssentialReturnMode -> h * 0.86f
                else -> h * 0.86f
            }
            val catScale = when {
                isQuizJudgeMode -> minOf(h / 96f, w / 106f)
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
            val spotRadius = (58f * catScale).coerceAtMost(w * 0.50f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GingerTabbyPalette.FurSunlit.copy(alpha = 0.14f),
                        GingerTabbyPalette.FurBase.copy(alpha = 0.045f),
                        Color.Transparent
                    ),
                    center = Offset(catX, floorY),
                    radius = spotRadius
                ),
                topLeft = Offset(catX - spotRadius, floorY - spotRadius * 0.28f),
                size = Size(spotRadius * 2f, spotRadius * 0.54f)
            )

            // Realistic ceramic food bowl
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

            // Exact local paw targets in cat coordinates for Bubble Tap & Feather Bat!
            val flipX = if (catState.facingRight) 1f else -1f
            val bubblePxX = normToStageX(catState.bubbleX)
            val bubblePxY = h * catState.bubbleY.coerceIn(0.18f, 0.62f)
            val bubbleLocalTarget = if (!isQuizJudgeMode &&
                !isEssentialReturnMode &&
                catState.bubblesActive &&
                !catState.bubblePopped &&
                catState.bubbleTapProgress > 0.01f
            ) {
                Offset(((bubblePxX - catX) / catScale) * flipX, (bubblePxY - floorY) / catScale)
            } else null

            // Draw computer + keyboard sarcastic typing scene OR normal full-body cat in equipped fur skin
            if (!isQuizJudgeMode && !isEssentialReturnMode && catState.pose == FocusCatPose.COMPUTER_KEYBOARD) {
                drawComputerKeyboardAction(
                    center = Offset(w * 0.50f, floorY),
                    stageW = w,
                    stageH = h,
                    scale = catScale,
                    catState = catState,
                    breathPhase = breathPhase,
                    motionPhase = stridePhase,
                    exprPhase = exprPhase,
                    tailSway = tailSway,
                    cache = cache
                )
            } else {
                drawVolumetricGingerTabby(
                    anchor = Offset(catX, floorY),
                    scale = catScale,
                    catState = catState,
                    isSuspiciousMode = isEssentialReturnMode || catState.mood == FocusCatMood.SUSPICIOUS,
                    breathPhase = breathPhase,
                    motionPhase = stridePhase,
                    exprPhase = exprPhase,
                    tailSway = tailSway,
                    bubbleLocalTarget = bubbleLocalTarget,
                    featherLocalTarget = null,
                    cache = cache
                )
            }

            // Button-triggered colorful butterflies (including gentle perching right on the cat's head crown!)
            if (!isQuizJudgeMode && !isEssentialReturnMode && catState.mothActive) {
                val mothCenter = if (catState.butterflyPerched) {
                    val crownLocal = catCrownAnchorLocal(catState)
                    Offset(
                        x = catX + crownLocal.x * flipX * catScale,
                        y = floorY + (crownLocal.y + catState.headBendAmount * 4.5f) * catScale - 1.6f * catScale
                    )
                } else {
                    Offset(normToStageX(catState.mothX), h * catState.mothY.coerceIn(0.14f, 0.58f))
                }
                val wingPhase = if (catState.butterflyPerched) stridePhase * 0.42f else stridePhase * 1.9f
                drawFlutteringFirefly(
                    center = mothCenter,
                    scale = catScale,
                    wingPhase = wingPhase,
                    path = cache.detail
                )
                val secondCenter = Offset(
                    normToStageX(catState.butterflySecondX),
                    h * catState.butterflySecondY.coerceIn(0.14f, 0.56f)
                )
                drawFlutteringFirefly(
                    center = secondCenter,
                    scale = catScale * 0.78f,
                    wingPhase = stridePhase * 2.15f + 1.1f,
                    path = cache.detail,
                    usePastelLavenderTint = true
                )
            }

            // Autonomous floating iridescent soap bubble + accurate pop burst animation!
            if (!isQuizJudgeMode && !isEssentialReturnMode && catState.bubblesActive) {
                if (catState.bubblePopped) {
                    drawBubblePopBurst(
                        center = Offset(bubblePxX, bubblePxY),
                        progress = catState.bubblePopProgress,
                        scale = catScale
                    )
                } else {
                    drawFloatingSoapBubbles(
                        primaryCenter = Offset(bubblePxX, bubblePxY),
                        scale = catScale,
                        phase = stridePhase * 0.45f
                    )
                }
            }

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

            // Brushing / Grooming sparkles
            val bp = brushProgress.value
            if (catState.brushBurstSeq > 0L && (bp < 0.99f || catState.isBrushing)) {
                val activeP = if (bp < 0.99f) bp else ((t * 14f) % 1f)
                val alpha = if (bp < 0.99f) (1f - bp).coerceIn(0f, 1f) else (sin(activeP * PI.toFloat()) * 0.78f).coerceIn(0f, 1f)
                drawFourPointStar(
                    center = Offset(catX - 20f * catScale, floorY - 38f * catScale - activeP * 14f * catScale),
                    radius = 4.6f * catScale,
                    color = GingerTabbyPalette.StarGold.copy(alpha = alpha),
                    path = cache.detail
                )
                drawFourPointStar(
                    center = Offset(catX + 22f * catScale, floorY - 32f * catScale - activeP * 10f * catScale),
                    radius = 3.8f * catScale,
                    color = GingerTabbyPalette.FurSunlit.copy(alpha = alpha),
                    path = cache.detail
                )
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
            if (catState.pose == FocusCatPose.QUIZ_WRONG || catState.isTailIrritated || catState.isBellyGuarded) {
                val popPulse = 0.90f + 0.14f * sin(stridePhase * 1.5f)
                if (catState.pose == FocusCatPose.QUIZ_WRONG) {
                    drawSweatDrop(
                        center = Offset(catX + 26f * catScale, floorY - 48f * catScale + sin(stridePhase) * 1.8f * catScale),
                        sizePx = 7.4f * catScale * popPulse,
                        path = cache.detail
                    )
                }
                if (catState.isTailIrritated) {
                    drawAngryVeinMark(
                        center = Offset(catX + 22f * catScale, floorY - 52f * catScale),
                        scale = catScale * popPulse,
                        path = cache.detail
                    )
                }
                drawExclamationPop(
                    center = Offset(catX - 24f * catScale, floorY - 50f * catScale),
                    scale = catScale * popPulse
                )
            }
        }
    }
}

private fun catCrownAnchorLocal(catState: FocusCatState): Offset {
    return when (catState.pose) {
        FocusCatPose.SLEEPING, FocusCatPose.FLOPPED_NAP -> Offset(14.5f, -18.0f - 15.8f * 0.96f)
        FocusCatPose.LOAFING -> Offset(13.8f, -27.2f - 16.4f * 0.96f)
        FocusCatPose.STUDYING_DESK -> Offset(0f, -35.8f - 16.2f * 0.96f)
        FocusCatPose.COZY_SIP -> Offset(0f, -37.2f - 16.4f * 0.96f)
        FocusCatPose.COMPUTER_KEYBOARD -> Offset(-46f, -34.0f - 14.5f * 0.96f)
        FocusCatPose.STRETCHING -> Offset(22.0f, -25.0f - 14.8f * 0.96f)
        FocusCatPose.EATING -> Offset(23.5f, -21.0f - 14.5f * 0.96f)
        FocusCatPose.WALKING, FocusCatPose.RUNNING_TO_FOOD, FocusCatPose.CROUCHING -> Offset(
            if (catState.pose == FocusCatPose.RUNNING_TO_FOOD) 20.4f else 19.4f,
            (if (catState.pose == FocusCatPose.CROUCHING) -21.8f else -28.8f) - 15.2f * 0.96f
        )
        else -> Offset(0f, -39.5f - 16.8f * 0.96f)
    }
}

private fun DrawScope.drawVolumetricGingerTabby(
    anchor: Offset,
    scale: Float,
    catState: FocusCatState,
    isSuspiciousMode: Boolean,
    breathPhase: Float,
    motionPhase: Float,
    exprPhase: Float,
    tailSway: Float,
    bubbleLocalTarget: Offset? = null,
    featherLocalTarget: Offset? = null,
    cache: CatPathCache
) {
    val flipX = if (catState.facingRight) 1f else -1f
    val breath = sin(breathPhase)
    val pose = catState.pose
    val headBendY = catState.headBendAmount.coerceIn(0f, 1f) * 4.5f * scale
    val backArch = catState.backArchAmount.coerceIn(0f, 1f) * 3.8f * scale

    // Soft grounded ambient occlusion shadow directly beneath body/paws
    val shadowW = when (pose) {
        FocusCatPose.SLEEPING, FocusCatPose.FLOPPED_NAP, FocusCatPose.LOAFING, FocusCatPose.KNEADING -> 66f * scale
        FocusCatPose.STUDYING_DESK -> 76f * scale
        FocusCatPose.COZY_SIP -> 58f * scale
        FocusCatPose.COMPUTER_KEYBOARD -> 88f * scale
        FocusCatPose.STRETCHING -> 74f * scale
        FocusCatPose.WALKING, FocusCatPose.RUNNING_TO_FOOD, FocusCatPose.CROUCHING -> 62f * scale
        FocusCatPose.EATING -> 56f * scale
        else -> 52f * scale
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
        val tailInFront = pose == FocusCatPose.SLEEPING ||
            pose == FocusCatPose.FLOPPED_NAP ||
            pose == FocusCatPose.LOAFING
        if (!tailInFront) {
            drawPlushFurryTail(
                pose = pose,
                scale = scale,
                tailSway = tailSway,
                isPuffed = pose == FocusCatPose.QUIZ_WRONG || catState.isTailIrritated,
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
                    center = Offset(14.5f * scale, -18.0f * scale + headBendY * 0.7f),
                    radius = 15.8f * scale,
                    catState = catState,
                    isSuspiciousMode = false,
                    isMiniIcon = false,
                    lickPhase = exprPhase,
                    exprPhase = exprPhase,
                    cache = cache
                )
            }

            FocusCatPose.LOAFING -> {
                drawVolumetricCurledBody(
                    scale = scale,
                    breath = breath * 0.55f + backArch * 0.4f,
                    isLoafAwake = true,
                    tailSway = tailSway,
                    cache = cache
                )
                drawVolumetricFrontHead(
                    center = Offset(13.8f * scale, -27.2f * scale + headBendY),
                    radius = 16.4f * scale,
                    catState = catState,
                    isSuspiciousMode = isSuspiciousMode,
                    isMiniIcon = false,
                    lickPhase = exprPhase,
                    exprPhase = exprPhase,
                    cache = cache
                )
            }

            FocusCatPose.STUDYING_DESK -> {
                drawStudyingDeskAction(
                    scale = scale,
                    breath = breath,
                    motionPhase = motionPhase,
                    catState = catState,
                    exprPhase = exprPhase,
                    cache = cache
                )
            }

            FocusCatPose.COZY_SIP -> {
                drawCozySipAction(
                    scale = scale,
                    breath = breath,
                    motionPhase = motionPhase,
                    catState = catState,
                    exprPhase = exprPhase,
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
                    center = Offset(4f * scale, -39f * scale + headBendY),
                    radius = 16.4f * scale,
                    catState = catState,
                    isSuspiciousMode = false,
                    isMiniIcon = false,
                    lickPhase = exprPhase,
                    exprPhase = exprPhase,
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
                    center = Offset(0f, -38.8f * scale),
                    radius = 16.8f * scale,
                    catState = catState,
                    isSuspiciousMode = false,
                    isMiniIcon = false,
                    lickPhase = 0f,
                    exprPhase = exprPhase,
                    cache = cache
                )
            }

            else -> {
                // SITTING, SUSPICIOUS, WATCHING_MOTH, YAWNING, QUIZ_HAPPY, BUBBLE_TAP, FEATHER_BAT
                val isHappy = pose == FocusCatPose.QUIZ_HAPPY || catState.mood == FocusCatMood.CELEBRATING
                val hopY = if (isHappy) abs(sin(motionPhase)) * -5.2f * scale else 0f
                val lickWave = if (catState.isLickingLips || catState.expression == FocusCatExpression.LICK_NOSE) {
                    sin(motionPhase * 1.6f) * 0.5f + 0.5f
                } else 0f

                // Accurate paw kinematics for Bubble Tap, Feather Bat, or Paw Pull reaction!
                val reachTargetLocal = when {
                    bubbleLocalTarget != null -> bubbleLocalTarget
                    featherLocalTarget != null -> featherLocalTarget
                    else -> null
                }
                val reachAmt = when {
                    bubbleLocalTarget != null -> catState.bubbleTapProgress.coerceIn(0f, 1f)
                    featherLocalTarget != null -> (sin(catState.propPhase * TWO_PI * 2.2f) * 0.5f + 0.5f).coerceIn(0.15f, 1f)
                    else -> 0f
                }
                val pullRightPaw = catState.isPawPulled && !catState.pulledLeftPaw
                val pullLeftPaw = catState.isPawPulled && catState.pulledLeftPaw
                val useAnimatedRightArm = reachTargetLocal != null || pullRightPaw

                val headCenter = Offset(0f, -39.5f * scale + headBendY)
                withTransform({ translate(top = hopY) }) {
                    drawVolumetricSittingBody(
                        scale = scale,
                        breath = breath * 0.5f,
                        backArchY = backArch,
                        hideLeftFrontLeg = pullLeftPaw,
                        hideRightFrontLeg = useAnimatedRightArm,
                        cache = cache
                    )

                    if (pullLeftPaw) {
                        val tucked = Offset(-7.2f * scale, -12.8f * scale)
                        drawTaperedLimbPath(
                            p0 = Offset(-5.8f * scale, -22.0f * scale),
                            ctrl = Offset(-10.5f * scale, -17.0f * scale),
                            p1 = tucked,
                            startHalfW = 4.1f * scale,
                            endHalfW = 2.9f * scale,
                            topColor = GingerTabbyPalette.FurHighlight,
                            midColor = GingerTabbyPalette.FurBase,
                            shadowColor = GingerTabbyPalette.CreamLight,
                            path = cache.leg
                        )
                        drawSoftPlushPaw(
                            center = tucked,
                            rx = 4.2f * scale,
                            ry = 3.4f * scale,
                            scale = scale,
                            showPinkPads = true
                        )
                    }

                    if (pullRightPaw) {
                        val tucked = Offset(7.2f * scale, -12.8f * scale)
                        drawTaperedLimbPath(
                            p0 = Offset(5.8f * scale, -22.0f * scale),
                            ctrl = Offset(10.5f * scale, -17.0f * scale),
                            p1 = tucked,
                            startHalfW = 4.1f * scale,
                            endHalfW = 2.9f * scale,
                            topColor = GingerTabbyPalette.FurHighlight,
                            midColor = GingerTabbyPalette.FurBase,
                            shadowColor = GingerTabbyPalette.CreamLight,
                            path = cache.leg
                        )
                        drawSoftPlushPaw(
                            center = tucked,
                            rx = 4.2f * scale,
                            ry = 3.4f * scale,
                            scale = scale,
                            showPinkPads = true
                        )
                    } else if (reachTargetLocal != null && reachAmt > 0.01f) {
                        val shoulder = Offset(5.8f * scale, -22.0f * scale)
                        val restingPaw = Offset(5.5f * scale, -1.7f * scale)
                        val goalPaw = Offset(reachTargetLocal.x * scale, reachTargetLocal.y * scale)
                        // Smooth ease-out curve so the paw reaches the EXACT bubble center at reachAmt == 1f!
                        val eased = 1f - (1f - reachAmt).pow(2)
                        val pawTip = Offset(
                            x = restingPaw.x + (goalPaw.x - restingPaw.x) * eased,
                            y = restingPaw.y + (goalPaw.y - restingPaw.y) * eased
                        )
                        val elbowCtrl = Offset(
                            x = (shoulder.x + pawTip.x) * 0.5f - 2.5f * scale * (1f - eased),
                            y = (shoulder.y + pawTip.y) * 0.5f + 5.5f * scale * (1f - eased)
                        )
                        drawTaperedLimbPath(
                            p0 = shoulder,
                            ctrl = elbowCtrl,
                            p1 = pawTip,
                            startHalfW = 4.2f * scale,
                            endHalfW = 2.9f * scale,
                            topColor = GingerTabbyPalette.FurSunlit,
                            midColor = GingerTabbyPalette.FurBase,
                            shadowColor = GingerTabbyPalette.CreamLight,
                            path = cache.leg
                        )
                        drawSoftPlushPaw(
                            center = pawTip,
                            rx = 4.3f * scale,
                            ry = 3.8f * scale,
                            scale = scale,
                            showPinkPads = true
                        )
                    }

                    drawVolumetricFrontHead(
                        center = headCenter,
                        radius = 16.8f * scale,
                        catState = catState,
                        isSuspiciousMode = isSuspiciousMode,
                        isMiniIcon = false,
                        lickPhase = lickWave,
                        exprPhase = exprPhase,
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
    backArchY: Float = 0f,
    rightPawLiftY: Float = 0f,
    hideLeftFrontLeg: Boolean = false,
    hideRightFrontLeg: Boolean = false,
    cache: CatPathCache
) {
    val expand = breath * 0.42f * scale + backArchY * 0.25f

    // 1. Symmetric Back / Haunches / Seated Torso centered cleanly on x = 0f
    val bodyPath = cache.body.apply {
        reset()
        moveTo(-8.2f * scale, -32.5f * scale - backArchY)
        cubicTo(-16.2f * scale - expand, -27.5f * scale - backArchY, -20.6f * scale - expand, -14.5f * scale, -18.5f * scale, -3.5f * scale)
        cubicTo(-16.5f * scale, 0.4f * scale, -7f * scale, 0.6f * scale, 0f, -0.4f * scale)
        cubicTo(7f * scale, 0.6f * scale, 16.5f * scale, 0.4f * scale, 18.5f * scale, -3.5f * scale)
        cubicTo(20.6f * scale + expand, -14.5f * scale, 16.2f * scale + expand, -27.5f * scale - backArchY, 8.2f * scale, -32.5f * scale - backArchY)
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
            center = Offset(0f, -25f * scale),
            radius = 30f * scale
        )
    )

    clipPath(bodyPath) {
        // Symmetric feathered warm taupe tabby stripes on left & right haunches
        for (i in 0..2) {
            val sy = (-22.5f + i * 5.6f) * scale
            val leftStripe = cache.detail.apply {
                reset()
                moveTo(-20.5f * scale, sy)
                quadraticTo(-14.5f * scale, sy + 1.8f * scale, -9.5f * scale, sy + 0.4f * scale)
            }
            drawFeatheredStripe(leftStripe, width = 2.8f * scale, scale = scale)

            val rightStripe = cache.detail.apply {
                reset()
                moveTo(20.5f * scale, sy)
                quadraticTo(14.5f * scale, sy + 1.8f * scale, 9.5f * scale, sy + 0.4f * scale)
            }
            drawFeatheredStripe(rightStripe, width = 2.8f * scale, scale = scale)
        }

        // Symmetric volumetric folded hind thighs + soft crease on BOTH left and right sides
        val thighPath = cache.secondary.apply {
            reset()
            moveTo(-17.8f * scale, -4f * scale)
            cubicTo(-19.5f * scale, -12.5f * scale, -14.0f * scale, -18.0f * scale, -8.2f * scale, -14.2f * scale)
            cubicTo(-5.8f * scale, -12.2f * scale, -7.0f * scale, -3.5f * scale, -10.8f * scale, -1.5f * scale)
            close()
        }
        drawPath(
            path = thighPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    GingerTabbyPalette.FurHighlight.copy(alpha = 0.68f),
                    GingerTabbyPalette.FurBase.copy(alpha = 0.28f),
                    GingerTabbyPalette.FurDeep.copy(alpha = 0.26f)
                ),
                center = Offset(-13.2f * scale, -11.2f * scale),
                radius = 10.0f * scale
            )
        )
        val crease = cache.detail.apply {
            reset()
            moveTo(-8.2f * scale, -13.8f * scale)
            quadraticTo(-6.6f * scale, -8.4f * scale, -9.4f * scale, -2.5f * scale)
        }
        drawPath(
            path = crease,
            color = GingerTabbyPalette.FurDeep.copy(alpha = 0.34f),
            style = Stroke(width = 1.5f * scale, cap = StrokeCap.Round)
        )

        val rightThighPath = cache.secondary.apply {
            reset()
            moveTo(17.8f * scale, -4f * scale)
            cubicTo(19.5f * scale, -12.5f * scale, 14.0f * scale, -18.0f * scale, 8.2f * scale, -14.2f * scale)
            cubicTo(5.8f * scale, -12.2f * scale, 7.0f * scale, -3.5f * scale, 10.8f * scale, -1.5f * scale)
            close()
        }
        drawPath(
            path = rightThighPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    GingerTabbyPalette.FurHighlight.copy(alpha = 0.68f),
                    GingerTabbyPalette.FurBase.copy(alpha = 0.28f),
                    GingerTabbyPalette.FurDeep.copy(alpha = 0.26f)
                ),
                center = Offset(13.2f * scale, -11.2f * scale),
                radius = 10.0f * scale
            )
        )
        val rightCrease = cache.detail.apply {
            reset()
            moveTo(8.2f * scale, -13.8f * scale)
            quadraticTo(6.6f * scale, -8.4f * scale, 9.4f * scale, -2.5f * scale)
        }
        drawPath(
            path = rightCrease,
            color = GingerTabbyPalette.FurDeep.copy(alpha = 0.34f),
            style = Stroke(width = 1.5f * scale, cap = StrokeCap.Round)
        )

        // Centered plush cream upper chest bib
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    GingerTabbyPalette.CreamSunlit,
                    GingerTabbyPalette.CreamLight,
                    GingerTabbyPalette.CreamWarm.copy(alpha = 0.85f),
                    Color.Transparent
                ),
                center = Offset(0f, -25.2f * scale),
                radius = 12.2f * scale
            ),
            topLeft = Offset(-10.5f * scale, -34f * scale),
            size = Size(21f * scale, 17.5f * scale)
        )

        // Lighter, cleaner hair strands on sitting body & chest
        drawDistinctFurStrands(CatFurMaps.SITTING_BODY_HAIRS, originX = 0f, originY = 0f, scale = scale, alphaScale = 0.62f)
        drawDistinctFurStrands(CatFurMaps.SITTING_CHEST_HAIRS, originX = 0f, originY = 0f, scale = scale, alphaScale = 0.62f)

        // Ambient occlusion shadow beneath the chin onto the chest ruff
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.FurDeep.copy(alpha = 0.44f), Color.Transparent),
                center = Offset(0f, -31.5f * scale),
                radius = 11.5f * scale
            ),
            topLeft = Offset(-11.5f * scale, -36f * scale),
            size = Size(23f * scale, 10f * scale)
        )

        // Soft bottom underside shadow for 3D grounding
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, GingerTabbyPalette.FurDeep.copy(alpha = 0.38f)),
                startY = -7f * scale,
                endY = 1f * scale
            ),
            topLeft = Offset(-22f * scale, -7f * scale),
            size = Size(44f * scale, 8f * scale)
        )
    }

    // Subtle symmetric fur-tuft edge wisps on both hips
    drawFurEdgeWisps(
        points = listOf(
            Offset(-17.8f * scale, -18f * scale) to Offset(-19.6f * scale, -16.2f * scale),
            Offset(-18.6f * scale, -11.5f * scale) to Offset(-20.4f * scale, -9.8f * scale),
            Offset(17.8f * scale, -18f * scale) to Offset(19.6f * scale, -16.2f * scale),
            Offset(18.6f * scale, -11.5f * scale) to Offset(20.4f * scale, -9.8f * scale)
        ),
        color = GingerTabbyPalette.FurHighlight.copy(alpha = 0.68f),
        width = (0.90f * scale).coerceAtLeast(0.65f)
    )

    // Symmetric tucked hind feet on left & right sides
    drawSoftPlushPaw(
        center = Offset(-14.2f * scale, -1.7f * scale),
        rx = 4.4f * scale,
        ry = 2.5f * scale,
        scale = scale,
        isShaded = true
    )
    drawSoftPlushPaw(
        center = Offset(14.2f * scale, -1.7f * scale),
        rx = 4.4f * scale,
        ry = 2.5f * scale,
        scale = scale,
        isShaded = true
    )

    // 2. TWO SYMMETRIC SEPARATED FORELEG COLUMNS emerging naturally from chest!
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                GingerTabbyPalette.FurDeep.copy(alpha = 0.14f),
                GingerTabbyPalette.FurDeep.copy(alpha = 0.56f),
                GingerTabbyPalette.FurDeep.copy(alpha = 0.64f)
            ),
            startY = -23f * scale,
            endY = -0.5f * scale
        ),
        topLeft = Offset(-2.4f * scale, -23f * scale),
        size = Size(4.8f * scale, 22.5f * scale)
    )
    drawLine(
        color = GingerTabbyPalette.FurEdgeSoft.copy(alpha = 0.34f),
        start = Offset(0f, -20.5f * scale),
        end = Offset(0f, -1.2f * scale),
        strokeWidth = (1.25f * scale).coerceAtLeast(0.9f),
        cap = StrokeCap.Round
    )

    // Left foreground foreleg (mirrored around x = 0f)
    if (!hideLeftFrontLeg) {
        drawIntegratedSeatedForeleg(
            topCenter = Offset(-5.8f * scale, -22.0f * scale),
            pawCenter = Offset(-5.5f * scale, -1.7f * scale),
            topHalfW = 4.2f * scale,
            wristHalfW = 2.95f * scale,
            scale = scale,
            isRightSide = false,
            cache = cache
        )
    }

    // Right foreground foreleg (mirrored around x = 0f)
    if (!hideRightFrontLeg) {
        val rightTopY = -22.0f + rightPawLiftY * 0.35f
        val rightPawY = -1.7f + rightPawLiftY
        drawIntegratedSeatedForeleg(
            topCenter = Offset(5.8f * scale, rightTopY * scale),
            pawCenter = Offset(5.5f * scale, rightPawY * scale),
            topHalfW = 4.2f * scale,
            wristHalfW = 2.95f * scale,
            scale = scale,
            isRightSide = true,
            cache = cache
        )
    }

    // Centered, symmetric dainty cream collar/chest ruff high under the chin
    val ruffCenter = Offset(0f, -24.8f * scale)
    val ruffPath = cache.detail.apply {
        reset()
        moveTo(ruffCenter.x - 6.8f * scale, ruffCenter.y - 3.6f * scale)
        quadraticTo(ruffCenter.x - 3.6f * scale, ruffCenter.y + 1.8f * scale, ruffCenter.x - 1.5f * scale, ruffCenter.y + 0.3f * scale)
        quadraticTo(ruffCenter.x, ruffCenter.y + 3.0f * scale, ruffCenter.x + 1.5f * scale, ruffCenter.y + 0.3f * scale)
        quadraticTo(ruffCenter.x + 3.6f * scale, ruffCenter.y + 1.8f * scale, ruffCenter.x + 6.8f * scale, ruffCenter.y - 3.6f * scale)
        close()
    }
    drawPath(
        path = ruffPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                GingerTabbyPalette.CreamSunlit.copy(alpha = 0.0f),
                GingerTabbyPalette.CreamLight.copy(alpha = 0.90f),
                GingerTabbyPalette.CreamWarm.copy(alpha = 0.82f)
            ),
            startY = ruffCenter.y - 4f * scale,
            endY = ruffCenter.y + 3.2f * scale
        )
    )
}

/**
 * Draws a sculpted, naturally integrated feline foreleg flowing seamlessly down from the chest/shoulder
 * into a soft 3D cushioned paw with fur-shaded toe clefts & distinct hair strokes.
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
            topCenter.x - topHalfW * 0.92f, (topCenter.y + pawCenter.y) * 0.52f,
            pawCenter.x - wristHalfW * 1.12f, pawCenter.y - 5.2f * scale,
            pawCenter.x - wristHalfW * 1.28f, pawCenter.y - 0.8f * scale
        )
        // Soft cushioned paw base curve
        cubicTo(
            pawCenter.x - wristHalfW * 1.22f, pawCenter.y + 2.1f * scale,
            pawCenter.x + wristHalfW * 1.22f, pawCenter.y + 2.1f * scale,
            pawCenter.x + wristHalfW * 1.28f, pawCenter.y - 0.8f * scale
        )
        cubicTo(
            pawCenter.x + wristHalfW * 1.12f, pawCenter.y - 5.2f * scale,
            topCenter.x + topHalfW * 0.92f, (topCenter.y + pawCenter.y) * 0.52f,
            topCenter.x + topHalfW, topCenter.y
        )
        close()
    }

    // Seamless fur gradient blending from upper caramel shoulder fur into soft cream sock/paw (matched symmetrically!)
    drawPath(
        path = legPath,
        brush = Brush.verticalGradient(
            0.0f to GingerTabbyPalette.FurBase.copy(alpha = 0.22f),
            0.22f to GingerTabbyPalette.FurBase,
            0.64f to GingerTabbyPalette.CreamWarm,
            0.88f to GingerTabbyPalette.CreamLight,
            1.0f to GingerTabbyPalette.CreamShadow,
            startY = topCenter.y,
            endY = pawCenter.y + 2.2f * scale
        )
    )

    // Subtle cylindrical 3D side shading + distinct vertical leg fur hairs + tabby bands
    clipPath(legPath) {
        drawRect(
            brush = Brush.horizontalGradient(
                0.0f to GingerTabbyPalette.FurDeep.copy(alpha = if (isRightSide) 0.34f else 0.22f),
                0.38f to GingerTabbyPalette.CreamSunlit.copy(alpha = 0.22f),
                0.76f to Color.Transparent,
                1.0f to GingerTabbyPalette.FurDeep.copy(alpha = if (isRightSide) 0.20f else 0.34f),
                startX = pawCenter.x - topHalfW,
                endX = pawCenter.x + topHalfW
            ),
            topLeft = Offset(pawCenter.x - topHalfW * 1.3f, topCenter.y),
            size = Size(topHalfW * 2.6f, (pawCenter.y - topCenter.y) + 4f * scale)
        )

        // Subtle tabby ankle bracelet stripes on upper foreleg
        val bandY = topCenter.y + (pawCenter.y - topCenter.y) * 0.34f
        val bandPath = cache.detail.apply {
            reset()
            moveTo(topCenter.x - topHalfW * 0.9f, bandY)
            quadraticTo(topCenter.x, bandY + 1.0f * scale, topCenter.x + topHalfW * 0.9f, bandY - 0.3f * scale)
        }
        drawPath(
            path = bandPath,
            color = GingerTabbyPalette.StripeMain.copy(alpha = 0.40f),
            style = Stroke(width = 1.75f * scale, cap = StrokeCap.Round)
        )

        // Reduced subtle leg fur strands (matching left & right sitting legs cleanly)
        drawDistinctFurStrands(
            CatFurMaps.SITTING_FORELEG_HAIRS,
            originX = (topCenter.x + pawCenter.x) * 0.5f,
            originY = (topCenter.y + pawCenter.y) * 0.5f,
            scale = scale,
            alphaScale = 0.58f
        )
        val hairStroke = (0.48f * scale).coerceAtLeast(0.42f)
        val segH = pawCenter.y - topCenter.y
        for (h in 0..3) {
            val fx = pawCenter.x + (-0.45f + (h % 2) * 0.90f) * wristHalfW
            val fy = topCenter.y + 3.0f * scale + (h / 4f) * (segH - 6.0f * scale)
            val col = if (fy < topCenter.y + segH * 0.56f) GingerTabbyPalette.FurDeep else GingerTabbyPalette.CreamShadow
            drawLine(
                color = col.copy(alpha = 0.34f),
                start = Offset(fx, fy),
                end = Offset(fx + (if (h % 2 == 0) 0.20f else -0.20f) * scale, fy + 2.0f * scale),
                strokeWidth = hairStroke,
                cap = StrokeCap.Round
            )
        }
    }

    // Subtle outer fur-edge wisps (1 delicate wisp per foreleg for clean symmetry)
    val outerDir = if (isRightSide) 1f else -1f
    val midLegY = (topCenter.y + pawCenter.y) * 0.52f
    drawFurEdgeWisps(
        points = listOf(
            Offset(pawCenter.x + outerDir * wristHalfW * 0.95f, midLegY) to
                Offset(pawCenter.x + outerDir * (wristHalfW * 0.95f + 1.1f * scale), midLegY + 1.4f * scale)
        ),
        color = GingerTabbyPalette.FurHighlight.copy(alpha = 0.64f),
        width = (0.80f * scale).coerceAtLeast(0.60f)
    )

    // Delicate contour definition along inner & outer leg edges so both legs stay unmistakably distinct
    val innerEdgeX = if (isRightSide) topCenter.x - topHalfW * 0.88f else topCenter.x + topHalfW * 0.88f
    val innerPawX = if (isRightSide) pawCenter.x - wristHalfW * 1.15f else pawCenter.x + wristHalfW * 1.15f
    drawLine(
        color = GingerTabbyPalette.FurDeep.copy(alpha = 0.36f),
        start = Offset(innerEdgeX, topCenter.y + 4.5f * scale),
        end = Offset(innerPawX, pawCenter.y - 1.5f * scale),
        strokeWidth = (0.78f * scale).coerceAtLeast(0.6f),
        cap = StrokeCap.Round
    )

    // Delicate fur-shaded toe clefts at the paw tip
    val toeStroke = (0.90f * scale).coerceAtLeast(0.75f)
    val toeColor = GingerTabbyPalette.FurShadow.copy(alpha = 0.62f)
    drawLine(
        color = toeColor,
        start = Offset(pawCenter.x - 1.25f * scale, pawCenter.y - 1.2f * scale),
        end = Offset(pawCenter.x - 1.4f * scale, pawCenter.y + 1.5f * scale),
        strokeWidth = toeStroke,
        cap = StrokeCap.Round
    )
    drawLine(
        color = toeColor,
        start = Offset(pawCenter.x + 1.25f * scale, pawCenter.y - 1.2f * scale),
        end = Offset(pawCenter.x + 1.4f * scale, pawCenter.y + 1.5f * scale),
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

        // Hair-by-hair distinct fur coat strands following curled spine & warm cream chest
        drawDistinctFurStrands(CatFurMaps.CURLED_BODY_HAIRS, originX = 0f, originY = 0f, scale = scale)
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

    // Plain plush curled tail wrapping warmly around the lower front edge (no stripes or tip circle!)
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

/**
 * Computes realistic 4-beat feline walking/trotting paw offsets `(dx, liftY, isSwing)`:
 * cats place paws flat for ~62% of the cycle (stance) and lift/flex cleanly in an arc during swing.
 */
private fun felineGaitSample(phaseRad: Float, strideAmp: Float, liftAmp: Float): Triple<Float, Float, Boolean> {
    val p = (((phaseRad % TWO_PI) + TWO_PI) % TWO_PI) / TWO_PI // 0..1
    return if (p < 0.36f) {
        // Swing phase: smooth arc forward from back-of-stride (-strideAmp) to front (+strideAmp)
        val u = p / 0.36f
        val smoothU = u * u * (3f - 2f * u)
        val dx = -strideAmp + 2f * strideAmp * smoothU
        val lift = sin(u * PI.toFloat()) * liftAmp
        Triple(dx, lift, true)
    } else {
        // Stance phase: planted steadily on the ground gliding smoothly back (+strideAmp -> -strideAmp)
        val u = (p - 0.36f) / 0.64f
        val dx = strideAmp - 2f * strideAmp * u
        Triple(dx, 0f, false)
    }
}

private fun DrawScope.drawVolumetricQuadrupedPose(
    pose: FocusCatPose,
    scale: Float,
    motionPhase: Float,
    catState: FocusCatState,
    cache: CatPathCache
) {
    val isRun = pose == FocusCatPose.RUNNING_TO_FOOD
    val isCrouch = pose == FocusCatPose.CROUCHING
    val headBendY = catState.headBendAmount.coerceIn(0f, 1f) * 3.8f * scale
    val backArch = catState.backArchAmount.coerceIn(0f, 1f) * 3.4f * scale
    val strideAmp = when {
        isCrouch -> 0f
        isRun -> 8.8f * scale
        else -> 6.4f * scale
    }
    val liftAmp = when {
        isCrouch -> 0f
        isRun -> 4.6f * scale
        else -> 2.9f * scale
    }

    // Authentic 4-beat lateral feline gait phases: LH -> LF -> RH -> RF
    val farHindGait = if (isCrouch) Triple(0f, 0f, false) else felineGaitSample(motionPhase + PI.toFloat(), strideAmp, liftAmp)
    val farFrontGait = if (isCrouch) Triple(0f, 0f, false) else felineGaitSample(motionPhase + PI.toFloat() * 1.48f, strideAmp, liftAmp)
    val nearHindGait = if (isCrouch) Triple(0f, 0f, false) else felineGaitSample(motionPhase, strideAmp, liftAmp)
    val nearFrontGait = if (isCrouch) Triple(0f, 0f, false) else felineGaitSample(motionPhase + PI.toFloat() * 0.48f, strideAmp, liftAmp)

    // Subtle spinal undulation (hip & shoulder counter-bob, plus gentle arch when back is stroked!)
    val hipBobY = (if (isCrouch) 4.5f * scale else -abs(sin(motionPhase)) * (if (isRun) 2.2f else 0.9f) * scale) - backArch
    val shoulderBobY = (if (isCrouch) 5.2f * scale else -abs(sin(motionPhase + 1.3f)) * (if (isRun) 2.0f else 0.7f) * scale) - backArch * 0.45f
    val torsoY = (if (isCrouch) -16.2f else -21.8f) * scale + (hipBobY + shoulderBobY) * 0.5f

    // 1. Far-side anatomical hind & front legs (shaded deeper for 3D depth separation)
    drawAnatomicalHindLeg(
        hip = Offset(-13.6f * scale, torsoY + 4.4f * scale + hipBobY * 0.35f),
        paw = Offset(-14.6f * scale + farHindGait.first, -1.6f * scale - farHindGait.second),
        scale = scale,
        isFarLeg = true,
        isSwinging = farHindGait.third,
        cache = cache
    )

    drawAnatomicalFrontLeg(
        shoulder = Offset(10.8f * scale, torsoY + 4.2f * scale + shoulderBobY * 0.35f),
        paw = Offset(11.4f * scale + farFrontGait.first, -1.6f * scale - farFrontGait.second),
        scale = scale,
        isFarLeg = true,
        isSwinging = farFrontGait.third,
        cache = cache
    )

    // 2. Sculpted organic feline torso (natural shoulder blade arch, supple back, gently tucked flank)
    val torsoPath = cache.body.apply {
        reset()
        moveTo(-21.2f * scale, torsoY + 2.5f * scale + hipBobY * 0.25f)
        cubicTo(
            -22.0f * scale, torsoY - 8.5f * scale,
            -12.5f * scale, torsoY - 11.8f * scale,
            -1.2f * scale, torsoY - 10.4f * scale
        )
        cubicTo(
            6.5f * scale, torsoY - 9.2f * scale,
            13.2f * scale, torsoY - 11.4f * scale + shoulderBobY * 0.25f,
            18.4f * scale, torsoY - 7.4f * scale + shoulderBobY * 0.25f
        )
        cubicTo(
            21.8f * scale, torsoY - 3.6f * scale,
            21.6f * scale, torsoY + 5.6f * scale,
            17.2f * scale, torsoY + 9.6f * scale
        )
        cubicTo(
            11.4f * scale, torsoY + 13.0f * scale,
            2.5f * scale, torsoY + 12.2f * scale,
            -6.5f * scale, torsoY + 10.6f * scale
        )
        cubicTo(
            -15.5f * scale, torsoY + 9.2f * scale,
            -20.5f * scale, torsoY + 8.6f * scale,
            -21.2f * scale, torsoY + 2.5f * scale + hipBobY * 0.25f
        )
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

        // Hair-by-hair distinct fur coat strands along the entire torso & flank
        drawDistinctFurStrands(CatFurMaps.QUADRUPED_TORSO_HAIRS, originX = 0f, originY = torsoY, scale = scale)
    }

    // 3. Soft plush neck column seamlessly linking shoulder into round 3/4 head
    val neckPath = cache.secondary.apply {
        reset()
        moveTo(11.5f * scale, torsoY - 7.8f * scale)
        quadraticTo(14.5f * scale, torsoY - 14.5f * scale, 19.5f * scale, torsoY - 13.5f * scale)
        lineTo(22.2f * scale, torsoY - 3.5f * scale)
        quadraticTo(17.5f * scale, torsoY + 3.5f * scale, 11.5f * scale, torsoY + 1.5f * scale)
        close()
    }
    drawPath(
        path = neckPath,
        brush = Brush.verticalGradient(
            colors = listOf(GingerTabbyPalette.FurHighlight, GingerTabbyPalette.FurBase, GingerTabbyPalette.CreamLight),
            startY = torsoY - 14f * scale,
            endY = torsoY + 3f * scale
        )
    )

    // 4. Near-side anatomical hind & front legs (blending seamlessly out of hip & shoulder!)
    drawAnatomicalHindLeg(
        hip = Offset(-11.4f * scale, torsoY + 3.6f * scale + hipBobY * 0.35f),
        paw = Offset(-12.2f * scale + nearHindGait.first, -1.6f * scale - nearHindGait.second),
        scale = scale,
        isFarLeg = false,
        isSwinging = nearHindGait.third,
        cache = cache
    )

    drawAnatomicalFrontLeg(
        shoulder = Offset(13.6f * scale, torsoY + 3.4f * scale + shoulderBobY * 0.35f),
        paw = Offset(14.4f * scale + nearFrontGait.first, -1.6f * scale - nearFrontGait.second),
        scale = scale,
        isFarLeg = false,
        isSwinging = nearFrontGait.third,
        cache = cache
    )

    // Fluffy chest-front & shoulder edge fur tufts
    drawFurEdgeWisps(
        points = listOf(
            Offset(19.5f * scale, torsoY + 1.5f * scale) to Offset(21.8f * scale, torsoY + 3.2f * scale),
            Offset(18.0f * scale, torsoY + 5.8f * scale) to Offset(20.0f * scale, torsoY + 7.8f * scale),
            Offset(-20.4f * scale, torsoY - 2.0f * scale) to Offset(-22.2f * scale, torsoY - 0.5f * scale)
        ),
        color = GingerTabbyPalette.CreamLight.copy(alpha = 0.85f),
        width = (1.05f * scale).coerceAtLeast(0.75f)
    )

    // 5. Adorable ROUND 3/4 side-profile head kept completely steady during stride (lowers slightly when petted!)
    val headCenter = Offset(
        (if (isRun) 20.4f else 19.4f) * scale,
        (if (isCrouch) -21.8f else -28.8f) * scale + headBendY
    )
    drawVolumetricProfileHead(
        center = headCenter,
        radius = 15.2f * scale,
        catState = catState,
        headTiltDeg = 0f,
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
    isSwinging: Boolean = false,
    cache: CatPathCache
) {
    // Natural feline hock flexes subtly further back when swinging forward
    val hockBack = if (isSwinging) 5.2f * scale else 4.0f * scale
    val hock = Offset(
        x = (hip.x * 0.62f + paw.x * 0.38f) - hockBack,
        y = hip.y * 0.44f + paw.y * 0.56f
    )
    val thighTopW = 6.2f * scale
    val hockHalfW = 3.0f * scale
    val ankleHalfW = 2.15f * scale

    val legPath = cache.leg.apply {
        reset()
        moveTo(hip.x + thighTopW * 0.78f, hip.y - 4.0f * scale)
        cubicTo(
            hip.x + thighTopW * 0.92f, hip.y + 3.2f * scale,
            hock.x + hockHalfW * 1.32f, hock.y - 1.5f * scale,
            paw.x + ankleHalfW * 1.1f, paw.y - 2.4f * scale
        )
        // Forward-resting cushioned paw silhouette
        cubicTo(
            paw.x + 5.0f * scale, paw.y - 2.2f * scale,
            paw.x + 5.2f * scale, paw.y + 1.8f * scale,
            paw.x + 1.4f * scale, paw.y + 1.9f * scale
        )
        lineTo(paw.x - 2.3f * scale, paw.y + 1.8f * scale)
        cubicTo(
            paw.x - ankleHalfW * 1.22f, paw.y - 2.0f * scale,
            hock.x - hockHalfW * 1.12f, hock.y + 1.6f * scale,
            hock.x - hockHalfW * 0.92f, hock.y - 1.8f * scale
        )
        cubicTo(
            hip.x - thighTopW * 1.04f, hip.y + 2.5f * scale,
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

    // Subtle sunlit thigh contour highlight & distinct thigh hair strokes on near leg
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
            val hairStroke = (0.50f * scale).coerceAtLeast(0.45f)
            for (k in 0..7) {
                val frac = k / 7f
                val hx = hip.x * (1f - frac * 0.65f) + paw.x * (frac * 0.65f) + (if (k % 2 == 0) 1.4f else -1.5f) * scale
                val hy = hip.y + frac * (paw.y - hip.y) * 0.72f
                drawLine(
                    color = GingerTabbyPalette.FurDeep.copy(alpha = 0.38f),
                    start = Offset(hx, hy),
                    end = Offset(hx - 1.2f * scale, hy + 2.2f * scale),
                    strokeWidth = hairStroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Draws an anatomically realistic feline front leg:
 * tapered shoulder/upper arm -> natural elbow flex -> slender forearm -> soft forward-facing cream paw!
 */
private fun DrawScope.drawAnatomicalFrontLeg(
    shoulder: Offset,
    paw: Offset,
    scale: Float,
    isFarLeg: Boolean,
    isSwinging: Boolean = false,
    cache: CatPathCache
) {
    val elbowBack = if (isSwinging) 2.4f * scale else 1.4f * scale
    val elbow = Offset(
        x = (shoulder.x * 0.58f + paw.x * 0.42f) - elbowBack,
        y = shoulder.y * 0.52f + paw.y * 0.48f
    )
    val topHalfW = 4.3f * scale
    val wristHalfW = 2.15f * scale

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
            paw.x + 4.8f * scale, paw.y - 1.8f * scale,
            paw.x + 5.0f * scale, paw.y + 1.8f * scale,
            paw.x + 1.3f * scale, paw.y + 1.9f * scale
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

    if (!isFarLeg) {
        clipPath(legPath) {
            val hairStroke = (0.48f * scale).coerceAtLeast(0.42f)
            for (k in 0..5) {
                val frac = k / 5f
                val fx = elbow.x * (1f - frac * 0.5f) + paw.x * (frac * 0.5f) + (if (k % 2 == 0) 0.9f else -0.9f) * scale
                val fy = shoulder.y + frac * (paw.y - shoulder.y) * 0.72f
                drawLine(
                    color = GingerTabbyPalette.FurDeep.copy(alpha = 0.35f),
                    start = Offset(fx, fy),
                    end = Offset(fx + 0.4f * scale, fy + 2.1f * scale),
                    strokeWidth = hairStroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

// =================================================================================================
// STUDYING AT DESK, COMPUTER + KEYBOARD SARCASTIC TYPING, BUTTERFLIES & SOAP BUBBLES
// =================================================================================================

private fun DrawScope.drawStudyingDeskAction(
    scale: Float,
    breath: Float,
    motionPhase: Float,
    catState: FocusCatState,
    exprPhase: Float,
    cache: CatPathCache
) {
    // 1. Cat seated attentively behind the cozy mini desk (uses active coat skin!)
    val bobY = sin(motionPhase * 0.55f) * 1.45f * scale
    val headBendY = catState.headBendAmount.coerceIn(0f, 1f) * 3.8f * scale
    val focusBlink = if (((motionPhase * 0.14f) % 1f) > 0.90f) 0.9f else catState.blinkAmount
    val studyCatState = catState.copy(
        blinkAmount = focusBlink,
        lookX = 0.12f,
        lookY = 0.36f,
        expression = if (catState.isPurring) FocusCatExpression.HAPPY_SQUINT else FocusCatExpression.NEUTRAL
    )

    drawVolumetricSittingBody(
        scale = scale,
        breath = breath * 0.45f,
        hideRightFrontLeg = true,
        hideLeftFrontLeg = true,
        cache = cache
    )

    // 2. Cozy mini wooden desk surface in front of the cat
    val deskTopY = -12.6f * scale
    val deskW = 66f * scale
    val deskH = 8.4f * scale
    val legW = 4.2f * scale
    val deskLeft = -deskW * 0.5f

    // Desk legs
    drawRoundRect(
        color = Color(0xFF4C2E1B),
        topLeft = Offset(deskLeft + 4.8f * scale, deskTopY + deskH - 1f * scale),
        size = Size(legW, 10.6f * scale),
        cornerRadius = CornerRadius(1.4f * scale, 1.4f * scale)
    )
    drawRoundRect(
        color = Color(0xFF4C2E1B),
        topLeft = Offset(-deskLeft - 4.8f * scale - legW, deskTopY + deskH - 1f * scale),
        size = Size(legW, 10.6f * scale),
        cornerRadius = CornerRadius(1.4f * scale, 1.4f * scale)
    )
    // Desk front edge shadow apron
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF7D4E2F), Color(0xFF5A3620)),
            startY = deskTopY + 3.0f * scale,
            endY = deskTopY + deskH
        ),
        topLeft = Offset(deskLeft, deskTopY + 2.4f * scale),
        size = Size(deskW, deskH),
        cornerRadius = CornerRadius(2.4f * scale, 2.4f * scale)
    )
    // Desk top wood surface
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFC28E62), Color(0xFFA06B42), Color(0xFF885633)),
            startY = deskTopY - 2.2f * scale,
            endY = deskTopY + 4.4f * scale
        ),
        topLeft = Offset(deskLeft - 1.5f * scale, deskTopY - 2.2f * scale),
        size = Size(deskW + 3f * scale, 6.4f * scale),
        cornerRadius = CornerRadius(2.4f * scale, 2.4f * scale)
    )
    // Subtle wood grain sheen
    drawLine(
        color = Color(0xFFE3B98E).copy(alpha = 0.45f),
        start = Offset(deskLeft + 6f * scale, deskTopY - 0.8f * scale),
        end = Offset(-deskLeft - 6f * scale, deskTopY - 0.8f * scale),
        strokeWidth = 0.9f * scale,
        cap = StrokeCap.Round
    )

    // 3. Open lined notebook on the desk
    val nbW = 36f * scale
    val nbH = 12.6f * scale
    val nbX = -nbW * 0.5f + 1.5f * scale
    val nbY = deskTopY - 6.8f * scale

    // Hardcover backing
    drawRoundRect(
        color = Color(0xFF5E7E6C),
        topLeft = Offset(nbX - 1.8f * scale, nbY + 0.6f * scale),
        size = Size(nbW + 3.6f * scale, nbH + 0.8f * scale),
        cornerRadius = CornerRadius(2.0f * scale, 2.0f * scale)
    )
    // Left page
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFFFFCF4), Color(0xFFF3ECDD)),
            startX = nbX,
            endX = nbX + nbW * 0.5f
        ),
        topLeft = Offset(nbX, nbY),
        size = Size(nbW * 0.5f - 0.4f * scale, nbH),
        cornerRadius = CornerRadius(1.5f * scale, 1.5f * scale)
    )
    // Right page
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFEFE6D6), Color(0xFFFFFCF4)),
            startX = nbX + nbW * 0.5f,
            endX = nbX + nbW
        ),
        topLeft = Offset(nbX + nbW * 0.5f + 0.4f * scale, nbY),
        size = Size(nbW * 0.5f - 0.4f * scale, nbH),
        cornerRadius = CornerRadius(1.5f * scale, 1.5f * scale)
    )
    // Spine shadow
    drawLine(
        color = Color(0xFF9C8D78).copy(alpha = 0.6f),
        start = Offset(nbX + nbW * 0.5f, nbY + 0.5f * scale),
        end = Offset(nbX + nbW * 0.5f, nbY + nbH - 0.5f * scale),
        strokeWidth = 1.1f * scale
    )
    // Cute coral bookmark ribbon hanging over bottom edge
    val bmPath = cache.detail.apply {
        reset()
        moveTo(nbX + nbW * 0.5f - 1.6f * scale, nbY)
        lineTo(nbX + nbW * 0.5f + 1.6f * scale, nbY)
        lineTo(nbX + nbW * 0.5f + 1.6f * scale, nbY + nbH + 3.4f * scale)
        lineTo(nbX + nbW * 0.5f, nbY + nbH + 1.8f * scale)
        lineTo(nbX + nbW * 0.5f - 1.6f * scale, nbY + nbH + 3.4f * scale)
        close()
    }
    drawPath(bmPath, color = Color(0xFFE86C72))

    // Ruled lines & cute scribbled notes on both pages
    for (row in 0..3) {
        val ly = nbY + (2.5f + row * 2.4f) * scale
        drawLine(
            color = Color(0xFFB5C7D4).copy(alpha = 0.55f),
            start = Offset(nbX + 2.2f * scale, ly),
            end = Offset(nbX + nbW * 0.5f - 2.6f * scale, ly),
            strokeWidth = 0.55f * scale
        )
        drawLine(
            color = Color(0xFFB5C7D4).copy(alpha = 0.55f),
            start = Offset(nbX + nbW * 0.5f + 2.6f * scale, ly),
            end = Offset(nbX + nbW - 2.2f * scale, ly),
            strokeWidth = 0.55f * scale
        )
        // Tiny ink scribbles
        val leftLen = if (row % 2 == 0) 9.5f else 6.8f
        drawLine(
            color = Color(0xFF4F5D6B).copy(alpha = 0.72f),
            start = Offset(nbX + 2.6f * scale, ly - 0.5f * scale),
            end = Offset(nbX + (2.6f + leftLen) * scale, ly - 0.5f * scale),
            strokeWidth = 0.72f * scale,
            cap = StrokeCap.Round
        )
        if (row <= 2) {
            val rightLen = when (row) {
                0 -> 10.2f
                1 -> 7.4f
                else -> 3.0f + ((sin(motionPhase * 0.8f) * 0.5f + 0.5f) * 6.0f)
            }
            drawLine(
                color = Color(0xFF4F5D6B).copy(alpha = 0.72f),
                start = Offset(nbX + nbW * 0.5f + 3.0f * scale, ly - 0.5f * scale),
                end = Offset(nbX + nbW * 0.5f + (3.0f + rightLen) * scale, ly - 0.5f * scale),
                strokeWidth = 0.72f * scale,
                cap = StrokeCap.Round
            )
        }
    }

    // 4. Both plush paws remain completely still, firmly planted on the open notebook
    val leftPawPos = Offset(-12.0f * scale, deskTopY - 2.6f * scale)
    val rightPawPos = Offset(12.0f * scale, deskTopY - 2.6f * scale)

    // Left resting paw
    drawTaperedLimbPath(
        p0 = Offset(-9.5f * scale, -22.5f * scale),
        ctrl = Offset(-13.0f * scale, -18.0f * scale),
        p1 = leftPawPos,
        startHalfW = 3.8f * scale,
        endHalfW = 3.0f * scale,
        topColor = GingerTabbyPalette.FurHighlight,
        midColor = GingerTabbyPalette.FurBase,
        shadowColor = GingerTabbyPalette.CreamLight,
        path = cache.leg
    )
    drawSoftPlushPaw(center = leftPawPos, rx = 4.4f * scale, ry = 3.0f * scale, scale = scale)

    // Right resting paw (completely still)
    drawTaperedLimbPath(
        p0 = Offset(9.5f * scale, -22.5f * scale),
        ctrl = Offset(13.0f * scale, -18.0f * scale),
        p1 = rightPawPos,
        startHalfW = 3.8f * scale,
        endHalfW = 3.0f * scale,
        topColor = GingerTabbyPalette.FurSunlit,
        midColor = GingerTabbyPalette.FurBase,
        shadowColor = GingerTabbyPalette.CreamLight,
        path = cache.leg
    )
    drawSoftPlushPaw(center = rightPawPos, rx = 4.4f * scale, ry = 3.0f * scale, scale = scale)

    // 5. Attentively leaning head gently bobbing over the notebook
    drawVolumetricFrontHead(
        center = Offset(0f, -35.8f * scale + bobY + headBendY),
        radius = 16.2f * scale,
        catState = studyCatState,
        isSuspiciousMode = false,
        isMiniIcon = false,
        lickPhase = exprPhase,
        exprPhase = exprPhase,
        cache = cache
    )

    // 6. Floating tiny golden focus sparks / dots
    for (i in 0..2) {
        val u = ((catState.propPhase + i * 0.33f) % 1f + 1f) % 1f
        val fade = sin(u * PI.toFloat()).coerceIn(0f, 1f)
        val sx = (if (i == 0) -24f else if (i == 1) 24f else 18f) * scale + sin(u * TWO_PI) * 2.5f * scale
        val sy = (-44f - i * 4f - u * 12f) * scale
        if (i == 1) {
            drawFourPointStar(
                center = Offset(sx, sy),
                radius = 3.4f * scale,
                color = GingerTabbyPalette.StarGold.copy(alpha = fade * 0.90f),
                path = cache.detail
            )
        } else {
            drawCircle(
                color = (if (i == 0) GingerTabbyPalette.FurSunlit else Color(0xFF9BE8FF)).copy(alpha = fade * 0.85f),
                radius = 1.6f * scale,
                center = Offset(sx, sy)
            )
        }
    }
}

// =================================================================================================
// COZY TEA / MATCHA SIP (Warm ceramic mug with heart decal, rising steam curls, 3-beat sip loop)
// =================================================================================================

private fun DrawScope.drawCozySipAction(
    scale: Float,
    breath: Float,
    motionPhase: Float,
    catState: FocusCatState,
    exprPhase: Float,
    cache: CatPathCache
) {
    // Smooth 3-beat cycle over propPhase (0..1):
    // 0.00..0.34: lean gently toward mug with calm eyes & paws resting near cup
    // 0.34..0.70: lift & tilt mug slightly to sip with happy ^ ^ squint eyes & heart puff
    // 0.70..1.00: set mug back down & blink contentedly
    val p = ((catState.propPhase % 1f) + 1f) % 1f
    val sipAmount = when {
        p < 0.34f -> 0f
        p < 0.46f -> {
            val u = (p - 0.34f) / 0.12f
            u * u * (3f - 2f * u)
        }
        p < 0.62f -> 1f
        p < 0.74f -> {
            val u = 1f - (p - 0.62f) / 0.12f
            u * u * (3f - 2f * u)
        }
        else -> 0f
    }
    val leanIn = when {
        p < 0.34f -> sin((p / 0.34f) * (PI.toFloat() * 0.5f)) * 0.45f
        p < 0.74f -> 0.45f + sipAmount * 0.55f
        else -> (1f - (p - 0.74f) / 0.26f) * 0.45f
    }
    val isSipping = sipAmount > 0.35f
    val relaxedBlink = !isSipping && p in 0.84f..0.92f
    val earTwitch = if (p in 0.76f..0.84f) sin(((p - 0.76f) / 0.08f) * PI.toFloat()) * 0.55f else catState.earTwitch

    val sipCatState = catState.copy(
        expression = when {
            catState.isPurring || isSipping -> FocusCatExpression.HAPPY_SQUINT
            else -> FocusCatExpression.NEUTRAL
        },
        blinkAmount = if (relaxedBlink) 0.9f else catState.blinkAmount,
        earTwitch = earTwitch,
        lookX = 0f,
        lookY = if (isSipping) 0f else 0.28f
    )

    // 1. Seated plush cat body (uses active coat skin via GingerTabbyPalette!)
    drawVolumetricSittingBody(
        scale = scale,
        breath = breath * 0.5f,
        hideLeftFrontLeg = true,
        hideRightFrontLeg = true,
        cache = cache
    )

    // 2. Cute head leaning softly down toward the upright centered ceramic mug
    val headRadius = 16.4f * scale
    val headRy = headRadius * 0.96f
    val headY = (-37.2f + leanIn * 2.2f + catState.headBendAmount.coerceIn(0f, 1f) * 3.4f) * scale
    drawVolumetricFrontHead(
        center = Offset(0f, headY),
        radius = headRadius,
        catState = sipCatState,
        isSuspiciousMode = false,
        isMiniIcon = false,
        lickPhase = exprPhase,
        exprPhase = exprPhase,
        cache = cache
    )

    // Open mouth during sip phase: upper part stays clearly visible above the cup rim while rim meets lower part!
    val noseY = headY + headRy * 0.28f
    val sipOpenMouth = sipAmount.coerceIn(0f, 1f)
    if (sipOpenMouth > 0.2f) {
        val mw = (4.8f + sipOpenMouth * 1.4f) * scale
        val mh = (4.8f * sipOpenMouth) * scale
        val mTop = noseY + 1.8f * scale
        drawOval(
            color = GingerTabbyPalette.MouthInterior,
            topLeft = Offset(-mw * 0.5f, mTop),
            size = Size(mw, mh)
        )
        // Soft pink tongue inside open mouth
        drawOval(
            color = GingerTabbyPalette.TonguePink,
            topLeft = Offset(-mw * 0.34f, mTop + mh * 0.44f),
            size = Size(mw * 0.68f, mh * 0.48f)
        )
    }

    // 3. Warm ceramic mug kept PERFECTLY CENTERED & UPRIGHT (0 deg, NO tilt!)
    val mugW = 20.0f * scale
    val mugH = 14.8f * scale
    val mugCenterX = 0f
    // Align top rim directly at lower part of open mouth at full sip (mouth top ~noseY+1.8, bottom ~noseY+6.6)
    val restRimY = -16.8f * scale
    val sipRimY = noseY + 4.9f * scale
    val mugRimY = restRimY + (sipRimY - restRimY) * sipAmount
    val mugCenterY = mugRimY + mugH * 0.5f

    // Paws hugging the sides of the mug (travel straight up smoothly with the upright mug!)
    val leftPaw = Offset(-mugW * 0.54f, mugCenterY + 0.6f * scale)
    val rightPaw = Offset(mugW * 0.54f, mugCenterY + 0.6f * scale)
    drawTaperedLimbPath(
        p0 = Offset(-8.5f * scale, -22.0f * scale),
        ctrl = Offset(-13.8f * scale, (-16.0f - sipAmount * 5.0f) * scale),
        p1 = leftPaw,
        startHalfW = 3.8f * scale,
        endHalfW = 3.0f * scale,
        topColor = GingerTabbyPalette.FurHighlight,
        midColor = GingerTabbyPalette.FurBase,
        shadowColor = GingerTabbyPalette.CreamLight,
        path = cache.leg
    )
    drawTaperedLimbPath(
        p0 = Offset(8.5f * scale, -22.0f * scale),
        ctrl = Offset(13.8f * scale, (-16.0f - sipAmount * 5.0f) * scale),
        p1 = rightPaw,
        startHalfW = 3.8f * scale,
        endHalfW = 3.0f * scale,
        topColor = GingerTabbyPalette.FurSunlit,
        midColor = GingerTabbyPalette.FurBase,
        shadowColor = GingerTabbyPalette.CreamLight,
        path = cache.leg
    )

    withTransform({
        translate(left = mugCenterX, top = mugCenterY)
    }) {
        // Rounded mug handle on right side with warm-taupe contrast outline
        val handlePath = cache.detail.apply {
            reset()
            moveTo(mugW * 0.44f, -mugH * 0.24f)
            cubicTo(
                mugW * 0.84f, -mugH * 0.24f,
                mugW * 0.84f, mugH * 0.24f,
                mugW * 0.44f, mugH * 0.24f
            )
        }
        drawPath(
            path = handlePath,
            color = Color(0xFF7D5A47),
            style = Stroke(width = 4.2f * scale, cap = StrokeCap.Round)
        )
        drawPath(
            path = handlePath,
            color = Color(0xFFE6C9B0),
            style = Stroke(width = 2.6f * scale, cap = StrokeCap.Round)
        )
        // Ceramic mug body (toasted latte-terracotta tone for crisp contrast against white chest bibs!)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFF6E3CE), Color(0xFFE4C09E), Color(0xFFC89672)),
                startY = -mugH * 0.5f,
                endY = mugH * 0.5f
            ),
            topLeft = Offset(-mugW * 0.5f, -mugH * 0.5f),
            size = Size(mugW, mugH),
            cornerRadius = CornerRadius(4.2f * scale, 4.2f * scale)
        )
        drawRoundRect(
            color = Color(0xFF7D5A47).copy(alpha = 0.82f),
            topLeft = Offset(-mugW * 0.5f, -mugH * 0.5f),
            size = Size(mugW, mugH),
            cornerRadius = CornerRadius(4.2f * scale, 4.2f * scale),
            style = Stroke(width = 1.05f * scale)
        )
        // Matcha tea surface & crisp top rim
        drawOval(
            color = Color(0xFF79AE6D),
            topLeft = Offset(-mugW * 0.44f, -mugH * 0.52f),
            size = Size(mugW * 0.88f, 3.6f * scale)
        )
        drawOval(
            color = Color(0xFF7D5A47).copy(alpha = 0.78f),
            topLeft = Offset(-mugW * 0.48f, -mugH * 0.54f),
            size = Size(mugW * 0.96f, 4.0f * scale),
            style = Stroke(width = 1.0f * scale)
        )
        // Tiny cute heart decal on the front of the mug
        drawHeartShape(
            center = Offset(0f, 1.3f * scale),
            sizePx = 5.6f * scale,
            color = Color(0xFFD95B72),
            path = cache.detail
        )
    }

    // Draw hugging paws in front of the mug sides with subtle dark outline so paws pop on white bibs
    drawSoftPlushPaw(center = leftPaw, rx = 3.9f * scale, ry = 3.0f * scale, scale = scale)
    drawSoftPlushPaw(center = rightPaw, rx = 3.9f * scale, ry = 3.0f * scale, scale = scale)

    // 4. Clear, softly curling steam wisps rising above the upright mug
    val steamBaseY = mugCenterY - mugH * 0.56f
    val steamBoost = if (isSipping) 1.3f else 1.0f
    for (i in 0..2) {
        val u = ((p * 2.1f + i * 0.33f) % 1f + 1f) % 1f
        val fade = sin(u * PI.toFloat()).coerceIn(0f, 1f) * 0.86f
        val sx = (-5.4f + i * 5.4f) * scale
        val rise = u * 17f * scale * steamBoost
        val sway = sin(u * TWO_PI + motionPhase * 0.4f + i) * 2.5f * scale
        val sp = cache.detail.apply {
            reset()
            moveTo(sx, steamBaseY - rise * 0.2f)
            cubicTo(
                sx + sway, steamBaseY - rise * 0.55f,
                sx - sway, steamBaseY - rise * 0.85f,
                sx + sway * 0.4f, steamBaseY - rise
            )
        }
        drawPath(
            path = sp,
            color = Color(0xFFEAF7FF).copy(alpha = fade),
            style = Stroke(width = 1.75f * scale, cap = StrokeCap.Round)
        )
    }

    // 5. Floating cozy heart puff during the happy sip beat!
    if (isSipping) {
        val hp = ((p - 0.34f) / 0.38f).coerceIn(0f, 1f)
        val ha = sin(hp * PI.toFloat()).coerceIn(0f, 1f)
        drawHeartShape(
            center = Offset(20f * scale + sin(hp * TWO_PI) * 2f * scale, (-44f - hp * 14f) * scale),
            sizePx = (6.4f + ha * 1.4f) * scale,
            color = GingerTabbyPalette.HeartCoral.copy(alpha = ha * 0.9f),
            path = cache.detail
        )
        drawFourPointStar(
            center = Offset(-21f * scale, (-42f - hp * 10f) * scale),
            radius = 3.2f * scale,
            color = GingerTabbyPalette.StarGold.copy(alpha = ha * 0.88f),
            path = cache.detail
        )
    }
}

private fun DrawScope.drawComputerKeyboardAction(
    center: Offset,
    stageW: Float,
    stageH: Float,
    scale: Float,
    catState: FocusCatState,
    breathPhase: Float,
    motionPhase: Float,
    exprPhase: Float,
    tailSway: Float,
    cache: CatPathCache
) {
    val alpha = catState.computerFadeAlpha.coerceIn(0f, 1f)
    if (alpha <= 0.01f) return
    val elapsed = catState.computerElapsedMs
    val msg = catState.computerMessage.ifEmpty { FocusCatEngine.SARCASTIC_COMPUTER_MESSAGES[0] }
    val typedCount = catState.computerTypedCount.coerceIn(0, msg.length)
    val typedText = if (typedCount > 0) msg.substring(0, typedCount) else ""

    // Exact shared timeline (zero gibberish! Real-time typing synced to FocusCatEngine):
    val lookEndMs = FocusCatEngine.COMPUTER_LOOK_END_MS
    val walkToStartMs = FocusCatEngine.COMPUTER_WALK_TO_KB_START_MS
    val walkToEndMs = FocusCatEngine.COMPUTER_WALK_TO_KB_END_MS
    val typeStartMs = FocusCatEngine.COMPUTER_TYPE_START_MS
    val typeEndMs = FocusCatEngine.computerTypeEndMs(msg.length)
    val walkBackStartMs = FocusCatEngine.computerWalkBackStartMs(msg.length)
    val walkBackEndMs = FocusCatEngine.computerWalkBackEndMs(msg.length)
    val msPerChar = FocusCatEngine.COMPUTER_MS_PER_CHAR

    val isLooking = elapsed in FocusCatEngine.COMPUTER_FADE_IN_MS until lookEndMs
    val isWalkingToKb = elapsed in walkToStartMs until walkToEndMs
    val isSettlingIn = elapsed in walkToEndMs until typeStartMs
    val isTyping = elapsed in typeStartMs until typeEndMs
    val isStandingUp = elapsed in typeEndMs until walkBackStartMs
    val isWalkingBack = elapsed in walkBackStartMs until walkBackEndMs
    val isHoldingMsg = elapsed >= walkBackEndMs

    // Soft ambient floor shadow beneath whole setup
    val shadowW = 122f * scale
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.56f * alpha), Color.Transparent),
            center = Offset(center.x + 6f * scale, center.y + 1.5f * scale),
            radius = shadowW * 0.52f
        ),
        topLeft = Offset(center.x + 6f * scale - shadowW * 0.52f, center.y - 3.5f * scale),
        size = Size(shadowW * 1.04f, 9.6f * scale)
    )

    // 1. Monitor raised slightly so the entire message stays crisp & unoccluded above the cat's ears
    val monW = (114f * scale).coerceAtMost(stageW * 0.64f)
    val monH = (39f * scale).coerceAtMost(stageH * 0.44f)
    val monX = (center.x - monW * 0.5f + 16f * scale).coerceAtMost(stageW - monW - 6f * scale)
    val monY = (center.y - monH - 36f * scale).coerceAtLeast(4f * scale)
    val bezel = 3.0f * scale

    // Subtle desk shelf strip grounding monitor + keyboard on a shared plane
    val kbW = (90f * scale).coerceAtMost(stageW * 0.58f)
    val kbH = 12.2f * scale
    val kbX = monX + (monW - kbW) * 0.5f
    val kbY = center.y - 22.0f * scale

    // Monitor stand neck & base (resting behind keyboard on desk)
    drawRoundRect(
        color = Color(0xFF474E5A).copy(alpha = alpha),
        topLeft = Offset(monX + monW * 0.5f - 5.5f * scale, monY + monH - 1f * scale),
        size = Size(11f * scale, (kbY - (monY + monH) + 3.5f * scale).coerceAtLeast(5f * scale)),
        cornerRadius = CornerRadius(1.5f * scale, 1.5f * scale)
    )
    drawRoundRect(
        color = Color(0xFF5D6573).copy(alpha = alpha),
        topLeft = Offset(monX + monW * 0.5f - 15f * scale, kbY - 2.2f * scale),
        size = Size(30f * scale, 3.4f * scale),
        cornerRadius = CornerRadius(1.7f * scale, 1.7f * scale)
    )

    // Subtle minimal tabletop bar under keyboard so the desk feels solid
    drawRoundRect(
        color = Color(0xFF393E48).copy(alpha = 0.55f * alpha),
        topLeft = Offset(kbX - 10f * scale, kbY + kbH - 1.5f * scale),
        size = Size(kbW + 20f * scale, 2.8f * scale),
        cornerRadius = CornerRadius(1.4f * scale, 1.4f * scale)
    )

    // Monitor outer shell (warm cream-gray retro bezel)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFE9E2D7).copy(alpha = alpha), Color(0xFFCEC5B8).copy(alpha = alpha)),
            startY = monY,
            endY = monY + monH
        ),
        topLeft = Offset(monX, monY),
        size = Size(monW, monH),
        cornerRadius = CornerRadius(5.5f * scale, 5.5f * scale)
    )
    drawRoundRect(
        color = Color(0xFF8C8175).copy(alpha = 0.75f * alpha),
        topLeft = Offset(monX, monY),
        size = Size(monW, monH),
        cornerRadius = CornerRadius(5.5f * scale, 5.5f * scale),
        style = Stroke(width = 1.0f * scale)
    )
    val ledColor = if (isTyping) Color(0xFFFFA84D) else Color(0xFF62E6A6)
    drawCircle(
        color = ledColor.copy(alpha = alpha),
        radius = 1.35f * scale,
        center = Offset(monX + monW - 7.5f * scale, monY + monH - 1.9f * scale)
    )

    // Screen interior (deep teal-slate CRT glow)
    val scrX = monX + bezel
    val scrY = monY + bezel
    val scrW = monW - bezel * 2f
    val scrH = monH - bezel * 2.2f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF15252C).copy(alpha = alpha), Color(0xFF0E181D).copy(alpha = alpha)),
            startY = scrY,
            endY = scrY + scrH
        ),
        topLeft = Offset(scrX, scrY),
        size = Size(scrW, scrH),
        cornerRadius = CornerRadius(3.2f * scale, 3.2f * scale)
    )
    drawLine(
        color = Color(0xFF7CE8D8).copy(alpha = 0.08f * alpha),
        start = Offset(scrX + 4f * scale, scrY + 2.5f * scale),
        end = Offset(scrX + scrW - 4f * scale, scrY + 2.5f * scale),
        strokeWidth = 1.2f * scale,
        cap = StrokeCap.Round
    )

    // Real-time typed sarcastic message ONLY (ZERO gibberish!)
    val showCursor = (elapsed / 420L) % 2L == 0L
    val cursorChar = if (showCursor) "_" else " "
    val displayFull = if (elapsed < typeStartMs) "> " else "> $typedText"
    drawWrappedTerminalText(
        text = displayFull,
        cursorSuffix = cursorChar,
        screenLeft = scrX + 4.5f * scale,
        screenTop = scrY + 3.0f * scale,
        screenWidth = scrW - 9.0f * scale,
        screenHeight = scrH - 5.2f * scale,
        baseTextSize = (7.2f * scale).coerceAtLeast(7f),
        color = (if (isTyping) Color(0xFFBDFCE4) else Color(0xFF9BF6D8)).copy(alpha = alpha)
    )

    // 2. Cute mechanical keyboard positioned on desk in front of monitor
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFDCD5C9).copy(alpha = alpha), Color(0xFFBEB5A6).copy(alpha = alpha)),
            startY = kbY,
            endY = kbY + kbH
        ),
        topLeft = Offset(kbX, kbY),
        size = Size(kbW, kbH),
        cornerRadius = CornerRadius(2.6f * scale, 2.6f * scale)
    )

    // Alternating left/right typing strike STRICTLY synchronized to each real typed character!
    val typeElapsed = (elapsed - typeStartMs).coerceAtLeast(0L)
    val charIdx = if (isTyping) (typeElapsed / msPerChar).toInt() else -1
    val charFrac = if (isTyping) (typeElapsed % msPerChar).toFloat() / msPerChar.toFloat() else 0f
    val strikePulse = if (isTyping) sin(charFrac * PI.toFloat()).coerceIn(0f, 1f) else 0f
    val leftActive = isTyping && (charIdx % 2 == 0)
    val rightActive = isTyping && (charIdx % 2 == 1)
    val leftStrike = if (leftActive) strikePulse else 0f
    val rightStrike = if (rightActive) strikePulse else 0f
    val activeLeftCol = if (leftActive) (0 + ((charIdx / 2) % 3)) else -1 // cols 0..2 (clearly visible outside left side!)
    val activeRightCol = if (rightActive) (7 + ((charIdx / 2) % 3)) else -1 // cols 7..9 (symmetrical outside right side!)

    val keyCols = 10
    val keyRows = 2
    val padX = 3.6f * scale
    val padY = 2.0f * scale
    val gap = 1.4f * scale
    val keyW = (kbW - padX * 2f - gap * (keyCols - 1)) / keyCols
    val keyH = (kbH - padY * 2f - gap * (keyRows - 1)) / keyRows

    for (r in 0 until keyRows) {
        for (c in 0 until keyCols) {
            val kx = kbX + padX + c * (keyW + gap)
            val ky = kbY + padY + r * (keyH + gap)
            val depressAmt = when {
                leftActive && r == 0 && c == activeLeftCol -> leftStrike
                rightActive && r == 0 && c == activeRightCol -> rightStrike
                else -> 0f
            }
            val keyPressY = depressAmt * 1.5f * scale
            val keyColor = when {
                depressAmt > 0.2f -> Color(0xFFFFD68A)
                r == 1 && c in 3..6 -> Color(0xFFF3ECE1)
                else -> Color(0xFFF9F6F0)
            }
            drawRoundRect(
                color = keyColor.copy(alpha = alpha),
                topLeft = Offset(kx, ky + keyPressY),
                size = Size(keyW, (keyH - depressAmt * 0.55f * scale).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(1.0f * scale, 1.0f * scale)
            )
        }
    }

    // Key target X coordinates for realistic paw-to-key contact (symmetrical & clearly outside torso!)
    val leftKeyColTarget = if (leftActive) activeLeftCol else 1
    val rightKeyColTarget = if (rightActive) activeRightCol else 8
    val leftKeyX = kbX + padX + leftKeyColTarget * (keyW + gap) + keyW * 0.5f
    val rightKeyX = kbX + padX + rightKeyColTarget * (keyW + gap) + keyW * 0.5f
    val keySurfaceY = kbY + padY + keyH * 1.10f

    // 3. Cat positions & smooth locomotion:
    // perchX -> walk right (4 legs!) -> sit rear-facing at keyboard typing -> stand -> walk left (4 legs!) -> hold sit at perchX
    val perchX = (monX - 20f * scale).coerceAtLeast(22f * scale)
    val kbCatX = kbX + kbW * 0.5f
    val smoothStep = { t: Float ->
        val c = t.coerceIn(0f, 1f)
        c * c * (3f - 2f * c)
    }

    val catStateForScene = catState.copy(
        lookX = when {
            isLooking -> 0.72f
            isHoldingMsg -> 0.35f
            else -> 0.55f
        },
        lookY = when {
            isLooking -> -0.20f
            isHoldingMsg -> -0.05f
            else -> 0.05f
        },
        expression = when {
            isHoldingMsg -> FocusCatExpression.SUSPICIOUS
            elapsed < lookEndMs -> FocusCatExpression.WIDE_PUPILS
            else -> FocusCatExpression.NEUTRAL
        }
    )

    when {
        isWalkingToKb -> {
            // Walk RIGHT on all 4 moving legs with rounded side-view head & plain swaying tail!
            val u = smoothStep((elapsed - walkToStartMs).toFloat() / (walkToEndMs - walkToStartMs).toFloat())
            val walkX = perchX + (kbCatX - perchX) * u
            val walkScale = 0.76f - u * 0.04f
            val walkPhase = ((elapsed - walkToStartMs).toFloat() / 210f) * PI.toFloat()
            withTransform({
                translate(left = walkX, top = center.y)
                scale(scaleX = walkScale, scaleY = walkScale, pivot = Offset.Zero)
            }) {
                drawPlushFurryTail(
                    pose = FocusCatPose.WALKING,
                    scale = scale,
                    tailSway = sin(walkPhase * 0.6f),
                    isPuffed = false,
                    cache = cache
                )
                drawVolumetricQuadrupedPose(
                    pose = FocusCatPose.WALKING,
                    scale = scale,
                    motionPhase = walkPhase,
                    catState = catStateForScene,
                    cache = cache
                )
            }
        }

        isSettlingIn || isTyping || isStandingUp -> {
            // Natural rear-facing seated cat sitting at the keyboard looking up at the monitor!
            val settleDip = when {
                isSettlingIn -> (1f - smoothStep((elapsed - walkToEndMs).toFloat() / (typeStartMs - walkToEndMs).toFloat())) * 3.0f * scale
                isStandingUp -> smoothStep((elapsed - typeEndMs).toFloat() / (walkBackStartMs - typeEndMs).toFloat()) * 2.5f * scale
                else -> 0f
            }
            val settleAlpha = when {
                isSettlingIn -> smoothStep((elapsed - walkToEndMs).toFloat() / (typeStartMs - walkToEndMs).toFloat())
                isStandingUp -> 1f - smoothStep((elapsed - typeEndMs).toFloat() / (walkBackStartMs - typeEndMs).toFloat()) * 0.85f
                else -> 1f
            }
            // During quick settle/stand transition, show faint quadruped fade behind rear seated pose for seamlessness
            if (isSettlingIn && settleAlpha < 0.75f) {
                val fade = (1f - settleAlpha).coerceIn(0f, 1f)
                withTransform({
                    translate(left = kbCatX, top = center.y)
                    scale(scaleX = 0.72f * (0.94f + fade * 0.06f), scaleY = 0.72f, pivot = Offset.Zero)
                }) {
                    drawVolumetricQuadrupedPose(
                        pose = FocusCatPose.WALKING,
                        scale = scale,
                        motionPhase = 0f,
                        catState = catStateForScene,
                        cache = cache
                    )
                }
            }
            drawRearTypingCat(
                catX = kbCatX,
                floorY = center.y + 1.8f * scale - settleDip,
                scale = scale,
                leftKeyX = leftKeyX,
                rightKeyX = rightKeyX,
                keySurfaceY = keySurfaceY,
                leftStrike = leftStrike,
                rightStrike = rightStrike,
                isTyping = isTyping,
                breathPhase = breathPhase,
                tailPhase = if (isTyping) (typeElapsed / 380f) else (elapsed / 450f),
                alpha = alpha * settleAlpha.coerceAtLeast(0.25f),
                cache = cache
            )
        }

        isWalkingBack -> {
            // Stand & walk LEFT on all 4 moving legs back to perchX!
            val u = smoothStep((elapsed - walkBackStartMs).toFloat() / (walkBackEndMs - walkBackStartMs).toFloat())
            val walkX = kbCatX + (perchX - kbCatX) * u
            val walkScale = 0.72f + u * 0.04f
            val walkPhase = ((elapsed - walkBackStartMs).toFloat() / 210f) * PI.toFloat()
            withTransform({
                translate(left = walkX, top = center.y)
                scale(scaleX = -walkScale, scaleY = walkScale, pivot = Offset.Zero)
            }) {
                drawPlushFurryTail(
                    pose = FocusCatPose.WALKING,
                    scale = scale,
                    tailSway = sin(walkPhase * 0.6f),
                    isPuffed = false,
                    cache = cache
                )
                drawVolumetricQuadrupedPose(
                    pose = FocusCatPose.WALKING,
                    scale = scale,
                    motionPhase = walkPhase,
                    catState = catStateForScene,
                    cache = cache
                )
            }
        }

        else -> {
            // Sitting calmly at perchX watching monitor appear (before) or smugly holding message (after)
            withTransform({
                translate(left = perchX, top = center.y)
                scale(scaleX = 0.78f, scaleY = 0.78f, pivot = Offset.Zero)
            }) {
                drawPlushFurryTail(
                    pose = FocusCatPose.SITTING,
                    scale = scale,
                    tailSway = tailSway * 1.1f,
                    isPuffed = false,
                    cache = cache
                )
                drawVolumetricSittingBody(
                    scale = scale,
                    breath = sin(breathPhase) * 0.45f,
                    cache = cache
                )
                drawVolumetricFrontHead(
                    center = Offset(0f, -38.5f * scale),
                    radius = 16.4f * scale,
                    catState = catStateForScene,
                    isSuspiciousMode = false,
                    isMiniIcon = false,
                    lickPhase = exprPhase,
                    exprPhase = exprPhase,
                    cache = cache
                )
            }
        }
    }
}

/**
 * Natural rear-facing seated cat sitting at the keyboard looking up at the monitor.
 * Shows tucked hind legs/haunches at the back, plain smooth curved tail behind,
 * rounded back with dorsal tabby stripes, back of rounded head & ears with soft CRT rim light,
 * and alternating front paws reaching out directly onto the struck keyboard keys.
 * Uses only [GingerTabbyPalette] so every fur skin preset applies seamlessly.
 */
private fun DrawScope.drawRearTypingCat(
    catX: Float,
    floorY: Float,
    scale: Float,
    leftKeyX: Float,
    rightKeyX: Float,
    keySurfaceY: Float,
    leftStrike: Float,
    rightStrike: Float,
    isTyping: Boolean,
    breathPhase: Float,
    tailPhase: Float,
    alpha: Float,
    cache: CatPathCache
) {
    val breath = sin(breathPhase) * 0.45f * scale
    val headBob = if (isTyping) (leftStrike + rightStrike) * 0.85f * scale else 0f

    // 1. Contact shadow beneath seated haunches
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.58f * alpha), Color.Transparent),
            center = Offset(catX, floorY + 0.6f * scale),
            radius = 22f * scale
        ),
        topLeft = Offset(catX - 22f * scale, floorY - 3.6f * scale),
        size = Size(44f * scale, 8.2f * scale)
    )

    // 2. Front arms & plush paws resting directly onto the keyboard keys (natural gentle tap, zero high waving!)
    val leftShoulder = Offset(catX - 9.2f * scale, floorY - 13.5f * scale + breath * 0.5f)
    val rightShoulder = Offset(catX + 9.2f * scale, floorY - 13.5f * scale + breath * 0.5f)
    val lpTargetY = keySurfaceY + (if (isTyping) leftStrike * 1.5f * scale - 1.6f * scale else -0.8f * scale)
    val rpTargetY = keySurfaceY + (if (isTyping) rightStrike * 1.5f * scale - 1.6f * scale else -0.8f * scale)
    val lpX = leftKeyX.coerceIn(catX - 28f * scale, catX - 15.5f * scale)
    val rpX = rightKeyX.coerceIn(catX + 15.5f * scale, catX + 28f * scale)

    // Left arm & paw
    drawTaperedLimbPath(
        p0 = leftShoulder,
        ctrl = Offset((leftShoulder.x + lpX) * 0.5f - 2.0f * scale, (leftShoulder.y + lpTargetY) * 0.5f - 0.8f * scale),
        p1 = Offset(lpX, lpTargetY),
        startHalfW = 3.2f * scale,
        endHalfW = 2.5f * scale,
        topColor = GingerTabbyPalette.FurMid.copy(alpha = alpha),
        midColor = GingerTabbyPalette.FurBase.copy(alpha = alpha),
        shadowColor = GingerTabbyPalette.CreamLight.copy(alpha = alpha),
        path = cache.leg
    )
    drawSoftPlushPaw(
        center = Offset(lpX, lpTargetY),
        rx = 3.7f * scale,
        ry = 2.5f * scale,
        scale = scale
    )

    // Right arm & paw
    drawTaperedLimbPath(
        p0 = rightShoulder,
        ctrl = Offset((rightShoulder.x + rpX) * 0.5f + 2.0f * scale, (rightShoulder.y + rpTargetY) * 0.5f - 0.8f * scale),
        p1 = Offset(rpX, rpTargetY),
        startHalfW = 3.2f * scale,
        endHalfW = 2.5f * scale,
        topColor = GingerTabbyPalette.FurMid.copy(alpha = alpha),
        midColor = GingerTabbyPalette.FurBase.copy(alpha = alpha),
        shadowColor = GingerTabbyPalette.CreamLight.copy(alpha = alpha),
        path = cache.leg
    )
    drawSoftPlushPaw(
        center = Offset(rpX, rpTargetY),
        rx = 3.7f * scale,
        ry = 2.5f * scale,
        scale = scale
    )

    // 3. Plain smooth curved tail sweeping low & outward LEFT below the desk line (clear of keyboard & left paw!)
    val sway = sin(tailPhase) * (if (isTyping) 2.6f else 1.8f) * scale
    val tailBase = Offset(catX - 5.0f * scale, floorY - 2.2f * scale)
    val tailPath = cache.tail.apply {
        reset()
        moveTo(tailBase.x, tailBase.y)
        cubicTo(
            tailBase.x - 14f * scale, tailBase.y + 1.8f * scale,
            tailBase.x - 26f * scale + sway * 0.6f, tailBase.y - 1.5f * scale,
            tailBase.x - 30f * scale + sway, tailBase.y - 8.5f * scale
        )
    }
    drawPath(
        path = tailPath,
        color = GingerTabbyPalette.FurShadow.copy(alpha = alpha),
        style = Stroke(width = 6.2f * scale, cap = StrokeCap.Round)
    )
    drawPath(
        path = tailPath,
        brush = Brush.linearGradient(
            colors = listOf(GingerTabbyPalette.FurBase.copy(alpha = alpha), GingerTabbyPalette.FurHighlight.copy(alpha = alpha)),
            start = tailBase,
            end = Offset(tailBase.x - 20f * scale, tailBase.y - 19f * scale)
        ),
        style = Stroke(width = 4.9f * scale, cap = StrokeCap.Round)
    )

    // 4. Tiny tucked cream hind heels peeking subtly at lower outer rear edges
    drawOval(
        color = GingerTabbyPalette.CreamWarm.copy(alpha = 0.92f * alpha),
        topLeft = Offset(catX - 13.8f * scale, floorY - 3.4f * scale),
        size = Size(6.8f * scale, 3.8f * scale)
    )
    drawOval(
        color = GingerTabbyPalette.CreamWarm.copy(alpha = 0.92f * alpha),
        topLeft = Offset(catX + 7.0f * scale, floorY - 3.4f * scale),
        size = Size(6.8f * scale, 3.8f * scale)
    )

    // 5. Pear-shaped seated back & torso (wider at tucked hind haunches, tapering smoothly to shoulders)
    val bodyPath = cache.body.apply {
        reset()
        moveTo(catX, floorY - 19.2f * scale + breath)
        cubicTo(
            catX + 8.8f * scale, floorY - 19.2f * scale + breath,
            catX + 12.2f * scale, floorY - 12.5f * scale,
            catX + 13.2f * scale, floorY - 5.2f * scale
        )
        cubicTo(
            catX + 13.6f * scale, floorY - 0.6f * scale,
            catX + 8.2f * scale, floorY + 0.8f * scale,
            catX, floorY + 0.8f * scale
        )
        cubicTo(
            catX - 8.2f * scale, floorY + 0.8f * scale,
            catX - 13.6f * scale, floorY - 0.6f * scale,
            catX - 13.2f * scale, floorY - 5.2f * scale
        )
        cubicTo(
            catX - 12.2f * scale, floorY - 12.5f * scale,
            catX - 8.8f * scale, floorY - 19.2f * scale + breath,
            catX, floorY - 19.2f * scale + breath
        )
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                GingerTabbyPalette.FurHighlight.copy(alpha = alpha),
                GingerTabbyPalette.FurBase.copy(alpha = alpha),
                GingerTabbyPalette.FurMid.copy(alpha = alpha),
                GingerTabbyPalette.FurShadow.copy(alpha = alpha)
            ),
            startY = floorY - 20f * scale,
            endY = floorY + 1f * scale
        )
    )

    clipPath(bodyPath) {
        // Subtle tucked hind-leg / thigh bulge shading on lower left & right sides
        for (side in intArrayOf(-1, 1)) {
            val hcx = catX + side * 8.6f * scale
            val hcy = floorY - 5.6f * scale
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(GingerTabbyPalette.FurHighlight.copy(alpha = 0.48f * alpha), Color.Transparent),
                    center = Offset(hcx, hcy - 1.5f * scale),
                    radius = 7.0f * scale
                ),
                topLeft = Offset(hcx - 6.5f * scale, hcy - 6.5f * scale),
                size = Size(13f * scale, 12f * scale)
            )
            // Soft curved haunch crease line showing bent tucked hind legs!
            val crease = cache.detail.apply {
                reset()
                moveTo(catX + side * 12.6f * scale, floorY - 8.8f * scale)
                quadraticTo(
                    catX + side * 6.4f * scale, floorY - 6.8f * scale,
                    catX + side * 5.2f * scale, floorY - 0.8f * scale
                )
            }
            drawPath(
                path = crease,
                color = GingerTabbyPalette.FurDeep.copy(alpha = 0.34f * alpha),
                style = Stroke(width = 1.25f * scale, cap = StrokeCap.Round)
            )
        }
        // Soft dorsal tabby stripes down the spine & shoulders (active skin color!)
        for (idx in 0..2) {
            val sy = floorY - (14.5f - idx * 4.2f) * scale
            val sw = (6.8f + idx * 1.1f) * scale
            val sp = cache.detail.apply {
                reset()
                moveTo(catX - sw, sy)
                quadraticTo(catX, sy + 1.8f * scale, catX + sw, sy)
            }
            drawFeatheredStripe(sp, width = 2.4f * scale, scale = scale)
        }
    }

    // 6. Rear view of rounded circular head + ears facing the computer monitor!
    val headCy = floorY - 22.8f * scale + headBob * 0.6f + breath * 0.5f
    val headRx = 10.6f * scale
    val headRy = 9.0f * scale

    // Back of rounded ears (NO pink inner ear facing camera — genuine back-of-head view!)
    for (side in intArrayOf(-1, 1)) {
        val ebx = catX + side * headRx * 0.56f
        val eby = headCy - headRy * 0.54f
        withTransform({ rotate(degrees = side * 14f, pivot = Offset(ebx, eby)) }) {
            val earPath = cache.secondary.apply {
                reset()
                moveTo(ebx - 4.4f * scale, eby + 2.0f * scale)
                cubicTo(
                    ebx - 3.6f * scale, eby - 3.2f * scale,
                    ebx - 1.2f * scale, eby - 7.8f * scale,
                    ebx, eby - 7.5f * scale
                )
                cubicTo(
                    ebx + 1.2f * scale, eby - 7.8f * scale,
                    ebx + 3.6f * scale, eby - 3.2f * scale,
                    ebx + 4.4f * scale, eby + 2.0f * scale
                )
                close()
            }
            drawPath(
                path = earPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GingerTabbyPalette.FurSunlit.copy(alpha = alpha),
                        GingerTabbyPalette.FurBase.copy(alpha = alpha),
                        GingerTabbyPalette.FurMid.copy(alpha = alpha)
                    ),
                    startY = eby - 7.8f * scale,
                    endY = eby + 2f * scale
                )
            )
            // Soft CRT screen rim-light kissing ear outer tip
            drawLine(
                color = Color(0xFF9BF6D8).copy(alpha = (if (isTyping) 0.42f else 0.25f) * alpha),
                start = Offset(ebx - 2.6f * scale, eby - 4.6f * scale),
                end = Offset(ebx, eby - 7.4f * scale),
                strokeWidth = 1.15f * scale,
                cap = StrokeCap.Round
            )
        }
    }

    // Tiny cute whisker tips peeking past left & right cheeks (unmistakable rear-cat charm!)
    for (side in intArrayOf(-1, 1)) {
        for (k in 0..1) {
            val wy = headCy + (1.6f + k * 2.1f) * scale
            val wx0 = catX + side * headRx * 0.90f
            val wx1 = catX + side * (headRx + 4.2f * scale)
            drawLine(
                color = GingerTabbyPalette.CreamLight.copy(alpha = 0.72f * alpha),
                start = Offset(wx0, wy),
                end = Offset(wx1, wy + (k - 0.3f) * 0.8f * scale),
                strokeWidth = (0.75f * scale).coerceAtLeast(0.6f),
                cap = StrokeCap.Round
            )
        }
    }

    // Back of rounded circular head
    val headPath = cache.head.apply {
        reset()
        moveTo(catX, headCy - headRy)
        cubicTo(catX + headRx * 0.74f, headCy - headRy, catX + headRx * 1.04f, headCy - headRy * 0.32f, catX + headRx * 1.03f, headCy + headRy * 0.16f)
        cubicTo(catX + headRx * 0.98f, headCy + headRy * 0.76f, catX + headRx * 0.50f, headCy + headRy * 1.02f, catX, headCy + headRy)
        cubicTo(catX - headRx * 0.50f, headCy + headRy * 1.02f, catX - headRx * 0.98f, headCy + headRy * 0.76f, catX - headRx * 1.03f, headCy + headRy * 0.16f)
        cubicTo(catX - headRx * 1.04f, headCy - headRy * 0.32f, catX - headRx * 0.74f, headCy - headRy, catX, headCy - headRy)
        close()
    }
    drawPath(
        path = headPath,
        brush = Brush.radialGradient(
            colors = listOf(
                GingerTabbyPalette.FurSunlit.copy(alpha = alpha),
                GingerTabbyPalette.FurHighlight.copy(alpha = alpha),
                GingerTabbyPalette.FurBase.copy(alpha = alpha),
                GingerTabbyPalette.FurMid.copy(alpha = alpha),
                GingerTabbyPalette.FurShadow.copy(alpha = alpha)
            ),
            center = Offset(catX, headCy - headRy * 0.45f),
            radius = headRx * 1.48f
        )
    )
    clipPath(headPath) {
        // Subtle crown/nape stripes on back of head
        for (i in -1..1) {
            val sx = catX + i * headRx * 0.24f
            val p = cache.detail.apply {
                reset()
                moveTo(sx, headCy - headRy * 0.88f)
                quadraticTo(sx * 0.98f + catX * 0.02f, headCy - headRy * 0.32f, sx, headCy + headRy * 0.05f)
            }
            drawFeatheredStripe(p, width = 1.9f * scale, scale = scale)
        }
        // Soft CRT glow rim kissing top curve of head
        drawArc(
            color = Color(0xFF9BF6D8).copy(alpha = (if (isTyping) 0.44f else 0.26f) * alpha),
            startAngle = 208f,
            sweepAngle = 124f,
            useCenter = false,
            topLeft = Offset(catX - headRx * 0.95f, headCy - headRy * 0.96f),
            size = Size(headRx * 1.90f, headRy * 1.25f),
            style = Stroke(width = 1.55f * scale, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawWrappedTerminalText(
    text: String,
    cursorSuffix: String,
    screenLeft: Float,
    screenTop: Float,
    screenWidth: Float,
    screenHeight: Float,
    baseTextSize: Float,
    color: Color
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        this.color = color.toArgb()
        textSize = baseTextSize
    }
    fun wrapLines(full: String, p: Paint, maxW: Float): List<String> {
        val words = full.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (p.measureText(candidate) <= maxW || current.isEmpty()) {
                current = candidate
            } else {
                lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    // Measure & wrap using a stable cursor slot ("_") so blinking cursor never causes last-word reflow!
    val measureWithCursor = "${text}_"
    var sizePx = baseTextSize
    var measureLines = wrapLines(measureWithCursor, paint, screenWidth)
    while (sizePx > 6f && (measureLines.size * sizePx * 1.24f > screenHeight || measureLines.any { paint.measureText(it) > screenWidth })) {
        sizePx -= 0.6f
        paint.textSize = sizePx
        measureLines = wrapLines(measureWithCursor, paint, screenWidth)
    }
    val showCursorGlyph = cursorSuffix.trim().isNotEmpty()
    val lines = measureLines.toMutableList()
    if (lines.isNotEmpty() && lines.last().endsWith("_")) {
        val last = lines.last()
        lines[lines.lastIndex] = if (showCursorGlyph) {
            last
        } else {
            last.removeSuffix("_")
        }
    }

    val lineH = sizePx * 1.24f
    val totalH = lines.size * lineH
    val startY = screenTop + ((screenHeight - totalH).coerceAtLeast(0f) * 0.5f) + sizePx * 0.88f
    val native = drawContext.canvas.nativeCanvas
    native.save()
    native.clipRect(screenLeft - 1f, screenTop - 1f, screenLeft + screenWidth + 1f, screenTop + screenHeight + 1f)
    for (i in lines.indices) {
        native.drawText(lines[i], screenLeft, startY + i * lineH, paint)
    }
    native.restore()
}

private fun DrawScope.drawFlutteringFirefly(
    center: Offset,
    scale: Float,
    wingPhase: Float,
    path: Path,
    usePastelLavenderTint: Boolean = false
) {
    val wingFlap = sin(wingPhase) * 2.8f * scale
    val flapScale = (0.68f + 0.32f * cos(wingPhase)).coerceIn(0.42f, 1.0f)
    // Soft warm glow halo behind the butterfly
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                (if (usePastelLavenderTint) Color(0xFFE7B6FF) else GingerTabbyPalette.FireflyGlow).copy(alpha = 0.34f),
                Color.Transparent
            ),
            center = center,
            radius = 10.5f * scale
        ),
        radius = 10.5f * scale,
        center = center
    )
    // Colorful upper & lower butterfly wings
    val wingColors = if (usePastelLavenderTint) {
        listOf(Color(0xFFFFE0F0), Color(0xFFD5A6FF), Color(0xFF9DE6FF))
    } else {
        listOf(Color(0xFFFFD875), Color(0xFFFF9A5C), Color(0xFF7AD8FF))
    }
    for (side in intArrayOf(-1, 1)) {
        val upperWing = path.apply {
            reset()
            moveTo(center.x, center.y - 0.5f * scale)
            cubicTo(
                center.x + side * 4.5f * scale * flapScale, center.y - 7.8f * scale + wingFlap * 0.4f,
                center.x + side * 9.2f * scale * flapScale, center.y - 5.2f * scale + wingFlap * 0.6f,
                center.x + side * 6.8f * scale * flapScale, center.y + 0.6f * scale
            )
            close()
        }
        drawPath(
            upperWing,
            brush = Brush.radialGradient(
                colors = wingColors,
                center = Offset(center.x + side * 3.8f * scale * flapScale, center.y - 2.4f * scale),
                radius = 7.2f * scale
            )
        )
        val lowerWing = path.apply {
            reset()
            moveTo(center.x, center.y + 0.6f * scale)
            cubicTo(
                center.x + side * 5.8f * scale * flapScale, center.y + 1.2f * scale,
                center.x + side * 5.2f * scale * flapScale, center.y + 6.4f * scale - wingFlap * 0.3f,
                center.x + side * 1.2f * scale * flapScale, center.y + 4.4f * scale
            )
            close()
        }
        drawPath(
            lowerWing,
            color = (if (usePastelLavenderTint) Color(0xFFE7B6FF) else Color(0xFF8BE2FF)).copy(alpha = 0.84f)
        )
    }
    // Delicate butterfly body & antennae
    drawOval(
        color = Color(0xFF3E2414),
        topLeft = Offset(center.x - 1.1f * scale, center.y - 3.2f * scale),
        size = Size(2.2f * scale, 6.4f * scale)
    )
    for (side in intArrayOf(-1, 1)) {
        drawLine(
            color = Color(0xFFFFF4D2).copy(alpha = 0.85f),
            start = Offset(center.x + side * 0.5f * scale, center.y - 3.0f * scale),
            end = Offset(center.x + side * 2.4f * scale, center.y - 5.6f * scale),
            strokeWidth = (0.75f * scale).coerceAtLeast(0.55f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawFloatingSoapBubbles(
    primaryCenter: Offset,
    scale: Float,
    phase: Float
) {
    val specs = arrayOf(
        Triple(primaryCenter.x, primaryCenter.y, 5.4f * scale),
        Triple(primaryCenter.x - 15.0f * scale, primaryCenter.y + 8.0f * scale + cos(phase * 1.3f) * 2.4f * scale, 3.4f * scale),
        Triple(primaryCenter.x + 12.5f * scale, primaryCenter.y - 8.5f * scale + sin(phase * 1.5f + 1.2f) * 2.5f * scale, 2.9f * scale)
    )
    for ((bx, by, r) in specs) {
        val c = Offset(bx, by)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x18FFFFFF),
                    Color(0x389BE8FF),
                    Color(0x48F5A8FF)
                ),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
        drawCircle(
            color = Color(0xB8DDF6FF),
            radius = r,
            center = c,
            style = Stroke(width = (0.90f * scale).coerceAtLeast(0.65f))
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.86f),
            radius = r * 0.24f,
            center = Offset(bx - r * 0.36f, by - r * 0.36f)
        )
    }
}

private fun DrawScope.drawBubblePopBurst(
    center: Offset,
    progress: Float,
    scale: Float
) {
    val p = progress.coerceIn(0f, 1f)
    val fade = (1f - p).coerceIn(0f, 1f)
    // Expanding translucent pop shockwave ring
    drawCircle(
        color = Color(0xFFDDF6FF).copy(alpha = fade * 0.72f),
        radius = (5.4f + p * 12.5f) * scale,
        center = center,
        style = Stroke(width = (1.6f * (1f - p * 0.6f) * scale).coerceAtLeast(0.6f))
    )
    // 8 flying iridescent micro-droplets + radial burst lines
    for (i in 0..7) {
        val ang = i * (PI.toFloat() / 4f) + 0.22f
        val d0 = (3.5f + p * 8.5f) * scale
        val d1 = (6.2f + p * 14.5f) * scale
        val pStart = Offset(center.x + cos(ang) * d0, center.y + sin(ang) * d0)
        val pEnd = Offset(center.x + cos(ang) * d1, center.y + sin(ang) * d1)
        drawLine(
            color = Color(0xFFE6FAFF).copy(alpha = fade * 0.9f),
            start = pStart,
            end = pEnd,
            strokeWidth = (1.15f * scale).coerceAtLeast(0.6f),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = (if (i % 2 == 0) Color(0xFF9BE8FF) else Color(0xFFF5A8FF)).copy(alpha = fade * 0.92f),
            radius = (1.35f * (1f - p * 0.45f) * scale).coerceAtLeast(0.4f),
            center = pEnd
        )
    }
}

private fun DrawScope.drawAngryVeinMark(
    center: Offset,
    scale: Float,
    path: Path
) {
    val s = 3.2f * scale
    val stroke = (1.35f * scale).coerceAtLeast(0.8f)
    val c = Color(0xFFFF645C)
    for (rot in floatArrayOf(0f, 90f, 180f, 270f)) {
        withTransform({ rotate(degrees = rot, pivot = center) }) {
            val p = path.apply {
                reset()
                moveTo(center.x - s * 0.9f, center.y - s * 0.35f)
                quadraticTo(center.x - s * 0.35f, center.y - s * 0.35f, center.x - s * 0.35f, center.y - s * 0.9f)
            }
            drawPath(p, color = c, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
    }
}

private fun detectCatTouchZone(
    px: Float,
    py: Float,
    w: Float,
    h: Float,
    catState: FocusCatState,
    isQuizJudgeMode: Boolean,
    isEssentialReturnMode: Boolean
): CatTouchZone {
    if (w <= 1f || h <= 1f) return CatTouchZone.NONE
    val floorY = if (isQuizJudgeMode) h * 0.80f else h * 0.86f
    val catScale = when {
        isQuizJudgeMode -> minOf(h / 96f, w / 106f)
        isEssentialReturnMode -> minOf(h / 96f, w / 156f)
        else -> minOf(h / 100f, w / 162f)
    }
    val safeMarginX = (44f * catScale).coerceAtMost(w * 0.26f)
    val n = ((catState.positionX - 0.18f) / 0.64f).coerceIn(0f, 1f)
    val catX = if (isQuizJudgeMode || isEssentialReturnMode) w * 0.50f else safeMarginX + (w - safeMarginX * 2f) * n
    val flipX = if (catState.facingRight) 1f else -1f
    val lx = ((px - catX) / catScale) * flipX
    val ly = (py - floorY) / catScale

    val pose = catState.pose
    val isQuad = pose == FocusCatPose.WALKING || pose == FocusCatPose.RUNNING_TO_FOOD || pose == FocusCatPose.CROUCHING
    val isEat = pose == FocusCatPose.EATING
    val isStretch = pose == FocusCatPose.STRETCHING
    val isStudying = pose == FocusCatPose.STUDYING_DESK
    val isCozySip = pose == FocusCatPose.COZY_SIP
    val isComputer = pose == FocusCatPose.COMPUTER_KEYBOARD
    val isLoaf = pose == FocusCatPose.LOAFING || pose == FocusCatPose.KNEADING ||
        pose == FocusCatPose.SLEEPING || pose == FocusCatPose.FLOPPED_NAP

    // 1. Tail zone (checked first so touching the tail triggers real irritated puff & whip)
    val inTail = when {
        isQuad -> lx in -42f..-19f && ly in -52f..-14f
        isStretch -> lx in -40f..-21f && ly in -62f..-22f
        isEat -> lx in -42f..-22f && ly in -44f..-10f
        isLoaf -> lx in -34f..-18f && ly in -22f..-1f
        else -> lx in -36f..-16f && ly in -44f..-7f
    }
    if (inTail) return CatTouchZone.TAIL

    // 2. Head & Chin zones
    val headOffset = when {
        pose == FocusCatPose.SLEEPING || pose == FocusCatPose.FLOPPED_NAP -> Offset(14.5f, -18.0f)
        pose == FocusCatPose.LOAFING || pose == FocusCatPose.KNEADING -> Offset(13.8f, -27.2f)
        isStudying -> Offset(0f, -35.8f)
        isCozySip -> Offset(0f, -37.2f)
        isComputer -> Offset(-46f, -34.0f)
        isStretch -> Offset(22.0f, -25.0f)
        isEat -> Offset(23.5f, -21.0f)
        isQuad -> Offset(
            if (pose == FocusCatPose.RUNNING_TO_FOOD) 20.4f else 19.4f,
            if (pose == FocusCatPose.CROUCHING) -21.8f else -28.8f
        )
        else -> Offset(0f, -39.5f)
    }
    val hx = lx - headOffset.x
    val hy = ly - headOffset.y
    if (hx * hx + hy * hy <= 23f * 23f) {
        return if (hy > 7.5f) CatTouchZone.CHIN else CatTouchZone.HEAD
    }

    // 3. Belly, Paws & Back
    if (isStudying || isCozySip || isComputer) {
        if (lx in -34f..34f && ly in -36f..2f) return CatTouchZone.BACK
        return CatTouchZone.NONE
    }
    if (isQuad || isEat || isStretch) {
        if (ly in -11f..3.5f && lx in -24f..36f) return CatTouchZone.PAW
        if (ly in -19f..-8f && lx in -18f..18f) return CatTouchZone.BELLY
        if (ly in -38f..-17f && lx in -26f..22f) return CatTouchZone.BACK
        return CatTouchZone.NONE
    }
    if (isLoaf) {
        if (ly in -9f..3f && lx in 4f..26f && pose == FocusCatPose.KNEADING) return CatTouchZone.PAW
        if (lx in -26f..24f && ly in -30f..3f) return CatTouchZone.BACK
        return CatTouchZone.NONE
    }
    if (ly in -10f..4f && lx in -19f..20f) return CatTouchZone.PAW
    if (lx in -9f..9f && ly in -24f..-8f) return CatTouchZone.BELLY
    if (lx in -21f..21f && ly in -35f..2f) return CatTouchZone.BACK
    return CatTouchZone.NONE
}

@Composable
fun MiniButterflyIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    val cache = remember { CatPathCache() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val c = Offset(w * 0.5f, h * 0.52f)
        for (side in intArrayOf(-1, 1)) {
            val wing = cache.detail.apply {
                reset()
                moveTo(c.x, c.y - s * 0.04f)
                cubicTo(c.x + side * s * 0.24f, c.y - s * 0.42f, c.x + side * s * 0.48f, c.y - s * 0.26f, c.x + side * s * 0.34f, c.y + s * 0.08f)
                cubicTo(c.x + side * s * 0.30f, c.y + s * 0.34f, c.x + side * s * 0.08f, c.y + s * 0.30f, c.x, c.y + s * 0.12f)
                close()
            }
            drawPath(wing, color = tint)
        }
        drawLine(
            color = Color(0xFF2B1C10),
            start = Offset(c.x, c.y - s * 0.20f),
            end = Offset(c.x, c.y + s * 0.22f),
            strokeWidth = (s * 0.10f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun MiniBubbleIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = minOf(w, h) * 0.36f
        val c = Offset(w * 0.46f, h * 0.54f)
        drawCircle(
            color = tint.copy(alpha = 0.20f),
            radius = r,
            center = c
        )
        drawCircle(
            color = tint,
            radius = r,
            center = c,
            style = Stroke(width = (r * 0.28f).coerceAtLeast(1.2f))
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = r * 0.25f,
            center = Offset(c.x - r * 0.34f, c.y - r * 0.34f)
        )
        drawCircle(
            color = tint.copy(alpha = 0.85f),
            radius = r * 0.42f,
            center = Offset(w * 0.80f, h * 0.24f),
            style = Stroke(width = (r * 0.22f).coerceAtLeast(1.0f))
        )
    }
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
        drawDistinctFurStrands(CatFurMaps.STRETCH_BODY_HAIRS, originX = 0f, originY = dip * 0.4f, scale = scale)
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

    // 5. Relaxed forward-looking 3/4 head with soft happy stretch expression (head still!)
    drawVolumetricProfileHead(
        center = Offset(16.8f * scale, -20.8f * scale + dip * 0.5f),
        radius = 14.6f * scale,
        catState = catState.copy(blinkAmount = 0.82f), // Blissful cozy half-closed stretch eyes!
        headTiltDeg = 0f,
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
        drawDistinctFurStrands(CatFurMaps.EATING_BODY_HAIRS, originX = 0f, originY = 0f, scale = scale)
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
    isPuffed: Boolean = false,
    cache: CatPathCache
) {
    val isPuffedWrong = isPuffed || pose == FocusCatPose.QUIZ_WRONG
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

    // Individual delicate fur wisps along tail curve for plush realistic texture (plain tail: no tip spot or ring circles!)
    val tailHairW = (0.55f * scale).coerceAtLeast(0.45f)
    for (ti in 1..6) {
        val u = ti / 7f
        val pt = cubicPoint(Offset(baseX, baseY), c1, c2, tip, u)
        val side = if (ti % 2 == 0) 1f else -1f
        drawLine(
            color = GingerTabbyPalette.FurSunlit.copy(alpha = 0.56f),
            start = Offset(pt.x, pt.y),
            end = Offset(pt.x + side * 2.2f * scale, pt.y - 2.3f * scale),
            strokeWidth = tailHairW,
            cap = StrokeCap.Round
        )
    }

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
    exprPhase: Float = 0f,
    cache: CatPathCache
) {
    val scale = radius / 16.5f
    val rx = radius * 1.15f
    val ry = radius * 0.96f
    val expr = catState.expression
    val isTailMad = catState.isTailIrritated
    val isBellyGuard = catState.isBellyGuarded
    val isWrong = catState.pose == FocusCatPose.QUIZ_WRONG || expr == FocusCatExpression.CRINGE
    val isHappy = !isTailMad && !isBellyGuard && (
        catState.pose == FocusCatPose.QUIZ_HAPPY ||
            catState.mood == FocusCatMood.CELEBRATING ||
            expr == FocusCatExpression.HAPPY_SQUINT ||
            catState.headBendAmount > 0.14f
        )
    val isYawn = catState.pose == FocusCatPose.YAWNING || expr == FocusCatExpression.YAWNING
    val isBlep = expr == FocusCatExpression.BLEP
    val isLick = catState.isLickingLips || expr == FocusCatExpression.LICK_NOSE
    val isChirp = expr == FocusCatExpression.CHIRP || catState.pose == FocusCatPose.WATCHING_MOTH
    val isWide = expr == FocusCatExpression.WIDE_PUPILS || expr == FocusCatExpression.STARTLED || isBellyGuard
    val isDrowsy = !isWrong && !isHappy && !isTailMad && (expr == FocusCatExpression.DROWSY || catState.mood == FocusCatMood.SLEEPY)
    val headPetRelaxDeg = catState.headBendAmount.coerceIn(0f, 1f) * 11f

    // 1. Plush volumetric ears (soft fur outside, dusty-rose interior, wispy cream ear tufts)
    // Airplane ears flatten sharply when tail/belly annoyed; relax softly outward when petted on head!
    val leftEarAngle = when {
        isTailMad -> -44f
        isBellyGuard || isWrong -> -36f
        isYawn -> -24f
        isWide -> -8f - catState.earTwitch * 8f
        else -> -14f - headPetRelaxDeg - catState.earTwitch * 9f
    }
    val rightEarAngle = when {
        isTailMad -> 44f
        isBellyGuard || isWrong -> 36f
        isYawn -> 24f
        isWide -> 8f + catState.earTwitch * 6f
        else -> 14f + headPetRelaxDeg + catState.earTwitch * 6f
    }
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

        if (!GingerTabbyPalette.activeCoat.isTuxedoMask) {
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

            // Authentic soft feathered forehead tabby 'M' marking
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
        }

        // Plush cream lower face / white tuxedo muzzle mask & chin (softly blended — NO hard edge!)
        if (GingerTabbyPalette.activeCoat.isTuxedoMask) {
            val tuxMask = cache.detail.apply {
                reset()
                moveTo(center.x, center.y + ry * 0.08f)
                quadraticTo(center.x + rx * 0.28f, center.y + ry * 0.36f, center.x + rx * 0.92f, center.y + ry * 0.46f)
                lineTo(center.x + rx * 0.92f, center.y + ry * 1.12f)
                lineTo(center.x - rx * 0.92f, center.y + ry * 1.12f)
                lineTo(center.x - rx * 0.92f, center.y + ry * 0.46f)
                quadraticTo(center.x - rx * 0.28f, center.y + ry * 0.36f, center.x, center.y + ry * 0.08f)
                close()
            }
            drawPath(
                path = tuxMask,
                brush = Brush.verticalGradient(
                    colors = listOf(GingerTabbyPalette.CreamSunlit, GingerTabbyPalette.CreamLight, GingerTabbyPalette.CreamWarm),
                    startY = center.y + ry * 0.10f,
                    endY = center.y + ry * 1.05f
                )
            )
        } else {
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
        }

        // Hair-by-hair distinct fur coat strands across forehead, crown & plush cream cheeks
        val furAlphaScale = if (isMiniIcon) 0.72f else 1.0f
        drawDistinctFurStrands(CatFurMaps.FRONT_HEAD_CROWN, originX = center.x, originY = center.y, scale = scale, alphaScale = furAlphaScale)
        drawDistinctFurStrands(CatFurMaps.FRONT_HEAD_CHEEKS, originX = center.x, originY = center.y, scale = scale, alphaScale = furAlphaScale)

        // Subtle rosy cheek blush glow
        val blushAlpha = if (catState.isPurring || isHappy || isBlep) 0.44f else 0.24f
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

    // Soft cheek & crown fluff fur wisps so cheeks look genuinely furry even against dark surfaces!
    val cheekWispW = if (isMiniIcon) (0.78f * scale).coerceAtLeast(0.55f) else (1.05f * scale)
    drawFurEdgeWisps(
        points = listOf(
            Offset(center.x - rx * 0.96f, center.y + ry * 0.10f) to Offset(center.x - rx * 1.13f, center.y + ry * 0.04f),
            Offset(center.x - rx * 0.95f, center.y + ry * 0.30f) to Offset(center.x - rx * 1.12f, center.y + ry * 0.32f),
            Offset(center.x - rx * 0.88f, center.y + ry * 0.50f) to Offset(center.x - rx * 1.04f, center.y + ry * 0.55f),
            Offset(center.x + rx * 0.96f, center.y + ry * 0.10f) to Offset(center.x + rx * 1.13f, center.y + ry * 0.04f),
            Offset(center.x + rx * 0.95f, center.y + ry * 0.30f) to Offset(center.x + rx * 1.12f, center.y + ry * 0.32f),
            Offset(center.x + rx * 0.88f, center.y + ry * 0.50f) to Offset(center.x + rx * 1.04f, center.y + ry * 0.55f)
        ),
        color = GingerTabbyPalette.CreamLight.copy(alpha = 0.78f),
        width = cheekWispW
    )

    // 3. Expressive lifelike eyes (glossy amber-hazel iris, radial gold fibers, rich cat expressions!)
    val eyeY = center.y + ry * 0.02f
    val eyeSpread = rx * 0.39f
    val eyeR = radius * (if (isWide) 0.27f else 0.245f)
    val gazeX = catState.lookX.coerceIn(-1f, 1f) * eyeR * 0.28f
    val gazeY = catState.lookY.coerceIn(-1f, 1f) * eyeR * 0.24f

    for (side in intArrayOf(-1, 1)) {
        val ec = Offset(center.x + side * eyeSpread, eyeY)
        when {
            isWrong -> {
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

            isYawn || catState.isPurring || isHappy || isLick -> {
                // Blissful tightly curved happy/yawning eye arcs `^ ^`
                val p = cache.detail.apply {
                    reset()
                    moveTo(ec.x - eyeR * 0.92f, ec.y + eyeR * 0.16f)
                    quadraticTo(ec.x, ec.y - eyeR * 0.80f, ec.x + eyeR * 0.92f, ec.y + eyeR * 0.16f)
                }
                drawPath(p, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.9f * scale, cap = StrokeCap.Round))
            }

            catState.isSleeping || catState.blinkAmount > 0.78f -> {
                // Peaceful gently downturned sleeping/slow-blink lash curves
                val p = cache.detail.apply {
                    reset()
                    moveTo(ec.x - eyeR * 0.96f, ec.y - eyeR * 0.06f)
                    quadraticTo(ec.x, ec.y + eyeR * 0.58f, ec.x + eyeR * 0.96f, ec.y - eyeR * 0.06f)
                }
                drawPath(p, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.85f * scale, cap = StrokeCap.Round))
            }

            else -> {
                // Glossy lifelike multi-layered hazel-amber feline eye with radial iris sheen!
                drawCircle(
                    color = GingerTabbyPalette.CreamLight.copy(alpha = 0.65f),
                    radius = eyeR * 1.15f,
                    center = ec
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GingerTabbyPalette.EyeIrisGold,
                            GingerTabbyPalette.EyeAmberBright,
                            GingerTabbyPalette.EyeAmberMid,
                            GingerTabbyPalette.EyeAmberDeep
                        ),
                        center = Offset(ec.x + gazeX * 0.45f, ec.y + eyeR * 0.25f + gazeY * 0.45f),
                        radius = eyeR * 1.05f
                    ),
                    radius = eyeR,
                    center = ec
                )
                // Delicate radial golden iris fibers around the pupil
                val irisRayW = (0.42f * scale).coerceAtLeast(0.35f)
                for (rIdx in 0..5) {
                    val ang = rIdx * (PI.toFloat() / 3f) + 0.35f
                    drawLine(
                        color = GingerTabbyPalette.EyeIrisGold.copy(alpha = 0.36f),
                        start = Offset(ec.x + cos(ang) * eyeR * 0.45f, ec.y + sin(ang) * eyeR * 0.45f),
                        end = Offset(ec.x + cos(ang) * eyeR * 0.88f, ec.y + sin(ang) * eyeR * 0.88f),
                        strokeWidth = irisRayW,
                        cap = StrokeCap.Round
                    )
                }

                // Dynamic pupil dilation ("boba eyes" when wide/playful/pouncing vs slit when focused)
                val baseDilation = catState.pupilDilation.coerceIn(0.28f, 0.86f)
                val pupilRx = eyeR * when {
                    isSuspiciousMode -> 0.42f
                    isWide || isChirp -> 0.74f
                    else -> baseDilation.coerceIn(0.46f, 0.70f)
                }
                val pupilRy = eyeR * if (isWide || isChirp) 0.78f else 0.68f
                drawOval(
                    color = GingerTabbyPalette.EyeDark,
                    topLeft = Offset(ec.x + gazeX - pupilRx, ec.y + gazeY - pupilRy),
                    size = Size(pupilRx * 2f, pupilRy * 2f)
                )

                // Soft upper eyelid cast shadow across top of eye
                drawArc(
                    color = GingerTabbyPalette.EyeDark.copy(alpha = 0.32f),
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = true,
                    topLeft = Offset(ec.x - eyeR, ec.y - eyeR),
                    size = Size(eyeR * 2f, eyeR * 1.15f)
                )
                // Crisp dual corneal light catchlights (extra sparkly when dilated!)
                drawCircle(
                    color = Color.White,
                    radius = eyeR * (if (isWide) 0.34f else 0.30f),
                    center = Offset(ec.x - eyeR * 0.28f + gazeX * 0.3f, ec.y - eyeR * 0.26f + gazeY * 0.3f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.78f),
                    radius = eyeR * 0.14f,
                    center = Offset(ec.x + eyeR * 0.26f + gazeX * 0.3f, ec.y + eyeR * 0.24f + gazeY * 0.3f)
                )
                // Delicate dark upper lash liner
                val lash = cache.detail.apply {
                    reset()
                    moveTo(ec.x - eyeR * 1.02f, ec.y - eyeR * 0.08f)
                    quadraticTo(ec.x, ec.y - eyeR * 1.16f, ec.x + eyeR * 1.02f, ec.y - eyeR * 0.08f)
                }
                drawPath(lash, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.45f * scale, cap = StrokeCap.Round))

                // Half-lidded drowsy or slow-blink lid transition
                val closeFrac = when {
                    catState.blinkAmount > 0.12f -> catState.blinkAmount.coerceIn(0f, 0.78f) * 0.85f
                    isDrowsy -> 0.42f
                    else -> 0f
                }
                if (closeFrac > 0.05f && !isSuspiciousMode) {
                    val lidY = ec.y - eyeR + eyeR * 2f * closeFrac
                    drawRect(
                        color = GingerTabbyPalette.FurBase,
                        topLeft = Offset(ec.x - eyeR * 1.08f, ec.y - eyeR * 1.1f),
                        size = Size(eyeR * 2.16f, (lidY - (ec.y - eyeR * 1.1f)).coerceAtLeast(0f))
                    )
                    drawLine(
                        color = GingerTabbyPalette.LashDark,
                        start = Offset(ec.x - eyeR * 1.02f, lidY),
                        end = Offset(ec.x + eyeR * 1.02f, lidY),
                        strokeWidth = 1.45f * scale,
                        cap = StrokeCap.Round
                    )
                }

                // Suspicious or irritated narrowed hooded eyelid (Essential App mode OR tail/paw touch)
                if (isSuspiciousMode || isTailMad || catState.isPawPulled) {
                    val anger = if (isTailMad) 0.92f else if (catState.isPawPulled) 0.56f else catState.essentialAngerLevel.coerceIn(0.18f, 1f)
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

    // 4. Sculpted soft pink feline nose + expressive muzzle (`:3`, Yawn, Chirp `:o`, Blep `:p`, Lick!)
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

    // Tiny muzzle whisker follicle dots (hyper-realistic real cat cheek detail!)
    if (!isMiniIcon) {
        val dotR = (0.48f * scale).coerceAtLeast(0.4f)
        for (side in intArrayOf(-1, 1)) {
            drawCircle(GingerTabbyPalette.FurShadow.copy(alpha = 0.48f), dotR, Offset(center.x + side * 3.1f * scale, noseY + 2.1f * scale))
            drawCircle(GingerTabbyPalette.FurShadow.copy(alpha = 0.48f), dotR, Offset(center.x + side * 4.3f * scale, noseY + 1.5f * scale))
            drawCircle(GingerTabbyPalette.FurShadow.copy(alpha = 0.48f), dotR, Offset(center.x + side * 4.6f * scale, noseY + 2.7f * scale))
        }
    }

    val mouthStroke = (1.15f * scale).coerceAtLeast(0.95f)
    val mouthColor = GingerTabbyPalette.LashDark.copy(alpha = 0.86f)
    when {
        isWrong || isTailMad -> {
            val frown = cache.secondary.apply {
                reset()
                moveTo(center.x - 3.6f * scale, noseY + 4.4f * scale)
                quadraticTo(center.x, noseY + 1.9f * scale, center.x + 3.6f * scale, noseY + 4.4f * scale)
            }
            drawPath(frown, color = mouthColor, style = Stroke(width = mouthStroke, cap = StrokeCap.Round))
        }

        isYawn -> {
            val yawnOpen = 0.62f + 0.38f * sin(exprPhase * 1.4f).coerceAtLeast(0f)
            val mw = 3.8f * scale * (0.7f + 0.3f * yawnOpen)
            val mh = 4.6f * scale * yawnOpen
            drawOval(
                color = GingerTabbyPalette.MouthInterior,
                topLeft = Offset(center.x - mw * 0.5f, noseY + 2.2f * scale),
                size = Size(mw, mh)
            )
            // Soft pink curled yawn tongue inside open mouth
            drawOval(
                color = GingerTabbyPalette.TonguePink,
                topLeft = Offset(center.x - mw * 0.34f, noseY + 2.2f * scale + mh * 0.42f),
                size = Size(mw * 0.68f, mh * 0.52f)
            )
            // Tiny upper canine fang hints!
            drawCircle(Color.White.copy(alpha = 0.90f), 0.55f * scale, Offset(center.x - mw * 0.32f, noseY + 2.7f * scale))
            drawCircle(Color.White.copy(alpha = 0.90f), 0.55f * scale, Offset(center.x + mw * 0.32f, noseY + 2.7f * scale))
        }

        isChirp -> {
            val chirpPulse = 0.72f + 0.28f * sin(exprPhase * 3.8f)
            drawOval(
                color = GingerTabbyPalette.MouthInterior,
                topLeft = Offset(center.x - 1.5f * scale, noseY + 2.4f * scale),
                size = Size(3.0f * scale, 2.4f * scale * chirpPulse)
            )
        }

        else -> {
            val smile = cache.secondary.apply {
                reset()
                moveTo(center.x, noseY + 1.4f * scale)
                lineTo(center.x, noseY + 2.7f * scale)
                moveTo(center.x - 3.8f * scale, noseY + 3.2f * scale)
                quadraticTo(center.x - 1.9f * scale, noseY + 5.1f * scale, center.x, noseY + 2.7f * scale)
                quadraticTo(center.x + 1.9f * scale, noseY + 5.1f * scale, center.x + 3.8f * scale, noseY + 3.2f * scale)
            }
            drawPath(smile, color = mouthColor, style = Stroke(width = mouthStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

            if (isBlep) {
                // Iconic real-cat `:p` blep tongue peeking serenely beneath closed mouth!
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFC5CC), GingerTabbyPalette.TonguePink, GingerTabbyPalette.TongueDeep),
                        center = Offset(center.x, noseY + 4.4f * scale),
                        radius = 2.6f * scale
                    ),
                    topLeft = Offset(center.x - 1.75f * scale, noseY + 3.3f * scale),
                    size = Size(3.5f * scale, 2.9f * scale)
                )
            } else if (isLick) {
                val sweep = sin((if (lickPhase > 0f) lickPhase else exprPhase) * PI.toFloat())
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
    }

    // 5. Fine, natural tapering feline whiskers (rendered crisply on both large stage AND small island face!)
    val wStroke = (if (isMiniIcon) 0.55f * scale else 0.78f * scale).coerceAtLeast(0.50f)
    val wReach = if (isMiniIcon) 1.24f else 1.38f
    for (side in intArrayOf(-1, 1)) {
        val range = if (isMiniIcon) -1..1 step 2 else -1..1
        for (k in range) {
            val start = Offset(center.x + side * rx * 0.64f, center.y + ry * (0.24f + k * 0.14f))
            val end = Offset(center.x + side * rx * wReach, center.y + ry * (0.16f + k * 0.24f))
            val ctrl = Offset((start.x + end.x) * 0.5f, start.y - 0.9f * scale + k * 0.8f * scale)
            val wp = cache.detail.apply {
                reset()
                moveTo(start.x, start.y)
                quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
            }
            drawPath(
                wp,
                color = GingerTabbyPalette.WhiskerLight.copy(alpha = if (isMiniIcon) 0.64f else 0.74f),
                style = Stroke(width = wStroke, cap = StrokeCap.Round)
            )
        }
    }
}

// =================================================================================================
// VOLUMETRIC ROUND 3/4 SIDE-PROFILE FELINE HEAD (Cute Chubby Round Muzzle, Zero Triangle Snout!)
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
    // Cute rounded circular side-profile proportions matching the front-view head!
    val rx = radius * 1.08f
    val ry = radius * 0.98f

    withTransform({
        rotate(degrees = headTiltDeg, pivot = center)
    }) {
        // 1. Far ear peeking softly behind the circular crown
        drawVolumetricEar(
            base = Offset(center.x + rx * 0.24f, center.y - ry * 0.70f),
            radius = radius * 0.88f,
            angleDeg = 12f,
            isLeft = false,
            isFar = true,
            cache = cache
        )

        // 2. Soft, circular, cute kitty side-profile head (zero pointy triangle edge!)
        val jawDrop = if (isEatingChew) chewFactor * 1.4f * scale else 0f
        val headPath = cache.head.apply {
            reset()
            moveTo(center.x, center.y - ry * 0.98f)
            // Upper-front circular dome curving smoothly down into a soft rounded brow & cheek
            cubicTo(
                center.x + rx * 0.62f, center.y - ry * 0.98f,
                center.x + rx * 0.96f, center.y - ry * 0.56f,
                center.x + rx * 1.00f, center.y - ry * 0.02f
            )
            // Very gentle plump rounded muzzle curving smoothly into a soft round chin
            cubicTo(
                center.x + rx * 1.04f, center.y + ry * 0.44f + jawDrop * 0.4f,
                center.x + rx * 0.76f, center.y + ry * 0.94f + jawDrop,
                center.x + rx * 0.14f, center.y + ry * 0.99f + jawDrop * 0.5f
            )
            // Round lower-back cheek curve
            cubicTo(
                center.x - rx * 0.52f, center.y + ry * 1.00f,
                center.x - rx * 0.98f, center.y + ry * 0.64f,
                center.x - rx * 0.98f, center.y + ry * 0.04f
            )
            // Smooth circular crown back up to the top
            cubicTo(
                center.x - rx * 0.98f, center.y - ry * 0.58f,
                center.x - rx * 0.58f, center.y - ry * 0.98f,
                center.x, center.y - ry * 0.98f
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
                center = Offset(center.x - rx * 0.10f, center.y - ry * 0.38f),
                radius = rx * 1.38f
            )
        )

        clipPath(headPath) {
            // Soft warm cream plump muzzle pads & rounded chin
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GingerTabbyPalette.CreamSunlit,
                        GingerTabbyPalette.CreamLight,
                        GingerTabbyPalette.CreamWarm.copy(alpha = 0.92f),
                        Color.Transparent
                    ),
                    center = Offset(center.x + rx * 0.58f, center.y + ry * 0.44f),
                    radius = rx * 0.72f
                ),
                topLeft = Offset(center.x - rx * 0.04f, center.y - ry * 0.02f),
                size = Size(rx * 1.24f, ry * 1.12f)
            )

            // Soft feathered tabby crown & cheek stripes
            for (i in 0..2) {
                val sx = center.x + (-0.40f + i * 0.25f) * rx
                val sp = cache.detail.apply {
                    reset()
                    moveTo(sx, center.y - ry * 0.96f)
                    quadraticTo(sx - 1.3f * scale, center.y - ry * 0.58f, sx - 0.3f * scale, center.y - ry * 0.36f)
                }
                drawFeatheredStripe(sp, width = 1.75f * scale, scale = scale)
            }
            for (k in 0..1) {
                val sy = center.y + (0.06f + k * 0.22f) * ry
                val cp = cache.detail.apply {
                    reset()
                    moveTo(center.x - rx * 0.96f, sy)
                    quadraticTo(center.x - rx * 0.48f, sy + ry * 0.04f, center.x - rx * 0.20f, sy + ry * 0.09f)
                }
                drawFeatheredStripe(cp, width = 1.7f * scale, scale = scale)
            }

            // Lighter hair-by-hair fur coat strands so cute profile face features stay crisp & expressive
            drawDistinctFurStrands(
                CatFurMaps.PROFILE_HEAD_HAIRS,
                originX = center.x,
                originY = center.y,
                scale = scale,
                alphaScale = 0.58f
            )

            // Cute rosy cheek blush right below the eye
            val bc = Offset(center.x + rx * 0.24f, center.y + ry * 0.34f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(GingerTabbyPalette.CheekBlush.copy(alpha = 0.42f), Color.Transparent),
                    center = bc,
                    radius = rx * 0.24f
                ),
                topLeft = Offset(bc.x - rx * 0.24f, bc.y - ry * 0.16f),
                size = Size(rx * 0.48f, ry * 0.32f)
            )
        }

        // Cheek fluff wisps enhancing roundness
        drawFurEdgeWisps(
            points = listOf(
                Offset(center.x - rx * 0.92f, center.y + ry * 0.12f) to Offset(center.x - rx * 1.07f, center.y + ry * 0.09f),
                Offset(center.x - rx * 0.88f, center.y + ry * 0.34f) to Offset(center.x - rx * 1.03f, center.y + ry * 0.36f)
            ),
            color = GingerTabbyPalette.FurSunlit.copy(alpha = 0.72f),
            width = (0.95f * scale).coerceAtLeast(0.7f)
        )

        // 3. Near ear (placed nicely over round temple; flattens backward if tail-irritated)
        val earAng = when {
            catState.isTailIrritated -> -38f
            catState.headBendAmount > 0.14f -> -24f
            else -> -16f
        }
        drawVolumetricEar(
            base = Offset(center.x - rx * 0.32f, center.y - ry * 0.64f),
            radius = radius * 1.00f,
            angleDeg = earAng,
            isLeft = true,
            isFar = false,
            cache = cache
        )

        // 4. Clean, super-cute round side-profile EYE (matches front-view circular eye warmth!)
        val isWide = catState.expression == FocusCatExpression.WIDE_PUPILS ||
            catState.expression == FocusCatExpression.STARTLED ||
            catState.isBellyGuarded
        val eyeCenter = Offset(center.x + rx * 0.34f, center.y + ry * 0.02f)
        val eyeR = radius * (if (isWide) 0.285f else 0.265f)

        if (catState.blinkAmount > 0.72f || catState.isSleeping || catState.isLickingLips || (!catState.isTailIrritated && catState.headBendAmount > 0.14f)) {
            val happyCurve = cache.detail.apply {
                reset()
                moveTo(eyeCenter.x - eyeR * 0.92f, eyeCenter.y + eyeR * 0.14f)
                quadraticTo(eyeCenter.x, eyeCenter.y - eyeR * 0.65f, eyeCenter.x + eyeR * 0.88f, eyeCenter.y + eyeR * 0.14f)
            }
            drawPath(happyCurve, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.85f * scale, cap = StrokeCap.Round))
        } else {
            drawCircle(color = GingerTabbyPalette.CreamLight.copy(alpha = 0.62f), radius = eyeR * 1.15f, center = eyeCenter)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GingerTabbyPalette.EyeIrisGold,
                        GingerTabbyPalette.EyeAmberBright,
                        GingerTabbyPalette.EyeAmberMid,
                        GingerTabbyPalette.EyeAmberDeep
                    ),
                    center = Offset(eyeCenter.x + eyeR * 0.16f, eyeCenter.y + eyeR * 0.16f),
                    radius = eyeR * 1.05f
                ),
                radius = eyeR,
                center = eyeCenter
            )
            val pupilRx = eyeR * (if (isWide) 0.68f else 0.56f)
            val pupilRy = eyeR * 0.72f
            drawOval(
                color = GingerTabbyPalette.EyeDark,
                topLeft = Offset(eyeCenter.x - pupilRx * 0.82f, eyeCenter.y - pupilRy),
                size = Size(pupilRx * 2f, pupilRy * 2f)
            )
            drawCircle(
                color = Color.White,
                radius = eyeR * 0.34f,
                center = Offset(eyeCenter.x - eyeR * 0.18f, eyeCenter.y - eyeR * 0.28f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.78f),
                radius = eyeR * 0.14f,
                center = Offset(eyeCenter.x + eyeR * 0.24f, eyeCenter.y + eyeR * 0.22f)
            )
            val lash = cache.detail.apply {
                reset()
                moveTo(eyeCenter.x - eyeR * 1.0f, eyeCenter.y - eyeR * 0.10f)
                quadraticTo(eyeCenter.x + eyeR * 0.08f, eyeCenter.y - eyeR * 1.16f, eyeCenter.x + eyeR * 0.98f, eyeCenter.y - eyeR * 0.06f)
            }
            drawPath(lash, color = GingerTabbyPalette.LashDark, style = Stroke(width = 1.45f * scale, cap = StrokeCap.Round))
        }

        // 5. Dainty soft-pink feline nose nestled cleanly on the soft rounded face curve
        val noseCenter = Offset(center.x + rx * 0.88f, center.y + ry * 0.14f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(GingerTabbyPalette.NoseLight, GingerTabbyPalette.NosePink, GingerTabbyPalette.NoseShadow),
                center = Offset(noseCenter.x - 0.5f * scale, noseCenter.y - 0.4f * scale),
                radius = 2.4f * scale
            ),
            topLeft = Offset(noseCenter.x - 1.8f * scale, noseCenter.y - 1.3f * scale),
            size = Size(3.0f * scale, 2.4f * scale)
        )

        if (isEatingChew) {
            val chewOpen = chewFactor * 2.2f * scale
            if (chewOpen > 0.6f * scale) {
                drawOval(
                    color = GingerTabbyPalette.TongueDeep.copy(alpha = 0.85f),
                    topLeft = Offset(center.x + rx * 0.48f, center.y + ry * 0.46f),
                    size = Size(4.0f * scale, chewOpen + 1.1f * scale)
                )
            }
            val mp = cache.detail.apply {
                reset()
                moveTo(center.x + rx * 0.84f, center.y + ry * 0.30f)
                quadraticTo(center.x + rx * 0.66f, center.y + ry * 0.52f + chewOpen * 0.5f, center.x + rx * 0.46f, center.y + ry * 0.40f)
            }
            drawPath(mp, color = GingerTabbyPalette.LashDark.copy(alpha = 0.86f), style = Stroke(width = 1.15f * scale, cap = StrokeCap.Round))
        } else {
            // Cute curved kitty side smile (`w`-hook)
            val mp = cache.detail.apply {
                reset()
                moveTo(center.x + rx * 0.86f, center.y + ry * 0.28f)
                quadraticTo(center.x + rx * 0.70f, center.y + ry * 0.50f, center.x + rx * 0.50f, center.y + ry * 0.38f)
            }
            drawPath(mp, color = GingerTabbyPalette.LashDark.copy(alpha = 0.86f), style = Stroke(width = 1.15f * scale, cap = StrokeCap.Round))

            if (catState.isLickingLips) {
                val sweep = sin(lickPhase * PI.toFloat())
                val tonguePath = cache.secondary.apply {
                    reset()
                    moveTo(center.x + rx * 0.68f, center.y + ry * 0.50f)
                    cubicTo(
                        center.x + rx * (0.98f + sweep * 0.12f), center.y + ry * (0.54f - sweep * 0.16f),
                        center.x + rx * (1.10f + sweep * 0.08f), center.y + ry * (0.28f - sweep * 0.16f),
                        center.x + rx * 0.90f, center.y + ry * (0.22f - sweep * 0.08f)
                    )
                    quadraticTo(center.x + rx * 0.76f, center.y + ry * 0.40f, center.x + rx * 0.68f, center.y + ry * 0.50f)
                    close()
                }
                drawPath(
                    path = tonguePath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFC1C7), GingerTabbyPalette.TonguePink, GingerTabbyPalette.TongueDeep),
                        center = Offset(center.x + rx * 0.92f, center.y + ry * 0.34f),
                        radius = 4.0f * scale
                    )
                )
            }
        }

        // 6. Fine luminous profile whiskers sweeping naturally backward from rounded cheek
        val wStroke = (0.75f * scale).coerceAtLeast(0.60f)
        for (k in -1..1) {
            val start = Offset(center.x + rx * 0.72f, center.y + ry * (0.30f + k * 0.13f))
            val end = Offset(center.x + rx * 0.12f, center.y + ry * (0.24f + k * 0.24f))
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

        // Subtle individual outer ear fur hairs
        if (!isFar) {
            val earHairW = (0.48f * scale).coerceAtLeast(0.42f)
            drawLine(
                color = GingerTabbyPalette.FurDeep.copy(alpha = 0.42f),
                start = Offset(base.x - earW * 0.38f, base.y - earH * 0.18f),
                end = Offset(base.x - earW * 0.28f, base.y - earH * 0.54f),
                strokeWidth = earHairW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = GingerTabbyPalette.FurDeep.copy(alpha = 0.42f),
                start = Offset(base.x + earW * 0.36f, base.y - earH * 0.18f),
                end = Offset(base.x + earW * 0.24f, base.y - earH * 0.56f),
                strokeWidth = earHairW,
                cap = StrokeCap.Round
            )
        }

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

        // Wispy cream ear-furnishing fur tufts overlapping inner ear edge + delicate lynx tip hairs!
        if (!isFar) {
            val dir = if (isLeft) 1f else -1f
            drawFurEdgeWisps(
                points = listOf(
                    Offset(base.x - dir * earW * 0.30f, base.y - earH * 0.04f) to Offset(base.x + dir * earW * 0.08f, base.y - earH * 0.14f),
                    Offset(base.x - dir * earW * 0.26f, base.y - earH * 0.22f) to Offset(base.x + dir * earW * 0.06f, base.y - earH * 0.30f),
                    Offset(base.x - dir * earW * 0.18f, base.y - earH * 0.42f) to Offset(base.x + dir * earW * 0.02f, base.y - earH * 0.48f),
                    Offset(base.x, base.y - earH * 0.90f) to Offset(base.x + dir * earW * 0.05f, base.y - earH * 1.04f)
                ),
                color = GingerTabbyPalette.CreamLight.copy(alpha = 0.85f),
                width = (0.95f * scale).coerceAtLeast(0.75f)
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
