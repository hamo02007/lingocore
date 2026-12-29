package com.m7mdov.lingocore.data

import kotlinx.serialization.Serializable

object CardState { const val NEW = 0; const val LEARNING = 1; const val REVIEW = 2; const val RELEARNING = 3 }

/** FSRS memory for one card. Ids: "<lang>:w:<word>", "<lang>:r:<RULE>", "<lang>:p:<pair>", "<lang>:m:<hash>". */
@Serializable
data class CardMem(
    val id: String,
    val state: Int = CardState.NEW,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val dueAtMs: Long = 0L,
    val lastReviewedAtMs: Long? = null,
    val critical: Boolean = false,
    val lastVariant: Int = -1,
    val introducedAtMs: Long = 0L,
)

@Serializable
data class MinedSentence(val id: String, val sentence: String, val focusWord: String, val meaningAr: String, val sourceId: String, val createdAtMs: Long)

@Serializable
data class AxisScore(val theta: Double, val se: Double, val count: Int)

@Serializable
data class PlacementResult(
    val theta: Double,
    val se: Double,
    val displayLevel: String,
    val dropInLevel: String,
    val axes: Map<String, AxisScore>,
    val topRules: List<String>,
    val stopReason: String,
    val itemsAnswered: Int,
    val finishedAtMs: Long,
)

@Serializable
data class PlacementResponse(val itemId: String, val correct: Boolean, val ms: Long, val suspect: Boolean)

/** Persisted mid-test snapshot so a crash or close resumes on the exact question. */
@Serializable
data class PlacementSession(
    val lang: String,
    val phase: Int = 0, // 0 = LexiQuick, 1 = CAT
    val lexiIndex: Int = 0,
    val lexiYes: List<Boolean> = emptyList(),
    val priorMu: Double = 0.0,
    val priorSigma: Double = 1.4,
    val audioAvailable: Boolean = true,
    val responses: List<PlacementResponse> = emptyList(),
    val currentItemId: String? = null,
    val fastStreak: Int = 0,
    val seed: Long = 0L,
)

@Serializable
data class TrackProgress(
    val lang: String,
    val placement: PlacementResult? = null,
    val cards: Map<String, CardMem> = emptyMap(),
    val mined: List<MinedSentence> = emptyList(),
    val sessionsCompleted: Int = 0,
)

/** One step of a sprint queue; rebuilt identically on resume. */
@Serializable
data class StudyStep(val cardId: String, val type: Int, val phase: Int)

/** Exact resume cursor: sprint, phase, item index, elapsed time, and draft answer. */
@Serializable
data class SprintCursor(
    val lang: String,
    val template: String,
    val steps: List<StudyStep>,
    val index: Int,
    val elapsedMs: Long,
    val draftTiles: List<Int> = emptyList(),
    val startedAtMs: Long,
    val correct: Int = 0,
    val answered: Int = 0,
    val onBreak: Boolean = false,
    val breakElapsedMs: Long = 0L,
)

@Serializable
data class Settings(
    val soundMode: Int = 0, // 0 baroque 60 BPM, 1 brown noise, 2 silent
    val volume: Float = 0.35f,
    val glassTier: Int = 0, // 0 auto, 1 ultra, 2 balanced, 3 lite (zero blur)
    val theme: Int = 0, // 0 system, 1 light, 2 dark
    val retention: Double = 0.90,
    val sprintTemplate: String = "standard_18m",
    val autoResume: Boolean = false,
    val enAccent: String = "en-US",
    val deAccent: String = "de-DE",
    val speechRate: Float = 1.0f,
    val reduceMotion: Boolean = false,
)

@Serializable
data class ReviewLogEntry(val cardId: String, val atMs: Long, val grade: Int, val type: Int, val ms: Long)

@Serializable
data class AppState(
    val version: Int = 1,
    val onboarded: Boolean = false,
    val activeLang: String = "en",
    val purposes: List<String> = emptyList(),
    val why: String = "",
    val settings: Settings = Settings(),
    val tracks: Map<String, TrackProgress> = emptyMap(),
    val placementSession: PlacementSession? = null,
    val sprint: SprintCursor? = null,
    /** Append-only (capped) review log for analytics. */
    val log: List<ReviewLogEntry> = emptyList(),
    /** epochDay -> answered items that day. */
    val activity: Map<Long, Int> = emptyMap(),
    val exposure: Map<String, Int> = emptyMap(),
    val updatedAtMs: Long = 0L,
) {
    fun track(lang: String): TrackProgress = tracks[lang] ?: TrackProgress(lang)
}
