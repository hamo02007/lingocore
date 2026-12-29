package com.m7mdov.lingocore.course

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.Lang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Word → Arabic translation: curated LingoCore dictionary first, then a persistent cache,
 * then Google ML Kit on-device translation (model downloaded once, then fully offline).
 */
class WordTranslator private constructor(context: Context) {
    private val app = context.applicationContext
    private val caches = HashMap<Lang, HashMap<String, String>>()
    private val translators = HashMap<Lang, Translator>()
    private val fileLock = Any()
    private val modelMutex = Mutex()

    /** 0 = unknown, 1 = downloading, 2 = ready, 3 = failed */
    private val _model = MutableStateFlow<Map<Lang, Int>>(emptyMap())
    val model: StateFlow<Map<Lang, Int>> = _model

    private fun file(lang: Lang) = File(app.filesDir, "tr_${lang.code}.tsv")

    private fun cache(lang: Lang): HashMap<String, String> = synchronized(caches) {
        caches.getOrPut(lang) {
            val m = HashMap<String, String>(4096)
            val f = file(lang)
            if (f.exists()) f.forEachLine { l -> val t = l.indexOf('\t'); if (t > 0) m[l.substring(0, t)] = l.substring(t + 1) }
            m
        }
    }

    private fun curated(lang: Lang, text: String): String? {
        val bare = text.removePrefix("der ").removePrefix("die ").removePrefix("das ")
        return Content.lookup(lang, bare)?.takeIf { it.word.equals(bare, ignoreCase = true) }?.ar
    }

    /** Instant lookup without ML (for list rendering). */
    fun peek(lang: Lang, text: String): String? = curated(lang, text) ?: cache(lang)[text]

    private fun translator(lang: Lang): Translator = synchronized(translators) {
        translators.getOrPut(lang) {
            val src = if (lang == Lang.DE) TranslateLanguage.GERMAN else TranslateLanguage.ENGLISH
            Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(src).setTargetLanguage(TranslateLanguage.ARABIC).build())
        }
    }

    suspend fun ensureModel(lang: Lang): Boolean = modelMutex.withLock {
        if (_model.value[lang] == 2) return true
        _model.update { it + (lang to 1) }
        val ok = runCatching { translator(lang).downloadModelIfNeeded(DownloadConditions.Builder().build()).await() }.isSuccess
        _model.update { it + (lang to if (ok) 2 else 3) }
        ok
    }

    suspend fun translate(lang: Lang, text: String): String? {
        peek(lang, text)?.let { return it }
        if (!ensureModel(lang)) return null
        val out = runCatching { translator(lang).translate(text).await() }.getOrNull()?.trim()?.ifEmpty { null } ?: return null
        val clean = out.replace('\t', ' ').replace('\n', ' ')
        cache(lang)[text] = clean
        withContext(Dispatchers.IO) { synchronized(fileLock) { file(lang).appendText("$text\t$clean\n") } }
        return clean
    }

    /** Translates many words sequentially (ML Kit is single-threaded per model anyway). */
    suspend fun translateAll(lang: Lang, texts: Collection<String>, onProgress: (Int) -> Unit = {}) {
        var n = 0
        for (t in texts) { translate(lang, t); n++; if (n % 10 == 0) onProgress(n) }
        onProgress(n)
    }

    companion object {
        @Volatile private var instance: WordTranslator? = null
        fun get(context: Context): WordTranslator =
            instance ?: synchronized(this) { instance ?: WordTranslator(context).also { instance = it } }
    }
}

suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { if (c.isActive) c.resume(it) }
    addOnFailureListener { if (c.isActive) c.resumeWithException(it) }
    addOnCanceledListener { c.cancel() }
}
