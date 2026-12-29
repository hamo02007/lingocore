package com.m7mdov.lingocore.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.m7mdov.lingocore.engine.ChoiceEx
import com.m7mdov.lingocore.engine.ExType
import com.m7mdov.lingocore.engine.ExerciseFactory
import com.m7mdov.lingocore.engine.InputEngine
import com.m7mdov.lingocore.engine.Prosody
import com.m7mdov.lingocore.engine.SessionPlanner
import com.m7mdov.lingocore.data.StudyStep
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.Route
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.theme.Lc
import kotlinx.coroutines.delay

@Composable
fun CoachTab(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val c = Lc.colors
    val lang = if (st.activeLang == "de") Lang.DE else Lang.EN
    TabPage(stringResource(R.string.tab_coach)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.coach_roleplay, R.string.coach_interleave, R.string.coach_retell).forEachIndexed { i, r ->
                TapTile(stringResource(r), { tab = i }, Modifier.weight(1f), selected = tab == i, ltrText = false, minHeight = 44.dp)
            }
        }
        when (tab) {
            0 -> {
                Text(stringResource(R.string.roleplay_offline_note), style = Lc.type.footnote, color = c.inkMuted)
                Content.roleplays(lang).forEach { rp ->
                    SolidCard(Modifier.fillMaxWidth(), onClick = { vm.push(Route.Roleplay(rp.id)) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(rp.titleAr, style = Lc.type.headline, color = c.ink, modifier = Modifier.weight(1f))
                            Pill(rp.level, c.consolidation)
                        }
                        Text(stringResource(R.string.turns_fmt, rp.nodes.size), style = Lc.type.footnote, color = c.ink2)
                    }
                }
            }
            1 -> InterleaveDrill(vm, lang)
            else -> RetellView(vm, lang)
        }
    }
}

@Composable
private fun InterleaveDrill(vm: AppViewModel, lang: Lang) {
    val c = Lc.colors
    val st by vm.state.collectAsStateWithLifecycle()
    var round by rememberSaveable { mutableIntStateOf(0) }
    val items = remember(lang, round) {
        val track = st.track(lang.code)
        val rules = Content.rules(lang).map { StudyStep("${lang.code}:r:${it.id}", ExType.RULE_MCQ, 1) }
        val words = track.cards.keys.filter { it.contains(":w:") }.shuffled().take(5).map { id ->
            val v = Content.vocabById(id)
            val t = if (v != null && lang == Lang.DE && v.gender != com.m7mdov.lingocore.data.content.Gender.NONE) ExType.ARTIKEL_TRIPLE_TAP else ExType.CLOZE_CHIP_FILL
            StudyStep(id, t, 1)
        }
        SessionPlanner.interleave((rules.shuffled().take(5) + words).shuffled())
            .mapIndexedNotNull { i, s -> ExerciseFactory.forStep(s.cardId, s.type, i + round * 100, track.mined) as? ChoiceEx }
    }
    var idx by rememberSaveable(round) { mutableIntStateOf(0) }
    var score by rememberSaveable(round) { mutableIntStateOf(0) }
    Text(stringResource(R.string.interleave_note), style = Lc.type.footnote, color = c.inkMuted)
    if (idx >= items.size) {
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.drill_done_fmt, score, items.size), style = Lc.type.title, color = c.ink)
            GlassButton(stringResource(R.string.new_round), { round++ }, Modifier.fillMaxWidth().padding(top = 8.dp), prominent = true)
        }
        return
    }
    val ex = items[idx]
    var sel by remember(round, idx) { mutableIntStateOf(-1) }
    val shown = remember(round, idx) { mutableLongStateOf(System.currentTimeMillis()) }
    SolidCard(Modifier.fillMaxWidth()) {
        Text("${idx + 1}/${items.size} • ${ex.promptAr}", style = Lc.type.subhead, color = c.ink2)
        Text(if (ex.displayLtr) ltr(ex.display) else ex.display, style = Lc.type.target.copy(textDirection = if (ex.displayLtr) TextDirection.Ltr else TextDirection.Rtl), color = c.ink, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = TextAlign.Center)
    }
    ex.options.forEachIndexed { i, o ->
        val state = if (sel < 0) 0 else if (i == ex.correct) 1 else if (i == sel) 2 else 3
        TapTile(o, {
            if (sel < 0) {
                sel = i
                val ok = i == ex.correct
                if (ok) score++
                vm.practice(ex.cardId, ex.type, ok, System.currentTimeMillis() - shown.longValue)
            }
        }, Modifier.fillMaxWidth(), state = state, ltrText = ex.optionsLtr)
    }
    if (sel >= 0) {
        Text(ex.explainAr, style = Lc.type.subhead, color = c.ink2)
        GlassButton(stringResource(R.string.continue_), { idx++ }, Modifier.fillMaxWidth(), prominent = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RetellView(vm: AppViewModel, lang: Lang) {
    val c = Lc.colors
    val ctx = LocalContext.current
    val st by vm.state.collectAsStateWithLifecycle()
    val text = remember(lang) { InputEngine.rank(lang, st.track(lang.code), emptySet()).firstOrNull()?.text }
    val recorder = remember { Recorder() }
    var recording by remember { mutableStateOf(false) }
    var leftMs by remember { mutableLongStateOf(60_000L) }
    var result by remember { mutableStateOf<Pair<Int, Int>?>(null) } // (speakingSec, voicedPct)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    if (text == null) return
    val keys = remember(text) {
        InputEngine.words(text.body).mapNotNull { Content.lookup(lang, it) }.distinctBy { it.id }.sortedByDescending { it.level }.take(4)
    }

    fun stop() {
        recording = false
        val pcm = recorder.stop()
        vm.ambient.setMicActive(false)
        val env = Prosody.envelope(Prosody.Pcm(pcm, Recorder.RATE))
        val voiced = if (env.isEmpty()) 0 else env.count { it > 0.12f } * 100 / env.size
        result = (pcm.size / Recorder.RATE) to voiced
    }

    LaunchedEffect(recording) {
        while (recording && leftMs > 0) { delay(200); leftMs -= 200 }
        if (recording && leftMs <= 0) stop()
    }

    SolidCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.retell_title), style = Lc.type.headline, color = c.ink)
        Text(ltr(text.title) + " — " + text.summaryAr, style = Lc.type.subhead, color = c.ink2)
        Text(stringResource(R.string.key_chips), style = Lc.type.footnote, color = c.inkMuted, modifier = Modifier.padding(top = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keys.forEach { k -> TapTile(k.display, { vm.speak(k.display, l = lang) }, minHeight = 44.dp) }
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(120.dp)) {
                val sw = 10.dp.toPx()
                drawArc(c.separator, 0f, 360f, false, style = Stroke(sw), topLeft = Offset(sw / 2, sw / 2), size = Size(size.width - sw, size.height - sw))
                drawArc(c.accent, -90f, 360f * (leftMs / 60_000f), false, style = Stroke(sw), topLeft = Offset(sw / 2, sw / 2), size = Size(size.width - sw, size.height - sw))
            }
            Text(ltr(mmss(leftMs)), style = Lc.type.title, color = c.ink)
        }
        GlassButton(
            stringResource(if (recording) R.string.stop else R.string.record_60),
            {
                if (recording) stop() else {
                    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        launcher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        result = null; leftMs = 60_000L
                        vm.ambient.setMicActive(true)
                        recording = recorder.start()
                        if (!recording) vm.ambient.setMicActive(false)
                    }
                }
            },
            Modifier.fillMaxWidth(), prominent = true, tint = if (recording) c.error else null,
        )
        result?.let { (sec, voiced) ->
            Text(stringResource(R.string.retell_result_fmt, sec, voiced), style = Lc.type.callout, color = c.ink, modifier = Modifier.padding(top = 8.dp))
            Text(stringResource(R.string.retell_honest), style = Lc.type.footnote, color = c.inkMuted)
        }
    }
}

@Composable
fun RoleplayScreen(vm: AppViewModel, id: String) {
    val c = Lc.colors
    val lang = if (id.startsWith("de:")) Lang.DE else Lang.EN
    val rp = remember(id) { Content.roleplays(lang).firstOrNull { it.id == id } } ?: run { GlassScreen("", { vm.pop() }) {}; return }
    var node by rememberSaveable { mutableIntStateOf(0) }
    val transcript = remember { mutableStateListOf<Pair<Boolean, String>>() } // (isBot, text)
    val recasts = remember { mutableStateListOf<Pair<String, String>>() } // (wrong, recast)
    var showAr by rememberSaveable { mutableStateOf(true) }
    var pendingRecast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(node) {
        if (node >= 0 && node < rp.nodes.size) {
            transcript += true to rp.nodes[node].bot
            vm.speak(rp.nodes[node].bot, l = lang)
        }
    }

    GlassScreen(rp.titleAr, onBack = { vm.pop() }) {
        TapTile(stringResource(if (showAr) R.string.hide_ar else R.string.show_ar), { showAr = !showAr }, ltrText = false, minHeight = 44.dp)
        transcript.forEach { (bot, t) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (bot) Arrangement.End else Arrangement.Start) {
                Column(
                    Modifier.widthIn(max = 300.dp)
                        .background(if (bot) c.card else c.accent.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                ) {
                    Text(ltr(t), style = Lc.type.body.copy(textDirection = TextDirection.Ltr), color = c.ink)
                    if (bot && showAr) rp.nodes.firstOrNull { it.bot == t }?.let { Text(it.botAr, style = Lc.type.footnote, color = c.ink2) }
                }
            }
        }
        pendingRecast?.let { r ->
            SolidCard(Modifier.fillMaxWidth(), tint = c.errorBg) {
                Text(stringResource(R.string.recast_title), style = Lc.type.headline, color = c.error)
                Text(r, style = Lc.type.subhead, color = c.ink)
            }
        }
        if (node in rp.nodes.indices) {
            Text(stringResource(R.string.rescue_chips), style = Lc.type.footnote, color = c.inkMuted)
            rp.nodes[node].choices.forEach { ch ->
                TapTile(ch.text, {
                    if (ch.good) {
                        transcript += false to ch.text
                        pendingRecast = null
                        node = ch.next
                    } else {
                        pendingRecast = ch.recastAr
                        if (recasts.size < 3 && recasts.none { it.first == ch.text }) recasts += ch.text to ch.recastAr
                    }
                }, Modifier.fillMaxWidth())
            }
        } else {
            SolidCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.roleplay_done), style = Lc.type.title, color = c.recency)
                if (recasts.isEmpty()) Text(stringResource(R.string.no_recasts), style = Lc.type.subhead, color = c.ink2)
                recasts.forEach { (w, r) ->
                    Text("✗ ${ltr(w)}", style = Lc.type.callout, color = c.error, modifier = Modifier.padding(top = 6.dp))
                    Text(r, style = Lc.type.footnote, color = c.ink2)
                }
                GlassButton(stringResource(R.string.again), { transcript.clear(); recasts.clear(); pendingRecast = null; node = 0 }, Modifier.fillMaxWidth().padding(top = 8.dp), prominent = true)
            }
        }
    }
}
