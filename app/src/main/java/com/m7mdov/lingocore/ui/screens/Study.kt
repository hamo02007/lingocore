package com.m7mdov.lingocore.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.m7mdov.lingocore.R
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.engine.BuildEx
import com.m7mdov.lingocore.engine.ChoiceEx
import com.m7mdov.lingocore.engine.ExType
import com.m7mdov.lingocore.engine.Exercise
import com.m7mdov.lingocore.engine.PairsEx
import com.m7mdov.lingocore.engine.SessionPlanner
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.course.TapWords
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.LocalGlass
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.glass
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.theme.Lc
import kotlinx.coroutines.delay

private val PUNCT = Regex("[.,!?;:«»\"]")
fun normalizeAnswer(s: String) = PUNCT.replace(s, "").lowercase().split(' ').filter { it.isNotBlank() }.joinToString(" ")

@Composable
fun StudyScreen(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val elapsed by vm.sprintElapsed.collectAsStateWithLifecycle()
    val sp = st.sprint
    val c = Lc.colors
    val lifecycle = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        lifecycle.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { delay(1000); vm.tick(1000) }
        }
    }
    if (sp == null) {
        LaunchedEffect(Unit) { vm.pop() }
        return
    }
    val lang = if (sp.lang == "de") Lang.DE else Lang.EN
    val tpl = SessionPlanner.template(sp.template)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Spacer(Modifier.height(80.dp))
            if (sp.onBreak) {
                BreakView(vm, sp.correct, sp.answered, tpl.breakMs - sp.breakElapsedMs)
            } else {
                var primed by remember { mutableStateOf(sp.index > 0 || elapsed > 10_000) }
                if (!primed) {
                    LaunchedEffect(Unit) { delay(10_000); primed = true }
                    SolidCard(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.priming_title), style = Lc.type.headline, color = c.ink)
                        Text("«${st.why.ifBlank { stringResource(R.string.default_why) }}»", style = Lc.type.body, color = c.ink, modifier = Modifier.padding(vertical = 8.dp))
                        Text(stringResource(R.string.priming_goal_fmt, sp.steps.size), style = Lc.type.subhead, color = c.ink2)
                        GlassButton(stringResource(R.string.skip_now), { primed = true }, Modifier.padding(top = 8.dp))
                    }
                } else {
                    val ex = remember(sp.index, sp.steps) { vm.exerciseAt(sp.index) }
                    if (ex == null) {
                        LaunchedEffect(sp.index) { vm.nextStep() }
                    } else {
                        ExerciseHost(vm, ex, sp.index, lang, sp.draftTiles)
                    }
                }
            }
            Spacer(Modifier.height(140.dp))
        }
        StudyTopBar(vm, elapsed, tpl.primacyMs, tpl.consolidationMs, tpl.recencyMs, sp.index, sp.steps.size, st.settings.soundMode)
    }
}

@Composable
private fun StudyTopBar(vm: AppViewModel, elapsed: Long, p: Long, cn: Long, r: Long, index: Int, total: Int, sound: Int) {
    val c = Lc.colors
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(horizontal = 6.dp).height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircle(Icons.Filled.Close, stringResource(R.string.pause_close), { vm.flushNow(); vm.pop() })
            // Glass progress tube in 3 time segments: Primacy | Consolidation | Recency
            val total3 = (p + cn + r).toFloat()
            Canvas(Modifier.weight(1f).height(10.dp).padding(horizontal = 6.dp)) {
                val w = size.width
                val segs = listOf(p to c.primacy, cn to c.consolidation, r to c.recency)
                var x = w
                var acc = 0L
                for ((len, col) in segs) {
                    val sw = w * len / total3
                    val fill = ((elapsed - acc).coerceIn(0L, len)).toFloat() / len
                    drawRoundRect(col.copy(alpha = 0.22f), Offset(x - sw + 2, 0f), Size(sw - 4, size.height), CornerRadius(size.height / 2))
                    drawRoundRect(col, Offset(x - sw * fill + 2, 0f), Size((sw * fill - 4).coerceAtLeast(0f), size.height), CornerRadius(size.height / 2))
                    x -= sw; acc += len
                }
            }
            Text(ltr(mmss(elapsed)), style = Lc.type.footnote.copy(textDirection = TextDirection.Ltr), color = c.ink2)
            TapTile(if (sound == 0) "♪" else if (sound == 1) "≋" else "—", { vm.updateSettings { it.copy(soundMode = (it.soundMode + 1) % 3) } }, Modifier.padding(start = 6.dp), minHeight = 44.dp)
        }
        Text(
            stringResource(R.string.step_of_fmt, (index + 1).coerceAtMost(total), total),
            style = Lc.type.caption, color = c.inkMuted, modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

@Composable
private fun ExerciseHost(vm: AppViewModel, ex: Exercise, index: Int, lang: Lang, draft: List<Int>) {
    var answered by remember(index) { mutableStateOf(false) }
    var correct by remember(index) { mutableStateOf(false) }
    var correctText by remember(index) { mutableStateOf("") }
    val shownAt = remember(index) { mutableLongStateOf(System.currentTimeMillis()) }

    fun submit(ok: Boolean, right: String) {
        if (answered) return
        answered = true; correct = ok; correctText = right
        vm.answer(ex, ok, System.currentTimeMillis() - shownAt.longValue, retried = false)
    }

    Box(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (ex) {
                is ChoiceEx -> ChoiceView(vm, ex, index, lang, answered) { ok, right -> submit(ok, right) }
                is BuildEx -> BuildView(vm, ex, index, lang, answered, draft) { ok, right -> submit(ok, right) }
                is PairsEx -> PairsView(ex, index) { ok -> submit(ok, "") }
            }
            AnimatedVisibility(answered, enter = slideInVertically { it / 2 } + fadeIn(), exit = slideOutVertically { it / 2 } + fadeOut()) {
                FeedbackSheet(correct, correctText, ex.explainAr, lang) {
                    vm.nextStep()
                }
            }
        }
    }
}

@Composable
private fun FeedbackSheet(correct: Boolean, right: String, explain: String, lang: Lang, onNext: () -> Unit) {
    val c = Lc.colors
    val tint = if (correct) c.success else c.error
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(28.dp), tint = if (correct) c.successBg else c.errorBg).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(if (correct) R.string.fb_correct else R.string.fb_wrong), style = Lc.type.title, color = tint)
        if (!correct && right.isNotBlank()) TapWords(right, lang, Lc.type.body)
        if (explain.isNotBlank()) Text(explain, style = Lc.type.subhead, color = c.ink2)
        GlassButton(stringResource(R.string.continue_), onNext, Modifier.fillMaxWidth(), prominent = true, tint = tint)
    }
}

@Composable
private fun ChoiceView(vm: AppViewModel, ex: ChoiceEx, index: Int, lang: Lang, answered: Boolean, onAnswer: (Boolean, String) -> Unit) {
    val c = Lc.colors
    var sel by remember(index) { mutableIntStateOf(-1) }
    LaunchedEffect(index) {
        if (ex.speak != null && (ex.hideText || ex.type == ExType.SMART_MCQ_4 || ex.type == ExType.ARTIKEL_TRIPLE_TAP)) vm.speak(ex.speak, l = lang)
    }
    SolidCard(Modifier.fillMaxWidth()) {
        Text(ex.promptAr, style = Lc.type.subhead, color = c.ink2)
        if (ex.display.isNotBlank()) {
            if (ex.displayLtr) {
                // Duolingo-style: tap any word to see its meaning
                TapWords(ex.display, lang, Lc.type.target, Modifier.fillMaxWidth().padding(vertical = 10.dp), center = true)
            } else {
                Text(
                    ex.display,
                    style = Lc.type.target.copy(textDirection = TextDirection.Rtl),
                    color = c.ink, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), textAlign = TextAlign.Center,
                )
            }
        }
        val speak = ex.speak
        if (speak != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                IconCircle(Icons.Filled.PlayArrow, stringResource(R.string.play), { vm.speak(speak, l = lang) }, tint = c.accent)
                TapTile("0.75x", { vm.speak(speak, 0.75f, lang) }, minHeight = 44.dp)
            }
        }
    }
    if (ex.type == ExType.ARTIKEL_TRIPLE_TAP) {
        val cols = listOf(c.der, c.die, c.das)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ex.options.forEachIndexed { i, o ->
                val state = if (!answered) 0 else if (i == ex.correct) 1 else if (i == sel) 2 else 3
                TapTile(o, { if (!answered) { sel = i; onAnswer(i == ex.correct, ex.options[ex.correct]) } }, Modifier.weight(1f), state = state, accent = cols[i], minHeight = 72.dp)
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (ex.type == ExType.BINARY_EAR_DUEL) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ex.options.forEachIndexed { i, o ->
                    val state = if (!answered) 0 else if (i == ex.correct) 1 else if (i == sel) 2 else 3
                    TapTile(o, { if (!answered) { sel = i; onAnswer(i == ex.correct, ex.options[ex.correct]) } }, Modifier.weight(1f), state = state, minHeight = 88.dp)
                }
            }
        } else {
            ex.options.forEachIndexed { i, o ->
                val state = if (!answered) 0 else if (i == ex.correct) 1 else if (i == sel) 2 else 3
                TapTile(o, { if (!answered) sel = i }, Modifier.fillMaxWidth(), selected = sel == i && !answered, state = state, ltrText = ex.optionsLtr)
            }
            if (!answered) {
                GlassButton(stringResource(R.string.check), {
                    if (sel >= 0) {
                        onAnswer(sel == ex.correct, ex.options[ex.correct])
                        if (ex.type == ExType.CLOZE_CHIP_FILL && ex.speak != null) vm.speak(ex.speak, l = lang)
                    }
                }, Modifier.fillMaxWidth(), prominent = true, enabled = sel >= 0)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildView(vm: AppViewModel, ex: BuildEx, index: Int, lang: Lang, answered: Boolean, draft: List<Int>, onAnswer: (Boolean, String) -> Unit) {
    val c = Lc.colors
    val picked = remember(index) {
        mutableStateListOf<Int>().apply { if (draft.all { it in ex.bank.indices } && draft.distinct().size == draft.size) addAll(draft) }
    }
    SolidCard(Modifier.fillMaxWidth()) {
        Text(stringResource(if (ex.type == ExType.SLOT_SWAP_ORDER) R.string.order_parts else R.string.build_sentence), style = Lc.type.footnote, color = c.ink2)
        Text(ex.promptAr, style = Lc.type.headline, color = c.ink, modifier = Modifier.padding(top = 4.dp))
    }
    if (ex.slotLabels.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ex.slotLabels.forEach { Pill(it, c.consolidation, Modifier.weight(1f)) }
        }
    }
    // Answer tray with ghost slots (LTR order for the target language)
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        FlowRow(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp)
                .background(c.card.copy(alpha = 0.6f), RoundedCornerShape(18.dp)).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            picked.forEachIndexed { pos, bi ->
                TapTile(ex.bank[bi], { if (!answered) { picked.removeAt(pos); vm.saveDraft(picked.toList()) } }, minHeight = 44.dp)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ex.bank.forEachIndexed { i, t ->
                TapTile(t, { if (!answered && i !in picked) { picked.add(i); vm.saveDraft(picked.toList()) } }, state = if (i in picked) 3 else 0, minHeight = 44.dp,
                    modifier = Modifier.graphicsLayer { alpha = if (i in picked) 0.35f else 1f })
            }
        }
    }
    if (!answered) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(stringResource(R.string.listen), { vm.speak(ex.speak, l = lang) })
            GlassButton(stringResource(R.string.check), {
                val built = picked.joinToString(" ") { ex.bank[it] }
                val ok = normalizeAnswer(built) == normalizeAnswer(ex.answer.joinToString(" "))
                onAnswer(ok, ex.answer.joinToString(" "))
                vm.speak(ex.speak, l = lang)
            }, Modifier.weight(1f), prominent = true, enabled = picked.isNotEmpty())
        }
    }
}

@Composable
private fun PairsView(ex: PairsEx, index: Int, onDone: (Boolean) -> Unit) {
    val c = Lc.colors
    var left by remember(index) { mutableIntStateOf(-1) }
    val matched = remember(index) { mutableStateListOf<Int>() }
    var mistakes by remember(index) { mutableIntStateOf(0) }
    var flash by remember(index) { mutableIntStateOf(-1) }
    LaunchedEffect(flash) { if (flash >= 0) { delay(450); flash = -1 } }
    Text(stringResource(R.string.pairs_title), style = Lc.type.headline, color = c.ink)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ex.left.forEachIndexed { i, t ->
                val done = i in matched
                FadeTile(t, { if (!done) left = i }, Modifier.fillMaxWidth(), selected = left == i, state = if (done) 3 else 0, faded = done)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ex.right.forEachIndexed { j, t ->
                val done = ex.match.withIndex().any { (li, rj) -> rj == j && li in matched }
                FadeTile(t, {
                    if (!done && left >= 0) {
                        if (ex.match[left] == j) {
                            matched.add(left); left = -1
                            if (matched.size == ex.left.size) onDone(mistakes <= 1)
                        } else { mistakes++; flash = j }
                    }
                }, Modifier.fillMaxWidth(), state = if (done) 3 else if (flash == j) 2 else 0, ltrText = false, faded = done)
            }
        }
    }
}

/** Tile that fades once matched. */
@Composable
private fun FadeTile(text: String, onClick: () -> Unit, modifier: Modifier, selected: Boolean = false, state: Int = 0, ltrText: Boolean = true, faded: Boolean) {
    TapTile(text, onClick, modifier.graphicsLayer { alpha = if (faded) 0.3f else 1f }, selected = selected, state = state, ltrText = ltrText)
}

@Composable
private fun BreakView(vm: AppViewModel, correct: Int, answered: Int, remainingMs: Long) {
    val c = Lc.colors
    val reduce = LocalGlass.current.reduceMotion
    SolidCard(Modifier.fillMaxWidth(), tint = if (c.dark) Color(0xFF1B1E3F) else Color(0xFFE6E9FF)) {
        Text(stringResource(R.string.break_title), style = Lc.type.title, color = c.ink)
        Text(stringResource(R.string.break_sub), style = Lc.type.subhead, color = c.ink2)
        val scale = if (reduce) 1f else {
            val t = rememberInfiniteTransition(label = "breath")
            val s by t.animateFloat(0.7f, 1f, infiniteRepeatable(tween(4000), RepeatMode.Reverse), label = "s")
            s
        }
        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(160.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                    .background(c.consolidation.copy(alpha = 0.25f), RoundedCornerShape(50)),
            )
            Text(ltr(mmss(remainingMs)), style = Lc.type.title, color = c.ink)
        }
        Text(stringResource(R.string.sprint_score_fmt, correct, answered), style = Lc.type.callout, color = c.ink)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
            GlassButton(stringResource(R.string.finish_session), { vm.finishSprint() }, Modifier.weight(1f))
            GlassButton(stringResource(R.string.new_sprint), { vm.finishSprint(); vm.startOrResumeSprint() }, Modifier.weight(1f), prominent = true)
        }
    }
}
