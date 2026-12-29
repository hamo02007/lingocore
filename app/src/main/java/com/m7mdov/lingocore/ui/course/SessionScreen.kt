package com.m7mdov.lingocore.ui.course

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.course.AskStep
import com.m7mdov.lingocore.course.Course
import com.m7mdov.lingocore.course.CourseViewModel
import com.m7mdov.lingocore.course.IntroStep
import com.m7mdov.lingocore.course.Mode
import com.m7mdov.lingocore.course.QType
import com.m7mdov.lingocore.course.Question
import com.m7mdov.lingocore.course.Session
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.glass
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.screens.IconCircle
import com.m7mdov.lingocore.ui.screens.Meter
import com.m7mdov.lingocore.ui.screens.Pill
import com.m7mdov.lingocore.ui.theme.Lc

/** Lesson / targeted review / chapter test player. */
@Composable
fun SessionScreen(vm: AppViewModel, cvm: CourseViewModel) {
    val s by cvm.session.collectAsStateWithLifecycle()
    val preparing by cvm.preparing.collectAsStateWithLifecycle()
    val error by cvm.error.collectAsStateWithLifecycle()
    val c = Lc.colors
    val session = s
    val close: () -> Unit = { cvm.closeSession(); cvm.clearError(); vm.pop() }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Spacer(Modifier.height(84.dp))
            when {
                error != null -> SolidCard(Modifier.fillMaxWidth()) {
                    Text("لازم تحمّل حزمة الترجمة مرة واحدة", style = Lc.type.title, color = c.ink)
                    Text("الترجمة بتشتغل على الجهاز من غير نت، بس أول مرة محتاجة اتصال لتحميل الحزمة (حوالي 30 ميجا لكل لغة). اتصل بالنت وارجع جرّب.", style = Lc.type.subhead, color = c.ink2)
                    GlassButton("رجوع", { close() }, Modifier.fillMaxWidth().padding(top = 8.dp), prominent = true)
                }
                session == null -> SolidCard(Modifier.fillMaxWidth()) {
                    Text("بنجهّز الدرس…", style = Lc.type.title, color = c.ink)
                    Text(if (preparing != null) "ترجمة الكلمات: ${preparing}٪" else "لحظة واحدة", style = Lc.type.subhead, color = c.ink2)
                    Meter((preparing ?: 0) / 100f, c.accent, Modifier.padding(top = 8.dp))
                }
                session.done -> DoneView(vm, cvm, session, close)
                else -> {
                    val step = session.steps[session.index]
                    val lang = if (session.lang == "de") Lang.DE else Lang.EN
                    when (step) {
                        is IntroStep -> IntroView(vm, step, lang) { cvm.next() }
                        is AskStep -> AskView(vm, cvm, step.q, session, lang)
                    }
                }
            }
            Spacer(Modifier.height(120.dp))
        }
        // floating top bar: close + progress
        Column(Modifier.fillMaxWidth()) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(horizontal = 6.dp).height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconCircle(Icons.Filled.Close, "إغلاق", { close() })
                val title = when (session?.mode) { Mode.TEST -> "اختبار الفصل ${(session?.chapter ?: 0) + 1}"; Mode.REMEDIAL -> "مراجعة الأخطاء"; else -> "الدرس ${(session?.lesson ?: 0) + 1}" }
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(title, style = Lc.type.footnote, color = c.ink2)
                    if (session != null) Meter(session.index / session.steps.size.toFloat().coerceAtLeast(1f), if (session.mode == Mode.TEST) c.primacy else c.recency, height = 8.dp)
                }
            }
        }
    }
}

@Composable
private fun IntroView(vm: AppViewModel, step: IntroStep, lang: Lang, onNext: () -> Unit) {
    val c = Lc.colors
    LaunchedEffect(step.word.idx) { vm.speak(step.word.display, l = lang) }
    SolidCard(Modifier.fillMaxWidth()) {
        Pill("كلمة جديدة", c.primacy)
        Text(
            ltr(step.word.display),
            style = Lc.type.largeTitle.copy(textDirection = TextDirection.Ltr),
            color = genderColor(step.word.gender), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
        )
        Text(step.meaning, style = Lc.type.title, color = c.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp)) {
            IconCircle(Icons.Filled.PlayArrow, "تشغيل", { vm.speak(step.word.display, l = lang) }, tint = c.accent)
            TapTile("0.75x", { vm.speak(step.word.display, 0.75f, lang) }, minHeight = 44.dp)
        }
    }
    GlassButton("فهمت، كمّل", onNext, Modifier.fillMaxWidth(), prominent = true)
}

@Composable
fun genderColor(g: Char) = when (g) { 'm' -> Lc.colors.der; 'f' -> Lc.colors.die; 'n' -> Lc.colors.das; 'p' -> Lc.colors.plural; else -> Lc.colors.ink }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskView(vm: AppViewModel, cvm: CourseViewModel, q: Question, s: Session, lang: Lang) {
    val c = Lc.colors
    val key = "${s.index}:${q.spec.sig}"
    var sel by remember(key) { mutableIntStateOf(-1) }
    var checked by remember(key) { mutableStateOf(false) }
    var ok by remember(key) { mutableStateOf(false) }
    val built = remember(key) { mutableStateListOf<Int>() }
    val isTest = s.mode == Mode.TEST
    val speak = q.speak

    LaunchedEffect(key) { if (speak != null && (q.hideText || q.spec.type == QType.MEANING)) vm.speak(speak, l = lang) }

    val instruction = when (q.spec.type) {
        QType.MEANING -> "اختار المعنى الصح"
        QType.REVERSE -> "إزاي تقولها؟"
        QType.LISTEN -> "اسمع واختار الكلمة"
        QType.LISTEN_MEANING -> "اسمع واختار المعنى"
        QType.GENDER -> "اختار أداة التعريف"
        else -> "اكتب الكلمة بالحروف"
    }
    SolidCard(Modifier.fillMaxWidth()) {
        Text(instruction, style = Lc.type.subhead, color = c.ink2)
        if (q.prompt.isNotBlank()) {
            if (q.promptLtr) {
                TapWords(q.prompt, lang, Lc.type.target, Modifier.fillMaxWidth().padding(vertical = 12.dp), center = true, enabled = !isTest)
            } else {
                Text(q.prompt, style = Lc.type.target, color = c.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
            }
        }
        if (speak != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                IconCircle(Icons.Filled.PlayArrow, "تشغيل", { vm.speak(speak, l = lang) }, tint = c.accent)
                TapTile("0.75x", { vm.speak(speak, 0.75f, lang) }, minHeight = 44.dp)
            }
        }
    }

    if (q.spec.type == QType.SPELL) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp).background(c.card.copy(alpha = 0.6f), RoundedCornerShape(18.dp)).padding(10.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(built.joinToString("") { q.letters[it] }.ifEmpty { " " }, style = Lc.type.target.copy(textDirection = TextDirection.Ltr), color = c.ink)
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                q.letters.forEachIndexed { i, l ->
                    TapTile(l, { if (!checked && i !in built) built.add(i) }, state = if (i in built) 3 else 0, minHeight = 48.dp,
                        modifier = Modifier.graphicsLayer { alpha = if (i in built) 0.3f else 1f })
                }
            }
        }
        if (!checked) TapTile("⌫ امسح آخر حرف", { if (built.isNotEmpty()) built.removeAt(built.size - 1) }, ltrText = false, minHeight = 44.dp)
    } else if (q.spec.type == QType.GENDER) {
        val cols = listOf(c.der, c.die, c.das)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            q.options.forEachIndexed { i, o ->
                val st = if (!checked || isTest) 0 else if (i == q.correct) 1 else if (i == sel) 2 else 3
                TapTile(o, { if (!checked) sel = i }, Modifier.weight(1f), selected = sel == i, state = st, accent = cols[i], minHeight = 72.dp)
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            q.options.forEachIndexed { i, o ->
                val st = if (!checked || isTest) 0 else if (i == q.correct) 1 else if (i == sel) 2 else 3
                TapTile(o, { if (!checked) sel = i }, Modifier.fillMaxWidth(), selected = sel == i, state = st, ltrText = q.optionsLtr)
            }
        }
    }

    val ready = if (q.spec.type == QType.SPELL) built.isNotEmpty() else sel >= 0
    if (!checked) {
        GlassButton(if (isTest) "التالي" else "تحقق", {
            ok = if (q.spec.type == QType.SPELL) built.joinToString("") { q.letters[it] }.equals(q.answer, ignoreCase = true) else sel == q.correct
            checked = true
            cvm.answer(ok)
            if (isTest) cvm.next()
        }, Modifier.fillMaxWidth(), prominent = true, enabled = ready)
    } else if (!isTest) {
        AnimatedVisibility(true, enter = slideInVertically { it / 2 } + fadeIn()) {
            Column(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(28.dp), tint = if (ok) c.successBg else c.errorBg).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(if (ok) "ممتاز!" else "قربت! الصح:", style = Lc.type.title, color = if (ok) c.success else c.error)
                Text(ltr(q.answer) + if (q.answer != q.meaning) "  =  ${q.meaning}" else "", style = Lc.type.body, color = c.ink)
                if (!ok) Text("هترجعلك تاني في آخر الدرس بشكل مختلف.", style = Lc.type.footnote, color = c.ink2)
                GlassButton("متابعة", { cvm.next() }, Modifier.fillMaxWidth(), prominent = true, tint = if (ok) c.success else c.error)
            }
        }
    }
}

@Composable
private fun DoneView(vm: AppViewModel, cvm: CourseViewModel, s: Session, close: () -> Unit) {
    val c = Lc.colors
    val o = s.outcome
    SolidCard(Modifier.fillMaxWidth()) {
        when (s.mode) {
            Mode.LESSON -> {
                Text("خلّصت الدرس ${s.lesson + 1} 🎉", style = Lc.type.title, color = c.recency)
                Text("إجابات صح: ${s.correct} من ${s.asked}", style = Lc.type.callout, color = c.ink)
                val last = s.lesson + 1 >= Course.lessonCount(s.chapter)
                Text(if (last) "خلصت كل دروس الفصل. اختبار الفصل اتفتح!" else "الدرس اللي بعده اتفتح.", style = Lc.type.subhead, color = c.ink2)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                    GlassButton("رجوع للفصل", close, Modifier.weight(1f))
                    if (last) GlassButton("ادخل الاختبار", { cvm.closeSession(); cvm.startTest(s.lang, s.chapter) }, Modifier.weight(1f), prominent = true)
                    else GlassButton("الدرس التالي", { cvm.closeSession(); cvm.startLesson(s.lang, s.chapter, s.lesson + 1) }, Modifier.weight(1f), prominent = true)
                }
            }
            Mode.REMEDIAL -> {
                Text("خلّصت مراجعة أخطاءك 💪", style = Lc.type.title, color = c.recency)
                Text("دلوقتي تقدر تدخل اختبار جديد بأسئلة ما شفتهاش قبل كده.", style = Lc.type.subhead, color = c.ink2)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                    GlassButton("رجوع", close, Modifier.weight(1f))
                    GlassButton("ادخل الاختبار", { cvm.closeSession(); cvm.startTest(s.lang, s.chapter) }, Modifier.weight(1f), prominent = true)
                }
            }
            else -> if (o != null) {
                Text("${o.score}٪", style = Lc.type.largeTitle, color = if (o.passed) c.recency else c.error)
                Text(
                    if (o.passed) "نجحت! الفصل ${s.chapter + 2} اتفتح 🎉" else "محتاج ${Course.PASS_SCORE}٪ على الأقل. هنراجع أخطاءك الأول.",
                    style = Lc.type.headline, color = c.ink,
                )
                if (o.previous >= 0) {
                    Text(
                        if (o.improved) "اتحسنت من ${o.previous}٪ 👏" else "ما اتحسنتش عن المرة اللي فاتت (${o.previous}٪)، فالمراجعة المرة دي هتبقى أطول وفيها أخطاء المحاولتين.",
                        style = Lc.type.subhead, color = c.ink2,
                    )
                }
                if (o.mistakes.isNotEmpty()) {
                    Text("أخطاءك:", style = Lc.type.headline, color = c.ink, modifier = Modifier.padding(top = 8.dp))
                    o.mistakes.take(30).forEach { (w, m) -> Text("• ${ltr(w)} = $m", style = Lc.type.callout, color = c.ink2) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                    GlassButton("رجوع", close, Modifier.weight(1f))
                    if (!o.passed) GlassButton("ابدأ المراجعة", { cvm.closeSession(); cvm.startRemedial(s.lang, s.chapter) }, Modifier.weight(1f), prominent = true)
                    else if (s.chapter + 1 < Course.CHAPTERS) GlassButton("أول درس في الفصل الجاي", { cvm.closeSession(); cvm.startLesson(s.lang, s.chapter + 1, 0) }, Modifier.weight(1f), prominent = true)
                }
            }
        }
    }
}
