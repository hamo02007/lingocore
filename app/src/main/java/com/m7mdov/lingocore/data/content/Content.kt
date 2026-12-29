package com.m7mdov.lingocore.data.content

import androidx.compose.runtime.Immutable

enum class Lang(val code: String, val ttsTag: String) { EN("en", "en-US"), DE("de", "de-DE") }

/** The ten CEFR sub-levels used by placement, drop-in and the curriculum. */
val SUBLEVELS = listOf("A1.1", "A1.2", "A2.1", "A2.2", "B1.1", "B1.2", "B2.1", "B2.2", "C1.1", "C1.2")
fun levelIndex(level: String): Int = SUBLEVELS.indexOf(level).coerceAtLeast(0)

enum class Gender { DER, DIE, DAS, PLURAL, NONE }

@Immutable
data class VocabEntry(
    val id: String,
    val lang: Lang,
    val word: String,
    val ar: String,
    val level: String,
    val pos: String,
    val gender: Gender,
    val example: String,
    val exampleAr: String,
    val rule: String?,
) {
    /** The surface form shown to the learner (German nouns carry their article). */
    val display: String
        get() = when (gender) {
            Gender.DER -> "der $word"
            Gender.DIE -> "die $word"
            Gender.DAS -> "das $word"
            Gender.PLURAL -> "die $word"
            Gender.NONE -> word
        }
}

@Immutable
data class InterferenceRule(
    val id: String,
    val lang: Lang,
    val titleAr: String,
    val explainAr: String,
    val promptAr: String,
    val options: List<String>,
    val correct: Int,
)

@Immutable
data class MinimalPair(val id: String, val lang: Lang, val a: String, val b: String, val contrastAr: String)

@Immutable
data class ReaderText(
    val id: String,
    val lang: Lang,
    val level: String,
    val title: String,
    val topic: String,
    val body: String,
    val summaryAr: String,
)

@Immutable
data class RoleplayChoice(val text: String, val good: Boolean, val recastAr: String, val next: Int)

@Immutable
data class RoleplayNode(val bot: String, val botAr: String, val choices: List<RoleplayChoice>)

@Immutable
data class Roleplay(val id: String, val lang: Lang, val titleAr: String, val level: String, val nodes: List<RoleplayNode>)

@Immutable
data class SemanticGenderGroup(val gender: Gender, val titleAr: String, val reliabilityPct: Int, val examples: String, val exceptions: String)

@Immutable
data class SuffixRule(val suffix: String, val gender: Gender, val reliabilityPct: Int, val example: String)

/** Parses the compact pipe-delimited seed rows: word|ar|level|pos|example|exampleAr|rule? */
internal fun parseVocab(lang: Lang, rows: String): List<VocabEntry> =
    rows.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map { line ->
        val p = line.split('|')
        var word = p[0].trim()
        var gender = Gender.NONE
        if (lang == Lang.DE) {
            when {
                word.startsWith("der ") -> { gender = Gender.DER; word = word.removePrefix("der ") }
                word.startsWith("die* ") -> { gender = Gender.PLURAL; word = word.removePrefix("die* ") }
                word.startsWith("die ") -> { gender = Gender.DIE; word = word.removePrefix("die ") }
                word.startsWith("das ") -> { gender = Gender.DAS; word = word.removePrefix("das ") }
            }
        }
        VocabEntry(
            id = "${lang.code}:w:$word",
            lang = lang,
            word = word,
            ar = p[1].trim(),
            level = p[2].trim(),
            pos = p[3].trim(),
            gender = gender,
            example = p[4].trim(),
            exampleAr = p[5].trim(),
            rule = p.getOrNull(6)?.trim()?.ifEmpty { null },
        )
    }.toList()

object Content {
    val vocabEn: List<VocabEntry> by lazy { parseVocab(Lang.EN, EnContent.VOCAB) }
    val vocabDe: List<VocabEntry> by lazy { parseVocab(Lang.DE, DeContent.VOCAB) }
    private val vocabIndex: Map<String, VocabEntry> by lazy { (vocabEn + vocabDe).associateBy { it.id } }

    fun vocab(lang: Lang) = if (lang == Lang.EN) vocabEn else vocabDe
    fun vocabById(id: String): VocabEntry? = vocabIndex[id]
    fun rules(lang: Lang) = if (lang == Lang.EN) EnContent.RULES else DeContent.RULES
    fun ruleById(id: String): InterferenceRule? = (EnContent.RULES + DeContent.RULES).firstOrNull { it.id == id }
    fun pairs(lang: Lang) = if (lang == Lang.EN) EnContent.PAIRS else DeContent.PAIRS
    fun pairById(id: String): MinimalPair? = (EnContent.PAIRS + DeContent.PAIRS).firstOrNull { it.id == id }
    fun texts(lang: Lang) = if (lang == Lang.EN) EnContent.TEXTS else DeContent.TEXTS
    fun roleplays(lang: Lang) = if (lang == Lang.EN) EnContent.ROLEPLAYS else DeContent.ROLEPLAYS
    fun functionWords(lang: Lang) = if (lang == Lang.EN) EnContent.FUNCTION_WORDS else DeContent.FUNCTION_WORDS

    /** Lower-cased surface form -> entry, used by the reader and i+1 coverage. */
    private val surfaceEn by lazy { buildSurface(vocabEn) }
    private val surfaceDe by lazy { buildSurface(vocabDe) }
    fun lookup(lang: Lang, token: String): VocabEntry? =
        (if (lang == Lang.EN) surfaceEn else surfaceDe)[token.lowercase()]

    private fun buildSurface(list: List<VocabEntry>): Map<String, VocabEntry> {
        val m = HashMap<String, VocabEntry>(list.size * 3)
        for (v in list) {
            val w = v.word.lowercase()
            m[w] = v
            // light inflection coverage so "drinks", "worked", "Kinder" still resolve
            for (suffix in listOf("s", "es", "ed", "d", "ing", "e", "en", "n", "er", "t", "st")) m.putIfAbsent(w + suffix, v)
        }
        return m
    }
}
