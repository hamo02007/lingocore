package com.m7mdov.lingocore.engine

import com.m7mdov.lingocore.data.CardMem
import com.m7mdov.lingocore.data.CardState
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** FSRS v5 (19 parameters) — a faithful port of the spec's srs-engine. Pure, allocation-light. */
object Fsrs {
    val W = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105, 7.1949, 0.5345, 1.4604, 0.0046, 1.54575, 0.1192,
        1.01925, 1.9395, 0.11, 0.29605, 2.2698, 0.2315, 2.9898, 0.51655, 0.6621,
    )
    const val DECAY = -0.5
    const val FACTOR = 19.0 / 81.0
    const val MIN_S = 0.01
    const val MAX_S = 36500.0
    const val LEECH_LAPSES = 4
    const val CRITICAL_RETENTION = 0.93
    private const val MS_DAY = 86_400_000L
    private const val MS_MIN = 60_000L
    private const val STEP_AGAIN_MIN = 2L
    private const val STEP_HARD_MIN = 8L
    private const val MAX_IVL_DAYS = 36500

    const val AGAIN = 1; const val HARD = 2; const val GOOD = 3; const val EASY = 4

    private fun clamp(v: Double, lo: Double, hi: Double) = max(lo, min(hi, v))

    fun retrievability(elapsedDays: Double, s: Double): Double =
        if (s <= 0) 0.0 else (1 + FACTOR * max(0.0, elapsedDays) / s).pow(DECAY)

    fun retrievabilityNow(card: CardMem, nowMs: Long): Double {
        val last = card.lastReviewedAtMs ?: return 0.0
        return retrievability((nowMs - last).toDouble() / MS_DAY, max(MIN_S, card.stability))
    }

    fun nextIntervalRaw(retention: Double, s: Double): Double {
        val r = clamp(retention, 0.7, 0.98)
        return (max(MIN_S, s) / FACTOR) * (r.pow(1 / DECAY) - 1)
    }

    fun initialStability(g: Int) = clamp(W[g - 1], MIN_S, MAX_S)
    fun initialDifficulty(g: Int) = clamp(W[4] - exp(W[5] * (g - 1)) + 1, 1.0, 10.0)

    fun nextDifficulty(d: Double, g: Int): Double {
        val delta = -W[6] * (g - 3)
        val damp = d + delta * ((10 - d) / 9)
        return clamp(W[7] * initialDifficulty(4) + (1 - W[7]) * damp, 1.0, 10.0)
    }

    fun shortTermStability(s: Double, g: Int) = clamp(max(MIN_S, s) * exp(W[17] * (g - 3 + W[18])), MIN_S, MAX_S)

    fun recallStability(d: Double, s: Double, r: Double, g: Int): Double {
        val hard = if (g == HARD) W[15] else 1.0
        val easy = if (g == EASY) W[16] else 1.0
        val inc = exp(W[8]) * (11 - d) * max(MIN_S, s).pow(-W[9]) * (exp(W[10] * (1 - r)) - 1) * hard * easy
        return clamp(s * (inc + 1), MIN_S, MAX_S)
    }

    fun forgetStability(d: Double, s: Double, r: Double): Double {
        val raw = W[11] * d.pow(-W[12]) * ((s + 1).pow(W[13]) - 1) * exp(W[14] * (1 - r))
        return clamp(min(s, raw), MIN_S, MAX_S)
    }

    /** Deterministic fuzz so reviews don't clump on one future day. */
    fun fuzz(ivl: Double, cardId: String, reps: Int): Double {
        if (ivl < 2.5) return ivl.roundToInt().toDouble()
        var delta = 1.0
        val ranges = arrayOf(doubleArrayOf(2.5, 7.0, 0.15), doubleArrayOf(7.0, 20.0, 0.1), doubleArrayOf(20.0, Double.MAX_VALUE, 0.05))
        for (r in ranges) delta += r[2] * max(min(ivl, r[1]) - r[0], 0.0)
        var hash = 5381L
        val key = "$cardId:$reps"
        for (ch in key) hash = ((hash shl 5) + hash + ch.code) and 0xFFFFFFFFL
        val unit = (hash % 10000) / 10000.0
        val lo = max(2, (ivl - delta).roundToInt())
        val hi = (ivl + delta).roundToInt()
        return (lo + unit * (hi - lo)).roundToInt().toDouble()
    }

    data class Result(val card: CardMem, val intervalDays: Double, val becameLeech: Boolean)

    fun schedule(card: CardMem, g: Int, nowMs: Long, desiredRetention: Double): Result {
        val retention = if (card.critical) max(CRITICAL_RETENTION, desiredRetention) else desiredRetention
        val last = card.lastReviewedAtMs
        val elapsed = if (last == null) 0.0 else max(0.0, (nowMs - last).toDouble() / MS_DAY)
        val sameDay = last != null && elapsed < 1.0
        var state: Int
        var s: Double
        var d: Double
        var lapses = card.lapses
        val due: Long
        val days: Double

        if (card.state == CardState.NEW) {
            s = initialStability(g)
            d = initialDifficulty(g)
            when (g) {
                AGAIN -> { state = CardState.LEARNING; due = nowMs + STEP_AGAIN_MIN * MS_MIN; days = STEP_AGAIN_MIN / 1440.0 }
                HARD -> { state = CardState.LEARNING; due = nowMs + STEP_HARD_MIN * MS_MIN; days = STEP_HARD_MIN / 1440.0 }
                else -> {
                    state = CardState.REVIEW
                    val ivl = fuzz(nextIntervalRaw(retention, s), card.id, card.reps + 1)
                    days = clamp(max(1.0, ivl.roundToInt().toDouble()), 1.0, MAX_IVL_DAYS.toDouble())
                    due = nowMs + (days * MS_DAY).toLong()
                }
            }
        } else {
            val r = retrievability(elapsed, max(MIN_S, card.stability))
            d = nextDifficulty(card.difficulty, g)
            s = when {
                sameDay || card.state == CardState.LEARNING || card.state == CardState.RELEARNING -> shortTermStability(card.stability, g)
                g == AGAIN -> forgetStability(card.difficulty, card.stability, r)
                else -> recallStability(card.difficulty, card.stability, r, g)
            }
            if (g == AGAIN) {
                if (card.state == CardState.REVIEW) lapses += 1
                state = CardState.RELEARNING
                due = nowMs + STEP_AGAIN_MIN * MS_MIN
                days = STEP_AGAIN_MIN / 1440.0
            } else if (g == HARD && (card.state == CardState.LEARNING || card.state == CardState.RELEARNING)) {
                state = card.state
                due = nowMs + STEP_HARD_MIN * MS_MIN
                days = STEP_HARD_MIN / 1440.0
            } else {
                state = CardState.REVIEW
                val ivl = fuzz(nextIntervalRaw(retention, s), card.id, card.reps + 1)
                val floor = if (g == EASY) 2.0 else 1.0
                days = clamp(max(floor, ivl.roundToInt().toDouble()), floor, MAX_IVL_DAYS.toDouble())
                due = nowMs + (days * MS_DAY).toLong()
            }
        }
        val next = card.copy(
            state = state, stability = s, difficulty = d, reps = card.reps + 1, lapses = lapses,
            dueAtMs = due, lastReviewedAtMs = nowMs,
        )
        return Result(next, days, lapses >= LEECH_LAPSES && card.lapses < LEECH_LAPSES)
    }

    /**
     * Auto-grade from a tap interaction (AMENDMENT-AD-05): wrong → Again, correct but slow or
     * after a retry → Hard, correct → Good, fast and mature → Easy.
     */
    fun autoGrade(correct: Boolean, ms: Long, retried: Boolean, reps: Int): Int = when {
        !correct -> AGAIN
        retried || ms > 15_000 -> HARD
        ms < 3_500 && reps >= 2 -> EASY
        else -> GOOD
    }

    /** Seeds prior knowledge below the drop-in level as moderately stable review cards. */
    fun priorKnown(id: String, nowMs: Long, spreadIndex: Int, critical: Boolean): CardMem {
        val s = 6.0
        val dueDays = 2 + (spreadIndex % 12)
        return CardMem(
            id = id, state = CardState.REVIEW, stability = s, difficulty = initialDifficulty(GOOD), reps = 1,
            dueAtMs = nowMs + dueDays * MS_DAY, lastReviewedAtMs = nowMs - MS_DAY, critical = critical, introducedAtMs = nowMs,
        )
    }
}
