package com.m7mdov.lingocore.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.R
import com.m7mdov.lingocore.data.CardState
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.DeContent
import com.m7mdov.lingocore.data.content.Gender
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.engine.ExType
import com.m7mdov.lingocore.engine.ExerciseFactory
import com.m7mdov.lingocore.engine.Fsrs
import com.m7mdov.lingocore.engine.InputEngine
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.Route
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.theme.Lc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val RESOURCES_EN = listOf(
    "British Council — LearnEnglish" to "https://learnenglish.britishcouncil.org",
    "BBC Learning English" to "https://www.bbc.co.uk/learningenglish",
    "Oxford 3000 / 5000" to "https://www.oxfordlearnersdictionaries.com/wordlists/oxford3000-5000",
    "Tatoeba (جمل حقيقية)" to "https://tatoeba.org",
)
private val RESOURCES_DE = listOf(
    "DW — Nicos Weg" to "https://learngerman.dw.com",
    "Goethe-Institut" to "https://www.goethe.de",
    "Easy German (YouTube)" to "https://www.youtube.com/@EasyGerman",
    "Tatoeba (جمل حقيقية)" to "https://tatoeba.org",
)

@Composable
fun MoreTab(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val c = Lc.colors
    val ctx = LocalContext.current
    val lang = if (st.activeLang == "de") Lang.DE else Lang.EN
    TabPage(stringResource(R.string.tab_more)) {
        SolidCard(Modifier.fillMaxWidth(), onClick = { vm.push(Route.Analytics) }) {
            Text(stringResource(R.string.analytics), style = Lc.type.headline, color = c.ink)
            Text(stringResource(R.string.analytics_sub), style = Lc.type.subhead, color = c.ink2)
        }
        SolidCard(Modifier.fillMaxWidth(), onClick = { vm.push(Route.Settings) }) {
            Text(stringResource(R.string.settings), style = Lc.type.headline, color = c.ink)
            Text(stringResource(R.string.settings_sub), style = Lc.type.subhead, color = c.ink2)
        }
        if (lang == Lang.DE) {
            SolidCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.gender_rules), style = Lc.type.headline, color = c.ink)
                DeContent.SUFFIX_RULES.forEach { r ->
                    val col = when (r.gender) { Gender.DER -> c.der; Gender.DAS -> c.das; else -> c.die }
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Pill(ExerciseFactory.genderLabel(r.gender), col)
                        Text("  ${r.suffix}  •  ${r.example}  (${r.reliabilityPct}%)", style = Lc.type.callout, color = c.ink)
                    }
                }
                DeContent.SEMANTIC_GROUPS.forEach { g ->
                    Text("${ExerciseFactory.genderLabel(g.gender)} — ${g.titleAr} (${g.reliabilityPct}%)", style = Lc.type.subhead, color = c.ink, modifier = Modifier.padding(top = 10.dp))
                    Text(g.examples + if (g.exceptions.isNotBlank()) "  |  استثناءات: ${g.exceptions}" else "", style = Lc.type.footnote, color = c.ink2)
                }
            }
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.resources), style = Lc.type.headline, color = c.ink)
            Text(stringResource(R.string.resources_note), style = Lc.type.footnote, color = c.inkMuted)
            (if (lang == Lang.EN) RESOURCES_EN else RESOURCES_DE).forEach { (name, url) ->
                Text(
                    "↗ $name", style = Lc.type.callout, color = c.accent,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        .padding(vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
fun AnalyticsScreen(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val c = Lc.colors
    val lang = if (st.activeLang == "de") Lang.DE else Lang.EN
    val track = st.track(st.activeLang)
    val now = remember(st.updatedAtMs) { System.currentTimeMillis() }
    GlassScreen(stringResource(R.string.analytics), onBack = { vm.pop() }) {
        val words = track.cards.values.filter { it.id.contains(":w:") }
        val reviewed = words.filter { it.state != CardState.NEW }
        val mastered = reviewed.count { it.state == CardState.REVIEW && it.stability >= 21 }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.coverage_title), style = Lc.type.headline, color = c.ink)
            val total = Content.vocab(lang).size
            Text(stringResource(R.string.coverage_line_fmt, reviewed.size, total, mastered), style = Lc.type.callout, color = c.ink)
            Meter(reviewed.size / total.toFloat(), c.recency, Modifier.padding(vertical = 8.dp))
            listOf(500, 1200, 2000, 5000).forEach { t ->
                Text(stringResource(R.string.core_target_fmt, t, (reviewed.size * 100 / t).coerceAtMost(100)), style = Lc.type.footnote, color = c.ink2)
            }
            Text(stringResource(R.string.content_honest_fmt, total), style = Lc.type.footnote, color = c.inkMuted, modifier = Modifier.padding(top = 6.dp))
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.retention_title), style = Lc.type.headline, color = c.ink)
            val rs = reviewed.filter { it.lastReviewedAtMs != null }.map { Fsrs.retrievabilityNow(it, now) }
            val avg = if (rs.isEmpty()) 0.0 else rs.average()
            Text(stringResource(R.string.retention_fmt, (avg * 100).toInt(), (st.settings.retention * 100).toInt()), style = Lc.type.callout, color = c.ink)
            val forecast = (0 until 7).map { d -> reviewed.count { it.dueAtMs in (now + d * 86_400_000L)..(now + (d + 1) * 86_400_000L - 1) } }
            Text(stringResource(R.string.forecast_7), style = Lc.type.footnote, color = c.ink2, modifier = Modifier.padding(top = 8.dp))
            Bars(forecast, c.consolidation)
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.activity_7), style = Lc.type.headline, color = c.ink)
            val today = now / 86_400_000L
            Bars((6 downTo 0).map { st.activity[today - it] ?: 0 }, c.recency)
            val weekLog = st.log.filter { it.atMs > now - 7 * 86_400_000L }
            val counts = IntArray(ExType.COUNT)
            weekLog.forEach { if (it.type in counts.indices) counts[it.type]++ }
            val h = InputEngine.entropy(counts.toList())
            Text(stringResource(R.string.variety_fmt, "%.2f".format(h)), style = Lc.type.callout, color = if (h >= 2.32) c.recency else c.primacy, modifier = Modifier.padding(top = 8.dp))
            Text(stringResource(R.string.variety_note), style = Lc.type.footnote, color = c.inkMuted)
        }
        track.placement?.let { p ->
            SolidCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.placement_result), style = Lc.type.headline, color = c.ink)
                Text("${p.displayLevel} → ${p.dropInLevel}  •  θ=${"%.2f".format(p.theta)}", style = Lc.type.callout, color = c.ink)
                GlassButton(stringResource(R.string.view_result), { vm.push(Route.PlacementResult) }, Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun Bars(values: List<Int>, color: androidx.compose.ui.graphics.Color) {
    val track = Lc.colors.separator
    val mx = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Canvas(Modifier.fillMaxWidth().height(80.dp).padding(top = 8.dp)) {
        val n = values.size
        val bw = size.width / n
        values.forEachIndexed { i, v ->
            val h = size.height * v / mx
            val x = size.width - (i + 1) * bw + bw * 0.2f // RTL: oldest on the right
            drawRoundRect(track, Offset(x, 0f), Size(bw * 0.6f, size.height), CornerRadius(6f))
            drawRoundRect(color, Offset(x, size.height - h), Size(bw * 0.6f, h), CornerRadius(6f))
        }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val c = Lc.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmReset by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val okMsg = stringResource(R.string.backup_ok)
    val badMsg = stringResource(R.string.backup_bad)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val text = vm.exportBackup()
            val ok = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null }.getOrDefault(false) }
            msg = if (ok) okMsg else badMsg
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull() }
            msg = if (text != null && vm.importBackup(text)) okMsg else badMsg
        }
    }
    val sliderColors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.separator)

    GlassScreen(stringResource(R.string.settings), onBack = { vm.pop() }) {
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.sound_mode), style = Lc.type.headline, color = c.ink)
            Segmented(listOf(R.string.sound_baroque, R.string.sound_brown, R.string.sound_silent), s.soundMode) { i -> vm.updateSettings { it.copy(soundMode = i) } }
            Text(stringResource(R.string.volume), style = Lc.type.footnote, color = c.ink2, modifier = Modifier.padding(top = 8.dp))
            Slider(s.volume, { v -> vm.updateSettings { it.copy(volume = v) } }, colors = sliderColors)
            Text(stringResource(R.string.baroque_honest), style = Lc.type.footnote, color = c.inkMuted)
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.glass_mode), style = Lc.type.headline, color = c.ink)
            Segmented(listOf(R.string.glass_auto, R.string.glass_ultra, R.string.glass_balanced, R.string.glass_lite), s.glassTier) { i -> vm.updateSettings { it.copy(glassTier = i) } }
            Text(stringResource(R.string.theme), style = Lc.type.headline, color = c.ink, modifier = Modifier.padding(top = 10.dp))
            Segmented(listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark), s.theme) { i -> vm.updateSettings { it.copy(theme = i) } }
            ToggleRow(stringResource(R.string.reduce_motion), s.reduceMotion) { b -> vm.updateSettings { it.copy(reduceMotion = b) } }
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.study_settings), style = Lc.type.headline, color = c.ink)
            Text(stringResource(R.string.retention_target_fmt, (s.retention * 100).toInt()), style = Lc.type.footnote, color = c.ink2, modifier = Modifier.padding(top = 6.dp))
            Slider(s.retention.toFloat(), { v -> vm.updateSettings { it.copy(retention = (Math.round(v * 100) / 100.0)) } }, valueRange = 0.85f..0.95f, colors = sliderColors)
            Text(stringResource(R.string.sprint_template), style = Lc.type.footnote, color = c.ink2)
            val ids = listOf("gentle_12m", "standard_18m", "deep_22m")
            Segmented(listOf(R.string.tpl_gentle, R.string.tpl_standard, R.string.tpl_deep), ids.indexOf(s.sprintTemplate).coerceAtLeast(0)) { i -> vm.updateSettings { it.copy(sprintTemplate = ids[i]) } }
            ToggleRow(stringResource(R.string.auto_resume), s.autoResume) { b -> vm.updateSettings { it.copy(autoResume = b) } }
            Text(stringResource(R.string.speech_rate_fmt, "%.2f".format(s.speechRate)), style = Lc.type.footnote, color = c.ink2, modifier = Modifier.padding(top = 6.dp))
            Slider(s.speechRate, { v -> vm.updateSettings { it.copy(speechRate = v) } }, valueRange = 0.6f..1.2f, colors = sliderColors)
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.accents), style = Lc.type.headline, color = c.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("en-US", "en-GB").forEach { a -> TapTile(a, { vm.updateSettings { it.copy(enAccent = a) } }, Modifier.weight(1f), selected = s.enAccent == a, minHeight = 44.dp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                listOf("de-DE", "de-AT").forEach { a -> TapTile(a, { vm.updateSettings { it.copy(deAccent = a) } }, Modifier.weight(1f), selected = s.deAccent == a, minHeight = 44.dp) }
            }
            Text(stringResource(R.string.tts_note), style = Lc.type.footnote, color = c.inkMuted, modifier = Modifier.padding(top = 6.dp))
        }
        SolidCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.backup), style = Lc.type.headline, color = c.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                GlassButton(stringResource(R.string.export), { exportLauncher.launch("lingocore-backup.json") }, Modifier.weight(1f))
                GlassButton(stringResource(R.string.import_), { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }, Modifier.weight(1f))
            }
            msg?.let { Text(it, style = Lc.type.footnote, color = c.recency, modifier = Modifier.padding(top = 6.dp)) }
        }
        SolidCard(Modifier.fillMaxWidth()) {
            GlassButton(stringResource(R.string.retake_placement), { vm.retakePlacement() }, Modifier.fillMaxWidth())
            GlassButton(stringResource(R.string.reset_track), { confirmReset = true }, Modifier.fillMaxWidth().padding(top = 8.dp), tint = c.error)
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            confirmButton = { TextButton({ vm.resetTrack(); confirmReset = false }) { Text(stringResource(R.string.confirm), color = c.error) } },
            dismissButton = { TextButton({ confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.reset_track)) },
            text = { Text(stringResource(R.string.reset_warning)) },
        )
    }
}

@Composable
private fun Segmented(labels: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, l -> TapTile(stringResource(l), { onSelect(i) }, Modifier.weight(1f), selected = selected == i, ltrText = false, minHeight = 44.dp) }
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val c = Lc.colors
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Lc.type.callout, color = c.ink, modifier = Modifier.weight(1f))
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedTrackColor = c.accent))
    }
}
