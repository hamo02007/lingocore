package com.m7mdov.lingocore.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Offline-first local store. Every change is written within 250 ms (debounced),
 * and immediately on pause. Writes are atomic (temp file + rename) so a crash
 * never corrupts progress.
 */
class Repository(context: Context) {
    private val file = File(context.filesDir, "lingocore_state.json")
    private val tmp = File(context.filesDir, "lingocore_state.json.tmp")
    private val bak = File(context.filesDir, "lingocore_state.json.bak")
    private val lock = Any()
    private var pendingJob: Job? = null

    val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    fun loadBlocking(): AppState = synchronized(lock) {
        for (f in listOf(file, bak)) {
            if (!f.exists()) continue
            val parsed = runCatching { json.decodeFromString(AppState.serializer(), f.readText()) }.getOrNull()
            if (parsed != null) return parsed
        }
        AppState()
    }

    fun saveDebounced(scope: CoroutineScope, state: AppState) {
        pendingJob?.cancel()
        pendingJob = scope.launch(Dispatchers.IO) {
            delay(250)
            write(state)
        }
    }

    suspend fun saveNow(state: AppState) = withContext(Dispatchers.IO) { write(state) }

    private fun write(state: AppState) = synchronized(lock) {
        val text = json.encodeToString(AppState.serializer(), state)
        tmp.writeText(text)
        if (file.exists()) file.copyTo(bak, overwrite = true)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }

    fun exportJson(state: AppState): String = json.encodeToString(AppState.serializer(), state)
    fun importJson(text: String): AppState? = runCatching { json.decodeFromString(AppState.serializer(), text) }.getOrNull()
}
