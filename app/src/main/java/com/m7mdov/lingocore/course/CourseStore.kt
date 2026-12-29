package com.m7mdov.lingocore.course

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ChapterProgress(
    val lessonsDone: Int = 0,
    val attempts: Int = 0,
    val lastScore: Int = -1,
    val bestScore: Int = -1,
    val passed: Boolean = false,
    /** A failed test locks the next test until the targeted review is finished. */
    val remedialPending: Boolean = false,
    val wrongWords: List<Int> = emptyList(),
    val remedialRounds: Int = 0,
    /** True when the last attempt did not beat the one before it → a heavier review. */
    val noImprovement: Boolean = false,
)

@Serializable
data class LangCourse(
    val chapters: Map<Int, ChapterProgress> = emptyMap(),
    /** Every question signature ever shown (type:word:distractors), capped. */
    val seen: List<String> = emptyList(),
    /** type:word pairs already used in a test. */
    val testPairs: List<String> = emptyList(),
    val wordErrors: Map<Int, Int> = emptyMap(),
) {
    fun chapter(i: Int) = chapters[i] ?: ChapterProgress()
    fun unlocked(i: Int) = i == 0 || chapter(i - 1).passed
}

@Serializable
data class CourseState(val langs: Map<String, LangCourse> = emptyMap()) {
    fun lang(code: String) = langs[code] ?: LangCourse()
}

class CourseStore(context: Context) {
    private val file = File(context.filesDir, "course_state.json")
    private val tmp = File(context.filesDir, "course_state.json.tmp")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    fun load(): CourseState = runCatching { json.decodeFromString(CourseState.serializer(), file.readText()) }.getOrElse { CourseState() }

    @Synchronized
    fun save(s: CourseState) {
        tmp.writeText(json.encodeToString(CourseState.serializer(), s))
        if (!tmp.renameTo(file)) { file.writeText(tmp.readText()); tmp.delete() }
    }
}
