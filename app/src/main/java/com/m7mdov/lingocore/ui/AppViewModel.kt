package com.m7mdov.lingocore.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.m7mdov.lingocore.LingoApp
import com.m7mdov.lingocore.data.AppState
import com.m7mdov.lingocore.data.CardMem
import com.m7mdov.lingocore.data.CardState
import com.m7mdov.lingocore.data.MinedSentence
import com.m7mdov.lingocore.data.PlacementResponse
import com.m7mdov.lingocore.data.PlacementSession
import com.m7mdov.lingocore.data.ReviewLogEntry
import com.m7mdov.lingocore.data.Settings
import com.m7mdov.lingocore.data.SprintCursor
import com.m7mdov.lingocore.data.TrackProgress
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.data.content.PlacementBank
import com.m7mdov.lingocore.data.content.PlacementItem
import com.m7mdov.lingocore.data.content.levelIndex
import com.m7mdov.lingocore.engine.CardIds
import com.m7mdov.lingocore.engine.Exercise
import com.m7mdov.lingocore.engine.ExerciseFactory
import com.m7mdov.lingocore.engine.Fsrs
import com.m7mdov.lingocore.engine.Irt
import com.m7mdov.lingocore.engine.SessionPlanner
import com.m7mdov.lingocore.perf.GlassTier
import com.m7mdov.lingocore.perf.PerfTier
import com.m7mdov.lingocore.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Navigation 3-style user-owned back stack (typed keys, no string routes). */
@Immutable
sealed interface Route {
    data object Onboarding : Route
    data object Placement : Route
    data object PlacementResult : Route
    data object Main : Route
    data object Study : Route
    data class Reader(val textId: String) : Route
    data class Roleplay(val id: String) : Route
    data object Analytics : Route
    data object Settings : Route
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val lingo = app as LingoApp
    private val repo = lingo.repository
    val ambient = lingo.ambient
    val speech get() = lingo.speech

    private val _state = MutableStateFlow(repo.loadBlocking())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _stack = MutableStateFlow(initialStack(_state.value))
    val stack: StateFlow<List<Route>> = _stack.asStateFlow()

    val settings: StateFlow<Settings> = _state.map { it.settings }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, _state.value.settings)

    private val _tier = MutableStateFlow(PerfTier.resolve(_state.value.settings.glassTier, lingo.detectedTier))
    val tier: StateFlow<GlassTier> = _tier.asStateFlow()
    val systemReduceMotion = PerfTier.systemReduceMotion(app)
    val systemHighContrast = PerfTier.systemHighContrast(app)

    /** Shown while placement is in progress: the current item, or the LexiQuick word. */
    private val _placementItem = MutableStateFlow<PlacementItem?>(null)
    val placementItem: StateFlow<PlacementItem?> = _placementItem.asStateFlow()

    private var sprintElapsedLive = _state.value.sprint?.elapsedMs ?: 0L
    private val _sprintElapsed = MutableStateFlow(sprintElapsedLive)
    val sprintElapsed: StateFlow<Long> = _sprintElapsed.asStateFlow()

    val skippedTexts = MutableStateFlow<Set<String>>(emptySet())

    init {
        _state.value.placementSession?.let { s -> restorePlacementItem(s) }
        applyAudioSettings(_state.value.settings)
        refreshWidget()
        viewModelScope.launch { lingo.speech.ready } // warm up TTS so the first listening item can play
    }

    private fun initialStack(s: AppState): List<Route> = when {
        !s.onboarded -> listOf(Route.Onboarding)
        s.placementSession != null -> listOf(Route.Main)
        s.sprint != null && s.settings.autoResume -> listOf(Route.Main, Route.Study)
        else -> listOf(Route.Main)
    }

    // ---------------------------------------------------------------- state plumbing
    private inline fun mutate(crossinline f: (AppState) -> AppState) {
        _state.update { f(it).copy(updatedAtMs = System.currentTimeMillis()) }
        repo.saveDebounced(viewModelScope, _state.value)
    }

    fun flushNow() {
        val sp = _state.value.sprint
        if (sp != null && sp.elapsedMs != sprintElapsedLive) _state.update { it.copy(sprint = sp.copy(elapsedMs = sprintElapsedLive)) }
        val snapshot = _state.value
        viewModelScope.launch { repo.saveNow(snapshot) }
        refreshWidget()
    }

    fun onForeground(fg: Boolean) {
        if (fg) ambient.play() else ambient.pause()
    }

    val lang: Lang get() = if (_state.value.activeLang == "de") Lang.DE else Lang.EN
    fun ttsTag(l: Lang = lang) = if (l == Lang.EN) _state.value.settings.enAccent else _state.value.settings.deAccent

    fun speak(text: String, rate: Float = _state.value.settings.speechRate, l: Lang = lang) = speech.speak(text, ttsTag(l), rate)

    // ---------------------------------------------------------------- navigation
    fun push(r: Route) = _stack.update { it + r }
    fun pop(): Boolean {
        if (_stack.value.size <= 1) return false
        _stack.update { it.dropLast(1) }
        return true
    }
    private fun replaceAll(vararg r: Route) { _stack.value = r.toList() }

    // ---------------------------------------------------------------- onboarding
    fun completeOnboarding(langCode: String, purposes: List<String>, why: String) {
        mutate { it.copy(onboarded = true, activeLang = langCode, purposes = purposes, why = why) }
        startPlacement(langCode)
        replaceAll(Route.Main, Route.Placement)
    }

    fun switchLang(code: String) = mutate { it.copy(activeLang = code) }

    // ---------------------------------------------------------------- placement (CAT / 3PL IRT)
    fun startPlacement(langCode: String) {
        val s = PlacementSession(lang = langCode, seed = System.currentTimeMillis())
        mutate { it.copy(placementSession = s, activeLang = langCode) }
        _placementItem.value = null
    }

    fun openPlacement() {
        if (_state.value.placementSession == null) startPlacement(_state.value.activeLang)
        push(Route.Placement)
    }

    private fun bankFor(s: PlacementSession) = PlacementBank.bank(if (s.lang == "de") Lang.DE else Lang.EN)

    private fun restorePlacementItem(s: PlacementSession) {
        if (s.phase == 1) _placementItem.value = s.currentItemId?.let { id -> bankFor(s).firstOrNull { it.id == id } } ?: nextItem(s)
    }

    private fun nextItem(s: PlacementSession): PlacementItem? {
        val it = Irt.selectNext(bankFor(s), s, _state.value.exposure)
        mutate { st -> st.copy(placementSession = st.placementSession?.copy(currentItemId = it?.id)) }
        return it
    }

    fun lexiAnswer(yes: Boolean) {
        val s = _state.value.placementSession ?: return
        val lexi = PlacementBank.lexi(if (s.lang == "de") Lang.DE else Lang.EN)
        val answers = s.lexiYes + yes
        if (answers.size >= lexi.size) beginCat(s.copy(lexiYes = answers), lexi)
        else mutate { it.copy(placementSession = s.copy(lexiYes = answers, lexiIndex = answers.size)) }
    }

    fun skipLexi() {
        val s = _state.value.placementSession ?: return
        beginCat(s.copy(lexiYes = emptyList()), emptyList())
    }

    private fun beginCat(s: PlacementSession, lexi: List<Pair<String, Boolean>>) {
        val (mu, sigma) = if (lexi.isEmpty()) 0.0 to 1.4 else Irt.lexiPrior(lexi, s.lexiYes)
        val next = s.copy(phase = 1, priorMu = mu, priorSigma = sigma)
        mutate { it.copy(placementSession = next) }
        _placementItem.value = nextItem(next)
    }

    fun setAudioUnavailable() {
        val s = _state.value.placementSession ?: return
        val next = s.copy(audioAvailable = false)
        mutate { it.copy(placementSession = next) }
        if (_placementItem.value?.audio != null) _placementItem.value = nextItem(next)
    }

    /** @return true when the speed-guessing guard fired (UI shows the gentle "breathe" note). */
    fun placementAnswer(correct: Boolean, ms: Long): Boolean {
        val s = _state.value.placementSession ?: return false
        val item = _placementItem.value ?: return false
        val fast = ms < Irt.SPEED_GUESS_MS && item.axis.name != "LISTENING"
        val streak = if (fast) s.fastStreak + 1 else 0
        val resp = PlacementResponse(item.id, correct, ms, suspect = fast)
        var next = s.copy(responses = s.responses + resp, fastStreak = if (streak >= 3) 0 else streak, currentItemId = null)
        mutate { st -> st.copy(placementSession = next, exposure = st.exposure + (item.id to ((st.exposure[item.id] ?: 0) + 1))) }
        val bank = bankFor(next)
        val reason = Irt.stopReason(bank, next)
        if (reason != null) {
            finishPlacement(next, reason)
        } else {
            val ni = Irt.selectNext(bank, next, _state.value.exposure)
            next = next.copy(currentItemId = ni?.id)
            mutate { it.copy(placementSession = next) }
            _placementItem.value = ni
            if (ni == null) finishPlacement(next, "bank_exhausted")
        }
        return streak >= 3
    }

    fun placementProgress(): Pair<Int, Double> {
        val s = _state.value.placementSession ?: return 0 to 1.4
        val e = Irt.currentEstimate(bankFor(s), s)
        return s.responses.size to e.se
    }

    private fun finishPlacement(s: PlacementSession, reason: String) {
        val now = System.currentTimeMillis()
        val l = if (s.lang == "de") Lang.DE else Lang.EN
        val result = Irt.finish(bankFor(s), s, reason, now)
        mutate { st ->
            val track = st.track(s.lang)
            val cards = track.cards.toMutableMap()
            // Drop-in: everything below the conservative level is seeded as known-but-verify.
            val drop = levelIndex(result.dropInLevel)
            Content.vocab(l).filter { levelIndex(it.level) < drop && it.id !in cards }.forEachIndexed { i, v ->
                cards[v.id] = Fsrs.priorKnown(v.id, now, i, critical = v.rule != null)
            }
            st.copy(
                placementSession = null,
                tracks = st.tracks + (s.lang to track.copy(placement = result, cards = cards)),
            )
        }
        _placementItem.value = null
        _stack.update { stk -> stk.filter { it != Route.Placement } + Route.PlacementResult }
    }

    fun retakePlacement() {
        startPlacement(_state.value.activeLang)
        push(Route.Placement)
    }

    // ---------------------------------------------------------------- study sprints
    fun startOrResumeSprint() {
        val st = _state.value
        val existing = st.sprint
        if (existing == null || existing.lang != st.activeLang) {
            val tpl = SessionPlanner.template(st.settings.sprintTemplate)
            val steps = SessionPlanner.build(lang, st.track(st.activeLang), System.currentTimeMillis(), tpl)
            sprintElapsedLive = 0L
            _sprintElapsed.value = 0L
            mutate { it.copy(sprint = SprintCursor(st.activeLang, tpl.id, steps, 0, 0L, startedAtMs = System.currentTimeMillis())) }
        } else {
            sprintElapsedLive = existing.elapsedMs
            _sprintElapsed.value = sprintElapsedLive
        }
        push(Route.Study)
    }

    fun exerciseAt(index: Int): Exercise? {
        val sp = _state.value.sprint ?: return null
        val step = sp.steps.getOrNull(index) ?: return null
        val track = _state.value.track(sp.lang)
        return if (step.cardId == CardIds.PAIRS_STEP) {
            val ids = track.cards.values.filter { it.id.contains(":w:") && it.state != CardState.NEW }
                .sortedBy { it.stability }.map { it.id }
            ExerciseFactory.pairs(ids, index)
        } else {
            ExerciseFactory.forStep(step.cardId, step.type, index, track.mined)
        }
    }

    /** Timer tick from the study screen (1 Hz). Persists every 10 s; recency is enforced on time. */
    fun tick(deltaMs: Long) {
        val sp = _state.value.sprint ?: return
        if (sp.onBreak) {
            val b = sp.breakElapsedMs + deltaMs
            _state.update { it.copy(sprint = sp.copy(breakElapsedMs = b)) }
            return
        }
        sprintElapsedLive += deltaMs
        _sprintElapsed.value = sprintElapsedLive
        val tpl = SessionPlanner.template(sp.template)
        val cur = sp.steps.getOrNull(sp.index)
        if (cur != null && cur.phase == 1 && sprintElapsedLive > tpl.primacyMs + tpl.consolidationMs) {
            val firstRecency = sp.steps.indexOfFirst { it.phase == 2 }
            if (firstRecency > sp.index) mutate { it.copy(sprint = sp.copy(index = firstRecency, elapsedMs = sprintElapsedLive, draftTiles = emptyList())) }
        }
        if (sprintElapsedLive % 10_000L < deltaMs) mutate { it.copy(sprint = it.sprint?.copy(elapsedMs = sprintElapsedLive)) }
    }

    fun saveDraft(tiles: List<Int>) = mutate { it.copy(sprint = it.sprint?.copy(draftTiles = tiles)) }

    /** Grades the current sprint step with FSRS and logs it. */
    fun answer(ex: Exercise, correct: Boolean, ms: Long, retried: Boolean) {
        val sp = _state.value.sprint ?: return
        mutate { st ->
            graded(st, sp.lang, ex.cardId, ex.type, correct, ms, retried).copy(
                sprint = sp.copy(correct = sp.correct + if (correct) 1 else 0, answered = sp.answered + 1, elapsedMs = sprintElapsedLive),
            )
        }
    }

    /** Practice outside a sprint (interleaving drill, roleplay recasts) still feeds FSRS. */
    fun practice(cardId: String, type: Int, correct: Boolean, ms: Long) {
        mutate { st -> graded(st, st.activeLang, cardId, type, correct, ms, false) }
    }

    private fun graded(st: AppState, langCode: String, cardId: String, type: Int, correct: Boolean, ms: Long, retried: Boolean): AppState {
        val now = System.currentTimeMillis()
        var track = st.track(langCode)
        val g: Int
        if (cardId != CardIds.PAIRS_STEP) {
            val prev = track.cards[cardId] ?: CardMem(cardId, critical = isCritical(cardId), introducedAtMs = now)
            g = Fsrs.autoGrade(correct, ms, retried, prev.reps)
            val res = Fsrs.schedule(prev, g, now, st.settings.retention)
            track = track.copy(cards = track.cards + (cardId to res.card.copy(lastVariant = type)))
        } else {
            g = if (correct) Fsrs.GOOD else Fsrs.AGAIN
        }
        val day = now / 86_400_000L
        return st.copy(
            tracks = st.tracks + (langCode to track),
            log = (st.log + ReviewLogEntry(cardId, now, g, type, ms)).takeLast(3000),
            activity = st.activity + (day to ((st.activity[day] ?: 0) + 1)),
        )
    }

    private fun isCritical(id: String): Boolean = when (CardIds.kind(id)) {
        'r', 'p' -> true
        'w' -> Content.vocabById(id)?.rule != null
        else -> false
    }

    /** Advance; returns true when the sprint is finished and the neuro-break should show. */
    fun nextStep(): Boolean {
        val sp = _state.value.sprint ?: return true
        val ni = sp.index + 1
        return if (ni >= sp.steps.size) {
            mutate { it.copy(sprint = sp.copy(index = ni, onBreak = true, draftTiles = emptyList(), elapsedMs = sprintElapsedLive)) }
            true
        } else {
            mutate { it.copy(sprint = sp.copy(index = ni, draftTiles = emptyList(), elapsedMs = sprintElapsedLive)) }
            false
        }
    }

    fun finishSprint() {
        val sp = _state.value.sprint
        mutate { st ->
            if (sp == null) st else {
                val t = st.track(sp.lang)
                st.copy(sprint = null, tracks = st.tracks + (sp.lang to t.copy(sessionsCompleted = t.sessionsCompleted + 1)))
            }
        }
        sprintElapsedLive = 0L
        _sprintElapsed.value = 0L
        flushNow()
        pop()
    }

    fun abandonSprint() {
        mutate { it.copy(sprint = null) }
        sprintElapsedLive = 0L
    }

    // ---------------------------------------------------------------- miner
    fun mineSentence(textId: String, sentence: String, word: String, meaningAr: String) {
        val l = lang
        val id = CardIds.mined(l, sentence + word)
        mutate { st ->
            val t = st.track(st.activeLang)
            if (t.mined.any { it.id == id }) st else {
                val m = MinedSentence(id, sentence, word, meaningAr, textId, System.currentTimeMillis())
                st.copy(tracks = st.tracks + (st.activeLang to t.copy(
                    mined = t.mined + m,
                    cards = t.cards + (id to CardMem(id, state = CardState.LEARNING, stability = 0.5, difficulty = 5.0, dueAtMs = System.currentTimeMillis(), introducedAtMs = System.currentTimeMillis())),
                )))
            }
        }
    }

    // ---------------------------------------------------------------- settings
    fun updateSettings(f: (Settings) -> Settings) {
        mutate { it.copy(settings = f(it.settings)) }
        val s = _state.value.settings
        _tier.value = PerfTier.resolve(s.glassTier, lingo.detectedTier)
        applyAudioSettings(s)
    }

    private fun applyAudioSettings(s: Settings) = ambient.setMode(s.soundMode, s.volume)

    suspend fun exportBackup(): String = withContext(Dispatchers.Default) { repo.exportJson(_state.value) }

    fun importBackup(text: String): Boolean {
        val parsed = repo.importJson(text) ?: return false
        _state.value = parsed
        repo.saveDebounced(viewModelScope, parsed)
        replaceAll(Route.Main)
        return true
    }

    fun resetTrack() {
        val code = _state.value.activeLang
        mutate { it.copy(tracks = it.tracks - code, sprint = null, placementSession = null) }
    }

    // ---------------------------------------------------------------- derived
    fun dueCount(track: TrackProgress, now: Long = System.currentTimeMillis()) =
        track.cards.values.count { it.state != CardState.NEW && it.dueAtMs <= now }

    fun weeklyActiveDays(now: Long = System.currentTimeMillis()): Int {
        val today = now / 86_400_000L
        return (0 until 7).count { (_state.value.activity[today - it] ?: 0) > 0 }
    }

    fun refreshWidget() {
        val st = _state.value
        val due = dueCount(st.track(st.activeLang))
        WidgetUpdater.push(getApplication<Application>(), due, weeklyActiveDays(), st.activeLang)
    }

    override fun onCleared() {
        flushNow()
        super.onCleared()
    }
}
