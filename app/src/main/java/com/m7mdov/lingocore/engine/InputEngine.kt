package com.m7mdov.lingocore.engine

import com.m7mdov.lingocore.data.CardState
import com.m7mdov.lingocore.data.TrackProgress
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.data.content.ReaderText
import com.m7mdov.lingocore.data.content.levelIndex
import kotlin.math.exp
import kotlin.math.ln

/** Comprehensible input (i+1) scorer, 1T sentence finder and variety entropy (spec part 5). */
object InputEngine {
    private val SPLIT = Regex("[^\\p{L}'’-]+")
    private val SENT = Regex("(?<=[.!?])\\s+")

    fun words(text: String): List<String> = text.split(SPLIT).filter { it.isNotBlank() }
    fun sentences(text: String): List<String> = text.split(SENT).filter { it.isNotBlank() }

    /** Known = introduced cards in review/learning + everything below the drop-in level + function words. */
    fun knownSet(lang: Lang, track: TrackProgress): Set<String> {
        val drop = levelIndex(track.placement?.dropInLevel ?: "A1.1")
        val out = HashSet<String>()
        for (v in Content.vocab(lang)) {
            val c = track.cards[v.id]
            if (levelIndex(v.level) < drop || (c != null && c.state != CardState.NEW && c.stability >= 1.0)) out += v.word.lowercase()
        }
        out += Content.functionWords(lang)
        return out
    }

    fun isKnown(lang: Lang, token: String, known: Set<String>): Boolean {
        val t = token.lowercase()
        if (t in known) return true
        if (t.any { it.isDigit() }) return true
        val entry = Content.lookup(lang, t) ?: return false
        return entry.word.lowercase() in known
    }

    data class Coverage(val ratio: Double, val unknownUnique: Int)

    fun coverage(lang: Lang, text: String, known: Set<String>): Coverage {
        val toks = words(text)
        if (toks.isEmpty()) return Coverage(1.0, 0)
        var ok = 0
        val unk = HashSet<String>()
        for (t in toks) if (isKnown(lang, t, known)) ok++ else unk += t.lowercase()
        return Coverage(ok.toDouble() / toks.size, unk.size)
    }

    /** Asymmetric Gaussian fitness around K* (intensive 0.925 / extensive 0.968). */
    fun fitness(k: Double, intensive: Boolean = true): Double {
        val kStar = if (intensive) 0.925 else 0.968
        val sLow = if (intensive) 0.055 else 0.040
        val sHigh = if (intensive) 0.045 else 0.050
        val s = if (k < kStar) sLow else sHigh
        return exp(-((k - kStar) * (k - kStar)) / (2 * s * s))
    }

    /** Sentences with exactly one unknown token — the golden 1T sentences for mining. */
    fun oneT(lang: Lang, text: String, known: Set<String>): List<Pair<String, String>> =
        sentences(text).mapNotNull { s ->
            val unk = words(s).filter { !isKnown(lang, it, known) }.distinctBy { it.lowercase() }
            if (unk.size == 1) s to unk[0] else null
        }

    data class Ranked(val text: ReaderText, val coverage: Coverage, val fitness: Double, val oneT: Int, val tooHard: Boolean)

    fun rank(lang: Lang, track: TrackProgress, skipped: Set<String>): List<Ranked> {
        val known = knownSet(lang, track)
        return Content.texts(lang).map { t ->
            val c = coverage(lang, t.body, known)
            Ranked(t, c, fitness(c.ratio), oneT(lang, t.body, known).size, c.ratio < 0.78)
        }.sortedByDescending { r ->
            val penalty = if (r.text.id in skipped) 0.5 else 0.0
            0.34 * r.fitness + 0.10 * (r.oneT.coerceAtMost(5) / 5.0) - penalty - (if (r.tooHard) 0.3 else 0.0)
        }
    }

    /** Shannon entropy (bits) over exercise types practised — the weekly variety index. */
    fun entropy(counts: Collection<Int>): Double {
        val total = counts.sum().toDouble()
        if (total <= 0) return 0.0
        return -counts.filter { it > 0 }.sumOf { c -> val p = c / total; p * ln(p) / ln(2.0) }
    }
}
