package com.m7mdov.lingocore.ui.course

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.course.Course
import com.m7mdov.lingocore.course.CourseViewModel
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.ChapterRoute
import com.m7mdov.lingocore.ui.SessionRoute
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.glass.pressScale
import com.m7mdov.lingocore.ui.screens.GlassScreen
import com.m7mdov.lingocore.ui.screens.Meter
import com.m7mdov.lingocore.ui.screens.Pill
import com.m7mdov.lingocore.ui.screens.TabPage
import com.m7mdov.lingocore.ui.theme.Lc

@Composable
fun ModelBanner(cvm: CourseViewModel, code: String) {
    val model by cvm.translator.model.collectAsStateWithLifecycle()
    val st = model[cvm.langOf(code)] ?: 0
    if (st == 2) return
    val c = Lc.colors
    SolidCard(Modifier.fillMaxWidth(), tint = c.primacy.copy(alpha = 0.12f)) {
        Text("حزمة الترجمة على الجهاز", style = Lc.type.headline, color = c.ink)
        Text(
            when (st) {
                1 -> "جاري التحميل… (مرة واحدة بس، وبعدها كل الترجمة بتشتغل من غير نت)"
                3 -> "التحميل فشل. اتأكد إنك متصل بالنت وجرّب تاني."
                else -> "عشان تضغط على أي كلمة وتترجمها، وعشان القاموس يعرض المعاني، محتاج تحمّل الحزمة مرة واحدة (حوالي 30 ميجا)."
            },
            style = Lc.type.subhead, color = c.ink2,
        )
        if (st != 1) GlassButton("تحميل الآن", { cvm.downloadModel(code) }, Modifier.fillMaxWidth().padding(top = 8.dp), prominent = true)
    }
}

/** Taleek-style vertical path of the 20 chapters. */
@Composable
fun ChaptersTab(vm: AppViewModel, cvm: CourseViewModel) {
    val app by vm.state.collectAsStateWithLifecycle()
    val cs by cvm.state.collectAsStateWithLifecycle()
    val c = Lc.colors
    val code = app.activeLang
    LaunchedEffect(code) { cvm.ensureWords(code) }
    val lc = cs.lang(code)

    TabPage(
        title = "الفصول",
        header = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TapTile("EN", { vm.switchLang("en") }, selected = code == "en", minHeight = 44.dp)
                TapTile("DE", { vm.switchLang("de") }, selected = code == "de", minHeight = 44.dp)
            }
        },
    ) {
        ModelBanner(cvm, code)
        val passed = (0 until Course.CHAPTERS).count { lc.chapter(it).passed }
        val learned = (0 until Course.CHAPTERS).sumOf { minOf(lc.chapter(it).lessonsDone * Course.LESSON_SIZE, Course.SIZES[it]) }
        Text("اتعلمت $learned كلمة من ${Course.TOTAL} • نجحت في $passed من ${Course.CHAPTERS} فصل", style = Lc.type.subhead, color = c.ink2)
        Meter(learned / Course.TOTAL.toFloat(), c.recency)
        for (i in 0 until Course.CHAPTERS) {
            val cp = lc.chapter(i)
            val unlocked = lc.unlocked(i)
            ChapterNode(
                index = i,
                left = i % 2 == 1,
                unlocked = unlocked,
                passed = cp.passed,
                progress = cp.lessonsDone / Course.lessonCount(i).toFloat(),
                subtitle = when {
                    !unlocked -> "🔒 بيفتح لما تنجح في الفصل ${i}"
                    cp.passed -> "ناجح • أعلى درجة ${cp.bestScore}٪"
                    cp.remedialPending -> "مراجعة أخطاء مطلوبة قبل الاختبار"
                    cp.lessonsDone >= Course.lessonCount(i) -> "الاختبار مستنيك"
                    else -> "${cp.lessonsDone} من ${Course.lessonCount(i)} درس"
                },
            ) { if (unlocked) vm.push(ChapterRoute(i)) }
        }
    }
}

@Composable
private fun ChapterNode(index: Int, left: Boolean, unlocked: Boolean, passed: Boolean, progress: Float, subtitle: String, onClick: () -> Unit) {
    val c = Lc.colors
    val interaction = remember { MutableInteractionSource() }
    val ring = if (passed) c.recency else c.accent
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (left) Spacer(Modifier.weight(0.35f))
        Box(
            Modifier
                .size(76.dp)
                .pressScale(interaction, unlocked)
                .shadow(if (unlocked) 8.dp else 0.dp, CircleShape)
                .clip(CircleShape)
                .background(if (!unlocked) c.separator else if (passed) c.successBg else c.card)
                .clickable(interactionSource = interaction, indication = null, enabled = unlocked, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (unlocked && !passed) {
                Canvas(Modifier.size(76.dp)) {
                    val sw = 6.dp.toPx()
                    drawArc(c.separator, 0f, 360f, false, style = Stroke(sw), topLeft = Offset(sw / 2, sw / 2), size = Size(size.width - sw, size.height - sw))
                    drawArc(ring, -90f, 360f * progress.coerceIn(0f, 1f), false, style = Stroke(sw), topLeft = Offset(sw / 2, sw / 2), size = Size(size.width - sw, size.height - sw))
                }
            }
            Text(if (passed) "✓" else "${index + 1}", style = Lc.type.title, color = if (!unlocked) c.inkMuted else if (passed) c.success else c.ink)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("الفصل ${index + 1} • ${Course.SIZES[index]} كلمة", style = Lc.type.headline, color = if (unlocked) c.ink else c.inkMuted)
            Text(subtitle, style = Lc.type.footnote, color = c.ink2)
        }
        if (!left) Spacer(Modifier.weight(0.35f))
    }
}

/** Lessons list + test/review state of a single chapter. */
@Composable
fun ChapterScreen(vm: AppViewModel, cvm: CourseViewModel, ch: Int) {
    val app by vm.state.collectAsStateWithLifecycle()
    val cs by cvm.state.collectAsStateWithLifecycle()
    val loaded by cvm.loaded.collectAsStateWithLifecycle()
    val c = Lc.colors
    val code = app.activeLang
    LaunchedEffect(code) { cvm.ensureWords(code) }
    val lang = cvm.langOf(code)
    val words = if (lang in loaded) cvm.words(code) else emptyList()
    val cp = cs.lang(code).chapter(ch)
    val lessons = Course.lessonCount(ch)
    val allDone = cp.lessonsDone >= lessons

    GlassScreen("الفصل ${ch + 1}", onBack = { vm.pop() }, scroll = false) {
        SolidCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${Course.SIZES[ch]} كلمة • $lessons درس", style = Lc.type.headline, color = c.ink, modifier = Modifier.weight(1f))
                if (cp.passed) Pill("ناجح ${cp.bestScore}٪", c.recency)
            }
            Meter(cp.lessonsDone / lessons.toFloat(), c.recency, Modifier.padding(vertical = 8.dp))
            if (cp.attempts > 0) Text("محاولات الاختبار: ${cp.attempts} • آخر درجة ${cp.lastScore}٪ • أعلى درجة ${cp.bestScore}٪", style = Lc.type.footnote, color = c.ink2)
            Text("النجاح من ${Course.PASS_SCORE}٪. كل اختبار بأسئلة جديدة ما ظهرتش قبل كده.", style = Lc.type.footnote, color = c.inkMuted)
            Spacer(Modifier.height(8.dp))
            when {
                cp.remedialPending -> GlassButton(
                    if (cp.noImprovement) "مراجعة مكثفة لأخطاءك (إجبارية)" else "مراجعة أخطاءك (إجبارية)",
                    { cvm.startRemedial(code, ch); vm.push(SessionRoute) }, Modifier.fillMaxWidth(), prominent = true, tint = c.primacy,
                )
                allDone -> GlassButton(
                    if (cp.passed) "اختبار تاني للتثبيت" else "ادخل اختبار الفصل",
                    { cvm.startTest(code, ch); vm.push(SessionRoute) }, Modifier.fillMaxWidth(), prominent = true,
                )
                else -> GlassButton(
                    "كمّل الدرس ${cp.lessonsDone + 1}",
                    { cvm.startLesson(code, ch, cp.lessonsDone); vm.push(SessionRoute) }, Modifier.fillMaxWidth(), prominent = true,
                    enabled = words.isNotEmpty(),
                )
            }
        }
        ModelBanner(cvm, code)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items((0 until lessons).toList(), key = { it }) { l ->
                val done = l < cp.lessonsDone
                val current = l == cp.lessonsDone
                val preview = if (words.isEmpty()) "" else Course.lessonRange(ch, l).take(4).joinToString(" • ") { words[it].display }
                SolidCard(
                    Modifier.fillMaxWidth(),
                    tint = if (current) c.accent.copy(alpha = if (c.dark) 0.2f else 0.08f) else null,
                    onClick = if (done || current) ({ cvm.startLesson(code, ch, l); vm.push(SessionRoute) }) else null,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (done) "✓" else if (current) "▶" else "🔒",
                            style = Lc.type.headline, color = if (done) c.success else c.ink2,
                            modifier = Modifier.width(32.dp), textAlign = TextAlign.Center,
                        )
                        Column(Modifier.weight(1f)) {
                            Text("الدرس ${l + 1}", style = Lc.type.headline, color = c.ink)
                            if (preview.isNotEmpty()) Text(ltr(preview + " …"), style = Lc.type.footnote, color = c.ink2, maxLines = 1)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}
