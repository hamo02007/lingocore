package com.m7mdov.lingocore.engine

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Lightweight shadowing analysis: envelope peaks, F0 (semitones) and DTW rhythm similarity. */
object Prosody {
    class Pcm(val samples: ShortArray, val rate: Int)

    /** Parses a PCM16 mono/stereo WAV (as produced by Android TTS synthesizeToFile). */
    fun readWav(file: File): Pcm? = runCatching {
        val bytes = file.readBytes()
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        var rate = 16000; var channels = 1; var bits = 16
        var dataStart = -1; var dataLen = 0
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4, Charsets.US_ASCII)
            val len = bb.getInt(pos + 4)
            if (id == "fmt ") {
                channels = bb.getShort(pos + 10).toInt()
                rate = bb.getInt(pos + 12)
                bits = bb.getShort(pos + 22).toInt()
            } else if (id == "data") {
                dataStart = pos + 8; dataLen = min(len, bytes.size - dataStart); break
            }
            pos += 8 + len + (len and 1)
        }
        if (dataStart < 0 || bits != 16) return null
        val frames = dataLen / (2 * channels)
        val out = ShortArray(frames)
        for (i in 0 until frames) out[i] = bb.getShort(dataStart + i * 2 * channels)
        Pcm(out, rate)
    }.getOrNull()

    /** RMS per 20 ms frame, normalised 0..1, leading/trailing silence trimmed. */
    fun envelope(p: Pcm): FloatArray {
        val hop = max(1, p.rate / 50)
        val n = p.samples.size / hop
        if (n == 0) return FloatArray(0)
        val env = FloatArray(n)
        var mx = 1e-6f
        for (f in 0 until n) {
            var acc = 0.0
            val base = f * hop
            for (i in 0 until hop) { val s = p.samples[base + i] / 32768.0; acc += s * s }
            env[f] = sqrt(acc / hop).toFloat(); if (env[f] > mx) mx = env[f]
        }
        for (i in env.indices) env[i] /= mx
        val thr = 0.08f
        val a = env.indexOfFirst { it > thr }.coerceAtLeast(0)
        val b = env.indexOfLast { it > thr }.let { if (it < a) env.size - 1 else it }
        return env.copyOfRange(a, b + 1)
    }

    fun peaks(env: FloatArray, count: Int = 96): FloatArray {
        if (env.isEmpty()) return FloatArray(count)
        return FloatArray(count) { i ->
            val s = i * env.size / count; val e = max(s + 1, (i + 1) * env.size / count)
            var m = 0f; for (j in s until min(e, env.size)) m = max(m, env[j]); m
        }
    }

    /** Autocorrelation F0 per 40 ms frame in semitones re 100 Hz (NaN when unvoiced). */
    fun pitch(p: Pcm, frames: Int = 48): FloatArray {
        val win = p.rate / 25
        val minLag = p.rate / 400; val maxLag = p.rate / 75
        val out = FloatArray(frames) { Float.NaN }
        if (p.samples.size < win + maxLag) return out
        val step = (p.samples.size - win - maxLag) / frames
        if (step <= 0) return out
        for (f in 0 until frames) {
            val base = f * step
            var energy = 0.0
            for (i in 0 until win) { val s = p.samples[base + i].toDouble(); energy += s * s }
            if (energy / win < 250_000.0) continue
            var best = 0.0; var bestLag = -1
            var lag = minLag
            while (lag <= maxLag) {
                var acc = 0.0
                var i = 0
                while (i < win) { acc += p.samples[base + i].toDouble() * p.samples[base + i + lag]; i += 2 }
                if (acc > best) { best = acc; bestLag = lag }
                lag++
            }
            if (bestLag > 0 && best / (energy / 2) > 0.45) {
                val f0 = p.rate.toDouble() / bestLag
                out[f] = (12 * ln(f0 / 100.0) / ln(2.0)).toFloat()
            }
        }
        return out
    }

    /** DTW distance between two envelopes resampled to 64 points → similarity 0..100. */
    fun rhythmScore(ref: FloatArray, user: FloatArray): Int {
        if (ref.isEmpty() || user.isEmpty()) return 0
        val a = resample(ref, 64); val b = resample(user, 64)
        val n = a.size; val m = b.size
        val inf = Float.MAX_VALUE / 4
        var prev = FloatArray(m + 1) { inf }; prev[0] = 0f
        for (i in 1..n) {
            val cur = FloatArray(m + 1) { inf }
            val lo = max(1, i - 12); val hi = min(m, i + 12) // Sakoe-Chiba band
            for (j in lo..hi) {
                val cost = abs(a[i - 1] - b[j - 1])
                cur[j] = cost + min(prev[j], min(cur[j - 1], prev[j - 1]))
            }
            prev = cur
        }
        val d = prev[m] / (n + m)
        return ((1f - (d / 0.35f)).coerceIn(0f, 1f) * 100).toInt()
    }

    fun durationRatio(ref: FloatArray, user: FloatArray): Float =
        if (ref.isEmpty()) 0f else user.size.toFloat() / ref.size

    private fun resample(x: FloatArray, n: Int) = FloatArray(n) { i -> x[min(x.size - 1, i * x.size / n)] }
}
