package com.m7mdov.lingocore.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.R
import com.m7mdov.lingocore.data.CardState
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.engine.InputEngine
import com.m7mdov.lingocore.engine.SessionPlanner
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.Route
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.theme.Lc

@Composable
fun DashboardTab(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val skipped by vm.skippedTexts.collectAsStateWithLifecycle()
    val c = Lc.colors
    val lang = if (st.activeLang == "de") Lang.DE else Lang.EN
    val track = st.track(st.activeLang)
    val now = remember(st.updatedAtMs) { System.currentTimeMillis() }

    TabPage(
        title = stringResource(R.string.greeting),
        header = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TapTile("EN", { vm.switchLang("en") }, selected = st.activeLang == "en", minHeight = 44.dp)
                TapTile("DE", { vm.switchLang("de") }, selected = st.activeLang == "de", minHeight = 44.dp)
                TapTile(
                    when (st.settings.soundMode) { 0 -> "♪ 60"; 1 -> "≋"; else -> "—" },
                    { vm.updateSettings { s -> s.copy(soundMode = (s.soundMode + 1) % 3) } },
                    minHeight = 44.dp,
                )
            }
        },
    ) {
        if (st.why.isNotBlank()) Text("«${st.why}»", style = Lc.type.subhead, color = c.ink2)

        // Placement states
        if (st.placementSession != null) {
            SolidCard(Modifier.fillMaxWidth(), onClick = { vm.push(Route.Placement) }) {
                Text(stringResource(R.string.continue_placement), style = Lc.type.headline, color = c.ink)
                Text(stringResource(R.string.continue_placement_sub, st.placementSession?.responses?.size ?: 0), style = Lc.type.subhead, color = c.ink2)
            }
        } else if (track.placement == null) {
            SolidCard(Modifier.fillMaxWidth(), onClick = { vm.openPlacement() }) {
                Text(stringResource(R.string.take_placement), style = Lc.type.headline, color = c.ink)
                Text(stringResource(R.string.take_placement_sub), style = Lc.type.subhead, color = c.ink2)
            }
        }

        // Exact Resume Hero Card
        val sp = st.sprint?.takeIf { it.lang == st.activeLang }
        SolidCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ltr(track.placement?.dropInLevel ?: "A1.1"), style = Lc.type.title, color = c.accent, modifier = Modifier.weight(1f))
                Pill(if (lang == Lang.EN) "English" else "Deutsch", c.consolidation)
            }
            if (sp != null) {
                val step = sp.steps.getOrNull(sp.index)
                val phase = when (step?.phase) { 0 -> stringResource(R.string.phase_primacy); 1 -> stringResource(R.string.phase_consolidation); else -> stringResource(R.string.phase_recency) }
                Text(stringResource(R.string.resume_point_fmt, sp.index + 1, sp.steps.size, mmss(sp.elapsedMs), phase), style = Lc.type.callout, color = c.ink, modifier = Modifier.padding(vertical = 8.dp))
            } else {
                Text(stringResource(R.string.no_open_sprint), style = Lc.type.callout, color = c.ink2, modifier = Modifier.padding(vertical = 8.dp))
            }
            val vocab = Content.vocab(lang)
            val mastered = track.cards.values.count { it.id.contains(":w:") && it.state == CardState.REVIEW && it.stability >= 21 }
            val known = track.cards.values.count { it.id.contains(":w:") && it.state != CardState.NEW }
            Text(stringResource(R.string.core_meter_fmt, mastered, known, vocab.size), style = Lc.type.footnote, color = c.ink2)
            Meter(known / vocab.size.toFloat(), c.recency, Modifier.padding(vertical = 6.dp))
            GlassButton(
                stringResource(if (sp != null) R.string.resume_cta else R.string.start_sprint),
                { vm.startOrResumeSprint() }, Modifier.fillMaxWidth(), prominent = true,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SolidCard(Modifier.weight(1f), onClick = { vm.startOrResumeSprint() }) {
                Text(stringResource(R.string.due_now), style = Lc.type.footnote, color = c.ink2)
                Text("${vm.dueCount(track, now)}", style = Lc.type.largeTitle, color = c.ink)
            }
            SolidCard(Modifier.weight(1f)) {
                Text(stringResource(R.string.weekly_momentum), style = Lc.type.footnote, color = c.ink2)
                Text(stringResource(R.string.days_of_7, vm.weeklyActiveDays(now)), style = Lc.type.largeTitle, color = c.ink)
            }
        }

        // Today's micro-sprint plan + encoding curve
        val tpl = SessionPlanner.template(st.settings.sprintTemplate)
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.sprint_plan), style = Lc.type.headline, color = c.ink)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val total = (tpl.studyMs + tpl.breakMs).toFloat()
                PlanSeg(stringResource(R.string.phase_primacy), tpl.primacyMs, total, c.primacy)
                PlanSeg(stringResource(R.string.phase_consolidation), tpl.consolidationMs, total, c.consolidation)
                PlanSeg(stringResource(R.string.phase_recency), tpl.recencyMs, total, c.recency)
                PlanSeg(stringResource(R.string.phase_break), tpl.breakMs, total, c.inkMuted)
            }
            Canvas(Modifier.fillMaxWidth().height(56.dp)) {
                val p = Path()
                val n = 60
                for (i in 0..n) {
                    val u = i / n.toFloat()
                    val e = SessionPlanner.encoding(u.toDouble()).toFloat()
                    val x = size.width * (1 - u) // RTL time axis
                    val y = size.height * (1 - ((e - 0.45f) / 0.6f).coerceIn(0f, 1f))
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                drawPath(p, c.accent, style = Stroke(2.dp.toPx()))
                drawLine(c.separator, Offset(0f, size.height - 1), Offset(size.width, size.height - 1))
            }
            Text(stringResource(R.string.encoding_note), style = Lc.type.footnote, color = c.inkMuted)
        }

        // Best i+1 suggestion
        val ranked = remember(st.updatedAtMs, skipped, st.activeLang) { InputEngine.rank(lang, track, skipped) }
        ranked.firstOrNull()?.let { r ->
            SolidCard(Modifier.fillMaxWidth(), onClick = { vm.push(Route.Reader(r.text.id)) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.best_iplus1), style = Lc.type.footnote, color = c.ink2, modifier = Modifier.weight(1f))
                    Pill(stringResource(R.string.coverage_fmt, (r.coverage.ratio * 100).toInt()), if (r.fitness > 0.6) c.recency else c.primacy)
                }
                Text(ltr(r.text.title), style = Lc.type.title, color = c.ink)
                Text(r.text.summaryAr, style = Lc.type.subhead, color = c.ink2)
                GlassButton(stringResource(R.string.swap_topic), { vm.skippedTexts.value = skipped + r.text.id }, Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.PlanSeg(label: String, ms: Long, total: Float, color: androidx.compose.ui.graphics.Color) {
    Column(Modifier.weight(ms / total)) {
        Meter(1f, color, height = 10.dp)
        Text(label, style = Lc.type.caption, color = Lc.colors.ink2, maxLines = 1)
        Text("${ms / 60_000.0}".removeSuffix(".0") + "د", style = Lc.type.caption, color = Lc.colors.inkMuted)
    }
}
