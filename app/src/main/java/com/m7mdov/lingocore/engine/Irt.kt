package com.m7mdov.lingocore.engine

import com.m7mdov.lingocore.data.AxisScore
import com.m7mdov.lingocore.data.PlacementResponse
import com.m7mdov.lingocore.data.PlacementResult
import com.m7mdov.lingocore.data.PlacementSession
import com.m7mdov.lingocore.data.content.Axis
import com.m7mdov.lingocore.data.content.PlacementItem
import com.m7mdov.lingocore.data.content.SUBLEVELS
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/** 3PL IRT + EAP (161-point quadrature, log-sum-exp) + weighted Fisher CAT, per spec part 3. */
object Irt {
    private val GRID = DoubleArray(161) { -4.0 + 0.05 * it }
    const val MAX_ITEMS = 28
    const val MIN_ITEMS = 14
    const val SE_STOP = 0.32
    const val SPEED_GUESS_MS = 900L

    fun p(theta: Double, it: PlacementItem): Double {
        val q = 1.0 / (1.0 + exp(-it.a * (theta - it.b)))
        return it.c + (1 - it.c) * q
    }

    fun info(theta: Double, it: PlacementItem): Double {
        val pp = p(theta, it).coerceIn(1e-9, 1 - 1e-9)
        val x = (pp - it.c) / (1 - it.c)
        return it.a * it.a * ((1 - pp) / pp) * x * x
    }

    data class Estimate(val theta: Double, val se: Double)

    /** EAP with a Gaussian prior. Suspected speed-guesses count half so they can't cause big upward jumps. */
    fun eap(responses: List<Pair<PlacementItem, PlacementResponse>>, mu: Double, sigma: Double): Estimate {
        val ell = DoubleArray(GRID.size)
        var m = Double.NEGATIVE_INFINITY
        for (g in GRID.indices) {
            val t = GRID[g]
            var l = -((t - mu) * (t - mu)) / (2 * sigma * sigma)
            for ((item, r) in responses) {
                val pp = p(t, item).coerceIn(1e-9, 1 - 1e-9)
                val w = if (r.suspect && r.correct) 0.5 else 1.0
                l += w * (if (r.correct) ln(pp) else ln(1 - pp))
            }
            ell[g] = l
            if (l > m) m = l
        }
        var wSum = 0.0; var tSum = 0.0
        val wts = DoubleArray(GRID.size)
        for (g in GRID.indices) { val w = exp(ell[g] - m); wts[g] = w; wSum += w; tSum += w * GRID[g] }
        val th = tSum / wSum
        var v = 0.0
        for (g in GRID.indices) v += wts[g] * (GRID[g] - th) * (GRID[g] - th)
        return Estimate(th, sqrt(v / wSum))
    }

    fun axisTargets(audio: Boolean): Map<Axis, Double> = if (audio) {
        mapOf(Axis.LEXICON to 0.25, Axis.GRAMMAR to 0.25, Axis.LISTENING to 0.2, Axis.READING to 0.15, Axis.INTERFERENCE to 0.15)
    } else {
        mapOf(Axis.LEXICON to 0.3125, Axis.GRAMMAR to 0.3125, Axis.LISTENING to 0.0, Axis.READING to 0.1875, Axis.INTERFERENCE to 0.1875)
    }

    /** LexiQuick signal-detection prior. yes[i] is "I know it" for lexi[i]. */
    fun lexiPrior(lexi: List<Pair<String, Boolean>>, yes: List<Boolean>): Pair<Double, Double> {
        var realKnown = 0; var pseudoKnown = 0; var real = 0; var pseudo = 0
        lexi.forEachIndexed { i, (_, isReal) ->
            val y = yes.getOrNull(i) ?: false
            if (isReal) { real++; if (y) realKnown++ } else { pseudo++; if (y) pseudoKnown++ }
        }
        if (real == 0 || pseudo == 0) return 0.0 to 1.4
        val h = realKnown.toDouble() / real
        val f = pseudoKnown.toDouble() / pseudo
        if (f >= 0.5) return 0.0 to 1.4
        val pAdj = ((h - f) / (1 - f + 1e-6)).coerceIn(0.0, 1.0)
        return (-2.2 + 4.4 * pAdj) to 1.05
    }

    fun pairs(bank: List<PlacementItem>, responses: List<PlacementResponse>): List<Pair<PlacementItem, PlacementResponse>> {
        val byId = bank.associateBy { it.id }
        return responses.mapNotNull { r -> byId[r.itemId]?.let { it to r } }
    }

    fun selectNext(bank: List<PlacementItem>, s: PlacementSession, exposure: Map<String, Int>): PlacementItem? {
        val answered = s.responses.map { it.itemId }.toHashSet()
        val est = eap(pairs(bank, s.responses), s.priorMu, s.priorSigma)
        val targets = axisTargets(s.audioAvailable)
        val counts = HashMap<Axis, Int>()
        val pr = pairs(bank, s.responses)
        for ((it, _) in pr) counts[it.axis] = (counts[it.axis] ?: 0) + 1
        val n = s.responses.size
        val lastAxes = pr.takeLast(2).map { it.first.axis }
        val blockedAxis = if (lastAxes.size == 2 && lastAxes[0] == lastAxes[1]) lastAxes[0] else null

        fun score(it: PlacementItem): Double {
            val deficit = max(0.0, (targets[it.axis] ?: 0.0) - (counts[it.axis] ?: 0).toDouble() / (n + 1))
            val exp = 1.0 / (1.0 + 0.002 * (exposure[it.id] ?: 0))
            return info(est.theta, it) * (1 + 2.5 * deficit) * exp
        }

        var cands = bank.filter { it.id !in answered && (s.audioAvailable || it.axis != Axis.LISTENING) }
        if (cands.isEmpty()) return null
        if (blockedAxis != null) cands.filter { it.axis != blockedAxis }.takeIf { it.isNotEmpty() }?.let { cands = it }
        val ranked = cands.sortedByDescending { score(it) }
        val k = if (n < 4) 3 else 2
        val rnd = Random(s.seed + n * 7919L)
        return ranked[rnd.nextInt(min(k, ranked.size))]
    }

    /** Returns a stop reason or null to continue. */
    fun stopReason(bank: List<PlacementItem>, s: PlacementSession): String? {
        val pr = pairs(bank, s.responses)
        val n = pr.size
        if (n >= MAX_ITEMS) return "max_items_reached"
        val remaining = bank.count { b -> pr.none { it.first.id == b.id } && (s.audioAvailable || b.axis != Axis.LISTENING) }
        if (remaining == 0) return "bank_exhausted"
        val est = eap(pr, s.priorMu, s.priorSigma)
        val targets = axisTargets(s.audioAvailable)
        val allAxes = targets.filter { it.value > 0 }.keys.all { ax -> pr.count { it.first.axis == ax } >= 2 }
        if (n >= MIN_ITEMS && est.se <= SE_STOP && allAxes) return "precision_reached"
        val last3 = pr.takeLast(3)
        if (n >= 10 && est.theta <= -2.35 && last3.size == 3 && last3.all { it.first.level == "A1.1" && !it.second.correct }) return "floor_early_exit"
        if (n >= 12 && est.theta >= 2.55 && last3.size == 3 && last3.all { it.first.level.startsWith("C1") && it.second.correct }) return "ceiling_early_exit"
        return null
    }

    private val CUTS = doubleArrayOf(-2.20, -1.50, -0.90, -0.35, 0.20, 0.75, 1.30, 1.85, 2.45)
    fun levelFor(theta: Double): String {
        var i = 0
        while (i < CUTS.size && theta >= CUTS[i]) i++
        return SUBLEVELS[i]
    }

    fun finish(bank: List<PlacementItem>, s: PlacementSession, reason: String, nowMs: Long): PlacementResult {
        val pr = pairs(bank, s.responses)
        val g = eap(pr, s.priorMu, s.priorSigma)
        val axes = Axis.entries.associate { ax ->
            val sub = pr.filter { it.first.axis == ax }
            val e = if (sub.isEmpty()) Estimate(g.theta, 1.0) else eap(sub, g.theta, 1.0)
            ax.name to AxisScore(e.theta, e.se, sub.size)
        }
        val wrongRules = pr.filter { !it.second.correct && it.first.rule != null }
            .groupingBy { it.first.rule!! }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(3)
        return PlacementResult(
            theta = g.theta, se = g.se,
            displayLevel = levelFor(g.theta),
            dropInLevel = levelFor(g.theta - 0.35 * g.se),
            axes = axes, topRules = wrongRules, stopReason = reason, itemsAnswered = pr.size, finishedAtMs = nowMs,
        )
    }

    fun currentEstimate(bank: List<PlacementItem>, s: PlacementSession): Estimate = eap(pairs(bank, s.responses), s.priorMu, s.priorSigma)
}
