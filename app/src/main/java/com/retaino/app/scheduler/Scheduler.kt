package com.retaino.app.scheduler

import com.retaino.app.data.CardState
import com.retaino.app.data.Flashcard
import com.retaino.app.util.TimeUtil
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

enum class Rating(val value: Int, val label: String) {
    AGAIN(1, "Again"),
    HARD(2, "Hard"),
    GOOD(3, "Good"),
    EASY(4, "Easy")
}

/**
 * Anki-style SM-2 scheduler with Anki's default settings.
 *
 * NEW / LEARNING (steps 1 min -> 10 min)
 *   Again : 1 min (back to step 1)
 *   Hard  : step 1 -> average of both steps (5.5 min, shown as 5 min); later steps repeat
 *   Good  : step 1 -> 10 min ; Good on last step -> graduates, due in 1 day
 *   Easy  : graduates immediately, due in 4 days
 *
 * REVIEW (graduated)
 *   Again : relearning, back in 10 min, interval resets to 1 day, ease -20%
 *   Hard  : interval x 1.2, ease -15%
 *   Good  : interval x ease (2.5), ease unchanged
 *   Easy  : interval x ease x 1.3, ease +15%
 *
 * A little random "fuzz" (+-5%) is added to applied review intervals >= 7 days
 * so cards do not pile up on the same day. Previews on buttons show the exact value.
 */
object Scheduler {
    const val STARTING_EASE = 2.5
    const val MIN_EASE = 1.3
    private const val HARD_FACTOR = 1.2
    private const val EASY_BONUS = 1.3
    private const val GRADUATING_INTERVAL = 1
    private const val EASY_INTERVAL = 4
    private const val AGAIN_PENALTY = 0.20
    private const val HARD_PENALTY = 0.15
    private const val EASY_BONUS_EASE = 0.15

    val LEARNING_STEPS_MIN = listOf(1.0, 10.0)
    val RELEARNING_STEPS_MIN = listOf(10.0)

    data class Result(
        val state: Int,
        val step: Int,
        val intervalDays: Int,
        val ease: Double,
        val delayMinutes: Double,
        val lapseInc: Int = 0
    )

    fun schedule(card: Flashcard, rating: Rating): Result = when (card.state) {
        CardState.REVIEW -> scheduleReview(card, rating)
        CardState.RELEARNING -> scheduleRelearning(card, rating)
        else -> scheduleLearning(card, rating)
    }

    private fun graduate(ease: Double, days: Int) =
        Result(CardState.REVIEW, 0, days, ease, 0.0)

    private fun scheduleLearning(card: Flashcard, rating: Rating): Result {
        val steps = LEARNING_STEPS_MIN
        val cur = if (card.state == CardState.NEW) 0 else card.step.coerceIn(0, steps.lastIndex)
        return when (rating) {
            Rating.AGAIN -> Result(CardState.LEARNING, 0, 0, card.ease, steps[0])
            Rating.HARD -> {
                val d = if (cur == 0 && steps.size > 1) (steps[0] + steps[1]) / 2.0 else steps[cur]
                Result(CardState.LEARNING, cur, 0, card.ease, d)
            }
            Rating.GOOD -> {
                val next = cur + 1
                if (next < steps.size) Result(CardState.LEARNING, next, 0, card.ease, steps[next])
                else graduate(card.ease, GRADUATING_INTERVAL)
            }
            Rating.EASY -> graduate(card.ease, EASY_INTERVAL)
        }
    }

    private fun scheduleRelearning(card: Flashcard, rating: Rating): Result {
        val i = max(1, card.intervalDays)
        val stepMin = RELEARNING_STEPS_MIN[0]
        return when (rating) {
            Rating.AGAIN, Rating.HARD -> Result(CardState.RELEARNING, 0, i, card.ease, stepMin)
            Rating.GOOD -> graduate(card.ease, i)
            Rating.EASY -> graduate(card.ease, max(2, i + 1))
        }
    }

    private fun scheduleReview(card: Flashcard, rating: Rating): Result {
        val i = max(1, card.intervalDays)
        val ease = card.ease
        val hard = max((i * HARD_FACTOR).roundToInt(), i + 1)
        val good = max((i * ease).roundToInt(), hard + 1)
        val easy = max((i * ease * EASY_BONUS).roundToInt(), good + 1)
        return when (rating) {
            Rating.AGAIN -> Result(
                CardState.RELEARNING, 0, 1, round2(max(MIN_EASE, ease - AGAIN_PENALTY)),
                RELEARNING_STEPS_MIN[0], lapseInc = 1
            )
            Rating.HARD -> graduate(round2(max(MIN_EASE, ease - HARD_PENALTY)), hard)
            Rating.GOOD -> graduate(ease, good)
            Rating.EASY -> graduate(round2(ease + EASY_BONUS_EASE), easy)
        }
    }

    /** Applies a rating and returns the updated card (not yet saved). */
    fun apply(card: Flashcard, rating: Rating, now: Long = System.currentTimeMillis()): Flashcard {
        val r = schedule(card, rating)
        var interval = r.intervalDays
        if (r.state == CardState.REVIEW && interval >= 7) {
            val span = max(1, (interval * 0.05).roundToInt())
            interval = max(1, interval + Random.nextInt(-span, span + 1))
        }
        val due = if (r.state == CardState.REVIEW) {
            TimeUtil.startOfDayPlus(now, interval)
        } else {
            now + (r.delayMinutes * 60_000).toLong()
        }
        return card.copy(
            state = r.state,
            step = r.step,
            intervalDays = interval,
            ease = r.ease,
            dueAt = due,
            reps = card.reps + 1,
            lapses = card.lapses + r.lapseInc,
            lastReviewAt = now
        )
    }

    /** Text shown under each answer button, e.g. "1 min", "10 min", "4 days". */
    fun previewLabels(card: Flashcard): Map<Rating, String> =
        Rating.entries.associateWith { label(schedule(card, it)) }

    fun label(r: Result): String =
        if (r.state == CardState.REVIEW) formatDays(r.intervalDays) else formatMinutes(r.delayMinutes)

    fun formatMinutes(m: Double): String = when {
        m < 1 -> "<1 min"
        m < 60 -> "${m.toInt()} min"
        else -> "${(m / 60).toInt()} hr"
    }

    fun formatDays(d: Int): String = when {
        d == 1 -> "1 day"
        d < 30 -> "$d days"
        d < 365 -> String.format(Locale.US, "%.1f mo", d / 30.0)
        else -> String.format(Locale.US, "%.1f yr", d / 365.0)
    }

    private fun round2(v: Double) = (v * 100).roundToInt() / 100.0
}
