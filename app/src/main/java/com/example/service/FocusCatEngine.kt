package com.example.service

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Immutable
import com.example.data.NotificationBlockerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.random.Random

enum class FocusCatMood {
    CALM,
    SLEEPY,
    ALERT,
    PURRING,
    PROUD,
    PLAYFUL,
    CELEBRATING,
    SUSPICIOUS,
    JUDGING
}

enum class FocusCatPose {
    LOAFING,
    SITTING,
    WALKING,
    SLEEPING,
    STRETCHING,
    CROUCHING,
    SWATTING,
    RUNNING_TO_FOOD,
    EATING,
    FLOPPED_NAP,
    GROOMING,
    KNEADING,
    YAWNING,
    PLAYING_YARN,
    WATCHING_MOTH,
    BELLY_LOUNGE,
    QUIZ_HAPPY,
    QUIZ_WRONG
}

enum class FocusCatExpression {
    NEUTRAL,
    HAPPY_SQUINT,
    CURIOUS_TILT,
    WIDE_PUPILS,
    DROWSY,
    YAWNING,
    BLEP,
    LICK_NOSE,
    CHIRP,
    STARTLED,
    SUSPICIOUS,
    CRINGE
}

enum class FocusCatSwatPhase {
    NONE,
    BUBBLE_PEEKING,
    PAW_STRIKE,
    BUBBLE_FLYING_AWAY,
    PROUD_GLOW
}

@Immutable
data class FocusCatState(
    val mood: FocusCatMood = FocusCatMood.CALM,
    val pose: FocusCatPose = FocusCatPose.LOAFING,
    val expression: FocusCatExpression = FocusCatExpression.NEUTRAL,
    /** Subtle expressive head tilt (-14f..14f degrees). */
    val headTiltDeg: Float = 0f,
    /** Vertical pupil dilation factor (0.34f slit .. 0.90f wide cute playful). */
    val pupilDilation: Float = 0.56f,
    /** Normalized horizontal position inside expanded habitat (0.18 = left, 0.50 = center, 0.82 = right). */
    val positionX: Float = 0.50f,
    val targetPositionX: Float = 0.50f,
    val facingRight: Boolean = true,
    /** Gaze direction (-1f..1f horizontal, -1f..1f vertical) for lifelike eye tracking. */
    val lookX: Float = 0f,
    val lookY: Float = 0f,
    /** 0f = open, 1f = closed blink. */
    val blinkAmount: Float = 0f,
    /** 0f..1f ear twitch offset. */
    val earTwitch: Float = 0f,
    /** Purr heart burst sequence counter + normalized X origin. */
    val heartBurstSeq: Long = 0L,
    val heartOriginX: Float = 0.50f,
    val purrUntilMs: Long = 0L,
    /** Internal living-pet drives (0f..1f). */
    val fullness: Float = 0.78f,
    val energy: Float = 0.86f,
    val happiness: Float = 0.82f,
    /** Interactive rolling yarn ball toy state. */
    val yarnActive: Boolean = false,
    val yarnX: Float = 0.68f,
    val yarnVelocityX: Float = 0f,
    val yarnSpinDeg: Float = 0f,
    val yarnBatCount: Int = 0,
    /** Autonomous fluttering butterfly / moth in habitat for cat to track & chirp at. */
    val mothActive: Boolean = false,
    val mothX: Float = 0.64f,
    val mothY: Float = 0.34f,
    /** Autonomous floating iridescent soap bubbles for cat to watch & bat. */
    val bubblesActive: Boolean = false,
    val bubbleX: Float = 0.64f,
    val bubbleY: Float = 0.42f,
    val bubblePhase: Float = 0f,
    /** Gentle grooming/brush sparkle pulse. */
    val isBrushing: Boolean = false,
    val brushBurstSeq: Long = 0L,
    /** Essential app suspicious/anger curve 0f..1f (escalates with time spent in essential app). */
    val essentialAngerLevel: Float = 0f,
    val essentialElapsedMs: Long = 0L,
    /** Interactive Food Bowl feeding state (via Feed button). */
    val bowlActive: Boolean = false,
    val bowlX: Float = 0.72f,
    /** Remaining kibble mound in bowl: 1f = heaped full, 0f = completely finished. */
    val foodLevel: Float = 0f,
    /** Smooth fade-out alpha for empty bowl disappearance (1f -> 0f). */
    val bowlAlpha: Float = 0f,
    /** True during brief realistic swallow & pink-tongue lip-lick moments. */
    val isLickingLips: Boolean = false,
    /** Blocked notification swat animation state. */
    val swatPhase: FocusCatSwatPhase = FocusCatSwatPhase.NONE,
    val swatFromRight: Boolean = true,
    val swatProgress: Float = 0f,
    val pendingSwatsInQueue: Int = 0,
    /** Quiz judge reaction overlay. */
    val quizReactionUntilMs: Long = 0L,
    /** Milestone celebration (1h focus, daily goal, etc.). */
    val milestoneLabel: String? = null,
    val milestoneUntilMs: Long = 0L,
    /** Short status whisper (e.g., "Purring softly", "Nom nom nom...", "1h deep focus!"). */
    val moodCaption: String = "Purring softly"
) {
    val isPurring: Boolean
        get() = mood == FocusCatMood.PURRING || System.currentTimeMillis() < purrUntilMs

    val isSleeping: Boolean
        get() = pose == FocusCatPose.SLEEPING || pose == FocusCatPose.FLOPPED_NAP || mood == FocusCatMood.SLEEPY

    /** Crisp 1-word status badge shown on the right wing of the small Focus Cat Dynamic Island. */
    val smallActivityTag: String
        get() = when {
            swatPhase != FocusCatSwatPhase.NONE -> "GUARD"
            pose == FocusCatPose.EATING || pose == FocusCatPose.RUNNING_TO_FOOD -> "NOM"
            pose == FocusCatPose.PLAYING_YARN || yarnActive -> "PLAY"
            bubblesActive -> "BUBBLES"
            pose == FocusCatPose.GROOMING || isBrushing -> "GROOM"
            pose == FocusCatPose.KNEADING -> "KNEAD"
            pose == FocusCatPose.YAWNING || expression == FocusCatExpression.YAWNING -> "YAWN"
            pose == FocusCatPose.WATCHING_MOTH || expression == FocusCatExpression.CHIRP || mothActive -> "FLUTTER"
            isSleeping -> "NAP"
            mood == FocusCatMood.CELEBRATING || mood == FocusCatMood.PROUD -> "PROUD"
            isPurring -> "PURR"
            expression == FocusCatExpression.BLEP -> "BLEP"
            pose == FocusCatPose.STRETCHING -> "STRETCH"
            pose == FocusCatPose.WALKING -> "STROLL"
            mood == FocusCatMood.ALERT -> "ALERT"
            else -> "COZY"
        }
}

/**
 * Battery-conscious contextual living-pet AI engine for Focus Lock's Ginger Tabby companion.
 *
 * Uses adaptive tick cadence (fast ~18 Hz only while actively moving/reacting, ~3.5 Hz while calm,
 * ~1.5 Hz while sleeping, and 0 Hz paused whenever the screen turns off) and relaxed, natural
 * hold durations so each pose feels unhurried and lifelike.
 */
object FocusCatEngine {
    private const val ACTIVE_TICK_MS = 55L
    private const val CALM_TICK_MS = 280L
    private const val SLEEP_TICK_MS = 650L
    private const val SLEEP_AFTER_IDLE_MS = 95_000L

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(FocusCatState())
    val state: StateFlow<FocusCatState> = _state.asStateFlow()

    private var loopJob: Job? = null
    private var swatJob: Job? = null
    private var lastActivityMs: Long = System.currentTimeMillis()
    private var nextBlinkAtMs: Long = System.currentTimeMillis() + 3_400L
    private var nextBehaviorAtMs: Long = System.currentTimeMillis() + 14_000L
    private var nextEarTwitchAtMs: Long = System.currentTimeMillis() + 5_200L
    private var nextSmallExprAtMs: Long = System.currentTimeMillis() + 8_500L
    private var smallExprUntilMs: Long = 0L
    private var yarnEndsAtMs: Long = 0L
    private var mothEndsAtMs: Long = 0L
    private var bubblesEndsAtMs: Long = 0L
    private var brushEndsAtMs: Long = 0L
    private var lastTickAtMs: Long = System.currentTimeMillis()
    private var lastPurrHapticAtMs: Long = 0L
    private var essentialEnteredAtMs: Long = 0L
    private var eatingStartedAtMs: Long = 0L
    private var bowlFadeStartMs: Long = 0L
    private var celebratedHourMilestone: Int = 0
    private var pendingSwatHolds = ArrayDeque<Boolean>()

    @Volatile
    private var isInQuizMode: Boolean = false

    @Volatile
    private var isInEssentialAppMode: Boolean = false

    @Volatile
    private var isExpandedMode: Boolean = false

    @Volatile
    private var isScreenInteractive: Boolean = true

    @Volatile
    private var runningRequested: Boolean = false

    @Synchronized
    fun ensureRunning() {
        runningRequested = true
        if (!isScreenInteractive) return
        if (loopJob?.isActive == true) return
        val now = System.currentTimeMillis()
        lastActivityMs = now
        if (nextBlinkAtMs < now) nextBlinkAtMs = now + 2_800L
        if (nextBehaviorAtMs < now) nextBehaviorAtMs = now + 8_000L
        loopJob = engineScope.launch {
            while (isActive && isScreenInteractive) {
                val nowTick = System.currentTimeMillis()
                stepSimulation(nowTick)
                delay(computeAdaptiveTickMs(nowTick))
            }
        }
    }

    /**
     * Pauses background pet ticks immediately when the screen turns off (0% battery drain)
     * and resumes smoothly when the user wakes the screen.
     */
    @Synchronized
    fun setScreenInteractive(interactive: Boolean) {
        if (isScreenInteractive == interactive) return
        isScreenInteractive = interactive
        if (!interactive) {
            loopJob?.cancel()
            loopJob = null
        } else if (runningRequested) {
            val now = System.currentTimeMillis()
            nextBlinkAtMs = now + 2_600L
            nextEarTwitchAtMs = now + 6_500L
            ensureRunning()
        }
    }

    @Synchronized
    fun stopIfIdle() {
        runningRequested = false
        loopJob?.cancel()
        loopJob = null
        swatJob?.cancel()
        swatJob = null
        pendingSwatHolds.clear()
        NotificationBlockerRepository.flushPendingSwatCounts()
    }

    private fun computeAdaptiveTickMs(now: Long): Long {
        val cur = _state.value
        val blinkImminent = !cur.isSleeping &&
            cur.mood != FocusCatMood.PURRING &&
            cur.pose != FocusCatPose.QUIZ_WRONG &&
            (cur.blinkAmount > 0f || now >= nextBlinkAtMs - 140L)

        val needsFastTick = cur.pose == FocusCatPose.WALKING ||
            cur.pose == FocusCatPose.RUNNING_TO_FOOD ||
            cur.pose == FocusCatPose.EATING ||
            cur.pose == FocusCatPose.SWATTING ||
            cur.pose == FocusCatPose.PLAYING_YARN ||
            cur.pose == FocusCatPose.WATCHING_MOTH ||
            cur.pose == FocusCatPose.GROOMING ||
            cur.pose == FocusCatPose.KNEADING ||
            cur.pose == FocusCatPose.YAWNING ||
            cur.pose == FocusCatPose.QUIZ_HAPPY ||
            cur.pose == FocusCatPose.QUIZ_WRONG ||
            cur.expression == FocusCatExpression.YAWNING ||
            cur.expression == FocusCatExpression.LICK_NOSE ||
            cur.expression == FocusCatExpression.CHIRP ||
            cur.yarnActive ||
            cur.mothActive ||
            cur.bubblesActive ||
            cur.isBrushing ||
            cur.bowlActive ||
            cur.bowlAlpha > 0f ||
            cur.swatPhase != FocusCatSwatPhase.NONE ||
            cur.earTwitch > 0.02f ||
            blinkImminent

        return when {
            needsFastTick -> ACTIVE_TICK_MS
            cur.isSleeping && !isInQuizMode && !isInEssentialAppMode -> SLEEP_TICK_MS
            else -> CALM_TICK_MS
        }
    }

    fun onSessionStarted() {
        val now = System.currentTimeMillis()
        lastActivityMs = now
        lastTickAtMs = now
        celebratedHourMilestone = 0
        isInQuizMode = false
        isInEssentialAppMode = false
        yarnEndsAtMs = 0L
        mothEndsAtMs = 0L
        bubblesEndsAtMs = 0L
        brushEndsAtMs = 0L
        smallExprUntilMs = 0L
        nextSmallExprAtMs = now + 8_500L
        pendingSwatHolds.clear()
        _state.value = FocusCatState(
            mood = FocusCatMood.ALERT,
            pose = FocusCatPose.SITTING,
            expression = FocusCatExpression.NEUTRAL,
            headTiltDeg = 0f,
            pupilDilation = 0.64f,
            positionX = 0.50f,
            targetPositionX = 0.50f,
            facingRight = true,
            moodCaption = "Ready to focus"
        )
        nextBehaviorAtMs = now + 14_000L
        ensureRunning()
    }

    fun onModeChanged(
        expanded: Boolean,
        inQuiz: Boolean,
        inEssentialApp: Boolean
    ) {
        val now = System.currentTimeMillis()
        val prevExpanded = isExpandedMode
        val prevQuiz = isInQuizMode
        val prevEssential = isInEssentialAppMode

        isExpandedMode = expanded
        isInQuizMode = inQuiz
        isInEssentialAppMode = inEssentialApp

        if (!expanded && prevExpanded) {
            flushAllPendingSwats()
            yarnEndsAtMs = 0L
            mothEndsAtMs = 0L
            bubblesEndsAtMs = 0L
            brushEndsAtMs = 0L
            if (_state.value.bowlActive ||
                _state.value.yarnActive ||
                _state.value.mothActive ||
                _state.value.bubblesActive ||
                _state.value.isBrushing ||
                _state.value.pose == FocusCatPose.EATING ||
                _state.value.pose == FocusCatPose.RUNNING_TO_FOOD ||
                _state.value.pose == FocusCatPose.PLAYING_YARN ||
                _state.value.pose == FocusCatPose.WATCHING_MOTH
            ) {
                _state.value = _state.value.copy(
                    bowlActive = false,
                    foodLevel = 0f,
                    bowlAlpha = 0f,
                    isLickingLips = false,
                    yarnActive = false,
                    yarnVelocityX = 0f,
                    mothActive = false,
                    bubblesActive = false,
                    isBrushing = false,
                    pose = FocusCatPose.SITTING,
                    mood = FocusCatMood.CALM,
                    expression = FocusCatExpression.NEUTRAL,
                    headTiltDeg = 0f,
                    moodCaption = "Content & cozy"
                )
            }
        }

        if (inEssentialApp && !prevEssential) {
            essentialEnteredAtMs = now
            wakeUpSilently(now, FocusCatMood.SUSPICIOUS, FocusCatPose.SITTING, "Watching closely...")
            _state.value = _state.value.copy(
                expression = FocusCatExpression.SUSPICIOUS,
                pupilDilation = 0.40f,
                headTiltDeg = 0f
            )
        } else if (!inEssentialApp && prevEssential) {
            essentialEnteredAtMs = 0L
            _state.value = _state.value.copy(
                mood = FocusCatMood.CALM,
                pose = FocusCatPose.SITTING,
                expression = FocusCatExpression.HAPPY_SQUINT,
                pupilDilation = 0.62f,
                essentialAngerLevel = 0f,
                essentialElapsedMs = 0L,
                moodCaption = "Glad you're back"
            )
            lastActivityMs = now
            nextBehaviorAtMs = now + 18_000L
        }

        if (inQuiz && !prevQuiz) {
            flushAllPendingSwats()
            yarnEndsAtMs = 0L
            mothEndsAtMs = 0L
            bubblesEndsAtMs = 0L
            brushEndsAtMs = 0L
            _state.value = _state.value.copy(
                mood = FocusCatMood.JUDGING,
                pose = FocusCatPose.SITTING,
                expression = FocusCatExpression.NEUTRAL,
                headTiltDeg = 0f,
                pupilDilation = 0.56f,
                positionX = 0.50f,
                targetPositionX = 0.50f,
                facingRight = true,
                bowlActive = false,
                foodLevel = 0f,
                bowlAlpha = 0f,
                isLickingLips = false,
                yarnActive = false,
                mothActive = false,
                bubblesActive = false,
                isBrushing = false,
                swatPhase = FocusCatSwatPhase.NONE,
                quizReactionUntilMs = 0L,
                moodCaption = ""
            )
            lastActivityMs = now
        } else if (!inQuiz && prevQuiz) {
            _state.value = _state.value.copy(
                mood = FocusCatMood.CALM,
                pose = FocusCatPose.LOAFING,
                expression = FocusCatExpression.NEUTRAL,
                headTiltDeg = 0f,
                quizReactionUntilMs = 0L,
                moodCaption = "Back to calm focus"
            )
            lastActivityMs = now
            nextBehaviorAtMs = now + 14_000L
        }

        if (expanded && !prevExpanded && !inQuiz && !inEssentialApp) {
            val cur = _state.value
            if (cur.isSleeping) {
                wakeUpSilently(now, FocusCatMood.ALERT, FocusCatPose.STRETCHING, "Big stretch...")
                nextBehaviorAtMs = now + 7_500L
            } else {
                lastActivityMs = now
            }
        }
        ensureRunning()
    }

    /**
     * Called when screen changes or user taps/interacts on the lock screen so a sleeping cat
     * wakes up naturally like a real companion noticing movement.
     */
    fun onSuddenScreenActivity() {
        val now = System.currentTimeMillis()
        lastActivityMs = now
        val cur = _state.value
        if (cur.isSleeping && !isInQuizMode && !isInEssentialAppMode && cur.swatPhase == FocusCatSwatPhase.NONE) {
            _state.value = cur.copy(
                mood = FocusCatMood.ALERT,
                pose = FocusCatPose.SITTING,
                blinkAmount = 0f,
                earTwitch = 1f,
                lookX = 0f,
                lookY = -0.15f,
                moodCaption = "Perked up!"
            )
            nextBehaviorAtMs = now + 14_000L
        }
    }

    /**
     * Checks focus elapsed duration and daily goal milestones so the cat visibly celebrates
     * hitting 1 hour, 2 hours, etc., or reaching the daily focus target.
     */
    fun onFocusProgressTick(elapsedMs: Long, dailyGoalPercent: Int) {
        if (isInQuizMode || isInEssentialAppMode) return
        val completedHours = (elapsedMs / 3_600_000L).toInt()
        val now = System.currentTimeMillis()
        if (completedHours > celebratedHourMilestone && completedHours >= 1) {
            celebratedHourMilestone = completedHours
            triggerMilestoneJoy("${completedHours}h deep focus!", now)
        } else if (dailyGoalPercent == 100 && _state.value.milestoneLabel != "Daily Goal Hit!") {
            if (elapsedMs > 60_000L && now > _state.value.milestoneUntilMs) {
                triggerMilestoneJoy("Daily Goal Hit!", now)
            }
        }
    }

    private fun triggerMilestoneJoy(label: String, now: Long) {
        lastActivityMs = now
        _state.value = _state.value.copy(
            mood = FocusCatMood.CELEBRATING,
            pose = FocusCatPose.SITTING,
            milestoneLabel = label,
            milestoneUntilMs = now + 7_500L,
            heartBurstSeq = _state.value.heartBurstSeq + 1L,
            heartOriginX = _state.value.positionX,
            moodCaption = label
        )
        nextBehaviorAtMs = now + 18_000L
    }

    /**
     * Petting & Purr Vibrations: tapping or rubbing the cat closes its eyes happily,
     * spawns floating hearts, and plays a soft rhythmic feline purr vibration.
     */
    fun onPetted(context: Context, touchNormX: Float = _state.value.positionX) {
        val now = System.currentTimeMillis()
        lastActivityMs = now
        val cur = _state.value
        if (cur.pose == FocusCatPose.RUNNING_TO_FOOD || cur.pose == FocusCatPose.EATING || cur.swatPhase != FocusCatSwatPhase.NONE) return

        val clampedX = touchNormX.coerceIn(0.18f, 0.82f)
        val lookTowardTouch = ((clampedX - cur.positionX) * 2.0f).coerceIn(-0.8f, 0.8f)

        _state.value = cur.copy(
            mood = FocusCatMood.PURRING,
            expression = FocusCatExpression.HAPPY_SQUINT,
            headTiltDeg = 0f,
            pupilDilation = 0.72f,
            pose = if (isInQuizMode) {
                FocusCatPose.SITTING
            } else if (cur.pose == FocusCatPose.WALKING || cur.isSleeping || cur.pose == FocusCatPose.PLAYING_YARN) {
                FocusCatPose.LOAFING
            } else {
                cur.pose
            },
            yarnActive = false,
            mothActive = false,
            bubblesActive = false,
            lookX = lookTowardTouch,
            lookY = -0.1f,
            happiness = (cur.happiness + 0.08f).coerceAtMost(1f),
            heartBurstSeq = cur.heartBurstSeq + 1L,
            heartOriginX = cur.positionX,
            purrUntilMs = now + 3_400L,
            moodCaption = if (isInQuizMode) "" else "Purring happily"
        )
        nextBehaviorAtMs = now + 18_000L

        if (now - lastPurrHapticAtMs >= 520L) {
            lastPurrHapticAtMs = now
            triggerRhythmicPurrVibration(context)
        }
    }

    /**
     * Interactive Yarn Ball Play: tosses a bright wool yarn ball onto the stage floor.
     * The cat's pupils dilate wide, it trots/pounces after the ball, bats it back and forth,
     * and plays joyfully!
     */
    fun playWithYarn(context: Context) {
        if (isInQuizMode || isInEssentialAppMode) return
        val now = System.currentTimeMillis()
        lastActivityMs = now
        val cur = _state.value
        if (cur.swatPhase != FocusCatSwatPhase.NONE) return

        val tossRight = cur.positionX < 0.52f
        val startYarnX = if (tossRight) 0.74f else 0.26f
        val velX = if (tossRight) 0.011f else -0.011f
        yarnEndsAtMs = now + 14_500L
        mothEndsAtMs = 0L
        bubblesEndsAtMs = 0L
        brushEndsAtMs = 0L

        _state.value = cur.copy(
            mood = FocusCatMood.PLAYFUL,
            pose = FocusCatPose.PLAYING_YARN,
            expression = FocusCatExpression.WIDE_PUPILS,
            pupilDilation = 0.88f,
            headTiltDeg = 0f,
            bowlActive = false,
            foodLevel = 0f,
            bowlAlpha = 0f,
            isLickingLips = false,
            mothActive = false,
            bubblesActive = false,
            isBrushing = false,
            yarnActive = true,
            yarnX = startYarnX,
            yarnVelocityX = velX,
            yarnBatCount = cur.yarnBatCount + 1,
            targetPositionX = (startYarnX + if (tossRight) -0.14f else 0.14f).coerceIn(0.22f, 0.78f),
            facingRight = startYarnX >= cur.positionX,
            lookX = if (startYarnX >= cur.positionX) 0.8f else -0.8f,
            lookY = 0.35f,
            blinkAmount = 0f,
            earTwitch = 0.9f,
            happiness = (cur.happiness + 0.12f).coerceAtMost(1f),
            energy = (cur.energy - 0.05f).coerceAtLeast(0.15f),
            heartBurstSeq = cur.heartBurstSeq + 1L,
            heartOriginX = cur.positionX,
            moodCaption = "Pouncing on the yarn!"
        )
        nextBehaviorAtMs = now + 15_500L
        triggerSoftTapVibration(context)
        ensureRunning()
    }

    /**
     * Interactive Brush / Groom & Knead ("making biscuits"):
     * triggers gentle grooming sparkles, blissful happy-squint purring, and rhythmic biscuit-kneading!
     */
    fun groomOrBrush(context: Context) {
        if (isInQuizMode || isInEssentialAppMode) return
        val now = System.currentTimeMillis()
        lastActivityMs = now
        val cur = _state.value
        if (cur.swatPhase != FocusCatSwatPhase.NONE || cur.pose == FocusCatPose.RUNNING_TO_FOOD || cur.pose == FocusCatPose.EATING) return

        val makeBiscuits = cur.pose == FocusCatPose.GROOMING || Random.nextBoolean()
        brushEndsAtMs = now + 6_200L
        yarnEndsAtMs = 0L
        mothEndsAtMs = 0L
        bubblesEndsAtMs = 0L

        _state.value = cur.copy(
            mood = FocusCatMood.PURRING,
            pose = if (makeBiscuits) FocusCatPose.KNEADING else FocusCatPose.GROOMING,
            expression = if (makeBiscuits) FocusCatExpression.HAPPY_SQUINT else FocusCatExpression.LICK_NOSE,
            headTiltDeg = 0f,
            pupilDilation = 0.68f,
            yarnActive = false,
            mothActive = false,
            bubblesActive = false,
            isBrushing = true,
            brushBurstSeq = cur.brushBurstSeq + 1L,
            heartBurstSeq = cur.heartBurstSeq + 1L,
            heartOriginX = cur.positionX,
            purrUntilMs = now + 5_500L,
            happiness = (cur.happiness + 0.14f).coerceAtMost(1f),
            moodCaption = if (makeBiscuits) "Making cozy biscuits..." else "Fresh fur grooming..."
        )
        nextBehaviorAtMs = now + 18_000L
        triggerRhythmicPurrVibration(context)
        ensureRunning()
    }

    /**
     * Realistic Feeding Interaction: tapping the Feed button places a filled
     * food bowl on the floor. The cat perks up happily, runs over to the bowl, eats until
     * every kibble piece is gone, licks its lips happily, and the empty bowl fades away.
     */
    fun dropFoodBowl(context: Context, initialNormX: Float? = null) {
        if (isInQuizMode || isInEssentialAppMode) return
        val now = System.currentTimeMillis()
        lastActivityMs = now
        val cur = _state.value
        if (cur.swatPhase != FocusCatSwatPhase.NONE) return

        // If already eating, top up the bowl!
        if (cur.bowlActive && cur.pose == FocusCatPose.EATING) {
            _state.value = cur.copy(
                foodLevel = 1f,
                bowlAlpha = 1f,
                isLickingLips = false,
                heartBurstSeq = cur.heartBurstSeq + 1L,
                heartOriginX = cur.positionX,
                moodCaption = "Refilled! Nom nom..."
            )
            triggerSoftTapVibration(context)
            ensureRunning()
            return
        }

        // Place bowl at a pleasant visible distance so the cat visibly trots happily over to it
        val targetBowlX = if (initialNormX != null) {
            val clamped = initialNormX.coerceIn(0.22f, 0.78f)
            if (abs(clamped - cur.positionX) < 0.24f) {
                if (cur.positionX >= 0.50f) 0.24f else 0.76f
            } else {
                clamped
            }
        } else {
            if (cur.positionX >= 0.50f) 0.24f else 0.76f
        }

        val approachFromLeft = cur.positionX <= targetBowlX
        val eatStopX = if (approachFromLeft) {
            (targetBowlX - 0.16f).coerceIn(0.18f, 0.78f)
        } else {
            (targetBowlX + 0.16f).coerceIn(0.22f, 0.82f)
        }

        yarnEndsAtMs = 0L
        mothEndsAtMs = 0L
        bubblesEndsAtMs = 0L
        brushEndsAtMs = 0L

        _state.value = cur.copy(
            mood = FocusCatMood.PLAYFUL,
            pose = FocusCatPose.RUNNING_TO_FOOD,
            expression = FocusCatExpression.WIDE_PUPILS,
            pupilDilation = 0.80f,
            headTiltDeg = 0f,
            yarnActive = false,
            yarnVelocityX = 0f,
            mothActive = false,
            bubblesActive = false,
            isBrushing = false,
            bowlActive = true,
            bowlX = targetBowlX,
            targetPositionX = eatStopX,
            foodLevel = 1f,
            bowlAlpha = 1f,
            isLickingLips = false,
            blinkAmount = 0f,
            earTwitch = 0.85f,
            facingRight = targetBowlX >= cur.positionX,
            lookX = if (targetBowlX >= cur.positionX) 0.65f else -0.65f,
            lookY = 0.2f,
            heartBurstSeq = cur.heartBurstSeq + 1L,
            heartOriginX = cur.positionX,
            moodCaption = "Ooh, food!"
        )
        triggerSoftTapVibration(context)
        ensureRunning()
    }

    /**
     * Swatting Blocked Notifications: when a notification is blocked while Focus Cat is expanded,
     * queues a sneaky notification bubble that the cat leaps to swat away, releasing the held
     * blocked-count increment on the exact paw-impact frame.
     */
    @Synchronized
    fun enqueueNotificationSwat(heldCount: Boolean) {
        val now = System.currentTimeMillis()
        lastActivityMs = now
        if (!isExpandedMode || isInQuizMode || isInEssentialAppMode) {
            if (heldCount) {
                NotificationBlockerRepository.releaseOneSwattedNotification()
            }
            val cur = _state.value
            if (!isInQuizMode && !isInEssentialAppMode) {
                _state.value = cur.copy(
                    mood = FocusCatMood.PROUD,
                    earTwitch = 1f,
                    blinkAmount = 0f,
                    moodCaption = "Blocked a distraction!"
                )
                nextBehaviorAtMs = now + 8_500L
            }
            return
        }

        pendingSwatHolds.addLast(heldCount)
        _state.value = _state.value.copy(pendingSwatsInQueue = pendingSwatHolds.size)
        if (swatJob?.isActive != true) {
            startNextSwatLocked()
        }
    }

    @Synchronized
    private fun startNextSwatLocked() {
        val heldCount = if (pendingSwatHolds.isNotEmpty()) pendingSwatHolds.removeFirst() else null
        if (heldCount == null) {
            _state.value = _state.value.copy(
                swatPhase = FocusCatSwatPhase.NONE,
                swatProgress = 0f,
                pendingSwatsInQueue = 0
            )
            return
        }

        swatJob = engineScope.launch {
            val fromRight = if (_state.value.positionX > 0.60f) {
                false
            } else if (_state.value.positionX < 0.40f) {
                true
            } else {
                Random.nextBoolean()
            }
            var released = false

            try {
                // Phase 1: Bubble sneaks in at island edge, cat spots it and crouches
                val spotX = if (fromRight) 0.54f else 0.46f
                for (step in 0..8) {
                    val t = step / 8f
                    val cur = _state.value
                    val nextX = cur.positionX + (spotX - cur.positionX) * 0.32f
                    _state.value = cur.copy(
                        mood = FocusCatMood.ALERT,
                        pose = FocusCatPose.CROUCHING,
                        positionX = nextX,
                        targetPositionX = spotX,
                        facingRight = fromRight,
                        lookX = if (fromRight) 0.85f else -0.85f,
                        lookY = -0.15f,
                        blinkAmount = 0f,
                        bowlActive = false,
                        foodLevel = 0f,
                        bowlAlpha = 0f,
                        isLickingLips = false,
                        bubblesActive = false,
                        mothActive = false,
                        yarnActive = false,
                        swatPhase = FocusCatSwatPhase.BUBBLE_PEEKING,
                        swatFromRight = fromRight,
                        swatProgress = t,
                        pendingSwatsInQueue = pendingSwatHolds.size,
                        moodCaption = "Distraction spotted!"
                    )
                    delay(38L)
                }

                // Phase 2: Quick paw lunge & swat!
                for (step in 0..6) {
                    val t = step / 6f
                    val cur = _state.value
                    _state.value = cur.copy(
                        mood = FocusCatMood.PLAYFUL,
                        pose = FocusCatPose.SWATTING,
                        facingRight = fromRight,
                        swatPhase = FocusCatSwatPhase.PAW_STRIKE,
                        swatFromRight = fromRight,
                        swatProgress = t,
                        moodCaption = "Bat away!"
                    )
                    delay(32L)
                }

                // EXACT PAW IMPACT MOMENT -> increment lock screen blocked notification bar now!
                if (heldCount && !released) {
                    released = true
                    NotificationBlockerRepository.releaseOneSwattedNotification()
                }

                // Phase 3: Bubble rockets out of the island
                for (step in 0..8) {
                    val t = step / 8f
                    val cur = _state.value
                    _state.value = cur.copy(
                        mood = FocusCatMood.PROUD,
                        pose = FocusCatPose.SWATTING,
                        swatPhase = FocusCatSwatPhase.BUBBLE_FLYING_AWAY,
                        swatFromRight = fromRight,
                        swatProgress = t,
                        moodCaption = "Swatted away!"
                    )
                    delay(34L)
                }

                // Phase 4: Proud smile & chest puff
                val cur = _state.value
                _state.value = cur.copy(
                    mood = FocusCatMood.PROUD,
                    pose = FocusCatPose.SITTING,
                    lookX = 0f,
                    lookY = -0.05f,
                    swatPhase = FocusCatSwatPhase.PROUD_GLOW,
                    swatProgress = 1f,
                    heartBurstSeq = cur.heartBurstSeq + 1L,
                    heartOriginX = cur.positionX,
                    moodCaption = "Distraction blocked!"
                )
                delay(1_450L)
            } finally {
                if (heldCount && !released) {
                    NotificationBlockerRepository.releaseOneSwattedNotification()
                }
                synchronized(this@FocusCatEngine) {
                    if (pendingSwatHolds.isNotEmpty() && isExpandedMode && !isInQuizMode) {
                        startNextSwatLocked()
                    } else {
                        flushAllPendingSwatsLocked()
                        val now = System.currentTimeMillis()
                        lastActivityMs = now
                        nextBehaviorAtMs = now + 14_000L
                        _state.value = _state.value.copy(
                            swatPhase = FocusCatSwatPhase.NONE,
                            swatProgress = 0f,
                            pendingSwatsInQueue = 0,
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.SITTING,
                            moodCaption = "Guarding your focus"
                        )
                    }
                }
            }
        }
    }

    @Synchronized
    private fun flushAllPendingSwats() {
        flushAllPendingSwatsLocked()
    }

    private fun flushAllPendingSwatsLocked() {
        while (pendingSwatHolds.isNotEmpty()) {
            val held = pendingSwatHolds.removeFirst()
            if (held) NotificationBlockerRepository.releaseOneSwattedNotification()
        }
        NotificationBlockerRepository.flushPendingSwatCounts()
    }

    /** Unlock Quiz Judge: joyful happy hop & tail wag on right answer. */
    fun onQuizAnswerCorrect(context: Context) {
        val now = System.currentTimeMillis()
        lastActivityMs = now
        val cur = _state.value
        _state.value = cur.copy(
            mood = FocusCatMood.CELEBRATING,
            pose = FocusCatPose.QUIZ_HAPPY,
            expression = FocusCatExpression.HAPPY_SQUINT,
            headTiltDeg = 0f,
            pupilDilation = 0.72f,
            blinkAmount = 0f,
            lookX = 0f,
            lookY = -0.1f,
            heartBurstSeq = cur.heartBurstSeq + 1L,
            heartOriginX = cur.positionX,
            quizReactionUntilMs = now + 1_900L,
            moodCaption = ""
        )
        triggerSoftTapVibration(context)
    }

    /**
     * Unlock Quiz Judge: dismayed wrong-answer reaction with paws staying grounded —
     * flattened airplane ears, rapid head-shake, `> <` cringe squint eyes, puffed bristled
     * bottle-brush tail, sweat drop, and `!` pop mark.
     */
    fun onQuizAnswerWrong() {
        val now = System.currentTimeMillis()
        lastActivityMs = now
        val cur = _state.value
        _state.value = cur.copy(
            mood = FocusCatMood.JUDGING,
            pose = FocusCatPose.QUIZ_WRONG,
            expression = FocusCatExpression.CRINGE,
            headTiltDeg = 0f,
            blinkAmount = 0f,
            earTwitch = 1f,
            lookX = 0f,
            lookY = 0f,
            quizReactionUntilMs = now + 2_100L,
            moodCaption = ""
        )
    }

    private fun wakeUpSilently(now: Long, mood: FocusCatMood, pose: FocusCatPose, caption: String) {
        lastActivityMs = now
        _state.value = _state.value.copy(
            mood = mood,
            pose = pose,
            expression = FocusCatExpression.NEUTRAL,
            headTiltDeg = 0f,
            pupilDilation = 0.60f,
            blinkAmount = 0f,
            earTwitch = 0.85f,
            moodCaption = caption
        )
        nextBehaviorAtMs = now + 18_000L
    }

    private fun emitIfChanged(next: FocusCatState) {
        if (_state.value != next) {
            _state.value = next
        }
    }

    private fun stepSimulation(now: Long) {
        var cur = _state.value
        val dtSec = ((now - lastTickAtMs).coerceIn(0L, 1_500L)) / 1000f
        lastTickAtMs = now

        // Subtle living drives progression
        val nextFullness = (cur.fullness - dtSec * 0.0014f).coerceIn(0.15f, 1f)
        val nextEnergy = if (cur.isSleeping) {
            (cur.energy + dtSec * 0.0045f).coerceIn(0.15f, 1f)
        } else {
            (cur.energy - dtSec * 0.0008f).coerceIn(0.15f, 1f)
        }

        // 1. Natural blinking (unless sleeping, purring, yawning, or cringing)
        val forceClosedEyes = cur.isSleeping ||
            cur.mood == FocusCatMood.PURRING ||
            cur.expression == FocusCatExpression.HAPPY_SQUINT ||
            cur.pose == FocusCatPose.KNEADING
        var nextBlink = cur.blinkAmount
        if (cur.pose == FocusCatPose.QUIZ_WRONG || cur.expression == FocusCatExpression.YAWNING) {
            nextBlink = 0f
        } else if (forceClosedEyes) {
            nextBlink = 1f
        } else if (now >= nextBlinkAtMs) {
            val blinkElapsed = now - nextBlinkAtMs
            nextBlink = when {
                blinkElapsed < 85L -> (blinkElapsed / 85f).coerceIn(0f, 1f)
                blinkElapsed < 195L -> (1f - (blinkElapsed - 85f) / 110f).coerceIn(0f, 1f)
                else -> {
                    nextBlinkAtMs = now + Random.nextLong(2_800L, 6_000L)
                    0f
                }
            }
        } else if (nextBlink > 0f) {
            nextBlink = (nextBlink - 0.30f).coerceAtLeast(0f)
        }

        // 2. Subtle natural ear twitching & decay
        var nextEarTwitch = (cur.earTwitch * 0.70f).let { if (it < 0.04f) 0f else it }
        if (!isInQuizMode && !cur.isSleeping && now >= nextEarTwitchAtMs) {
            nextEarTwitch = 0.72f
            nextEarTwitchAtMs = now + Random.nextLong(4_800L, 10_500L)
        }

        cur = cur.copy(
            blinkAmount = nextBlink,
            earTwitch = nextEarTwitch,
            fullness = nextFullness,
            energy = nextEnergy
        )

        // 3. Essential App Suspicious Eyes escalation
        if (isInEssentialAppMode) {
            val entered = essentialEnteredAtMs.takeIf { it > 0L } ?: now
            val elapsed = (now - entered).coerceAtLeast(0L)
            val rawAnger = (elapsed.toFloat() / 270_000f).coerceIn(0.08f, 1f)
            val anger = (rawAnger * 100f).roundToInt() / 100f
            val scanLookX = ((kotlin.math.sin(now / 1_900.0).toFloat() * (0.42f - anger * 0.14f)) * 20f).roundToInt() / 20f
            val caption = when {
                anger < 0.28f -> "Keeping an eye on you..."
                anger < 0.56f -> "Still in here...?"
                anger < 0.82f -> "Focus screen is waiting!"
                else -> "Hmph! Get back to focus!"
            }
            emitIfChanged(
                cur.copy(
                    mood = FocusCatMood.SUSPICIOUS,
                    pose = FocusCatPose.SITTING,
                    expression = FocusCatExpression.SUSPICIOUS,
                    pupilDilation = (0.48f - anger * 0.14f).coerceIn(0.32f, 0.50f),
                    essentialAngerLevel = anger,
                    essentialElapsedMs = (elapsed / 1_000L) * 1_000L,
                    lookX = scanLookX,
                    lookY = 0.15f,
                    moodCaption = caption
                )
            )
            return
        }

        // 4. Unlock Quiz Judge state (compact cat-only judge)
        if (isInQuizMode) {
            val reactionActive = now < cur.quizReactionUntilMs
            if (!reactionActive && (cur.pose == FocusCatPose.QUIZ_HAPPY || cur.pose == FocusCatPose.QUIZ_WRONG)) {
                cur = cur.copy(
                    mood = FocusCatMood.JUDGING,
                    pose = FocusCatPose.SITTING,
                    expression = FocusCatExpression.NEUTRAL,
                    moodCaption = ""
                )
            }
            val gazeX = ((kotlin.math.sin(now / 2_400.0).toFloat() * 0.24f) * 20f).roundToInt() / 20f
            emitIfChanged(
                cur.copy(
                    lookX = if (cur.pose == FocusCatPose.QUIZ_WRONG) 0f else gazeX,
                    lookY = if (cur.pose == FocusCatPose.QUIZ_WRONG) 0f else 0.28f
                )
            )
            return
        }

        // 5. Blocked notification swat takes priority while animating
        if (cur.swatPhase != FocusCatSwatPhase.NONE) {
            emitIfChanged(cur)
            return
        }

        // 6. Realistic Food Bowl Feeding Sequence
        if (cur.bowlActive) {
            lastActivityMs = now
            when {
                cur.pose == FocusCatPose.RUNNING_TO_FOOD -> {
                    val dx = cur.targetPositionX - cur.positionX
                    val absDx = abs(dx)
                    if (absDx <= 0.012f) {
                        eatingStartedAtMs = now
                        emitIfChanged(
                            cur.copy(
                                mood = FocusCatMood.PURRING,
                                pose = FocusCatPose.EATING,
                                expression = FocusCatExpression.HAPPY_SQUINT,
                                positionX = cur.targetPositionX,
                                facingRight = cur.bowlX >= cur.targetPositionX,
                                lookX = 0f,
                                lookY = 0.65f,
                                isLickingLips = false,
                                moodCaption = "Nom nom nom..."
                            )
                        )
                    } else {
                        val step = sign(dx) * minOf(absDx, 0.0165f)
                        emitIfChanged(
                            cur.copy(
                                mood = FocusCatMood.PLAYFUL,
                                pose = FocusCatPose.RUNNING_TO_FOOD,
                                expression = FocusCatExpression.WIDE_PUPILS,
                                pupilDilation = 0.80f,
                                positionX = (cur.positionX + step).coerceIn(0.18f, 0.82f),
                                facingRight = cur.bowlX >= cur.positionX,
                                lookX = if (cur.bowlX >= cur.positionX) 0.7f else -0.7f,
                                lookY = 0.25f,
                                moodCaption = "Ooh, food!"
                            )
                        )
                    }
                    return
                }

                cur.pose == FocusCatPose.EATING -> {
                    val eatElapsed = (now - eatingStartedAtMs).coerceAtLeast(0L)
                    val cyclePosMs = eatElapsed % 3_150L
                    val lickingNow = eatElapsed > 1_800L && cyclePosMs >= 2_450L
                    val nextFood = if (lickingNow) {
                        cur.foodLevel
                    } else {
                        (cur.foodLevel - 0.0074f).coerceAtLeast(0f)
                    }

                    if (nextFood <= 0f) {
                        bowlFadeStartMs = now + 520L
                        emitIfChanged(
                            cur.copy(
                                mood = FocusCatMood.PURRING,
                                pose = FocusCatPose.SITTING,
                                expression = FocusCatExpression.LICK_NOSE,
                                fullness = 1f,
                                happiness = (cur.happiness + 0.14f).coerceAtMost(1f),
                                foodLevel = 0f,
                                bowlAlpha = 1f,
                                isLickingLips = true,
                                lookX = 0f,
                                lookY = 0f,
                                purrUntilMs = now + 3_800L,
                                heartBurstSeq = cur.heartBurstSeq + 1L,
                                heartOriginX = cur.positionX,
                                moodCaption = "Yummy! All full"
                            )
                        )
                    } else {
                        val caption = when {
                            lickingNow -> "Mmm, delicious!"
                            nextFood > 0.64f -> "Nom nom nom..."
                            nextFood > 0.26f -> "Crunch crunch..."
                            else -> "Licking the bowl clean..."
                        }
                        emitIfChanged(
                            cur.copy(
                                mood = FocusCatMood.PURRING,
                                pose = FocusCatPose.EATING,
                                expression = if (lickingNow) FocusCatExpression.LICK_NOSE else FocusCatExpression.HAPPY_SQUINT,
                                foodLevel = nextFood,
                                bowlAlpha = 1f,
                                isLickingLips = lickingNow,
                                facingRight = cur.bowlX >= cur.positionX,
                                moodCaption = caption
                            )
                        )
                    }
                    return
                }

                cur.foodLevel <= 0f -> {
                    val stillLicking = now < bowlFadeStartMs + 520L
                    val nextAlpha = if (now >= bowlFadeStartMs) {
                        (cur.bowlAlpha - 0.072f).coerceAtLeast(0f)
                    } else {
                        cur.bowlAlpha
                    }
                    if (nextAlpha <= 0f) {
                        nextBehaviorAtMs = now + Random.nextLong(10_000L, 16_000L)
                        emitIfChanged(
                            cur.copy(
                                bowlActive = false,
                                bowlAlpha = 0f,
                                foodLevel = 0f,
                                isLickingLips = false,
                                expression = FocusCatExpression.HAPPY_SQUINT
                            )
                        )
                    } else {
                        emitIfChanged(
                            cur.copy(
                                bowlAlpha = nextAlpha,
                                isLickingLips = stillLicking,
                                expression = if (stillLicking) FocusCatExpression.LICK_NOSE else FocusCatExpression.HAPPY_SQUINT
                            )
                        )
                    }
                    return
                }
            }
        }

        // 7. Interactive Yarn Ball Play sequence (cat chases, bats yarn ball back & forth!)
        if (cur.yarnActive) {
            if (now >= yarnEndsAtMs) {
                cur = cur.copy(
                    yarnActive = false,
                    yarnVelocityX = 0f,
                    pose = FocusCatPose.SITTING,
                    mood = FocusCatMood.PURRING,
                    expression = FocusCatExpression.HAPPY_SQUINT,
                    headTiltDeg = 0f,
                    pupilDilation = 0.66f,
                    purrUntilMs = now + 2_800L,
                    moodCaption = "Great playtime!"
                )
                nextBehaviorAtMs = now + Random.nextLong(10_000L, 16_000L)
            } else {
                var nextYarnX = cur.yarnX + cur.yarnVelocityX
                var nextVelX = cur.yarnVelocityX * 0.965f
                if (nextYarnX <= 0.20f) {
                    nextYarnX = 0.20f
                    nextVelX = abs(nextVelX).coerceAtLeast(0.008f)
                } else if (nextYarnX >= 0.80f) {
                    nextYarnX = 0.80f
                    nextVelX = -abs(nextVelX).coerceAtLeast(0.008f)
                }
                val nextSpin = (cur.yarnSpinDeg + nextVelX * 1950f) % 360f

                val dxToYarn = nextYarnX - cur.positionX
                val dist = abs(dxToYarn)
                var nextCatX = cur.positionX
                var nextBatCount = cur.yarnBatCount
                var nextPose = FocusCatPose.PLAYING_YARN
                var caption = "Chasing the yarn!"

                if (dist > 0.14f) {
                    val step = sign(dxToYarn) * minOf(dist - 0.10f, 0.014f)
                    nextCatX = (cur.positionX + step).coerceIn(0.20f, 0.80f)
                } else {
                    // Cat reaches yarn and bats it across the habitat!
                    if (abs(nextVelX) < 0.0045f) {
                        val batDir = if (nextYarnX > 0.50f) -1f else 1f
                        nextVelX = batDir * (0.013f + Random.nextFloat() * 0.006f)
                        nextBatCount += 1
                    }
                    caption = if (nextBatCount % 2 == 0) "Bat! Bat! Roll!" else "Pouncing on the yarn!"
                }

                emitIfChanged(
                    cur.copy(
                        mood = FocusCatMood.PLAYFUL,
                        pose = nextPose,
                        expression = FocusCatExpression.WIDE_PUPILS,
                        pupilDilation = 0.88f,
                        headTiltDeg = 0f,
                        positionX = nextCatX,
                        facingRight = dxToYarn >= 0f,
                        lookX = sign(dxToYarn) * 0.85f,
                        lookY = 0.35f,
                        yarnX = nextYarnX,
                        yarnVelocityX = nextVelX,
                        yarnSpinDeg = nextSpin,
                        yarnBatCount = nextBatCount,
                        moodCaption = caption
                    )
                )
                return
            }
        }

        // 8. Autonomous Butterfly Tracking & Chirping (head kept still!)
        if (cur.mothActive) {
            if (now >= mothEndsAtMs) {
                cur = cur.copy(
                    mothActive = false,
                    pose = FocusCatPose.SITTING,
                    mood = FocusCatMood.CALM,
                    expression = FocusCatExpression.NEUTRAL,
                    headTiltDeg = 0f,
                    pupilDilation = 0.64f,
                    moodCaption = "Where did it go?"
                )
                nextBehaviorAtMs = now + Random.nextLong(16_000L, 26_000L)
            } else {
                val phase = (now % 10_000L) / 10_000f * 6.28318f
                val nextMothX = (0.50f + 0.28f * kotlin.math.sin(phase.toDouble()).toFloat()).coerceIn(0.20f, 0.80f)
                val nextMothY = (0.32f + 0.14f * kotlin.math.cos((phase * 1.7f).toDouble()).toFloat()).coerceIn(0.16f, 0.56f)
                val dx = nextMothX - cur.positionX
                val isChirping = ((now / 700L) % 3L) == 0L
                emitIfChanged(
                    cur.copy(
                        mood = FocusCatMood.PLAYFUL,
                        pose = FocusCatPose.WATCHING_MOTH,
                        expression = if (isChirping) FocusCatExpression.CHIRP else FocusCatExpression.WIDE_PUPILS,
                        pupilDilation = 0.90f,
                        headTiltDeg = 0f,
                        facingRight = dx >= 0f,
                        lookX = (dx * 2.2f).coerceIn(-0.9f, 0.9f),
                        lookY = ((nextMothY - 0.55f) * 1.4f).coerceIn(-0.85f, 0.15f),
                        mothX = nextMothX,
                        mothY = nextMothY,
                        moodCaption = if (isChirping) "Ek-ek-ek! Butterfly!" else "Watching the butterfly..."
                    )
                )
                return
            }
        }

        // 8b. Autonomous Floating Soap Bubbles Play (head kept still!)
        if (cur.bubblesActive) {
            if (now >= bubblesEndsAtMs) {
                cur = cur.copy(
                    bubblesActive = false,
                    pose = FocusCatPose.SITTING,
                    mood = FocusCatMood.CALM,
                    expression = FocusCatExpression.HAPPY_SQUINT,
                    headTiltDeg = 0f,
                    pupilDilation = 0.62f,
                    moodCaption = "Pop! So fun!"
                )
                nextBehaviorAtMs = now + Random.nextLong(16_000L, 26_000L)
            } else {
                val phase = ((now % 6_000L) / 6_000f)
                val nextBX = (0.50f + 0.24f * kotlin.math.sin(phase * 6.28318)).toFloat().coerceIn(0.22f, 0.78f)
                val nextBY = (0.48f - phase * 0.24f).coerceIn(0.18f, 0.54f)
                val dx = nextBX - cur.positionX
                emitIfChanged(
                    cur.copy(
                        mood = FocusCatMood.PLAYFUL,
                        pose = FocusCatPose.CROUCHING,
                        expression = FocusCatExpression.WIDE_PUPILS,
                        pupilDilation = 0.88f,
                        headTiltDeg = 0f,
                        facingRight = dx >= 0f,
                        lookX = (dx * 2.0f).coerceIn(-0.9f, 0.9f),
                        lookY = ((nextBY - 0.52f) * 1.3f).coerceIn(-0.85f, 0.10f),
                        bubbleX = nextBX,
                        bubbleY = nextBY,
                        bubblePhase = phase,
                        moodCaption = "Chasing bubbles!"
                    )
                )
                return
            }
        }

        // 9. Brush / Groom / Knead expiry
        if (cur.isBrushing && now >= brushEndsAtMs) {
            cur = cur.copy(
                isBrushing = false,
                pose = FocusCatPose.LOAFING,
                expression = FocusCatExpression.HAPPY_SQUINT,
                headTiltDeg = 0f,
                moodCaption = "Silky smooth coat"
            )
        }

        // 10. Milestone celebration decay
        if (cur.milestoneUntilMs > 0L && now >= cur.milestoneUntilMs) {
            cur = cur.copy(
                milestoneLabel = null,
                milestoneUntilMs = 0L,
                mood = FocusCatMood.CALM,
                expression = FocusCatExpression.NEUTRAL,
                moodCaption = "Purring softly"
            )
        }

        // 11. Purr decay back to calm
        if (cur.mood == FocusCatMood.PURRING && now >= cur.purrUntilMs) {
            cur = cur.copy(
                mood = FocusCatMood.CALM,
                expression = FocusCatExpression.NEUTRAL,
                headTiltDeg = 0f,
                moodCaption = "Content & cozy"
            )
        }

        // 12. Relaxed, unhurried horizontal strolling when roaming in expanded mode
        if (cur.pose == FocusCatPose.WALKING) {
            val dx = cur.targetPositionX - cur.positionX
            if (abs(dx) <= 0.010f) {
                val arrivePose = if (Random.nextFloat() < 0.58f) FocusCatPose.LOAFING else FocusCatPose.SITTING
                cur = cur.copy(
                    positionX = cur.targetPositionX,
                    pose = arrivePose,
                    mood = FocusCatMood.CALM,
                    expression = FocusCatExpression.NEUTRAL,
                    headTiltDeg = 0f,
                    pupilDilation = 0.56f,
                    lookX = if (cur.facingRight) 0.15f else -0.15f,
                    lookY = 0f,
                    moodCaption = if (arrivePose == FocusCatPose.LOAFING) "Cozy loaf mode" else "Settled in"
                )
                nextBehaviorAtMs = now + Random.nextLong(12_000L, 20_000L)
            } else {
                val step = sign(dx) * minOf(abs(dx), 0.0048f)
                cur = cur.copy(
                    positionX = (cur.positionX + step).coerceIn(0.22f, 0.78f),
                    facingRight = dx >= 0f,
                    lookX = sign(dx) * 0.42f,
                    lookY = 0.04f
                )
            }
            emitIfChanged(cur)
            return
        }

        // 13. Lively Small-Island & Idle Facial Micro-Expressions (makes the cat active & living!)
        if (!cur.isSleeping &&
            cur.mood != FocusCatMood.PURRING &&
            cur.mood != FocusCatMood.CELEBRATING &&
            cur.pose != FocusCatPose.STRETCHING &&
            cur.pose != FocusCatPose.GROOMING &&
            cur.pose != FocusCatPose.KNEADING
        ) {
            if (smallExprUntilMs > 0L && now >= smallExprUntilMs) {
                smallExprUntilMs = 0L
                cur = cur.copy(
                    expression = FocusCatExpression.NEUTRAL,
                    headTiltDeg = 0f,
                    pupilDilation = 0.56f,
                    lookX = 0f,
                    lookY = 0f,
                    pose = if (cur.pose == FocusCatPose.YAWNING) FocusCatPose.SITTING else cur.pose
                )
                nextSmallExprAtMs = now + Random.nextLong(8_500L, 14_500L)
            } else if (smallExprUntilMs == 0L && now >= nextSmallExprAtMs) {
                val r = Random.nextFloat()
                when {
                    r < 0.26f -> {
                        // Adorable relaxed blep (:p tiny pink tongue!) with still head
                        cur = cur.copy(
                            expression = FocusCatExpression.BLEP,
                            headTiltDeg = 0f,
                            pupilDilation = 0.64f,
                            lookX = 0f,
                            lookY = 0.05f
                        )
                        smallExprUntilMs = now + 2_800L
                    }
                    r < 0.48f -> {
                        // Cute cozy cat yawn!
                        cur = cur.copy(
                            expression = FocusCatExpression.YAWNING,
                            pose = if (isExpandedMode) FocusCatPose.YAWNING else cur.pose,
                            headTiltDeg = 0f,
                            moodCaption = "Big cozy yawn..."
                        )
                        smallExprUntilMs = now + 2_100L
                    }
                    r < 0.72f -> {
                        // Affectionate slow-blink squint ("cat kiss")
                        cur = cur.copy(
                            expression = FocusCatExpression.HAPPY_SQUINT,
                            headTiltDeg = 0f,
                            lookX = 0f,
                            lookY = 0f
                        )
                        smallExprUntilMs = now + 1_900L
                    }
                    r < 0.86f -> {
                        // Quick cute nose-lick / lip-lick
                        cur = cur.copy(
                            expression = FocusCatExpression.LICK_NOSE,
                            headTiltDeg = 0f
                        )
                        smallExprUntilMs = now + 1_500L
                    }
                    else -> {
                        // Alert bird-watching chirp (:o) with eyes looking up, head still!
                        cur = cur.copy(
                            expression = FocusCatExpression.CHIRP,
                            pupilDilation = 0.88f,
                            headTiltDeg = 0f,
                            lookX = if (Random.nextBoolean()) 0.6f else -0.6f,
                            lookY = -0.45f,
                            earTwitch = 0.9f
                        )
                        smallExprUntilMs = now + 1_800L
                    }
                }
            }
        }

        // 14. Autonomous Living-Cat Behaviors (more common butterfly + bubbles + yarn + calm pacing, zero head movement)
        if (now >= nextBehaviorAtMs && cur.mood != FocusCatMood.PURRING && cur.mood != FocusCatMood.CELEBRATING) {
            val idleMs = now - lastActivityMs
            if (idleMs >= SLEEP_AFTER_IDLE_MS) {
                val flopped = Random.nextFloat() < 0.35f
                cur = cur.copy(
                    mood = FocusCatMood.SLEEPY,
                    pose = if (flopped) FocusCatPose.FLOPPED_NAP else FocusCatPose.SLEEPING,
                    expression = FocusCatExpression.DROWSY,
                    headTiltDeg = 0f,
                    lookX = 0f,
                    lookY = 0.25f,
                    moodCaption = if (flopped) "Flopped cozy nap" else "Snoozing quietly"
                )
                nextBehaviorAtMs = now + Random.nextLong(28_000L, 45_000L)
            } else {
                val roll = Random.nextFloat()
                when {
                    isExpandedMode && roll < 0.28f -> {
                        // Fluttering colorful butterfly appears more frequently!
                        mothEndsAtMs = now + 11_000L
                        cur = cur.copy(
                            mood = FocusCatMood.PLAYFUL,
                            pose = FocusCatPose.WATCHING_MOTH,
                            expression = FocusCatExpression.WIDE_PUPILS,
                            headTiltDeg = 0f,
                            pupilDilation = 0.90f,
                            mothActive = true,
                            mothX = if (cur.positionX > 0.5f) 0.30f else 0.70f,
                            mothY = 0.30f,
                            moodCaption = "Ooh, a butterfly!"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(18_000L, 28_000L)
                    }
                    isExpandedMode && roll < 0.50f -> {
                        // Floating iridescent soap bubbles!
                        bubblesEndsAtMs = now + 10_000L
                        cur = cur.copy(
                            mood = FocusCatMood.PLAYFUL,
                            pose = FocusCatPose.CROUCHING,
                            expression = FocusCatExpression.WIDE_PUPILS,
                            headTiltDeg = 0f,
                            pupilDilation = 0.88f,
                            bubblesActive = true,
                            bubbleX = if (cur.positionX > 0.5f) 0.34f else 0.66f,
                            bubbleY = 0.44f,
                            bubblePhase = 0f,
                            moodCaption = "Chasing bubbles!"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(18_000L, 28_000L)
                    }
                    isExpandedMode && roll < 0.66f -> {
                        // Autonomous rolling yarn ball toy!
                        val tossRight = cur.positionX < 0.52f
                        val startYarnX = if (tossRight) 0.74f else 0.26f
                        yarnEndsAtMs = now + 11_000L
                        cur = cur.copy(
                            mood = FocusCatMood.PLAYFUL,
                            pose = FocusCatPose.PLAYING_YARN,
                            expression = FocusCatExpression.WIDE_PUPILS,
                            headTiltDeg = 0f,
                            pupilDilation = 0.88f,
                            yarnActive = true,
                            yarnX = startYarnX,
                            yarnVelocityX = if (tossRight) 0.010f else -0.010f,
                            yarnBatCount = cur.yarnBatCount + 1,
                            targetPositionX = (startYarnX + if (tossRight) -0.14f else 0.14f).coerceIn(0.22f, 0.78f),
                            facingRight = startYarnX >= cur.positionX,
                            moodCaption = "Playing with yarn!"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(18_000L, 28_000L)
                    }
                    isExpandedMode && roll < 0.78f -> {
                        val destX = (Random.nextFloat() * 0.52f + 0.24f).let { candidate ->
                            if (abs(candidate - cur.positionX) < 0.16f) {
                                if (cur.positionX > 0.5f) 0.26f else 0.74f
                            } else candidate
                        }
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.WALKING,
                            expression = FocusCatExpression.NEUTRAL,
                            headTiltDeg = 0f,
                            pupilDilation = 0.58f,
                            targetPositionX = destX,
                            facingRight = destX >= cur.positionX,
                            moodCaption = "Strolling calmly"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(22_000L, 32_000L)
                    }
                    roll < 0.86f -> {
                        // Biscuit kneading (head still!)
                        cur = cur.copy(
                            mood = FocusCatMood.PURRING,
                            pose = FocusCatPose.KNEADING,
                            expression = FocusCatExpression.HAPPY_SQUINT,
                            headTiltDeg = 0f,
                            purrUntilMs = now + 6_500L,
                            moodCaption = "Making cozy biscuits..."
                        )
                        nextBehaviorAtMs = now + Random.nextLong(16_000L, 26_000L)
                    }
                    roll < 0.93f -> {
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.LOAFING,
                            expression = if (Random.nextFloat() < 0.35f) FocusCatExpression.BLEP else FocusCatExpression.NEUTRAL,
                            headTiltDeg = 0f,
                            lookX = Random.nextFloat() * 0.7f - 0.35f,
                            lookY = Random.nextFloat() * 0.3f - 0.15f,
                            moodCaption = "Cozy loaf mode"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(18_000L, 28_000L)
                    }
                    else -> {
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.STRETCHING,
                            expression = FocusCatExpression.HAPPY_SQUINT,
                            headTiltDeg = 0f,
                            lookX = 0f,
                            lookY = -0.08f,
                            moodCaption = "Comfy stretch"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(16_000L, 24_000L)
                    }
                }
            }
        }

        emitIfChanged(cur)
    }

    /**
     * Triggers a genuine soft, rhythmic feline purr waveform (gentle inhale-purr-exhale pulses)
     * rather than a harsh notification buzz.
     */
    private fun triggerRhythmicPurrVibration(context: Context) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 38, 28, 42, 26, 46, 32, 36, 48, 44, 28, 38)
                val amplitudes = intArrayOf(0, 34, 0, 52, 0, 64, 0, 44, 0, 54, 0, 30)
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(longArrayOf(0, 28, 45, 32, 45, 28), -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 25, 45, 30, 45, 25), -1)
            }
        }
    }

    private fun triggerSoftTapVibration(context: Context) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vibrator.hasAmplitudeControl()) 65 else VibrationEffect.DEFAULT_AMPLITUDE
                vibrator.vibrate(VibrationEffect.createOneShot(24L, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(24L)
            }
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        val appCtx = context.applicationContext
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
