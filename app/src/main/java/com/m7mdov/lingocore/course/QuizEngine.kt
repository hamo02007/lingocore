package com.m7mdov.lingocore.course

import androidx.compose.runtime.Immutable
import kotlin.random.Random

object QType {
    const val MEANING = 0        // see the word → pick the Arabic meaning
    const val REVERSE = 1        // see the Arabic → pick the word
    const val LISTEN = 2         // hear the word → pick the written word
    const val GENDER = 3         // German noun → der / die / das
    const val SPELL = 4          // Arabic + audio → build the word from letter tiles
    const val LISTEN_MEANING = 5 // hear the word → pick the Arabic meaning
}

/** A question before translations are attached. */
data class QSpec(val type: Int, val word: Int, val distractors: List<Int>) {
    val sig: String get() = "$type:$word:${distractors.sorted().joinToString(",")}"
    val pair: String get() = "$type:$word"
}

@Immutable
data class Question(
    val spec: QSpec,
    val prompt: String,
    val promptLtr: Boolean,
    val speak: String?,
    val hideText: Boolean,
    val options: List<String>,
    val optionsLtr: Boolean,
    val correct: Int,
    val letters: List<String> = emptyList(),
    val answer: String,
    val meaning: String,
)

object QuizEngine {
    private fun typesFor(w: CWord, isDe: Boolean): List<Int> = buildList {
        add(QType.MEANING); add(QType.REVERSE); add(QType.LISTEN); add(QType.LISTEN_MEANING)
        if (w.text.length in 3..10) add(QType.SPELL)
        if (isDe && w.isNoun && w.gender != 'p') add(QType.GENDER)
    }

    private fun distractors(word: Int, pool: List<Int>, rnd: Random, n: Int = 3): List<Int> {
        val out = LinkedHashSet<Int>()
        var guard = 0
        while (out.size < n && guard++ < 50 && pool.size > 1) {
            val c = pool[rnd.nextInt(pool.size)]
            if (c != word) out += c
        }
        return out.toList()
    }

    fun spec(type: Int, word: Int, pool: List<Int>, rnd: Random): QSpec =
        QSpec(type, word, if (type == QType.GENDER || type == QType.SPELL) emptyList() else distractors(word, pool, rnd))

    fun randomType(w: CWord, isDe: Boolean, rnd: Random, avoid: Int = -1): Int {
        val t = typesFor(w, isDe).filter { it != avoid }
        return t[rnd.nextInt(t.size)]
    }

    /**
     * Duolingo-style lesson: introduce each word, quiz the previous one right after,
     * then a mixed final round. Wrong answers are re-queued by the session.
     */
    fun lesson(words: List<Int>, all: List<CWord>, pool: List<Int>, isDe: Boolean, seed: Long): List<Any> {
        val rnd = Random(seed)
        val steps = ArrayList<Any>()
        words.forEachIndexed { i, w ->
            steps += Intro(w)
            if (i > 0) steps += spec(QType.MEANING, words[i - 1], pool, rnd)
        }
        words.lastOrNull()?.let { steps += spec(QType.MEANING, it, pool, rnd) }
        for (w in words.shuffled(rnd)) steps += spec(randomType(all[w], isDe, rnd, avoid = QType.MEANING), w, pool, rnd)
        return steps
    }

    /**
     * Chapter test: every attempt prefers (type, word) pairs never used in a test before,
     * leans on previously missed words, and never repeats an exact question signature.
     */
    fun test(
        chapterWords: List<Int>, all: List<CWord>, pool: List<Int>, isDe: Boolean, n: Int,
        seen: Set<String>, testPairs: Set<String>, errors: Map<Int, Int>, seed: Long,
    ): List<QSpec> {
        val rnd = Random(seed)
        val pairs = ArrayList<Pair<Int, Int>>()
        for (w in chapterWords) for (t in typesFor(all[w], isDe)) pairs += t to w
        pairs.shuffle(rnd)
        val fresh = pairs.filter { (t, w) -> "$t:$w" !in testPairs }
            .sortedByDescending { (errors[it.second] ?: 0) + rnd.nextDouble() }
        val out = ArrayList<QSpec>(n)
        val usedWords = HashSet<Int>()
        val typeCount = IntArray(6)
        fun tryAdd(t: Int, w: Int): Boolean {
            if (w in usedWords || typeCount[t] > n / 3) return false
            repeat(12) {
                val s = spec(t, w, pool, rnd)
                if (s.sig !in seen) { out += s; usedWords += w; typeCount[t]++; return true }
            }
            return false
        }
        for ((t, w) in fresh) { if (out.size >= n) break; tryAdd(t, w) }
        if (out.size < n) for ((t, w) in pairs) { if (out.size >= n) break; tryAdd(t, w) }
        if (out.size < n) for ((t, w) in pairs) { if (out.size >= n) break; if (w !in usedWords) { out += spec(t, w, pool, rnd); usedWords += w } }
        return out.shuffled(rnd)
    }

    /** Attaches text once every needed translation is known. */
    fun materialize(s: QSpec, all: List<CWord>, tr: (Int) -> String, seed: Long): Question {
        val rnd = Random(seed)
        val w = all[s.word]
        val meaning = tr(s.word)
        fun mix(key: String, others: List<String>): Pair<List<String>, Int> {
            val l = (others.filter { it != key }.distinct() + key).shuffled(rnd)
            return l to l.indexOf(key)
        }
        return when (s.type) {
            QType.MEANING -> {
                val (o, k) = mix(meaning, s.distractors.map(tr))
                Question(s, w.display, true, w.display, false, o, false, k, answer = meaning, meaning = meaning)
            }
            QType.LISTEN_MEANING -> {
                val (o, k) = mix(meaning, s.distractors.map(tr))
                Question(s, "", true, w.display, true, o, false, k, answer = meaning, meaning = meaning)
            }
            QType.REVERSE -> {
                val (o, k) = mix(w.display, s.distractors.map { all[it].display })
                Question(s, meaning, false, null, false, o, true, k, answer = w.display, meaning = meaning)
            }
            QType.LISTEN -> {
                val (o, k) = mix(w.display, s.distractors.map { all[it].display })
                Question(s, "", true, w.display, true, o, true, k, answer = w.display, meaning = meaning)
            }
            QType.GENDER -> {
                val k = when (w.gender) { 'm' -> 0; 'f' -> 1; else -> 2 }
                Question(s, w.text, true, w.display, false, listOf("der ▲", "die ●", "das ■"), true, k, answer = w.display, meaning = meaning)
            }
            else -> { // SPELL
                val extra = "aeinrst".filter { it !in w.text.lowercase() }.toList().shuffled(rnd).take(2).map { it.toString() }
                val letters = (w.text.map { it.toString() } + extra).shuffled(rnd)
                Question(s, meaning, false, w.text, false, emptyList(), true, -1, letters = letters, answer = w.text, meaning = meaning)
            }
        }
    }
}

data class Intro(val word: Int)
