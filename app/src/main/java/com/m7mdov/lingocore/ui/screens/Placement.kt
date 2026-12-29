package com.m7mdov.lingocore.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.R
import com.m7mdov.lingocore.data.content.Axis
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.data.content.PlacementBank
import com.m7mdov.lingocore.engine.Irt
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.Route
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.theme.Lc
import kotlin.random.Random

private fun isLatin(s: String) = s.any { it in 'A'..'z' } && s.none { it in '\u0600'..'\u06FF' }

@Composable
fun PlacementScreen(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val session = st.placementSession
    val item by vm.placementItem.collectAsStateWithLifecycle()
    val c = Lc.colors
    if (session == null) {
        GlassScreen(stringResource(R.string.placement), onBack = { vm.pop() }) {
            Text(stringResource(R.string.placement_none), color = c.ink2)
        }
        return
    }
    val lang = if (session.lang == "de") Lang.DE else Lang.EN

    GlassScreen(
        title = stringResource(R.string.placement),
        onBack = { vm.pop() },
    ) {
        if (session.phase == 0) {
            val lexi = PlacementBank.lexi(lang)
            val i = session.lexiIndex.coerceAtMost(lexi.size - 1)
            Text(stringResource(R.string.lexi_title), style = Lc.type.title, color = c.ink)
            Text(stringResource(R.string.lexi_sub), style = Lc.type.subhead, color = c.ink2)
            Meter(i / lexi.size.toFloat(), c.accent)
            SolidCard(Modifier.fillMaxWidth()) {
                Text(ltr(lexi[i].first), style = Lc.type.largeTitle.copy(textDirection = TextDirection.Ltr), color = c.ink, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 24.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton(stringResource(R.string.lexi_know), { vm.lexiAnswer(true) }, Modifier.weight(1f), prominent = true)
                GlassButton(stringResource(R.string.lexi_dont), { vm.lexiAnswer(false) }, Modifier.weight(1f), prominent = true, tint = c.ink2)
            }
            GlassButton(stringResource(R.string.lexi_skip), { vm.skipLexi() }, Modifier.fillMaxWidth())
            return@GlassScreen
        }

        val cur = item ?: run {
            Text(stringResource(R.string.loading), color = c.ink2); return@GlassScreen
        }
        val (n, se) = remember(session.responses.size) { vm.placementProgress() }
        var selected by remember(cur.id) { mutableIntStateOf(-1) }
        var shownAt by remember(cur.id) { mutableLongStateOf(System.currentTimeMillis()) }
        var guard by remember { mutableStateOf(false) }
        val shuffled = remember(cur.id) { cur.options.shuffled(Random(cur.id.hashCode())) }
        val key = shuffled.indexOf(cur.options[0])

        LaunchedEffect(cur.id) {
            shownAt = System.currentTimeMillis()
            cur.audio?.let { a -> vm.speak(a, 0.95f, lang) }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.q_count, n + 1, Irt.MAX_ITEMS), style = Lc.type.footnote, color = c.ink2, modifier = Modifier.weight(1f))
            Pill(cur.axis.ar, c.consolidation)
        }
        Text(stringResource(R.string.precision), style = Lc.type.caption, color = c.inkMuted)
        Meter((1f - (se / 1.4).toFloat()).coerceIn(0f, 1f), c.recency, height = 6.dp)
        if (guard) {
            SolidCard(Modifier.fillMaxWidth(), tint = c.primacy.copy(alpha = 0.15f)) {
                Text(stringResource(R.string.speed_guard), style = Lc.type.subhead, color = c.ink)
            }
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(cur.promptAr, style = Lc.type.headline, color = c.ink)
            if (cur.stem.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                val latin = isLatin(cur.stem)
                Text(if (latin) ltr(cur.stem) else cur.stem, style = Lc.type.body.copy(textDirection = if (latin) TextDirection.Ltr else TextDirection.Rtl), color = c.ink, modifier = Modifier.fillMaxWidth())
            }
            val audio = cur.audio
            if (audio != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                    IconCircle(Icons.Filled.PlayArrow, stringResource(R.string.play), { vm.speak(audio, 0.95f, lang) }, tint = c.accent)
                    TapTile("0.75x", { vm.speak(audio, 0.75f, lang) })
                    TapTile(stringResource(R.string.no_audio_now), { vm.setAudioUnavailable() }, ltrText = false)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            shuffled.forEachIndexed { idx, opt ->
                TapTile(opt, { selected = idx }, Modifier.fillMaxWidth(), selected = selected == idx, ltrText = isLatin(opt))
            }
        }
        GlassButton(
            stringResource(R.string.confirm),
            onClick = {
                if (selected >= 0) {
                    guard = vm.placementAnswer(selected == key, System.currentTimeMillis() - shownAt)
                }
            },
            prominent = true, enabled = selected >= 0, modifier = Modifier.fillMaxWidth(),
        )
        if (!session.audioAvailable) Text(stringResource(R.string.audio_off_note), style = Lc.type.footnote, color = c.inkMuted)
    }
}

@Composable
fun PlacementResultScreen(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val track = st.track(st.activeLang)
    val r = track.placement
    val c = Lc.colors
    GlassScreen(stringResource(R.string.placement_result), onBack = { vm.pop() }) {
        if (r == null) { Text(stringResource(R.string.placement_none), color = c.ink2); return@GlassScreen }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.your_level), style = Lc.type.subhead, color = c.ink2)
            Text(ltr(r.displayLevel), style = Lc.type.largeTitle, color = c.accent)
            Text(stringResource(R.string.drop_in_fmt, r.dropInLevel), style = Lc.type.callout, color = c.ink)
            Text(stringResource(R.string.theta_fmt, "%.2f".format(r.theta), "%.2f".format(r.se), r.itemsAnswered), style = Lc.type.footnote, color = c.inkMuted)
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.skill_axes), style = Lc.type.headline, color = c.ink)
            val axes = Axis.entries
            val vals = axes.map { a -> (((r.axes[a.name]?.theta ?: r.theta) + 4.0) / 8.0).toFloat() }
            Radar(vals, axes.map { it.ar }, Modifier.align(Alignment.CenterHorizontally))
        }
        if (r.topRules.isNotEmpty()) {
            SolidCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.top_errors), style = Lc.type.headline, color = c.ink)
                r.topRules.forEach { id ->
                    val rule = Content.ruleById(id)
                    Text("• " + (rule?.titleAr ?: id), style = Lc.type.callout, color = c.ink, modifier = Modifier.padding(top = 6.dp))
                    rule?.let { Text(it.explainAr, style = Lc.type.footnote, color = c.ink2) }
                }
                Text(stringResource(R.string.micro_patch_promise), style = Lc.type.footnote, color = c.recency, modifier = Modifier.padding(top = 8.dp))
            }
        }
        GlassButton(stringResource(R.string.start_from_my_point), { vm.pop(); vm.startOrResumeSprint() }, Modifier.fillMaxWidth(), prominent = true)
    }
}
