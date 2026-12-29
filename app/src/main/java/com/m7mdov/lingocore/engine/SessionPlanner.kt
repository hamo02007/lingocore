package com.m7mdov.lingocore.engine

import com.m7mdov.lingocore.data.CardMem
import com.m7mdov.lingocore.data.CardState
import com.m7mdov.lingocore.data.StudyStep
import com.m7mdov.lingocore.data.TrackProgress
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.data.content.levelIndex
import kotlin.math.exp
import kotlin.random.Random

object Phase { const val PRIMACY = 0; const val CONSOLIDATION = 1; const val RECENCY = 2 }

data class SprintTemplate(
    val id: String, val primacyMs: Long, val consolidationMs: Long, val recencyMs: Long, val breakMs: Long,
    val newItems: Int, val maxReviews: Int,
) {
    val studyMs get() = primacyMs + consolidationMs + recencyMs
}

/** Primacy–Recency micro-sprints (spec part 4 §3). */
object SessionPlanner {
    private const val MIN = 60_000L
    val TEMPLATES = listOf(
        SprintTemplate("gentle_12m", (2.5 * MIN).toLong(), 7 * MIN, (2.5 * MIN).toLong(), 3 * MIN, 4, 12),
        SprintTemplate("standard_18m", 4 * MIN, 10 * MIN, 4 * MIN, 4 * MIN, 6, 18),
        SprintTemplate("deep_22m", (4.5 * MIN).toLong(), 13 * MIN, (4.5 * MIN).toLong(), 5 * MIN, 8, 24),
    )
    fun template(id: String) = TEMPLATES.firstOrNull { it.id == id } ?: TEMPLATES[1]

    /** E(u) = E0 + Ap·e^(−u/τp) + Ar·e^(−(1−u)/τr): the encoding curve drawn on the dashboard. */
    fun encoding(u: Double): Double = 0.45 + 0.48 * exp(-u / 0.18) + 0.40 * exp(-(1 - u) / 0.16)

    /** Curriculum order: level, then seed order, starting at the drop-in level. */
    fun nextNewVocab(lang: Lang, track: TrackProgress, count: Int): List<String> {
        val from = levelIndex(track.placement?.dropInLevel ?: "A1.1")
        return Content.vocab(lang).asSequence()
            .filter { levelIndex(it.level) >= from && it.id !in track.cards }
            .sortedBy { levelIndex(it.level) }
            .take(count).map { it.id }.toList()
    }

    fun dueCards(track: TrackProgress, nowMs: Long): List<CardMem> =
        track.cards.values.filter { it.state != CardState.NEW && it.dueAtMs <= nowMs }
            .sortedBy { Fsrs.retrievabilityNow(it, nowMs) }

    fun build(lang: Lang, track: TrackProgress, nowMs: Long, tpl: SprintTemplate): List<StudyStep> {
        val rnd = Random(nowMs)
        val primacy = ArrayList<String>()

        // Micro-patches: placement-detected Arabic interference rules, first 3 sessions only.
        if (track.sessionsCompleted < 3) {
            track.placement?.topRules.orEmpty()
                .map { "${lang.code}:r:$it" }
                .filter { Content.ruleById(it.substringAfter(":r:")) != null }
                .filter { id -> track.cards[id]?.let { it.dueAtMs <= nowMs } ?: true }
                .take(2).forEach { primacy += it }
        }
        // New rule cards trickle in after vocab exposure (one per sprint).
        Content.rules(lang).map { "${lang.code}:r:${it.id}" }.firstOrNull { it !in track.cards && it !in primacy }
            ?.takeIf { track.sessionsCompleted >= 1 }?.let { primacy += it }
        primacy += nextNewVocab(lang, track, tpl.newItems)
        // A new minimal pair every other sprint.
        if (track.sessionsCompleted % 2 == 0) {
            Content.pairs(lang).map { it.id }.firstOrNull { it !in track.cards }?.let { primacy += it }
        }

        val due = dueCards(track, nowMs).map { it.id }.filter { it !in primacy }.take(tpl.maxReviews).toMutableList()
        if (due.size < 6) {
            // Top-up with the weakest introduced cards so consolidation is never empty.
            val weak = track.cards.values.filter { it.state != CardState.NEW && it.id !in due && it.id !in primacy }
                .sortedBy { it.stability }.take(6 - due.size).map { it.id }
            due += weak
        }

        val steps = ArrayList<StudyStep>()
        for (id in primacy) steps += StudyStep(id, firstType(id, track.cards[id], rnd), Phase.PRIMACY)

        val cons = interleave(due.map { StudyStep(it, typeFor(it, track.cards[it], rnd), Phase.CONSOLIDATION) })
        val mid = cons.size / 2
        cons.forEachIndexed { i, s ->
            if (i == mid && track.cards.count { it.key.contains(":w:") && it.value.state != CardState.NEW } >= 3) {
                steps += StudyStep(CardIds.PAIRS_STEP, ExType.TAP_PAIR_MATCH, Phase.CONSOLIDATION) // pattern interrupt
            }
            steps += s
        }

        // Recency blitz: re-test what was introduced in primacy, in a different form.
        for (id in primacy) {
            val t = when (CardIds.kind(id)) {
                'w' -> if (rnd.nextBoolean()) ExType.WORD_BANK_BUILD else ExType.CLOZE_CHIP_FILL
                'p' -> ExType.BINARY_EAR_DUEL
                else -> ExType.RULE_MCQ
            }
            steps += StudyStep(id, t, Phase.RECENCY)
        }
        return steps
    }

    private fun firstType(id: String, card: CardMem?, rnd: Random): Int = when (CardIds.kind(id)) {
        'r' -> ExType.RULE_MCQ
        'p' -> ExType.BINARY_EAR_DUEL
        'm' -> ExType.CLOZE_CHIP_FILL
        else -> Content.vocabById(id)?.let { VariantRotator.pick(card, it, rnd) } ?: ExType.SMART_MCQ_4
    }

    private fun typeFor(id: String, card: CardMem?, rnd: Random) = firstType(id, card, rnd)

    /** Interleaving: never two identical interaction types back to back when avoidable. */
    fun interleave(steps: List<StudyStep>): List<StudyStep> {
        val pool = steps.toMutableList()
        val out = ArrayList<StudyStep>(steps.size)
        while (pool.isNotEmpty()) {
            val lastType = out.lastOrNull()?.type
            val i = pool.indexOfFirst { it.type != lastType }.let { if (it < 0) 0 else it }
            out += pool.removeAt(i)
        }
        return out
    }
}
