package com.m7mdov.lingocore.engine

import androidx.compose.runtime.Immutable
import com.m7mdov.lingocore.data.CardMem
import com.m7mdov.lingocore.data.MinedSentence
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.DeContent
import com.m7mdov.lingocore.data.content.Gender
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.data.content.VocabEntry
import com.m7mdov.lingocore.data.content.levelIndex
import kotlin.math.abs
import kotlin.random.Random

/** The 8 tap-first interaction types of packages/tap-engine (+ the interference rule MCQ). */
object ExType {
    const val SMART_MCQ_4 = 0
    const val AUDIO_TILE_PICK = 1
    const val CLOZE_CHIP_FILL = 2
    const val WORD_BANK_BUILD = 3
    const val TAP_PAIR_MATCH = 4
    const val ARTIKEL_TRIPLE_TAP = 5
    const val SLOT_SWAP_ORDER = 6
    const val BINARY_EAR_DUEL = 7
    const val RULE_MCQ = 8
    const val COUNT = 9
}

@Immutable
sealed interface Exercise {
    val cardId: String
    val type: Int
    val explainAr: String
}

@Immutable
data class ChoiceEx(
    override val cardId: String,
    override val type: Int,
    val promptAr: String,
    val display: String,
    val displayLtr: Boolean,
    val speak: String?,
    val hideText: Boolean,
    val options: List<String>,
    val optionsLtr: Boolean,
    val correct: Int,
    override val explainAr: String,
) : Exercise

@Immutable
data class BuildEx(
    override val cardId: String,
    override val type: Int,
    val promptAr: String,
    val answer: List<String>,
    val bank: List<String>,
    val speak: String,
    val slotLabels: List<String>,
    override val explainAr: String,
) : Exercise

@Immutable
data class PairsEx(
    override val cardId: String,
    override val type: Int,
    val left: List<String>,
    val right: List<String>,
    /** right index that matches left[i] */
    val match: List<Int>,
    override val explainAr: String,
) : Exercise

object CardIds {
    fun langOf(id: String) = if (id.startsWith("de:")) Lang.DE else Lang.EN
    fun kind(id: String): Char = id.getOrNull(3) ?: 'w'
    fun mined(lang: Lang, sentence: String) = "${lang.code}:m:${abs(sentence.hashCode())}"
    const val PAIRS_STEP = "pairs"
}

object VariantRotator {
    /** Chooses the next interaction type so the same card never repeats its last form. */
    fun pick(card: CardMem?, v: VocabEntry, rnd: Random): Int {
        val isNoun = v.lang == Lang.DE && v.gender != Gender.NONE
        val reps = card?.reps ?: 0
        val last = card?.lastVariant ?: -1
        val pool: List<Int> = when {
            (card?.lapses ?: 0) >= Fsrs.LEECH_LAPSES -> listOf(ExType.SMART_MCQ_4, ExType.CLOZE_CHIP_FILL)
            reps == 0 -> if (isNoun) listOf(ExType.ARTIKEL_TRIPLE_TAP, ExType.SMART_MCQ_4) else listOf(ExType.SMART_MCQ_4)
            reps <= 2 -> buildList {
                add(ExType.CLOZE_CHIP_FILL); add(ExType.WORD_BANK_BUILD); add(ExType.AUDIO_TILE_PICK)
                if (isNoun) add(ExType.ARTIKEL_TRIPLE_TAP)
            }
            else -> buildList {
                add(ExType.AUDIO_TILE_PICK); add(ExType.WORD_BANK_BUILD); add(ExType.SLOT_SWAP_ORDER); add(ExType.CLOZE_CHIP_FILL)
                if (isNoun) add(ExType.ARTIKEL_TRIPLE_TAP)
            }
        }
        val filtered = pool.filter { it != last }.ifEmpty { pool }
        return filtered[rnd.nextInt(filtered.size)]
    }
}

object ExerciseFactory {
    private val PUNCT = Regex("[.,!?;:«»\"]")

    fun tokens(sentence: String): List<String> = sentence.split(' ').filter { it.isNotBlank() }

    private fun distractorWords(v: VocabEntry, n: Int, rnd: Random, by: (VocabEntry) -> String): List<String> {
        val all = Content.vocab(v.lang)
        val li = levelIndex(v.level)
        val same = all.filter { it.id != v.id && it.pos == v.pos && abs(levelIndex(it.level) - li) <= 2 }
        val pool = (same.ifEmpty { all.filter { it.id != v.id } }).map(by).distinct().filter { it != by(v) }
        return pool.shuffled(rnd).take(n)
    }

    private fun <T> withKey(key: T, others: List<T>, rnd: Random): Pair<List<T>, Int> {
        val list = (others + key).shuffled(rnd)
        return list to list.indexOf(key)
    }

    fun forStep(cardId: String, type: Int, stepIndex: Int, mined: List<MinedSentence>): Exercise? {
        val rnd = Random(cardId.hashCode() * 31L + stepIndex)
        when (CardIds.kind(cardId)) {
            'r' -> {
                val rule = Content.ruleById(cardId.substringAfter(":r:")) ?: return null
                val (opts, k) = withKey(rule.options[rule.correct], rule.options.filterIndexed { i, _ -> i != rule.correct }, rnd)
                return ChoiceEx(cardId, ExType.RULE_MCQ, rule.titleAr, rule.promptAr, false, null, false, opts, true, k, rule.explainAr)
            }
            'p' -> {
                val pair = Content.pairById(cardId) ?: return null
                val target = if (rnd.nextBoolean()) pair.a else pair.b
                val opts = listOf(pair.a, pair.b)
                return ChoiceEx(cardId, ExType.BINARY_EAR_DUEL, "اسمع جيدًا: أي كلمة سمعت؟", "", true, target, true, opts, true, opts.indexOf(target), pair.contrastAr)
            }
            'm' -> {
                val m = mined.firstOrNull { it.id == cardId } ?: return null
                val lang = CardIds.langOf(cardId)
                val blanked = m.sentence.replaceFirst(m.focusWord, "_____")
                val others = Content.vocab(lang).map { it.word }.filter { !it.equals(m.focusWord, true) }.shuffled(rnd).take(3)
                val (opts, k) = withKey(m.focusWord, others, rnd)
                return ChoiceEx(cardId, ExType.CLOZE_CHIP_FILL, "أكمل جملتك المعدّنة:", blanked, true, m.sentence, false, opts, true, k, "${m.focusWord} = ${m.meaningAr}")
            }
        }
        val v = Content.vocabById(cardId) ?: return null
        val tts = v.example
        val ruleText = v.rule?.let { Content.ruleById(it)?.explainAr }
        val baseExplain = buildString {
            append(v.display); append(" = "); append(v.ar)
            if (ruleText != null) { append("\n"); append(ruleText) }
            if (v.lang == Lang.DE && v.gender != Gender.NONE) {
                DeContent.suffixHint(v.word)?.let { append("\nقاعدة اللاحقة ${it.suffix} ← ${genderLabel(it.gender)} (${it.reliabilityPct}%)") }
            }
        }
        return when (type) {
            ExType.SMART_MCQ_4 -> {
                val (opts, k) = withKey(v.ar, distractorWords(v, 3, rnd) { it.ar }, rnd)
                ChoiceEx(cardId, type, "ما معنى الكلمة؟", v.display, true, v.display, false, opts, false, k, baseExplain + "\n" + v.example)
            }
            ExType.AUDIO_TILE_PICK -> {
                val (opts, k) = withKey(v.display, distractorWords(v, 3, rnd) { it.display }, rnd)
                ChoiceEx(cardId, type, "اسمع واختر الكلمة (النص مخفي)", v.ar, false, v.display, true, opts, true, k, baseExplain)
            }
            ExType.CLOZE_CHIP_FILL -> {
                val toks = tokens(v.example)
                val idx = toks.indexOfFirst { PUNCT.replace(it, "").equals(v.word, true) || PUNCT.replace(it, "").lowercase().startsWith(v.word.lowercase().take(4)) }
                if (idx < 0) return forStep(cardId, ExType.SMART_MCQ_4, stepIndex, mined)
                val surface = PUNCT.replace(toks[idx], "")
                val blanked = toks.mapIndexed { i, t -> if (i == idx) t.replace(surface, "_____") else t }.joinToString(" ")
                val (opts, k) = withKey(surface, distractorWords(v, 3, rnd) { it.word }, rnd)
                ChoiceEx(cardId, type, v.exampleAr, blanked, true, v.example, false, opts, true, k, baseExplain)
            }
            ExType.WORD_BANK_BUILD -> {
                val ans = tokens(v.example)
                val extra = Content.vocab(v.lang).filter { it.id != v.id }.shuffled(rnd).take(4)
                    .flatMap { tokens(it.example) }.filter { t -> ans.none { it.equals(t, true) } }.distinct().take(if (ans.size > 6) 2 else 3)
                BuildEx(cardId, type, v.exampleAr, ans, (ans + extra).shuffled(rnd), v.example, emptyList(), baseExplain)
            }
            ExType.SLOT_SWAP_ORDER -> {
                val toks = tokens(v.example)
                if (toks.size < 3) return forStep(cardId, ExType.SMART_MCQ_4, stepIndex, mined)
                val chunks = chunk(toks, 4)
                val labels = if (v.lang == Lang.DE) listOf("Pos 1", "V2", "Mittelfeld", "Ende").take(chunks.size) else chunks.indices.map { "${it + 1}" }
                var shuffled = chunks.shuffled(rnd)
                if (shuffled == chunks) shuffled = chunks.reversed()
                BuildEx(cardId, type, "رتّب الأجزاء: ${v.exampleAr}", chunks, shuffled, v.example, labels, baseExplain)
            }
            ExType.ARTIKEL_TRIPLE_TAP -> {
                if (v.gender == Gender.NONE) return forStep(cardId, ExType.SMART_MCQ_4, stepIndex, mined)
                val key = when (v.gender) { Gender.DER -> 0; Gender.DIE, Gender.PLURAL -> 1; else -> 2 }
                ChoiceEx(cardId, type, v.ar, v.word, true, v.display, false, listOf("der ▲", "die ●", "das ■"), true, key, baseExplain)
            }
            else -> forStep(cardId, ExType.SMART_MCQ_4, stepIndex, mined)
        }
    }

    private fun chunk(toks: List<String>, maxChunks: Int): List<String> {
        if (toks.size <= maxChunks) return toks
        // Keep the first token, the conjugated verb (2nd token) alone, then split the rest.
        val head = listOf(toks[0], toks[1])
        val rest = toks.drop(2)
        val mid = rest.dropLast(1).joinToString(" ")
        return (head + listOf(mid, rest.last())).filter { it.isNotBlank() }
    }

    fun pairs(cardIds: List<String>, stepIndex: Int): PairsEx? {
        val vs = cardIds.mapNotNull { Content.vocabById(it) }.distinctBy { it.ar }.take(5)
        if (vs.size < 3) return null
        val rnd = Random(stepIndex * 131L + vs.size)
        val right = vs.indices.shuffled(rnd)
        return PairsEx(CardIds.PAIRS_STEP, ExType.TAP_PAIR_MATCH, vs.map { it.display }, right.map { vs[it].ar }, vs.indices.map { right.indexOf(it) }, "")
    }

    fun genderLabel(g: Gender) = when (g) { Gender.DER -> "der ▲"; Gender.DIE -> "die ●"; Gender.DAS -> "das ■"; Gender.PLURAL -> "die (Pl) ◆"; Gender.NONE -> "" }
}
