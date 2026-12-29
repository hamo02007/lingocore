package com.m7mdov.lingocore.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Baroque 60 BPM / brown-noise background. The loop is synthesised ONCE into a
 * static AudioTrack buffer and looped by the mixer, so playback costs ~0% CPU.
 */
class AmbientEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var track: AudioTrack? = null
    private var mode = -1
    private var baseVolume = 0.35f
    private var ducked = false
    private var micActive = false
    private var wanted = false

    @Synchronized
    fun setMode(newMode: Int, volume: Float) {
        baseVolume = volume
        if (newMode == mode && track != null) { applyVolume(); return }
        mode = newMode
        release()
        if (newMode == 2) return
        scope.launch {
            val pcm = if (newMode == 0) baroqueLoop() else brownNoise()
            synchronized(this@AmbientEngine) {
                if (mode != newMode) return@synchronized
                val t = buildTrack(pcm)
                track = t
                applyVolume()
                if (wanted) runCatching { t.play() }
            }
        }
    }

    @Synchronized fun play() { wanted = true; track?.let { runCatching { it.play() } } }
    @Synchronized fun pause() { wanted = false; track?.let { runCatching { it.pause() } } }

    /** Duck under speech (TTS) and hard-mute while the microphone records. */
    @Synchronized fun duck(on: Boolean) { ducked = on; applyVolume() }
    @Synchronized fun setMicActive(on: Boolean) { micActive = on; applyVolume() }

    private fun applyVolume() {
        val v = when { micActive -> 0f; ducked -> baseVolume * 0.25f; else -> baseVolume }
        track?.let { runCatching { it.setVolume(v) } }
    }

    @Synchronized fun release() { track?.let { runCatching { it.stop() }; it.release() }; track = null }

    private fun buildTrack(pcm: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        t.write(pcm, 0, pcm.size)
        t.setLoopPoints(0, pcm.size, -1)
        return t
    }

    companion object {
        const val RATE = 22050

        private fun freq(midi: Int) = 440.0 * 2.0.pow((midi - 69) / 12.0)

        /**
         * 16 beats at 60 BPM (one beat per second): a Pachelbel-style ground in D major,
         * soft plucked arpeggios (2 per beat) over a sustained bass. Synthesised in ~50 ms.
         */
        fun baroqueLoop(): ShortArray {
            val beats = 16
            val total = RATE * beats
            val buf = FloatArray(total)
            // D A Bm F#m G D G A — two beats each
            val chords = arrayOf(
                intArrayOf(50, 62, 66, 69), intArrayOf(45, 61, 64, 69), intArrayOf(47, 62, 66, 71), intArrayOf(42, 61, 66, 69),
                intArrayOf(43, 62, 67, 71), intArrayOf(50, 62, 66, 69), intArrayOf(43, 59, 62, 67), intArrayOf(45, 61, 64, 69),
            )
            fun pluck(startSample: Int, f: Double, amp: Double, decay: Double, len: Int) {
                val w = 2 * PI * f / RATE
                for (i in 0 until len) {
                    val idx = (startSample + i) % total
                    val env = exp(-i / (RATE * decay)) * (if (i < 80) i / 80.0 else 1.0)
                    buf[idx] += (amp * env * (sin(w * i) + 0.35 * sin(2 * w * i) + 0.12 * sin(3 * w * i))).toFloat()
                }
            }
            for (c in chords.indices) {
                val ch = chords[c]
                val start = c * 2 * RATE
                pluck(start, freq(ch[0]), 0.22, 1.6, RATE * 2)
                val pattern = intArrayOf(1, 2, 3, 2)
                for (k in 0 until 4) pluck(start + k * RATE / 2, freq(ch[pattern[k]]), 0.11, 0.55, RATE)
            }
            var peak = 1e-6f
            for (v in buf) if (kotlin.math.abs(v) > peak) peak = kotlin.math.abs(v)
            return ShortArray(total) { (buf[it] / peak * 0.6f * 32767).toInt().toShort() }
        }

        fun brownNoise(): ShortArray {
            val n = RATE * 8
            val rnd = Random(7)
            var last = 0.0
            val out = DoubleArray(n)
            for (i in 0 until n) { last = (last + 0.02 * (rnd.nextDouble() * 2 - 1)) / 1.02; out[i] = last * 3.5 }
            // crossfade the seam so the loop is click-free
            val fade = RATE / 4
            for (i in 0 until fade) { val a = i.toDouble() / fade; out[i] = out[i] * a + out[n - fade + i] * (1 - a) }
            return ShortArray(n - fade) { (out[it].coerceIn(-1.0, 1.0) * 0.5 * 32767).toInt().toShort() }
        }
    }
}
