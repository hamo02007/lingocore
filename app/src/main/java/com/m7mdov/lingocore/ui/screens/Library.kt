package com.m7mdov.lingocore.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.R
import com.m7mdov.lingocore.data.content.Content
import com.m7mdov.lingocore.data.content.Gender
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.data.content.VocabEntry
import com.m7mdov.lingocore.engine.ExerciseFactory
import com.m7mdov.lingocore.engine.InputEngine
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.Route
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.glass
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.theme.Lc
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryTab(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val skipped by vm.skippedTexts.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val c = Lc.colors
    val lang = if (st.activeLang == "de") Lang.DE else Lang.EN
    val track = st.track(st.activeLang)
    val ranked = remember(st.updatedAtMs, skipped, st.activeLang) { InputEngine.rank(lang, track, skipped) }

    TabPage(stringResource(R.string.tab_library)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.filter_all, R.string.filter_ideal, R.string.filter_mined).forEachIndexed { i, r ->
                TapTile(stringResource(r), { filter = i }, selected = filter == i, ltrText = false, minHeight = 44.dp)
            }
        }
        if (filter == 2) {
            if (track.mined.isEmpty()) Text(stringResource(R.string.no_mined), style = Lc.type.subhead, color = c.ink2)
            track.mined.asReversed().forEach { m ->
                SolidCard(Modifier.fillMaxWidth()) {
                    Text(ltr(m.sentence), style = Lc.type.body.copy(textDirection = TextDirection.Ltr), color = c.ink, modifier = Modifier.fillMaxWidth())
                    Text("${m.focusWord} = ${m.meaningAr}", style = Lc.type.footnote, color = c.gold)
                }
            }
            return@TabPage
        }
        ranked.filter { filter == 0 || (it.fitness > 0.5 && !it.tooHard) }.forEach { r ->
            SolidCard(Modifier.fillMaxWidth(), onClick = { vm.push(Route.Reader(r.text.id)) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(r.text.level, c.consolidation)
                    Text(ltr(r.text.title), style = Lc.type.headline, color = c.ink, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                }
                Text(r.text.summaryAr, style = Lc.type.subhead, color = c.ink2, modifier = Modifier.padding(vertical = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(stringResource(R.string.coverage_fmt, (r.coverage.ratio * 100).toInt()), if (r.tooHard) c.error else if (r.fitness > 0.6) c.recency else c.primacy)
                    Pill(stringResource(R.string.onet_fmt, r.oneT), c.gold)
                    if (r.tooHard) Pill(stringResource(R.string.too_hard), c.error)
                }
                if (r.text.id !in skipped) {
                    Text(
                        stringResource(R.string.boring_swap), style = Lc.type.footnote, color = c.accent,
                        modifier = Modifier.padding(top = 8.dp).clickable { vm.skippedTexts.value = skipped + r.text.id },
                    )
                }
            }
        }
    }
}

private val COMPOUND_PARTS = listOf("karte", "aufgabe", "versicherung", "kranken", "haus", "zeit", "plan", "stadt", "buch", "tag", "arbeit", "wohnung", "zimmer")

/** Splits a German compound and tells which part carries the gender. */
private fun splitCompound(word: String): List<String>? {
    if (word.length < 12) return null
    val lower = word.lowercase()
    val parts = ArrayList<String>()
    var rest = lower
    while (rest.isNotEmpty()) {
        val p = COMPOUND_PARTS.filter { rest.startsWith(it) }.maxByOrNull { it.length }
        if (p == null) { parts += rest; break }
        parts += p
        rest = rest.removePrefix(p).removePrefix("s")
    }
    return if (parts.size >= 2) parts.map { it.replaceFirstChar { ch -> ch.uppercase() } } else null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderScreen(vm: AppViewModel, textId: String) {
    val st by vm.state.collectAsStateWithLifecycle()
    val c = Lc.colors
    val lang = if (textId.startsWith("de:")) Lang.DE else Lang.EN
    val text = remember(textId) { Content.texts(lang).firstOrNull { it.id == textId } }
    val track = st.track(lang.code)
    val known = remember(st.updatedAtMs, lang) { InputEngine.knownSet(lang, track) }
    var tapped by remember { mutableStateOf<Pair<String, String>?>(null) } // (word, sentence)
    var showSummary by rememberSaveable { mutableStateOf(false) }
    if (text == null) { GlassScreen("", { vm.pop() }) {}; return }
    val oneT = remember(known) { InputEngine.oneT(lang, text.body, known).map { it.first }.toSet() }
    val cov = remember(known) { InputEngine.coverage(lang, text.body, known) }

    Box(Modifier.fillMaxSize()) {
        GlassScreen(text.title, onBack = { vm.pop() }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill(text.level, c.consolidation)
                Pill(stringResource(R.string.coverage_fmt, (cov.ratio * 100).toInt()), c.recency)
                Pill(stringResource(R.string.onet_fmt, oneT.size), c.gold)
            }
            Text(stringResource(R.string.reader_hint), style = Lc.type.footnote, color = c.inkMuted)
            InputEngine.sentences(text.body).forEach { s ->
                val is1T = s in oneT
                SolidCard(
                    Modifier.fillMaxWidth().then(if (is1T) Modifier.border(2.dp, c.gold.copy(alpha = 0.7f), RoundedCornerShape(22.dp)) else Modifier),
                ) {
                    if (is1T) Pill("1T", c.gold)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            s.split(' ').filter { it.isNotBlank() }.forEach { tok ->
                                val clean = tok.trim(',', '.', '!', '?', ';', ':', '«', '»', '"')
                                val unknown = clean.isNotEmpty() && !InputEngine.isKnown(lang, clean, known)
                                Text(
                                    tok,
                                    style = Lc.type.body.copy(textDirection = TextDirection.Ltr),
                                    color = if (unknown) c.accent else c.ink,
                                    modifier = Modifier.clickable { tapped = clean to s }.padding(vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(stringResource(R.string.listen), style = Lc.type.footnote, color = c.accent, modifier = Modifier.padding(top = 6.dp).clickable { vm.speak(s, l = lang) })
                }
            }
            GlassButton(stringResource(if (showSummary) R.string.hide_summary else R.string.show_summary), { showSummary = !showSummary })
            if (showSummary) Text(text.summaryAr, style = Lc.type.callout, color = c.ink2)
            Text(stringResource(R.string.source_note), style = Lc.type.caption, color = c.inkMuted)
            androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 220.dp))
        }
        val t = tapped
        AnimatedVisibility(t != null, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            if (t != null) WordSheet(vm, lang, textId, t.first, t.second) { tapped = null }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordSheet(vm: AppViewModel, lang: Lang, textId: String, word: String, sentence: String, onClose: () -> Unit) {
    val c = Lc.colors
    val entry: VocabEntry? = remember(word) { Content.lookup(lang, word) }
    var guessed by remember(word) { mutableIntStateOf(-1) }
    val choices = remember(word) {
        entry?.let { e ->
            val others = Content.vocab(lang).filter { it.id != e.id }.shuffled(Random(word.hashCode())).take(2).map { it.ar }
            (others + e.ar).shuffled(Random(word.hashCode() + 1))
        }
    }
    Column(
        Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp).fillMaxWidth().glass(RoundedCornerShape(30.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ltr(entry?.display ?: word), style = Lc.type.title, color = c.ink, modifier = Modifier.weight(1f))
            TapTile("✕", onClose, minHeight = 44.dp)
        }
        if (entry != null && choices != null) {
            if (guessed < 0) {
                Text(stringResource(R.string.guess_from_context), style = Lc.type.subhead, color = c.ink2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEachIndexed { i, ch -> TapTile(ch, { guessed = i }, ltrText = false, minHeight = 44.dp) }
                }
            } else {
                val ok = choices[guessed] == entry.ar
                Text((if (ok) "✓ " else "✗ ") + entry.ar, style = Lc.type.headline, color = if (ok) c.success else c.error)
                Text(ltr(entry.example), style = Lc.type.subhead.copy(textDirection = TextDirection.Ltr), color = c.ink2)
                if (lang == Lang.DE && entry.gender != Gender.NONE) {
                    Text(ExerciseFactory.genderLabel(entry.gender), style = Lc.type.callout, color = when (entry.gender) { Gender.DER -> c.der; Gender.DAS -> c.das; Gender.PLURAL -> c.plural; else -> c.die })
                }
            }
        } else {
            Text(stringResource(R.string.not_in_dictionary), style = Lc.type.subhead, color = c.ink2)
        }
        if (lang == Lang.DE) {
            splitCompound(word)?.let { parts ->
                Text(stringResource(R.string.compound_split_fmt, parts.joinToString(" + "), parts.last()), style = Lc.type.footnote, color = c.consolidation)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(stringResource(R.string.listen), { vm.speak(word, l = lang) })
            GlassButton(stringResource(R.string.mine_sentence), {
                vm.mineSentence(textId, sentence, word, entry?.ar ?: "?")
                onClose()
            }, Modifier.weight(1f), prominent = true)
        }
    }
}
