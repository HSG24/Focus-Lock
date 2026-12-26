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
    WATCHING_MOTH,
    STUDYING_DESK,
    COZY_SIP,
    COMPUTER_KEYBOARD,
    QUIZ_HAPPY,
    QUIZ_WRONG
}

enum class CatTouchZone {
    NONE,
    HEAD,
    CHIN,
    BACK,
    BELLY,
    PAW,
    TAIL
}

enum class FocusCatProp {
    NONE,
    DESK_NOTEBOOK,
    WARM_MUG,
    COMPUTER_SETUP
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
    /** Button-triggered fluttering butterflies (never autonomous), with perching on cat! */
    val mothActive: Boolean = false,
    val mothX: Float = 0.64f,
    val mothY: Float = 0.34f,
    val butterflyPerched: Boolean = false,
    val butterflySecondX: Float = 0.34f,
    val butterflySecondY: Float = 0.28f,
    /** Autonomous floating soap bubble: cat sits, watches, accurately reaches paw to tap, then pops! */
    val bubblesActive: Boolean = false,
    val bubbleX: Float = 0.64f,
    val bubbleY: Float = 0.54f,
    val bubbleTapProgress: Float = 0f,
    val bubblePopped: Boolean = false,
    val bubblePopProgress: Float = 0f,
    /** Cute compact interactive props for equal-chance autonomous behaviors. */
    val activeProp: FocusCatProp = FocusCatProp.NONE,
    val propX: Float = 0.64f,
    val propY: Float = 0.56f,
    val propPhase: Float = 0f,
    /** Computer + keyboard sarcastic typing action state. */
    val computerElapsedMs: Long = 0L,
    val computerMessageIndex: Int = 0,
    val computerMessage: String = "",
    val computerTypedCount: Int = 0,
    val computerFadeAlpha: Float = 1f,
    /** Real-cat physical touch animations & reactions per body part. */
    val headBendAmount: Float = 0f,
    val backArchAmount: Float = 0f,
    val tailPuffedUntilMs: Long = 0L,
    val bellyGuardUntilMs: Long = 0L,
    val pawPullUntilMs: Long = 0L,
    val pulledLeftPaw: Boolean = false,
    val lastTouchedZone: CatTouchZone = CatTouchZone.NONE,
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

    val isTailIrritated: Boolean
        get() = System.currentTimeMillis() < tailPuffedUntilMs

    val isBellyGuarded: Boolean
        get() = System.currentTimeMillis() < bellyGuardUntilMs

    val isPawPulled: Boolean
        get() = System.currentTimeMillis() < pawPullUntilMs

    /** Crisp 1-word status badge shown on the right wing of the small Focus Cat Dynamic Island. */
    val smallActivityTag: String
        get() = when {
            swatPhase != FocusCatSwatPhase.NONE -> "GUARD"
            isTailIrritated || isBellyGuarded -> "HISS"
            pose == FocusCatPose.EATING || pose == FocusCatPose.RUNNING_TO_FOOD -> "NOM"
            bubblesActive -> "BUBBLE"
            pose == FocusCatPose.STUDYING_DESK || activeProp == FocusCatProp.DESK_NOTEBOOK -> "STUDY"
            pose == FocusCatPose.COZY_SIP || activeProp == FocusCatProp.WARM_MUG -> "SIP"
            pose == FocusCatPose.COMPUTER_KEYBOARD || activeProp == FocusCatProp.COMPUTER_SETUP -> "TYPE"
            pose == FocusCatPose.YAWNING || expression == FocusCatExpression.YAWNING -> "YAWN"
            pose == FocusCatPose.WATCHING_MOTH || mothActive -> "FLUTTER"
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
    private const val SLEEP_AFTER_IDLE_MS = 90_000L
    private const val EXPANDED_BEHAVIOR_COUNT = 4
    private const val SMALL_BEHAVIOR_COUNT = 3
    private const val STUDY_DESK_DURATION_MS = 10_000L
    private const val COZY_SIP_DURATION_MS = 9_500L
    private const val COMPUTER_ACTION_DURATION_MS = 10_790L
    internal const val COMPUTER_FADE_IN_MS = 550L
    internal const val COMPUTER_LOOK_END_MS = 1_150L
    internal const val COMPUTER_WALK_TO_KB_START_MS = 1_150L
    internal const val COMPUTER_WALK_TO_KB_END_MS = 2_050L
    internal const val COMPUTER_TYPE_START_MS = 2_300L
    internal const val COMPUTER_MS_PER_CHAR = 80L
    internal const val COMPUTER_STAND_PAUSE_MS = 300L
    internal const val COMPUTER_WALK_BACK_MS = 900L
    internal const val COMPUTER_HOLD_MS = 3_500L
    internal const val COMPUTER_FADE_OUT_MS = 750L

    internal fun computerTypeEndMs(msgLength: Int): Long =
        COMPUTER_TYPE_START_MS + msgLength.coerceAtLeast(1) * COMPUTER_MS_PER_CHAR

    internal fun computerWalkBackStartMs(msgLength: Int): Long =
        computerTypeEndMs(msgLength) + COMPUTER_STAND_PAUSE_MS

    internal fun computerWalkBackEndMs(msgLength: Int): Long =
        computerWalkBackStartMs(msgLength) + COMPUTER_WALK_BACK_MS

    internal fun computerHoldEndMs(msgLength: Int): Long =
        computerWalkBackEndMs(msgLength) + COMPUTER_HOLD_MS

    internal fun computerActionDurationMs(msgLength: Int): Long =
        computerHoldEndMs(msgLength) + COMPUTER_FADE_OUT_MS

    val SARCASTIC_COMPUTER_MESSAGES: List<String> = listOf(
        "Oh wow, still locked in? Want a medal?",
        "Daydreaming counts as studying, right?",
        "404: Focus not found. Try again.",
        "Plot twist: I'm the productive one.",
        "Breaks are great. This is break #47."
    )

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(FocusCatState())
    val state: StateFlow<FocusCatState> = _state.asStateFlow()

    private var loopJob: Job? = null
    private var swatJob: Job? = null
    private var lastActivityMs: Long = System.currentTimeMillis()
    private var nextBlinkAtMs: Long = System.currentTimeMillis() + 3_400L
    private var nextBehaviorAtMs: Long = System.currentTimeMillis() + 7_500L
    private var nextEarTwitchAtMs: Long = System.currentTimeMillis() + 5_200L
    private var nextSmallExprAtMs: Long = System.currentTimeMillis() + 8_500L
    private var smallExprUntilMs: Long = 0L
    private var sleepEndsAtMs: Long = 0L
    private var mothStartedAtMs: Long = 0L
    private var mothEndsAtMs: Long = 0L
    private var bubblesStartedAtMs: Long = 0L
    private var bubblesEndsAtMs: Long = 0L
    private var propEndsAtMs: Long = 0L
    private var computerStartedAtMs: Long = 0L
    private var computerPlayedThisExpand: Boolean = false
    private var lastComputerMessageIndex: Int = -1
    private var brushEndsAtMs: Long = 0L
    private val expandedBehaviorBag = mutableListOf<Int>()
    private val smallBehaviorBag = mutableListOf<Int>()
    private var lastExpandedBehavior: Int = -1
    private var lastSmallBehavior: Int = -1
    private var lastTickAtMs: Long = System.currentTimeMillis()
    private var lastPurrHapticAtMs: Long = 0L
    private var lastPetHeartAtMs: Long = 0L
    private var lastTouchAtMs: Long = 0L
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
            swatJob?.cancel()
            swatJob = null
            flushAllPendingSwatsLocked()
            val cur = _state.value
            if (cur.swatPhase != FocusCatSwatPhase.NONE || cur.pendingSwatsInQueue > 0) {
                _state.value = cur.copy(
                    swatPhase = FocusCatSwatPhase.NONE,
                    swatProgress = 0f,
                    pendingSwatsInQueue = 0
                )
            }
        } else {
            val now = System.currentTimeMillis()
            lastTickAtMs = now
            nextBlinkAtMs = now + 2_600L
            nextEarTwitchAtMs = now + 6_500L
            if (runningRequested) {
                ensureRunning()
            }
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
            cur.pose == FocusCatPose.WATCHING_MOTH ||
            cur.pose == FocusCatPose.STUDYING_DESK ||
            cur.pose == FocusCatPose.COZY_SIP ||
            cur.pose == FocusCatPose.COMPUTER_KEYBOARD ||
            cur.pose == FocusCatPose.GROOMING ||
            cur.pose == FocusCatPose.KNEADING ||
            cur.pose == FocusCatPose.YAWNING ||
            cur.pose == FocusCatPose.QUIZ_HAPPY ||
            cur.pose == FocusCatPose.QUIZ_WRONG ||
            cur.expression == FocusCatExpression.YAWNING ||
            cur.expression == FocusCatExpression.LICK_NOSE ||
            cur.expression == FocusCatExpression.CHIRP ||
            cur.mothActive ||
            cur.bubblesActive ||
            cur.activeProp != FocusCatProp.NONE ||
            cur.headBendAmount > 0.02f ||
            cur.backArchAmount > 0.02f ||
            cur.isTailIrritated ||
            cur.isBellyGuarded ||
            cur.isPawPulled ||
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
        mothStartedAtMs = 0L
        mothEndsAtMs = 0L
        bubblesStartedAtMs = 0L
        bubblesEndsAtMs = 0L
        propEndsAtMs = 0L
        computerStartedAtMs = 0L
        computerPlayedThisExpand = false
        brushEndsAtMs = 0L
        smallExprUntilMs = 0L
        nextSmallExprAtMs = now + 10_000L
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
            mothStartedAtMs = 0L
            mothEndsAtMs = 0L
            bubblesStartedAtMs = 0L
            bubblesEndsAtMs = 0L
            propEndsAtMs = 0L
            computerStartedAtMs = 0L
            computerPlayedThisExpand = false
            brushEndsAtMs = 0L
            if (_state.value.bowlActive ||
                _state.value.mothActive ||
                _state.value.bubblesActive ||
                _state.value.activeProp != FocusCatProp.NONE ||
                _state.value.isBrushing ||
                _state.value.pose == FocusCatPose.EATING ||
                _state.value.pose == FocusCatPose.RUNNING_TO_FOOD ||
                _state.value.pose == FocusCatPose.WATCHING_MOTH
            ) {
                _state.value = _state.value.copy(
                    bowlActive = false,
                    foodLevel = 0f,
                    bowlAlpha = 0f,
                    isLickingLips = false,
                    mothActive = false,
                    butterflyPerched = false,
                    bubblesActive = false,
                    bubbleTapProgress = 0f,
                    bubblePopped = false,
                    bubblePopProgress = 0f,
                    activeProp = FocusCatProp.NONE,
                    computerElapsedMs = 0L,
                    computerTypedCount = 0,
                    computerFadeAlpha = 0f,
                    headBendAmount = 0f,
                    backArchAmount = 0f,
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
            mothStartedAtMs = 0L
            mothEndsAtMs = 0L
            bubblesStartedAtMs = 0L
            bubblesEndsAtMs = 0L
            propEndsAtMs = 0L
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
                mothActive = false,
                butterflyPerched = false,
                bubblesActive = false,
                activeProp = FocusCatProp.NONE,
                headBendAmount = 0f,
                backArchAmount = 0f,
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
            lastActivityMs = now
            sleepEndsAtMs = 0L
            mothStartedAtMs = 0L
            mothEndsAtMs = 0L
            bubblesStartedAtMs = 0L
            bubblesEndsAtMs = 0L
            brushEndsAtMs = 0L
            if (!computerPlayedThisExpand && cur.swatPhase == FocusCatSwatPhase.NONE) {
                _state.value = buildComputerStartState(cur, now)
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
        onCatTouched(context, CatTouchZone.HEAD, touchNormX, isDrag = false)
    }

    /**
     * Real-cat body-part touch & slide interaction:
     * - NONE (empty space): ignored (no purr!).
     * - HEAD / CHIN: bends head down gently while dragging, flows hearts & purr vibration.
     * - BACK: arches spine softly & purrs.
     * - TAIL: annoyed/angry! Puffs & whips tail, flattens ears, sharp buzz.
     * - BELLY: startled belly-trap guard.
     * - PAW: swiftly pulls the touched paw back.
     */
    fun onCatTouched(
        context: Context,
        zone: CatTouchZone,
        touchNormX: Float = _state.value.positionX,
        isDrag: Boolean = false
    ) {
        if (zone == CatTouchZone.NONE) return
        val now = System.currentTimeMillis()
        lastActivityMs = now
        lastTouchAtMs = now
        val cur = _state.value
        if (cur.pose == FocusCatPose.RUNNING_TO_FOOD || cur.pose == FocusCatPose.EATING || cur.swatPhase != FocusCatSwatPhase.NONE) return

        val clampedX = touchNormX.coerceIn(0.18f, 0.82f)
        val lookTowardTouch = ((clampedX - cur.positionX) * 2.0f).coerceIn(-0.8f, 0.8f)

        when (zone) {
            CatTouchZone.HEAD, CatTouchZone.CHIN -> {
                val emitHeart = (now - lastPetHeartAtMs) >= 380L
                if (emitHeart) lastPetHeartAtMs = now
                val targetPose = when {
                    isInQuizMode -> FocusCatPose.SITTING
                    cur.pose == FocusCatPose.WALKING || cur.isSleeping -> FocusCatPose.LOAFING
                    else -> cur.pose
                }
                _state.value = cur.copy(
                    mood = FocusCatMood.PURRING,
                    expression = FocusCatExpression.HAPPY_SQUINT,
                    headTiltDeg = 0f,
                    pupilDilation = 0.72f,
                    pose = targetPose,
                    headBendAmount = if (isDrag) 1f else 0.78f,
                    backArchAmount = 0f,
                    tailPuffedUntilMs = 0L,
                    bellyGuardUntilMs = 0L,
                    pawPullUntilMs = 0L,
                    lastTouchedZone = zone,
                    activeProp = FocusCatProp.NONE,
                    bubblesActive = false,
                    lookX = lookTowardTouch,
                    lookY = -0.1f,
                    happiness = (cur.happiness + if (isDrag) 0.02f else 0.08f).coerceAtMost(1f),
                    heartBurstSeq = if (emitHeart) cur.heartBurstSeq + 1L else cur.heartBurstSeq,
                    heartOriginX = cur.positionX,
                    purrUntilMs = now + 3_200L,
                    moodCaption = if (isInQuizMode) "" else if (zone == CatTouchZone.CHIN) "Loves chin scratches!" else "Purring happily"
                )
                nextBehaviorAtMs = now + 20_000L
                if (now - lastPurrHapticAtMs >= 460L) {
                    lastPurrHapticAtMs = now
                    triggerRhythmicPurrVibration(context)
                }
            }

            CatTouchZone.BACK -> {
                val emitHeart = (now - lastPetHeartAtMs) >= 420L
                if (emitHeart) lastPetHeartAtMs = now
                _state.value = cur.copy(
                    mood = FocusCatMood.PURRING,
                    expression = FocusCatExpression.HAPPY_SQUINT,
                    headTiltDeg = 0f,
                    headBendAmount = 0f,
                    backArchAmount = if (isDrag) 1f else 0.80f,
                    tailPuffedUntilMs = 0L,
                    bellyGuardUntilMs = 0L,
                    pawPullUntilMs = 0L,
                    lastTouchedZone = zone,
                    activeProp = FocusCatProp.NONE,
                    bubblesActive = false,
                    happiness = (cur.happiness + 0.05f).coerceAtMost(1f),
                    heartBurstSeq = if (emitHeart) cur.heartBurstSeq + 1L else cur.heartBurstSeq,
                    heartOriginX = cur.positionX,
                    purrUntilMs = now + 3_000L,
                    moodCaption = if (isInQuizMode) "" else "Enjoying back pets"
                )
                nextBehaviorAtMs = now + 20_000L
                if (now - lastPurrHapticAtMs >= 500L) {
                    lastPurrHapticAtMs = now
                    triggerRhythmicPurrVibration(context)
                }
            }

            CatTouchZone.TAIL -> {
                if (isDrag && cur.isTailIrritated) return
                mothEndsAtMs = 0L
                bubblesEndsAtMs = 0L
                propEndsAtMs = 0L
                _state.value = cur.copy(
                    mood = FocusCatMood.SUSPICIOUS,
                    pose = if (cur.isSleeping || cur.pose == FocusCatPose.WALKING) FocusCatPose.SITTING else cur.pose,
                    expression = FocusCatExpression.CRINGE,
                    headTiltDeg = 0f,
                    headBendAmount = 0f,
                    backArchAmount = 0f,
                    earTwitch = 1f,
                    purrUntilMs = 0L,
                    tailPuffedUntilMs = now + 2_600L,
                    bellyGuardUntilMs = 0L,
                    pawPullUntilMs = 0L,
                    lastTouchedZone = zone,
                    mothActive = false,
                    butterflyPerched = false,
                    bubblesActive = false,
                    activeProp = FocusCatProp.NONE,
                    lookX = -0.6f,
                    lookY = 0.2f,
                    moodCaption = if (isInQuizMode) "" else "Hey! Watch the tail!"
                )
                nextBehaviorAtMs = now + 18_000L
                triggerSharpWarnVibration(context)
            }

            CatTouchZone.BELLY -> {
                if (isDrag && cur.isBellyGuarded) return
                mothEndsAtMs = 0L
                bubblesEndsAtMs = 0L
                propEndsAtMs = 0L
                _state.value = cur.copy(
                    mood = FocusCatMood.ALERT,
                    pose = if (cur.isSleeping) FocusCatPose.SITTING else cur.pose,
                    expression = FocusCatExpression.STARTLED,
                    pupilDilation = 0.88f,
                    headTiltDeg = 0f,
                    headBendAmount = 0f,
                    backArchAmount = 0f,
                    earTwitch = 1f,
                    purrUntilMs = 0L,
                    tailPuffedUntilMs = 0L,
                    bellyGuardUntilMs = now + 2_200L,
                    pawPullUntilMs = 0L,
                    lastTouchedZone = zone,
                    mothActive = false,
                    butterflyPerched = false,
                    bubblesActive = false,
                    activeProp = FocusCatProp.NONE,
                    lookX = lookTowardTouch,
                    lookY = 0.35f,
                    moodCaption = if (isInQuizMode) "" else "Belly trap! Careful!"
                )
                nextBehaviorAtMs = now + 18_000L
                triggerSoftTapVibration(context)
            }

            CatTouchZone.PAW -> {
                if (isDrag && cur.isPawPulled) return
                _state.value = cur.copy(
                    mood = FocusCatMood.ALERT,
                    pose = if (cur.isSleeping) FocusCatPose.SITTING else cur.pose,
                    expression = FocusCatExpression.SUSPICIOUS,
                    headTiltDeg = 0f,
                    headBendAmount = 0f,
                    backArchAmount = 0f,
                    purrUntilMs = 0L,
                    tailPuffedUntilMs = 0L,
                    bellyGuardUntilMs = 0L,
                    pawPullUntilMs = now + 1_800L,
                    pulledLeftPaw = clampedX < cur.positionX,
                    lastTouchedZone = zone,
                    lookX = lookTowardTouch,
                    lookY = 0.45f,
                    moodCaption = if (isInQuizMode) "" else "No touching the beans!"
                )
                nextBehaviorAtMs = now + 18_000L
                triggerSoftTapVibration(context)
            }

            CatTouchZone.NONE -> Unit
        }
        ensureRunning()
    }

    fun onTouchReleased() {
        lastTouchAtMs = 0L
    }

    /**
     * Button-triggered Butterfly Visit: sends colorful butterflies into the habitat.
     * The cat watches them calmly, and one butterfly gently lands on top of the cat's head
     * for a few seconds before fluttering away.
     */
    fun sendButterflies(context: Context) {
        if (isInQuizMode || isInEssentialAppMode) return
        val now = System.currentTimeMillis()
        lastActivityMs = now
        sleepEndsAtMs = 0L
        val cur = _state.value
        if (cur.swatPhase != FocusCatSwatPhase.NONE || cur.pose == FocusCatPose.RUNNING_TO_FOOD || cur.pose == FocusCatPose.EATING) return

        mothStartedAtMs = now
        mothEndsAtMs = now + 11_000L
        bubblesEndsAtMs = 0L
        propEndsAtMs = 0L
        computerStartedAtMs = 0L
        computerPlayedThisExpand = false
        brushEndsAtMs = 0L

        _state.value = cur.copy(
            mood = FocusCatMood.PLAYFUL,
            pose = FocusCatPose.WATCHING_MOTH,
            expression = FocusCatExpression.WIDE_PUPILS,
            pupilDilation = 0.88f,
            headTiltDeg = 0f,
            headBendAmount = 0f,
            backArchAmount = 0f,
            bowlActive = false,
            foodLevel = 0f,
            bowlAlpha = 0f,
            isLickingLips = false,
            mothActive = true,
            butterflyPerched = false,
            mothX = if (cur.positionX > 0.5f) 0.28f else 0.72f,
            mothY = 0.28f,
            butterflySecondX = if (cur.positionX > 0.5f) 0.74f else 0.26f,
            butterflySecondY = 0.24f,
            bubblesActive = false,
            activeProp = FocusCatProp.NONE,
            isBrushing = false,
            blinkAmount = 0f,
            earTwitch = 0.85f,
            happiness = (cur.happiness + 0.10f).coerceAtMost(1f),
            heartBurstSeq = cur.heartBurstSeq + 1L,
            heartOriginX = cur.positionX,
            moodCaption = "Sent butterflies!"
        )
        nextBehaviorAtMs = now + 14_000L
        triggerSoftTapVibration(context)
        ensureRunning()
    }

    /**
     * Button-triggered Soap Bubble Play: releases a soap bubble so the cat sits,
     * tracks it closely, accurately extends its paw to tap the center, and pops it!
     */
    fun sendBubbles(context: Context) {
        if (isInQuizMode || isInEssentialAppMode) return
        val now = System.currentTimeMillis()
        lastActivityMs = now
        sleepEndsAtMs = 0L
        val cur = _state.value
        if (cur.swatPhase != FocusCatSwatPhase.NONE || cur.pose == FocusCatPose.RUNNING_TO_FOOD || cur.pose == FocusCatPose.EATING) return

        mothStartedAtMs = 0L
        mothEndsAtMs = 0L
        bubblesStartedAtMs = now
        bubblesEndsAtMs = now + 5_000L
        propEndsAtMs = 0L
        brushEndsAtMs = 0L

        _state.value = cur.copy(
            mood = FocusCatMood.PLAYFUL,
            pose = FocusCatPose.SITTING,
            expression = FocusCatExpression.WIDE_PUPILS,
            pupilDilation = 0.88f,
            headTiltDeg = 0f,
            headBendAmount = 0f,
            backArchAmount = 0f,
            bowlActive = false,
            foodLevel = 0f,
            bowlAlpha = 0f,
            isLickingLips = false,
            mothActive = false,
            butterflyPerched = false,
            bubblesActive = true,
            bubbleX = (cur.positionX + (if (cur.facingRight) 0.14f else -0.14f)).coerceIn(0.24f, 0.76f),
            bubbleY = 0.34f,
            bubbleTapProgress = 0f,
            bubblePopped = false,
            bubblePopProgress = 0f,
            activeProp = FocusCatProp.NONE,
            isBrushing = false,
            blinkAmount = 0f,
            earTwitch = 0.85f,
            happiness = (cur.happiness + 0.10f).coerceAtMost(1f),
            moodCaption = "Watching a floating bubble"
        )
        nextBehaviorAtMs = now + 11_000L
        triggerSoftTapVibration(context)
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

        mothStartedAtMs = 0L
        mothEndsAtMs = 0L
        bubblesStartedAtMs = 0L
        bubblesEndsAtMs = 0L
        propEndsAtMs = 0L
        computerStartedAtMs = 0L
        computerPlayedThisExpand = false
        brushEndsAtMs = 0L

        _state.value = cur.copy(
            mood = FocusCatMood.PLAYFUL,
            pose = FocusCatPose.RUNNING_TO_FOOD,
            expression = FocusCatExpression.WIDE_PUPILS,
            pupilDilation = 0.80f,
            headTiltDeg = 0f,
            headBendAmount = 0f,
            backArchAmount = 0f,
            mothActive = false,
            butterflyPerched = false,
            bubblesActive = false,
            activeProp = FocusCatProp.NONE,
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
     * Actions that must finish completely before a queued notification slap/swat plays:
     * studying desk, computer typing, cozy tea/coffee sip, and manual play actions
     * (feed, butterflies, bubbles, brush). All other states (sleep, stretch, loaf, walk, etc.)
     * are interrupted immediately for the swat.
     */
    internal fun isSwatDeferredActionActive(cur: FocusCatState): Boolean {
        return cur.pose == FocusCatPose.STUDYING_DESK ||
            cur.pose == FocusCatPose.COMPUTER_KEYBOARD ||
            cur.pose == FocusCatPose.COZY_SIP ||
            cur.activeProp == FocusCatProp.DESK_NOTEBOOK ||
            cur.activeProp == FocusCatProp.COMPUTER_SETUP ||
            cur.activeProp == FocusCatProp.WARM_MUG ||
            cur.bowlActive ||
            cur.pose == FocusCatPose.RUNNING_TO_FOOD ||
            cur.pose == FocusCatPose.EATING ||
            cur.isLickingLips ||
            cur.mothActive ||
            cur.pose == FocusCatPose.WATCHING_MOTH ||
            cur.bubblesActive ||
            cur.isBrushing
    }

    @Synchronized
    private fun drainDeferredSwatsIfReadyLocked(): Boolean {
        if (!isExpandedMode || isInQuizMode || isInEssentialAppMode) return false
        if (pendingSwatHolds.isEmpty()) return false
        if (swatJob?.isActive == true) return false
        if (isSwatDeferredActionActive(_state.value)) return false
        startNextSwatLocked()
        return true
    }

    /**
     * Swatting Blocked Notifications: when a notification is blocked while Focus Cat is expanded,
     * queues a sneaky notification bubble that the cat leaps to swat away, releasing the held
     * blocked-count increment on the exact paw-impact frame.
     *
     * If the cat is performing a protected action (studying, computer keyboard, cozy tea/coffee,
     * or any manual action like feed, butterflies, bubbles, or brushing), the swat is held
     * cleanly until that action finishes. Otherwise (including sleep/stretch/loaf/idle), the swat
     * starts immediately.
     */
    @Synchronized
    fun enqueueNotificationSwat(heldCount: Boolean) {
        val now = System.currentTimeMillis()
        lastActivityMs = now
        if (!isScreenInteractive || !isExpandedMode || isInQuizMode || isInEssentialAppMode) {
            if (heldCount) {
                NotificationBlockerRepository.releaseOneSwattedNotification()
            }
            val cur = _state.value
            if (isScreenInteractive && !isInQuizMode && !isInEssentialAppMode) {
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
        if (swatJob?.isActive != true && !isSwatDeferredActionActive(_state.value)) {
            sleepEndsAtMs = 0L
            startNextSwatLocked()
        } else {
            ensureRunning()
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
                        butterflyPerched = false,
                        activeProp = FocusCatProp.NONE,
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
                    if (isScreenInteractive && pendingSwatHolds.isNotEmpty() && isExpandedMode && !isInQuizMode) {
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
        sleepEndsAtMs = 0L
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
        nextBehaviorAtMs = now + 9_500L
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

        // Smoothly relax head-bend & back-arch after petting ends, and clear expired body-part warnings
        val decayHold = (now - lastTouchAtMs) > 180L
        val nextHeadBend = if (decayHold && cur.headBendAmount > 0f) (cur.headBendAmount - 0.09f).coerceAtLeast(0f) else cur.headBendAmount
        val nextBackArch = if (decayHold && cur.backArchAmount > 0f) (cur.backArchAmount - 0.09f).coerceAtLeast(0f) else cur.backArchAmount
        val clearedTail = cur.tailPuffedUntilMs > 0L && now >= cur.tailPuffedUntilMs
        val clearedBelly = cur.bellyGuardUntilMs > 0L && now >= cur.bellyGuardUntilMs
        val clearedPaw = cur.pawPullUntilMs > 0L && now >= cur.pawPullUntilMs
        if (nextHeadBend != cur.headBendAmount || nextBackArch != cur.backArchAmount || clearedTail || clearedBelly || clearedPaw) {
            cur = cur.copy(
                headBendAmount = nextHeadBend,
                backArchAmount = nextBackArch,
                tailPuffedUntilMs = if (clearedTail) 0L else cur.tailPuffedUntilMs,
                bellyGuardUntilMs = if (clearedBelly) 0L else cur.bellyGuardUntilMs,
                pawPullUntilMs = if (clearedPaw) 0L else cur.pawPullUntilMs,
                mood = if ((clearedTail || clearedBelly || clearedPaw) && cur.mood != FocusCatMood.PURRING) FocusCatMood.CALM else cur.mood,
                expression = if (clearedTail || clearedBelly || clearedPaw) FocusCatExpression.NEUTRAL else cur.expression,
                moodCaption = if (clearedTail || clearedBelly || clearedPaw) "Content & cozy" else cur.moodCaption
            )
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
                        emitIfChanged(
                            cur.copy(
                                mood = FocusCatMood.PURRING,
                                pose = FocusCatPose.EATING,
                                expression = if (lickingNow) FocusCatExpression.LICK_NOSE else FocusCatExpression.HAPPY_SQUINT,
                                foodLevel = nextFood,
                                bowlAlpha = 1f,
                                isLickingLips = lickingNow,
                                facingRight = cur.bowlX >= cur.positionX,
                                moodCaption = "Nom nom nom..."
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

        // 7. Button-triggered Butterfly Visit (flutters -> sits on top of cat's head -> flutters away!)
        if (cur.mothActive) {
            if (now >= mothEndsAtMs) {
                cur = cur.copy(
                    mothActive = false,
                    butterflyPerched = false,
                    pose = FocusCatPose.SITTING,
                    mood = FocusCatMood.CALM,
                    expression = FocusCatExpression.NEUTRAL,
                    headTiltDeg = 0f,
                    pupilDilation = 0.64f,
                    moodCaption = "Bye-bye butterflies!"
                )
                nextBehaviorAtMs = now + Random.nextLong(8_500L, 13_500L)
            } else {
                val elapsed = (now - mothStartedAtMs).coerceAtLeast(0L)
                val isPerched = elapsed in 3_500L..8_000L
                val phase = (elapsed / 1_000f) * 1.4f
                val targetX = if (isPerched) {
                    cur.positionX
                } else if (elapsed < 3_500L) {
                    val u = elapsed / 3_500f
                    val startX = if (cur.positionX > 0.5f) 0.28f else 0.72f
                    startX + (cur.positionX - startX) * (u * u * (3f - 2f * u))
                } else {
                    val u = ((elapsed - 8_000L) / 3_000f).coerceIn(0f, 1f)
                    cur.positionX + (if (cur.positionX > 0.5f) -0.32f else 0.32f) * u
                }.coerceIn(0.18f, 0.82f)
                val targetY = if (isPerched) {
                    0.26f
                } else if (elapsed < 3_500L) {
                    (0.32f + 0.08f * kotlin.math.sin(phase.toDouble()).toFloat()).coerceIn(0.18f, 0.44f)
                } else {
                    val u = ((elapsed - 8_000L) / 3_000f).coerceIn(0f, 1f)
                    (0.26f - 0.14f * u).coerceIn(0.12f, 0.40f)
                }
                val secX = (0.50f + 0.28f * kotlin.math.cos((phase * 0.9f).toDouble()).toFloat()).coerceIn(0.20f, 0.80f)
                val secY = (0.26f + 0.10f * kotlin.math.sin((phase * 1.3f).toDouble()).toFloat()).coerceIn(0.14f, 0.42f)
                val dx = targetX - cur.positionX
                val caption = if (isPerched) "A butterfly landed on me!" else "Watching the butterflies"
                emitIfChanged(
                    cur.copy(
                        mood = FocusCatMood.PLAYFUL,
                        pose = FocusCatPose.WATCHING_MOTH,
                        expression = if (isPerched) FocusCatExpression.HAPPY_SQUINT else FocusCatExpression.WIDE_PUPILS,
                        pupilDilation = 0.88f,
                        headTiltDeg = 0f,
                        facingRight = if (isPerched) cur.facingRight else dx >= 0f,
                        lookX = if (isPerched) 0f else (dx * 2.2f).coerceIn(-0.9f, 0.9f),
                        lookY = if (isPerched) -0.82f else ((targetY - 0.55f) * 1.4f).coerceIn(-0.85f, 0.10f),
                        mothX = targetX,
                        mothY = targetY,
                        butterflyPerched = isPerched,
                        butterflySecondX = secX,
                        butterflySecondY = secY,
                        moodCaption = caption
                    )
                )
                return
            }
        }

        // 8. Button-triggered Soap Bubble: cat sits, watches bubble, reaches paw accurately to tap, then POP!
        if (cur.bubblesActive) {
            if (now >= bubblesEndsAtMs) {
                cur = cur.copy(
                    bubblesActive = false,
                    bubbleTapProgress = 0f,
                    bubblePopped = false,
                    bubblePopProgress = 0f,
                    pose = FocusCatPose.SITTING,
                    mood = FocusCatMood.CALM,
                    expression = FocusCatExpression.HAPPY_SQUINT,
                    headTiltDeg = 0f,
                    pupilDilation = 0.62f,
                    moodCaption = "Content & cozy"
                )
                nextBehaviorAtMs = now + Random.nextLong(8_500L, 13_500L)
            } else {
                val elapsed = (now - bubblesStartedAtMs).coerceAtLeast(0L)
                // 0..2400ms: sitting & watching bubble drift softly into paw-reach position
                // 2400..3350ms: accurate smooth paw reach (0f -> 1f) to exact bubble center
                // 3350..4600ms: bubble pops! (popProgress 0f -> 1f, paw retracts 1f -> 0f)
                val targetX = (cur.positionX + (if (cur.facingRight) 0.14f else -0.14f)).coerceIn(0.24f, 0.76f)
                val watchT = (elapsed / 2_400f).coerceIn(0f, 1f)
                val bubbleX = targetX + kotlin.math.sin((watchT * 3.14159f).toDouble()).toFloat() * 0.015f
                val bubbleY = (0.34f + watchT * 0.24f).coerceIn(0.30f, 0.58f)
                val tapProg = when {
                    elapsed < 2_400L -> 0f
                    elapsed < 3_350L -> ((elapsed - 2_400L) / 950f).coerceIn(0f, 1f)
                    elapsed < 4_200L -> (1f - (elapsed - 3_350L) / 850f).coerceIn(0f, 1f)
                    else -> 0f
                }
                val popped = elapsed >= 3_350L
                val popProg = if (popped) ((elapsed - 3_350L) / 1_100f).coerceIn(0f, 1f) else 0f
                val dx = bubbleX - cur.positionX
                emitIfChanged(
                    cur.copy(
                        mood = FocusCatMood.PLAYFUL,
                        pose = FocusCatPose.SITTING,
                        expression = if (popped) FocusCatExpression.HAPPY_SQUINT else FocusCatExpression.WIDE_PUPILS,
                        pupilDilation = 0.88f,
                        headTiltDeg = 0f,
                        lookX = (dx * 2.2f).coerceIn(-0.9f, 0.9f),
                        lookY = ((bubbleY - 0.50f) * 1.4f).coerceIn(-0.6f, 0.45f),
                        bubbleX = bubbleX,
                        bubbleY = bubbleY,
                        bubbleTapProgress = tapProg,
                        bubblePopped = popped,
                        bubblePopProgress = popProg,
                        moodCaption = if (popped) "Pop! Got the bubble!" else "Watching a floating bubble"
                    )
                )
                return
            }
        }

        // 8b. Active Prop Animations & Expiry (Studying Desk, Cozy Sip, Computer Keyboard)
        if (cur.activeProp != FocusCatProp.NONE ||
            cur.pose == FocusCatPose.STUDYING_DESK ||
            cur.pose == FocusCatPose.COZY_SIP ||
            cur.pose == FocusCatPose.COMPUTER_KEYBOARD
        ) {
            if (cur.pose == FocusCatPose.COMPUTER_KEYBOARD || cur.activeProp == FocusCatProp.COMPUTER_SETUP) {
                val msg = cur.computerMessage.ifEmpty { SARCASTIC_COMPUTER_MESSAGES[0] }
                val totalDurationMs = computerActionDurationMs(msg.length)
                val typeEndMs = computerTypeEndMs(msg.length)
                val walkBackStartMs = computerWalkBackStartMs(msg.length)
                val walkBackEndMs = computerWalkBackEndMs(msg.length)
                val holdEndMs = computerHoldEndMs(msg.length)
                val elapsed = (now - computerStartedAtMs).coerceAtLeast(0L)
                if (elapsed >= totalDurationMs) {
                    cur = cur.copy(
                        activeProp = FocusCatProp.NONE,
                        propPhase = 0f,
                        computerElapsedMs = 0L,
                        computerMessage = "",
                        computerTypedCount = 0,
                        computerFadeAlpha = 0f,
                        pose = FocusCatPose.SITTING,
                        mood = FocusCatMood.CALM,
                        expression = FocusCatExpression.NEUTRAL,
                        headTiltDeg = 0f,
                        pupilDilation = 0.58f,
                        moodCaption = "Content & cozy"
                    )
                    nextBehaviorAtMs = now + Random.nextLong(8_500L, 13_500L)
                } else {
                    val fadeAlpha = when {
                        elapsed < COMPUTER_FADE_IN_MS -> (elapsed.toFloat() / COMPUTER_FADE_IN_MS).coerceIn(0f, 1f)
                        elapsed >= holdEndMs ->
                            (1f - (elapsed - holdEndMs).toFloat() / COMPUTER_FADE_OUT_MS).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    val typedCount = if (elapsed < COMPUTER_TYPE_START_MS) {
                        0
                    } else {
                        ((elapsed - COMPUTER_TYPE_START_MS) / COMPUTER_MS_PER_CHAR).toInt().coerceIn(0, msg.length)
                    }
                    val phaseCaption = when {
                        elapsed < COMPUTER_FADE_IN_MS -> "Spotted a keyboard..."
                        elapsed < COMPUTER_LOOK_END_MS -> "Checking out the PC..."
                        elapsed < COMPUTER_WALK_TO_KB_END_MS -> "Walking to the keyboard..."
                        elapsed < COMPUTER_TYPE_START_MS -> "Getting cozy at the desk..."
                        elapsed < typeEndMs -> "Typing a hot take..."
                        elapsed < walkBackStartMs -> "All done."
                        elapsed < walkBackEndMs -> "Strolling back..."
                        else -> "Read the screen."
                    }
                    emitIfChanged(
                        cur.copy(
                            computerElapsedMs = elapsed,
                            computerMessage = msg,
                            computerTypedCount = typedCount,
                            computerFadeAlpha = fadeAlpha,
                            propPhase = (elapsed.toFloat() / totalDurationMs).coerceIn(0f, 1f),
                            expression = when {
                                elapsed < COMPUTER_WALK_TO_KB_START_MS -> FocusCatExpression.WIDE_PUPILS
                                elapsed < walkBackEndMs -> FocusCatExpression.NEUTRAL
                                else -> FocusCatExpression.SUSPICIOUS
                            },
                            lookX = if (elapsed < walkBackEndMs) 0.4f else 0.35f,
                            lookY = if (elapsed < COMPUTER_LOOK_END_MS) -0.15f else 0.05f,
                            moodCaption = phaseCaption
                        )
                    )
                    return
                }
            } else if (now >= propEndsAtMs) {
                cur = cur.copy(
                    activeProp = FocusCatProp.NONE,
                    propPhase = 0f,
                    pose = FocusCatPose.SITTING,
                    mood = FocusCatMood.CALM,
                    expression = FocusCatExpression.NEUTRAL,
                    headTiltDeg = 0f,
                    pupilDilation = 0.58f,
                    moodCaption = "Content & cozy"
                )
                nextBehaviorAtMs = now + Random.nextLong(8_500L, 13_500L)
            } else {
                val periodMs = if (cur.pose == FocusCatPose.COZY_SIP) 4_500L else 4_000L
                val nextPhase = ((now % periodMs) / periodMs.toFloat())
                emitIfChanged(
                    cur.copy(
                        propPhase = nextPhase,
                        lookX = if (cur.pose == FocusCatPose.COZY_SIP) 0f else 0.15f,
                        lookY = if (cur.pose == FocusCatPose.COZY_SIP) 0.25f else 0.35f
                    )
                )
                return
            }
        }

        // 8c. Quick Catnap Wake-Up (keeps naps short & natural instead of endless sleep)
        if (cur.isSleeping && sleepEndsAtMs > 0L && now >= sleepEndsAtMs) {
            sleepEndsAtMs = 0L
            lastActivityMs = now
            cur = cur.copy(
                mood = FocusCatMood.CALM,
                pose = FocusCatPose.SITTING,
                expression = FocusCatExpression.HAPPY_SQUINT,
                blinkAmount = 0f,
                headTiltDeg = 0f,
                lookX = 0f,
                lookY = 0f,
                moodCaption = "Woke from a quick nap"
            )
            nextBehaviorAtMs = now + Random.nextLong(7_500L, 11_500L)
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

        // 9b. Drain any deferred notification swat right after a protected action completes
        if (pendingSwatHolds.isNotEmpty() && !isSwatDeferredActionActive(cur)) {
            emitIfChanged(cur)
            if (drainDeferredSwatsIfReadyLocked()) {
                return
            }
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
                nextBehaviorAtMs = now + Random.nextLong(8_500L, 13_500L)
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
            cur.pose != FocusCatPose.STUDYING_DESK &&
            cur.pose != FocusCatPose.COZY_SIP &&
            cur.pose != FocusCatPose.COMPUTER_KEYBOARD &&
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
                nextSmallExprAtMs = now + Random.nextLong(8_500L, 13_500L)
            } else if (smallExprUntilMs == 0L && now >= nextSmallExprAtMs && cur.activeProp == FocusCatProp.NONE) {
                val r = Random.nextFloat()
                when {
                    r < 0.34f -> {
                        cur = cur.copy(
                            expression = FocusCatExpression.BLEP,
                            headTiltDeg = 0f,
                            pupilDilation = 0.64f,
                            lookX = 0f,
                            lookY = 0.05f
                        )
                        smallExprUntilMs = now + 2_600L
                    }
                    r < 0.66f -> {
                        cur = cur.copy(
                            expression = FocusCatExpression.YAWNING,
                            pose = if (isExpandedMode && cur.pose == FocusCatPose.SITTING) FocusCatPose.YAWNING else cur.pose,
                            headTiltDeg = 0f
                        )
                        smallExprUntilMs = now + 2_100L
                    }
                    else -> {
                        cur = cur.copy(
                            expression = FocusCatExpression.HAPPY_SQUINT,
                            headTiltDeg = 0f,
                            lookX = 0f,
                            lookY = 0f
                        )
                        smallExprUntilMs = now + 1_900L
                    }
                }
            }
        }

        // 14. Autonomous No-Repeat Shuffle-Bag Living-Cat Behaviors
        if (now >= nextBehaviorAtMs && cur.mood != FocusCatMood.PURRING && cur.mood != FocusCatMood.CELEBRATING) {
            val idleMs = now - lastActivityMs
            if (idleMs >= SLEEP_AFTER_IDLE_MS && !cur.isSleeping) {
                val flopped = Random.nextFloat() < 0.35f
                val napDuration = Random.nextLong(12_000L, 18_000L)
                sleepEndsAtMs = now + napDuration
                cur = cur.copy(
                    mood = FocusCatMood.SLEEPY,
                    pose = if (flopped) FocusCatPose.FLOPPED_NAP else FocusCatPose.SLEEPING,
                    expression = FocusCatExpression.DROWSY,
                    activeProp = FocusCatProp.NONE,
                    headTiltDeg = 0f,
                    lookX = 0f,
                    lookY = 0.25f,
                    moodCaption = if (flopped) "Flopped cozy nap" else "Quick cozy catnap"
                )
                nextBehaviorAtMs = now + napDuration + Random.nextLong(5_000L, 8_000L)
            } else if (!isExpandedMode) {
                // Shuffled no-repeat cycle of all 3 small-island behaviors before resetting
                when (nextSmallBehaviorId()) {
                    0 -> cur = cur.copy(mood = FocusCatMood.CALM, pose = FocusCatPose.LOAFING, expression = FocusCatExpression.NEUTRAL, headTiltDeg = 0f, moodCaption = "Cozy loaf mode")
                    1 -> cur = cur.copy(mood = FocusCatMood.CALM, pose = FocusCatPose.SITTING, expression = FocusCatExpression.NEUTRAL, headTiltDeg = 0f, moodCaption = "Keeping watch")
                    else -> cur = cur.copy(mood = FocusCatMood.CALM, pose = FocusCatPose.STRETCHING, expression = FocusCatExpression.HAPPY_SQUINT, headTiltDeg = 0f, moodCaption = "Big comfy stretch")
                }
                nextBehaviorAtMs = now + Random.nextLong(11_000L, 16_000L)
            } else {
                // Shuffled no-repeat cycle of 4 expanded behaviors (COMPUTER_KEYBOARD plays once first on expand, never in rotation!)
                val choice = nextExpandedBehaviorId()
                when (choice) {
                    0 -> {
                        // 1. Studying at a Desk on a Notebook
                        propEndsAtMs = now + STUDY_DESK_DURATION_MS
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.STUDYING_DESK,
                            expression = FocusCatExpression.NEUTRAL,
                            activeProp = FocusCatProp.DESK_NOTEBOOK,
                            propX = cur.positionX,
                            propY = 0.50f,
                            computerElapsedMs = 0L,
                            computerTypedCount = 0,
                            computerFadeAlpha = 0f,
                            headTiltDeg = 0f,
                            lookX = 0.15f,
                            lookY = 0.35f,
                            moodCaption = "Studying at the desk"
                        )
                        nextBehaviorAtMs = now + STUDY_DESK_DURATION_MS + Random.nextLong(2_000L, 5_000L)
                    }
                    1 -> {
                        // 2. Cozy Tea / Matcha Sip
                        propEndsAtMs = now + COZY_SIP_DURATION_MS
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.COZY_SIP,
                            expression = FocusCatExpression.NEUTRAL,
                            activeProp = FocusCatProp.WARM_MUG,
                            propX = cur.positionX,
                            propY = 0.50f,
                            computerElapsedMs = 0L,
                            computerTypedCount = 0,
                            computerFadeAlpha = 0f,
                            headTiltDeg = 0f,
                            lookX = 0f,
                            lookY = 0.25f,
                            moodCaption = "Sipping warm tea"
                        )
                        nextBehaviorAtMs = now + COZY_SIP_DURATION_MS + Random.nextLong(2_000L, 5_000L)
                    }
                    2 -> {
                        // 3. Calm Side-View Stroll
                        val destX = (Random.nextFloat() * 0.52f + 0.24f).let { candidate ->
                            if (abs(candidate - cur.positionX) < 0.16f) {
                                if (cur.positionX > 0.5f) 0.26f else 0.74f
                            } else candidate
                        }
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.WALKING,
                            expression = FocusCatExpression.NEUTRAL,
                            activeProp = FocusCatProp.NONE,
                            computerElapsedMs = 0L,
                            computerTypedCount = 0,
                            computerFadeAlpha = 0f,
                            headTiltDeg = 0f,
                            pupilDilation = 0.58f,
                            targetPositionX = destX,
                            facingRight = destX >= cur.positionX,
                            moodCaption = "Strolling calmly"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(10_000L, 15_000L)
                    }
                    else -> {
                        // 4. Big Comfy Play-Bow Stretch
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.STRETCHING,
                            expression = FocusCatExpression.HAPPY_SQUINT,
                            activeProp = FocusCatProp.NONE,
                            computerElapsedMs = 0L,
                            computerTypedCount = 0,
                            computerFadeAlpha = 0f,
                            headTiltDeg = 0f,
                            lookX = 0f,
                            lookY = -0.08f,
                            moodCaption = "Big comfy stretch"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(8_500L, 13_500L)
                    }
                }
            }
        }

        emitIfChanged(cur)
    }

    private fun buildComputerStartState(cur: FocusCatState, now: Long): FocusCatState {
        val msgIdx = pickNextComputerMessageIndex()
        val msg = SARCASTIC_COMPUTER_MESSAGES[msgIdx]
        val totalDurationMs = computerActionDurationMs(msg.length)
        computerStartedAtMs = now
        computerPlayedThisExpand = true
        propEndsAtMs = now + totalDurationMs
        nextBehaviorAtMs = now + totalDurationMs + Random.nextLong(2_500L, 5_500L)
        return cur.copy(
            mood = FocusCatMood.PLAYFUL,
            pose = FocusCatPose.COMPUTER_KEYBOARD,
            expression = FocusCatExpression.WIDE_PUPILS,
            activeProp = FocusCatProp.COMPUTER_SETUP,
            propX = 0.50f,
            propY = 0.50f,
            positionX = 0.50f,
            targetPositionX = 0.50f,
            facingRight = true,
            bowlActive = false,
            foodLevel = 0f,
            bowlAlpha = 0f,
            isLickingLips = false,
            mothActive = false,
            butterflyPerched = false,
            bubblesActive = false,
            isBrushing = false,
            blinkAmount = 0f,
            computerElapsedMs = 0L,
            computerMessageIndex = msgIdx,
            computerMessage = msg,
            computerTypedCount = 0,
            computerFadeAlpha = 0f,
            headTiltDeg = 0f,
            lookX = 0.35f,
            lookY = -0.15f,
            moodCaption = "Spotted a keyboard..."
        )
    }

    private fun pickNextComputerMessageIndex(): Int {
        val count = SARCASTIC_COMPUTER_MESSAGES.size
        if (count <= 1) return 0
        var idx = Random.nextInt(count)
        if (idx == lastComputerMessageIndex) {
            idx = (idx + 1 + Random.nextInt(count - 1)) % count
        }
        lastComputerMessageIndex = idx
        return idx
    }

    private fun nextExpandedBehaviorId(): Int {
        if (expandedBehaviorBag.isEmpty()) {
            val shuffled = (0 until EXPANDED_BEHAVIOR_COUNT).shuffled(Random).toMutableList()
            if (shuffled.size > 1 && shuffled.first() == lastExpandedBehavior) {
                val swap = shuffled.last()
                shuffled[shuffled.lastIndex] = shuffled.first()
                shuffled[0] = swap
            }
            expandedBehaviorBag.addAll(shuffled)
        }
        val next = expandedBehaviorBag.removeAt(0)
        lastExpandedBehavior = next
        return next
    }

    private fun nextSmallBehaviorId(): Int {
        if (smallBehaviorBag.isEmpty()) {
            val shuffled = (0 until SMALL_BEHAVIOR_COUNT).shuffled(Random).toMutableList()
            if (shuffled.size > 1 && shuffled.first() == lastSmallBehavior) {
                val swap = shuffled.last()
                shuffled[shuffled.lastIndex] = shuffled.first()
                shuffled[0] = swap
            }
            smallBehaviorBag.addAll(shuffled)
        }
        val next = smallBehaviorBag.removeAt(0)
        lastSmallBehavior = next
        return next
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

    private fun triggerSharpWarnVibration(context: Context) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 45, 35, 55)
                val amplitudes = intArrayOf(0, 140, 0, 180)
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(longArrayOf(0, 45, 35, 55), -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 45, 35, 55), -1)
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
