package com.m7mdov.lingocore.course

import android.content.Context
import androidx.compose.runtime.Immutable
import com.m7mdov.lingocore.data.content.Lang

/** One dictionary/course word. gender: m/f/n/p for German nouns, '-' otherwise. */
@Immutable
data class CWord(val idx: Int, val text: String, val gender: Char) {
    val display: String
        get() = when (gender) {
            'm' -> "der $text"; 'f' -> "die $text"; 'n' -> "das $text"; 'p' -> "die $text"; else -> text
        }
    val isNoun get() = gender != '-'
}

/**
 * Chapter plan: chapters 1–10 grow 100 → 1000 words, chapters 11–20 stay at 1000.
 * Words come from frequency-ranked lists (wordfreq, German noun genders from Wiktionary).
 */
object Course {
    const val CHAPTERS = 20
    const val LESSON_SIZE = 10
    const val PASS_SCORE = 85
    val SIZES = IntArray(CHAPTERS) { if (it < 10) (it + 1) * 100 else 1000 }
    private val STARTS = IntArray(CHAPTERS).also { a -> var s = 0; for (i in 0 until CHAPTERS) { a[i] = s; s += SIZES[i] } }
    val TOTAL = SIZES.sum()

    fun chapterRange(ch: Int): IntRange = STARTS[ch] until STARTS[ch] + SIZES[ch]
    fun lessonCount(ch: Int) = SIZES[ch] / LESSON_SIZE
    fun lessonRange(ch: Int, lesson: Int): IntRange {
        val s = STARTS[ch] + lesson * LESSON_SIZE
        return s until s + LESSON_SIZE
    }
    fun chapterOf(wordIdx: Int): Int {
        for (i in CHAPTERS - 1 downTo 0) if (wordIdx >= STARTS[i]) return i
        return 0
    }
    fun testLength(ch: Int) = (SIZES[ch] / 5).coerceIn(20, 40)

    private val cache = HashMap<Lang, List<CWord>>()

    /** Loads the bundled list once (call off the main thread). */
    fun words(context: Context, lang: Lang): List<CWord> = synchronized(cache) {
        cache[lang]?.let { return it }
        val list = ArrayList<CWord>(TOTAL)
        context.assets.open("course/words_${lang.code}.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                val tab = line.indexOf('\t')
                if (tab > 0) list += CWord(list.size, line.substring(0, tab), line.getOrElse(tab + 1) { '-' })
            }
        }
        cache[lang] = list
        list
    }

    fun loaded(lang: Lang): List<CWord>? = synchronized(cache) { cache[lang] }
}
