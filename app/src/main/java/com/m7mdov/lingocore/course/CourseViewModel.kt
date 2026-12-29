package com.m7mdov.lingocore.course

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.m7mdov.lingocore.data.content.Lang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

object Mode { const val LESSON = 0; const val REMEDIAL = 1; const val TEST = 2 }

@Immutable
sealed interface Step
@Immutable
data class IntroStep(val word: CWord, val meaning: String) : Step
@Immutable
data class AskStep(val q: Question) : Step

@Immutable
data class TestOutcome(val score: Int, val previous: Int, val passed: Boolean, val improved: Boolean, val mistakes: List<Pair<String, String>>)

@Immutable
data class Session(
    val mode: Int,
    val lang: String,
    val chapter: Int,
    val lesson: Int,
    val steps: List<Step>,
    val index: Int = 0,
    val correct: Int = 0,
    val asked: Int = 0,
    val wrongWords: List<Int> = emptyList(),
    val outcome: TestOutcome? = null,
    val done: Boolean = false,
)

class CourseViewModel(app: Application) : AndroidViewModel(app) {
    val translator = WordTranslator.get(app)
    private val store = CourseStore(app)

    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<CourseState> = _state.asStateFlow()

    private val _loaded = MutableStateFlow<Set<Lang>>(emptySet())
    val loaded: StateFlow<Set<Lang>> = _loaded.asStateFlow()

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    /** "Preparing" progress 0..100 while translations for a session are fetched, or null. */
    private val _preparing = MutableStateFlow<Int?>(null)
    val preparing: StateFlow<Int?> = _preparing.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun langOf(code: String) = if (code == "de") Lang.DE else Lang.EN

    fun ensureWords(code: String) {
        val l = langOf(code)
        if (l in _loaded.value) return
        viewModelScope.launch(Dispatchers.IO) {
            Course.words(getApplication(), l)
            _loaded.update { it + l }
        }
    }

    fun words(code: String): List<CWord> = Course.loaded(langOf(code)) ?: emptyList()

    fun downloadModel(code: String) {
        viewModelScope.launch { translator.ensureModel(langOf(code)) }
    }

    private fun mutate(f: (CourseState) -> CourseState) {
        _state.update(f)
        val snap = _state.value
        viewModelScope.launch(Dispatchers.IO) { store.save(snap) }
    }

    private fun updateLang(code: String, f: (LangCourse) -> LangCourse) =
        mutate { s -> s.copy(langs = s.langs + (code to f(s.lang(code)))) }

    private fun updateChapter(code: String, ch: Int, f: (ChapterProgress) -> ChapterProgress) =
        updateLang(code) { lc -> lc.copy(chapters = lc.chapters + (ch to f(lc.chapter(ch)))) }

    // ------------------------------------------------------------------ session building
    private suspend fun translations(code: String, ids: Collection<Int>): Map<Int, String>? {
        val l = langOf(code)
        val all = withContext(Dispatchers.IO) { Course.words(getApplication(), l) }
        val out = HashMap<Int, String>()
        val missing = ids.filter { translator.peek(l, all[it].display).also { t -> if (t != null) out[it] = t } == null }
        if (missing.isNotEmpty()) {
            _preparing.value = 0
            if (!translator.ensureModel(l)) { _preparing.value = null; return null }
            var n = 0
            for (id in missing) {
                val t = translator.translate(l, all[id].display) ?: "—"
                out[id] = t
                n++
                _preparing.value = n * 100 / missing.size
            }
        }
        _preparing.value = null
        return out
    }

    private fun poolFor(ch: Int): List<Int> {
        val r = Course.chapterRange(ch)
        val prev = if (ch > 0) Course.chapterRange(ch - 1) else IntRange.EMPTY
        return r.toList() + prev.toList().takeLast(200)
    }

    private fun startWith(code: String, mode: Int, ch: Int, lesson: Int, specs: List<Any>, seed: Long) {
        _session.value = null
        _error.value = null
        viewModelScope.launch {
            val l = langOf(code)
            val all = withContext(Dispatchers.IO) { Course.words(getApplication(), l) }
            val need = HashSet<Int>()
            for (s in specs) when (s) { is Intro -> need += s.word; is QSpec -> { need += s.word; need += s.distractors } }
            val tr = translations(code, need)
            if (tr == null) { _error.value = "MODEL"; return@launch }
            val steps = specs.mapIndexed { i, s ->
                when (s) {
                    is Intro -> IntroStep(all[s.word], tr[s.word] ?: "—")
                    else -> AskStep(QuizEngine.materialize(s as QSpec, all, { tr[it] ?: "—" }, seed + i))
                }
            }
            // remember every question shown so future tests never repeat it
            val sigs = specs.filterIsInstance<QSpec>().map { it.sig }
            updateLang(code) { lc ->
                lc.copy(
                    seen = (lc.seen + sigs).takeLast(12_000),
                    testPairs = if (mode == Mode.TEST) (lc.testPairs + specs.filterIsInstance<QSpec>().map { it.pair }).takeLast(12_000) else lc.testPairs,
                )
            }
            _session.value = Session(mode, code, ch, lesson, steps)
        }
    }

    private fun withWords(code: String, block: (List<CWord>) -> Unit) {
        viewModelScope.launch {
            val all = withContext(Dispatchers.IO) { Course.words(getApplication(), langOf(code)) }
            _loaded.update { it + langOf(code) }
            block(all)
        }
    }

    fun startLesson(code: String, ch: Int, lesson: Int) = withWords(code) { all ->
        val ids = Course.lessonRange(ch, lesson).toList()
        val seed = System.nanoTime()
        startWith(code, Mode.LESSON, ch, lesson, QuizEngine.lesson(ids, all, poolFor(ch), code == "de", seed), seed)
    }

    fun startRemedial(code: String, ch: Int) = withWords(code) { all ->
        val cp = _state.value.lang(code).chapter(ch)
        val heavy = cp.noImprovement
        val ids = cp.wrongWords.distinct().take(if (heavy) 30 else 20).ifEmpty { Course.chapterRange(ch).toList().shuffled().take(10) }
        val seed = System.nanoTime()
        val rnd = Random(seed)
        val pool = poolFor(ch)
        val specs = ArrayList<Any>()
        for (w in ids) {
            specs += Intro(w)
            specs += QuizEngine.spec(QType.MEANING, w, pool, rnd)
        }
        val rounds = if (heavy) 2 else 1
        repeat(rounds) {
            for (w in ids.shuffled(rnd)) specs += QuizEngine.spec(QuizEngine.randomType(all[w], code == "de", rnd), w, pool, rnd)
        }
        startWith(code, Mode.REMEDIAL, ch, -1, specs, seed)
    }

    fun startTest(code: String, ch: Int) = withWords(code) { all ->
        val lc = _state.value.lang(code)
        val seed = System.nanoTime()
        val specs = QuizEngine.test(
            Course.chapterRange(ch).toList(), all, poolFor(ch), code == "de", Course.testLength(ch),
            lc.seen.toHashSet(), lc.testPairs.toHashSet(), lc.wordErrors, seed,
        )
        startWith(code, Mode.TEST, ch, -1, specs, seed)
    }

    // ------------------------------------------------------------------ answering
    fun answer(correct: Boolean) {
        val s = _session.value ?: return
        val step = s.steps.getOrNull(s.index) as? AskStep ?: return
        val w = step.q.spec.word
        var steps = s.steps
        if (!correct && s.mode != Mode.TEST) {
            // Duolingo-style: a missed item comes back later in a different form
            val all = words(s.lang)
            val rnd = Random(System.nanoTime())
            val again = QuizEngine.spec(QuizEngine.randomType(all[w], s.lang == "de", rnd, avoid = step.q.spec.type), w, step.q.spec.distractors.ifEmpty { poolFor(s.chapter) }, rnd)
            val known = HashMap<Int, String>()
            steps.forEach { st -> when (st) { is IntroStep -> known[st.word.idx] = st.meaning; is AskStep -> known[st.q.spec.word] = st.q.meaning } }
            val tr: (Int) -> String = { id -> known[id] ?: translator.peek(langOf(s.lang), all[id].display) ?: "—" }
            steps = steps + AskStep(QuizEngine.materialize(again, all, tr, rnd.nextLong()))
        }
        if (!correct) updateLang(s.lang) { lc -> lc.copy(wordErrors = lc.wordErrors + (w to ((lc.wordErrors[w] ?: 0) + 1))) }
        _session.value = s.copy(
            steps = steps,
            correct = s.correct + if (correct) 1 else 0,
            asked = s.asked + 1,
            wrongWords = if (correct) s.wrongWords else s.wrongWords + w,
        )
    }

    fun next() {
        val s = _session.value ?: return
        val ni = s.index + 1
        if (ni < s.steps.size) { _session.value = s.copy(index = ni); return }
        finish(s)
    }

    private fun finish(s: Session) {
        when (s.mode) {
            Mode.LESSON -> {
                updateChapter(s.lang, s.chapter) { it.copy(lessonsDone = maxOf(it.lessonsDone, s.lesson + 1)) }
                _session.value = s.copy(done = true)
            }
            Mode.REMEDIAL -> {
                updateChapter(s.lang, s.chapter) { it.copy(remedialPending = false, remedialRounds = it.remedialRounds + 1) }
                _session.value = s.copy(done = true)
            }
            else -> {
                val total = s.steps.count { it is AskStep }
                val score = if (total == 0) 0 else s.correct * 100 / total
                val prev = _state.value.lang(s.lang).chapter(s.chapter).lastScore
                val passed = score >= Course.PASS_SCORE
                val improved = prev < 0 || score > prev
                val all = words(s.lang)
                val mistakes = s.wrongWords.distinct().map { id ->
                    val m = (s.steps.firstOrNull { it is AskStep && it.q.spec.word == id } as? AskStep)?.q?.meaning ?: "—"
                    all[id].display to m
                }
                updateChapter(s.lang, s.chapter) {
                    it.copy(
                        attempts = it.attempts + 1, lastScore = score, bestScore = maxOf(it.bestScore, score),
                        passed = it.passed || passed,
                        remedialPending = !passed,
                        wrongWords = if (passed) emptyList() else (s.wrongWords + if (!improved) it.wrongWords else emptyList()).distinct(),
                        noImprovement = !passed && !improved,
                    )
                }
                _session.value = s.copy(done = true, outcome = TestOutcome(score, prev, passed, improved, mistakes))
            }
        }
    }

    fun closeSession() { _session.value = null }
    fun clearError() { _error.value = null }
}
