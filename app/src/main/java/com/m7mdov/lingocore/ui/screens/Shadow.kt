package com.m7mdov.lingocore.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.R
import com.m7mdov.lingocore.audio.Recorder
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.data.content.levelIndex
import com.m7mdov.lingocore.engine.Prosody
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.theme.Lc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

@Immutable
private class ShadowAnalysis(
    val refPeaks: FloatArray, val userPeaks: FloatArray,
    val refPitch: FloatArray, val userPitch: FloatArray,
    val rhythm: Int, val duration: Float,
)

private val STAGES = listOf(R.string.sh_stage1, R.string.sh_stage2, R.string.sh_stage3, R.string.sh_stage4, R.string.sh_stage5)
private val SPEEDS = listOf(0.75f, 0.85f, 1.0f, 1.1f)

@Composable
fun ShadowTab(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val c = Lc.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = if (st.activeLang == "de") Lang.DE else Lang.EN
    val level = levelIndex(st.track(st.activeLang).placement?.dropInLevel ?: "A1.1")
    val sentences = remember(lang, level) {
        Content.vocab(lang).filter { levelIndex(it.level) in (level - 1)..(level + 2) }.map { it.example }.distinct().ifEmpty { Content.vocab(lang).map { it.example } }
    }
    var pick by rememberSaveable(lang) { mutableIntStateOf(0) }
    var stage by rememberSaveable { mutableIntStateOf(0) }
    var speed by rememberSaveable { mutableFloatStateOf(1.0f) }
    var recording by remember { mutableStateOf(false) }
    var analysis by remember { mutableStateOf<ShadowAnalysis?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val recorder = remember { Recorder() }
    val sentence = sentences[pick.coerceIn(0, sentences.size - 1)]
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) error = ctx.getString(R.string.mic_denied)
    }
    val errAnalysis = stringResource(R.string.analysis_failed)

    LaunchedEffect(sentence) { analysis = null }

    TabPage(stringResource(R.string.tab_studio)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(STAGES, key = { i, _ -> i }) { i, r ->
                TapTile("${i + 1}. " + stringResource(r), { stage = i }, selected = stage == i, ltrText = false, minHeight = 44.dp)
            }
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.sh_sentence_fmt, pick + 1, sentences.size), style = Lc.type.footnote, color = c.ink2)
            if (stage == 0) {
                Text(stringResource(R.string.sh_blind), style = Lc.type.headline, color = c.inkMuted, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center)
            } else {
                Text(ltr(sentence), style = Lc.type.target.copy(textDirection = TextDirection.Ltr), color = c.ink, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), textAlign = TextAlign.Center)
            }
            Text(stringResource(R.string.sh_stage_tip_fmt, stringResource(listOf(R.string.sh_tip1, R.string.sh_tip2, R.string.sh_tip3, R.string.sh_tip4, R.string.sh_tip5)[stage])), style = Lc.type.subhead, color = c.ink2)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 10.dp)) {
                SPEEDS.forEach { s -> TapTile("${s}x", { speed = s }, Modifier.weight(1f), selected = speed == s, minHeight = 44.dp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                GlassButton(stringResource(R.string.listen), { vm.speak(sentence, speed, lang) }, Modifier.weight(1f))
                GlassButton(stringResource(R.string.next_sentence), { pick = (pick + 1) % sentences.size }, Modifier.weight(1f))
            }
        }
        if (stage == 4) {
            SolidCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.sh_record_title), style = Lc.type.headline, color = c.ink)
                Text(stringResource(R.string.sh_honest), style = Lc.type.footnote, color = c.inkMuted)
                if (recording) RecordingMeter(recorder)
                GlassButton(
                    stringResource(if (recording) R.string.stop_compare else R.string.record),
                    onClick = {
                        if (!recording) {
                            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                vm.ambient.setMicActive(true)
                                recording = recorder.start()
                                if (!recording) { vm.ambient.setMicActive(false); error = errAnalysis }
                            }
                        } else {
                            recording = false
                            val pcm = recorder.stop()
                            vm.ambient.setMicActive(false)
                            scope.launch {
                                val file = File(ctx.cacheDir, "shadow_ref.wav")
                                val ok = vm.speech.synthToFile(sentence, vm.ttsTag(lang), speed, file)
                                val result = withContext(Dispatchers.Default) {
                                    val ref = if (ok) Prosody.readWav(file) else null
                                    if (ref == null || pcm.isEmpty()) null else {
                                        val user = Prosody.Pcm(pcm, Recorder.RATE)
                                        val re = Prosody.envelope(ref); val ue = Prosody.envelope(user)
                                        ShadowAnalysis(
                                            Prosody.peaks(re), Prosody.peaks(ue), Prosody.pitch(ref), Prosody.pitch(user),
                                            Prosody.rhythmScore(re, ue), Prosody.durationRatio(re, ue),
                                        )
                                    }
                                }
                                analysis = result
                                error = if (result == null) errAnalysis else null
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp), prominent = true, tint = if (recording) c.error else null,
                )
                error?.let { Text(it, style = Lc.type.footnote, color = c.error) }
            }
            analysis?.let { a -> AnalysisCard(a) }
        }
    }
}

@Composable
private fun RecordingMeter(recorder: Recorder) {
    var level by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(recorder) { while (true) { level = recorder.level; delay(80) } }
    Meter(level, Lc.colors.error, Modifier.padding(vertical = 8.dp))
}

@Composable
private fun AnalysisCard(a: ShadowAnalysis) {
    val c = Lc.colors
    SolidCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.sh_result), style = Lc.type.headline, color = c.ink)
        Text(stringResource(R.string.sh_scores_fmt, a.rhythm, (a.duration * 100).toInt()), style = Lc.type.callout, color = c.ink)
        val hint = when {
            a.duration > 1.3f -> stringResource(R.string.sh_hint_slow)
            a.duration < 0.75f -> stringResource(R.string.sh_hint_fast)
            a.rhythm < 55 -> stringResource(R.string.sh_hint_rhythm)
            else -> stringResource(R.string.sh_hint_good)
        }
        Text(hint, style = Lc.type.subhead, color = c.ink2)
        // Dual waveform: native (sky) above the axis, user (emerald) below, F0 curves overlaid.
        Canvas(Modifier.fillMaxWidth().height(150.dp).padding(top = 10.dp)) {
            val n = a.refPeaks.size
            val bw = size.width / n
            val mid = size.height / 2
            for (i in 0 until n) {
                // audio time runs left → right, like every waveform editor
                val xl = (i + 0.5f) * bw
                drawLine(c.consolidation, Offset(xl, mid), Offset(xl, mid - a.refPeaks[i] * mid * 0.9f), strokeWidth = bw * 0.6f)
                drawLine(c.recency, Offset(xl, mid), Offset(xl, mid + a.userPeaks.getOrElse(i) { 0f } * mid * 0.9f), strokeWidth = bw * 0.6f)
            }
            fun curve(p: FloatArray, color: androidx.compose.ui.graphics.Color) {
                val path = Path(); var started = false
                val valid = p.filter { !it.isNaN() }
                if (valid.size < 2) return
                val lo = valid.min(); val hi = valid.max(); val span = (hi - lo).coerceAtLeast(1f)
                p.forEachIndexed { i, v ->
                    if (v.isNaN()) { started = false; return@forEachIndexed }
                    val x = size.width * i / (p.size - 1)
                    val y = size.height * 0.1f + (1 - (v - lo) / span) * size.height * 0.35f
                    if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                }
                drawPath(path, color, style = Stroke(2.dp.toPx()))
            }
            curve(a.refPitch, c.consolidation.copy(alpha = 0.9f))
            curve(a.userPitch, c.recency.copy(alpha = 0.9f))
            drawLine(c.separator, Offset(0f, mid), Offset(size.width, mid))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(stringResource(R.string.native_voice), c.consolidation)
            Pill(stringResource(R.string.your_voice), c.recency)
        }
        val pitchOk = a.refPitch.count { !it.isNaN() } > 3 && a.userPitch.count { !it.isNaN() } > 3
        if (pitchOk) {
            val rRange = a.refPitch.filter { !it.isNaN() }.let { it.max() - it.min() }
            val uRange = a.userPitch.filter { !it.isNaN() }.let { it.max() - it.min() }
            Text(stringResource(R.string.sh_pitch_fmt, "%.1f".format(abs(rRange)), "%.1f".format(abs(uRange))), style = Lc.type.footnote, color = c.inkMuted)
        }
    }
}
