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
    QUIZ_HAPPY,
    QUIZ_WRONG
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
    private const val SLEEP_AFTER_IDLE_MS = 68_000L

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(FocusCatState())
    val state: StateFlow<FocusCatState> = _state.asStateFlow()

    private var loopJob: Job? = null
    private var swatJob: Job? = null
    private var lastActivityMs: Long = System.currentTimeMillis()
    private var nextBlinkAtMs: Long = System.currentTimeMillis() + 3_400L
    private var nextBehaviorAtMs: Long = System.currentTimeMillis() + 9_500L
    private var nextEarTwitchAtMs: Long = System.currentTimeMillis() + 7_800L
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
            cur.pose == FocusCatPose.QUIZ_HAPPY ||
            cur.pose == FocusCatPose.QUIZ_WRONG ||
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
        celebratedHourMilestone = 0
        isInQuizMode = false
        isInEssentialAppMode = false
        pendingSwatHolds.clear()
        _state.value = FocusCatState(
            mood = FocusCatMood.ALERT,
            pose = FocusCatPose.SITTING,
            positionX = 0.50f,
            targetPositionX = 0.50f,
            facingRight = true,
            moodCaption = "Ready to focus"
        )
        nextBehaviorAtMs = now + 9_500L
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
            if (_state.value.bowlActive || _state.value.pose == FocusCatPose.EATING || _state.value.pose == FocusCatPose.RUNNING_TO_FOOD) {
                _state.value = _state.value.copy(
                    bowlActive = false,
                    foodLevel = 0f,
                    bowlAlpha = 0f,
                    isLickingLips = false,
                    pose = FocusCatPose.SITTING,
                    mood = FocusCatMood.CALM,
                    moodCaption = "Content & cozy"
                )
            }
        }

        if (inEssentialApp && !prevEssential) {
            essentialEnteredAtMs = now
            wakeUpSilently(now, FocusCatMood.SUSPICIOUS, FocusCatPose.SITTING, "Watching closely...")
        } else if (!inEssentialApp && prevEssential) {
            essentialEnteredAtMs = 0L
            _state.value = _state.value.copy(
                mood = FocusCatMood.CALM,
                pose = FocusCatPose.SITTING,
                essentialAngerLevel = 0f,
                essentialElapsedMs = 0L,
                moodCaption = "Glad you're back"
            )
            lastActivityMs = now
            nextBehaviorAtMs = now + 10_000L
        }

        if (inQuiz && !prevQuiz) {
            flushAllPendingSwats()
            _state.value = _state.value.copy(
                mood = FocusCatMood.JUDGING,
                pose = FocusCatPose.SITTING,
                positionX = 0.50f,
                targetPositionX = 0.50f,
                facingRight = true,
                bowlActive = false,
                foodLevel = 0f,
                bowlAlpha = 0f,
                isLickingLips = false,
                swatPhase = FocusCatSwatPhase.NONE,
                quizReactionUntilMs = 0L,
                moodCaption = ""
            )
            lastActivityMs = now
        } else if (!inQuiz && prevQuiz) {
            _state.value = _state.value.copy(
                mood = FocusCatMood.CALM,
                pose = FocusCatPose.LOAFING,
                quizReactionUntilMs = 0L,
                moodCaption = "Back to calm focus"
            )
            lastActivityMs = now
            nextBehaviorAtMs = now + 18_000L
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
        nextBehaviorAtMs = now + 10_000L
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
            pose = if (isInQuizMode) {
                FocusCatPose.SITTING
            } else if (cur.pose == FocusCatPose.WALKING || cur.isSleeping) {
                FocusCatPose.LOAFING
            } else {
                cur.pose
            },
            lookX = lookTowardTouch,
            lookY = -0.1f,
            heartBurstSeq = cur.heartBurstSeq + 1L,
            heartOriginX = cur.positionX,
            purrUntilMs = now + 3_400L,
            moodCaption = if (isInQuizMode) "" else "Purring happily"
        )
        nextBehaviorAtMs = now + 14_000L

        if (now - lastPurrHapticAtMs >= 520L) {
            lastPurrHapticAtMs = now
            triggerRhythmicPurrVibration(context)
        }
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

        _state.value = cur.copy(
            mood = FocusCatMood.PLAYFUL,
            pose = FocusCatPose.RUNNING_TO_FOOD,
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
            blinkAmount = 0f,
            earTwitch = 0.85f,
            moodCaption = caption
        )
        nextBehaviorAtMs = now + 12_000L
    }

    private fun emitIfChanged(next: FocusCatState) {
        if (_state.value != next) {
            _state.value = next
        }
    }

    private fun stepSimulation(now: Long) {
        var cur = _state.value

        // 1. Natural blinking (unless sleeping, purring with closed eyes, or cringing on wrong quiz answer)
        val forceClosedEyes = cur.isSleeping || cur.mood == FocusCatMood.PURRING
        var nextBlink = cur.blinkAmount
        if (cur.pose == FocusCatPose.QUIZ_WRONG) {
            nextBlink = 0f
        } else if (forceClosedEyes) {
            nextBlink = 1f
        } else if (now >= nextBlinkAtMs) {
            val blinkElapsed = now - nextBlinkAtMs
            nextBlink = when {
                blinkElapsed < 85L -> (blinkElapsed / 85f).coerceIn(0f, 1f)
                blinkElapsed < 195L -> (1f - (blinkElapsed - 85f) / 110f).coerceIn(0f, 1f)
                else -> {
                    nextBlinkAtMs = now + Random.nextLong(3_200L, 6_800L)
                    0f
                }
            }
        } else if (nextBlink > 0f) {
            nextBlink = (nextBlink - 0.30f).coerceAtLeast(0f)
        }

        // 2. Keep face & ears calm and steady (no distracting random twitching)
        val nextEarTwitch = (cur.earTwitch * 0.70f).let { if (it < 0.04f) 0f else it }

        cur = cur.copy(blinkAmount = nextBlink, earTwitch = nextEarTwitch)

        // 3. Essential App Suspicious Eyes escalation (quantized slightly to avoid noisy redraws)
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

        // 6. Realistic Food Bowl Feeding Sequence (run -> eat & progressively deplete kibble -> lick lips -> fade bowl)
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
                    // Natural rhythmic eating cadence: chew ~2.45s -> brief swallow & lip-lick pause ~0.70s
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
                    // Empty bowl lingers briefly then smoothly fades away and disappears
                    val stillLicking = now < bowlFadeStartMs + 520L
                    val nextAlpha = if (now >= bowlFadeStartMs) {
                        (cur.bowlAlpha - 0.072f).coerceAtLeast(0f)
                    } else {
                        cur.bowlAlpha
                    }
                    if (nextAlpha <= 0f) {
                        nextBehaviorAtMs = now + Random.nextLong(14_000L, 22_000L)
                        emitIfChanged(
                            cur.copy(
                                bowlActive = false,
                                bowlAlpha = 0f,
                                foodLevel = 0f,
                                isLickingLips = false
                            )
                        )
                    } else {
                        emitIfChanged(
                            cur.copy(
                                bowlAlpha = nextAlpha,
                                isLickingLips = stillLicking
                            )
                        )
                    }
                    return
                }
            }
        }

        // 7. Milestone celebration decay
        if (cur.milestoneUntilMs > 0L && now >= cur.milestoneUntilMs) {
            cur = cur.copy(
                milestoneLabel = null,
                milestoneUntilMs = 0L,
                mood = FocusCatMood.CALM,
                moodCaption = "Purring softly"
            )
        }

        // 8. Purr decay back to calm
        if (cur.mood == FocusCatMood.PURRING && now >= cur.purrUntilMs) {
            cur = cur.copy(
                mood = FocusCatMood.CALM,
                moodCaption = "Content & cozy"
            )
        }

        // 9. Relaxed, unhurried horizontal strolling when roaming in expanded mode
        if (cur.pose == FocusCatPose.WALKING) {
            val dx = cur.targetPositionX - cur.positionX
            if (abs(dx) <= 0.010f) {
                val arrivePose = if (Random.nextFloat() < 0.62f) FocusCatPose.LOAFING else FocusCatPose.SITTING
                cur = cur.copy(
                    positionX = cur.targetPositionX,
                    pose = arrivePose,
                    mood = FocusCatMood.CALM,
                    lookX = if (cur.facingRight) 0.15f else -0.15f,
                    lookY = 0f,
                    moodCaption = if (arrivePose == FocusCatPose.LOAFING) "Cozy loaf mode" else "Settled in"
                )
                nextBehaviorAtMs = now + Random.nextLong(18_000L, 30_000L)
            } else {
                // Slow, graceful stroll (~5-7 seconds across the island)
                val step = sign(dx) * minOf(abs(dx), 0.0046f)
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

        // 10. Calm, long-held contextual idle behaviors (no hands-on-face poses!)
        if (now >= nextBehaviorAtMs && cur.mood != FocusCatMood.PURRING && cur.mood != FocusCatMood.CELEBRATING) {
            val idleMs = now - lastActivityMs
            if (idleMs >= SLEEP_AFTER_IDLE_MS) {
                cur = cur.copy(
                    mood = FocusCatMood.SLEEPY,
                    pose = FocusCatPose.SLEEPING,
                    lookX = 0f,
                    lookY = 0.25f,
                    moodCaption = "Snoozing quietly"
                )
                nextBehaviorAtMs = now + Random.nextLong(30_000L, 50_000L)
            } else {
                val roll = Random.nextFloat()
                when {
                    isExpandedMode && roll < 0.24f -> {
                        val destX = (Random.nextFloat() * 0.52f + 0.24f).let { candidate ->
                            if (abs(candidate - cur.positionX) < 0.16f) {
                                if (cur.positionX > 0.5f) 0.26f else 0.74f
                            } else candidate
                        }
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.WALKING,
                            targetPositionX = destX,
                            facingRight = destX >= cur.positionX,
                            moodCaption = "Strolling calmly"
                        )
                        nextBehaviorAtMs = now + 22_000L
                    }
                    roll < 0.58f -> {
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.LOAFING,
                            lookX = Random.nextFloat() * 0.7f - 0.35f,
                            lookY = Random.nextFloat() * 0.3f - 0.15f,
                            moodCaption = "Cozy loaf mode"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(22_000L, 38_000L)
                    }
                    roll < 0.86f -> {
                        cur = cur.copy(
                            mood = FocusCatMood.ALERT,
                            pose = FocusCatPose.SITTING,
                            lookX = Random.nextFloat() * 0.9f - 0.45f,
                            lookY = -0.10f,
                            moodCaption = "Keeping watch"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(18_000L, 32_000L)
                    }
                    else -> {
                        cur = cur.copy(
                            mood = FocusCatMood.CALM,
                            pose = FocusCatPose.STRETCHING,
                            lookX = 0f,
                            lookY = -0.08f,
                            moodCaption = "Comfy stretch"
                        )
                        nextBehaviorAtMs = now + Random.nextLong(7_000L, 10_500L)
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
