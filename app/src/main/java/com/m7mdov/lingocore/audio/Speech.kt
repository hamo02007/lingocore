package com.m7mdov.lingocore.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

/** Thin wrapper over the platform TTS (offline voices when installed). */
class Speech(context: Context, private val ambient: AmbientEngine) {
    private val app = context.applicationContext
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready
    private var tts: TextToSpeech? = null
    private val pending = HashMap<String, (Boolean) -> Unit>()

    init {
        tts = TextToSpeech(app) { status -> _ready.value = status == TextToSpeech.SUCCESS }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { ambient.duck(true) }
            override fun onDone(utteranceId: String?) { ambient.duck(false); finish(utteranceId, true) }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { ambient.duck(false); finish(utteranceId, false) }
        })
    }

    private fun finish(id: String?, ok: Boolean) {
        val cb = synchronized(pending) { pending.remove(id ?: return) }
        cb?.invoke(ok)
    }

    fun hasVoice(tag: String): Boolean {
        val t = tts ?: return false
        if (!_ready.value) return false
        return t.isLanguageAvailable(Locale.forLanguageTag(tag)) >= TextToSpeech.LANG_AVAILABLE
    }

    fun speak(text: String, tag: String, rate: Float = 1f) {
        val t = tts ?: return
        if (!_ready.value) return
        t.language = Locale.forLanguageTag(tag)
        t.setSpeechRate(rate)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u${System.nanoTime()}")
    }

    /** Renders the native model utterance to a WAV for waveform/prosody comparison. */
    suspend fun synthToFile(text: String, tag: String, rate: Float, out: File): Boolean {
        val t = tts ?: return false
        if (!_ready.value) return false
        return suspendCancellableCoroutine { cont ->
            val id = "f${System.nanoTime()}"
            synchronized(pending) { pending[id] = { ok -> if (cont.isActive) cont.resume(ok) } }
            t.language = Locale.forLanguageTag(tag)
            t.setSpeechRate(rate)
            val r = t.synthesizeToFile(text, Bundle(), out, id)
            if (r != TextToSpeech.SUCCESS) { synchronized(pending) { pending.remove(id) }; if (cont.isActive) cont.resume(false) }
        }
    }

    fun stop() { tts?.stop() }
    fun shutdown() { tts?.shutdown(); tts = null }
}

/** 16 kHz mono PCM recorder for shadowing and the 60-second retell. */
class Recorder {
    @Volatile private var running = false
    private var thread: Thread? = null
    private val chunks = ArrayList<ShortArray>()
    @Volatile var level: Float = 0f
        private set

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (running) return true
        val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return false
        val rec = runCatching {
            AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 2)
        }.getOrNull() ?: return false
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return false }
        synchronized(chunks) { chunks.clear() }
        running = true
        rec.startRecording()
        thread = Thread {
            val buf = ShortArray(min)
            while (running) {
                val n = rec.read(buf, 0, buf.size)
                if (n > 0) {
                    var peak = 0
                    for (i in 0 until n) { val a = kotlin.math.abs(buf[i].toInt()); if (a > peak) peak = a }
                    level = peak / 32768f
                    synchronized(chunks) { chunks += buf.copyOf(n) }
                }
            }
            runCatching { rec.stop() }
            rec.release()
        }.also { it.priority = Thread.MAX_PRIORITY; it.start() }
        return true
    }

    fun stop(): ShortArray {
        running = false
        thread?.join(500)
        thread = null
        level = 0f
        synchronized(chunks) {
            val total = chunks.sumOf { it.size }
            val out = ShortArray(total)
            var p = 0
            for (c in chunks) { c.copyInto(out, p); p += c.size }
            chunks.clear()
            return out
        }
    }

    companion object { const val RATE = 16000 }
}
