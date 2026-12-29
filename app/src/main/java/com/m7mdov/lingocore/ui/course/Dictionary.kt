package com.m7mdov.lingocore.ui.course

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.lingocore.course.CWord
import com.m7mdov.lingocore.course.Course
import com.m7mdov.lingocore.course.CourseViewModel
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.glass.ltr
import com.m7mdov.lingocore.ui.screens.IconCircle
import com.m7mdov.lingocore.ui.theme.Lc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
private class DictFilter(val query: String, val chapter: Int)

/** Audio dictionary of all 15,500 words per language, grouped by chapter. */
@Composable
fun DictionaryTab(vm: AppViewModel, cvm: CourseViewModel) {
    val app by vm.state.collectAsStateWithLifecycle()
    val loaded by cvm.loaded.collectAsStateWithLifecycle()
    val model by cvm.translator.model.collectAsStateWithLifecycle()
    val c = Lc.colors
    val code = app.activeLang
    val lang = cvm.langOf(code)
    LaunchedEffect(code) { cvm.ensureWords(code) }
    var query by rememberSaveable { mutableStateOf("") }
    var chapter by rememberSaveable { mutableIntStateOf(0) } // 0 = all, else chapter number
    val words = if (lang in loaded) cvm.words(code) else emptyList()
    val filter = DictFilter(query.trim().lowercase(), chapter)
    val list by produceState(initialValue = emptyList<CWord>(), words, filter.query, filter.chapter) {
        value = withContext(Dispatchers.Default) {
            val base = if (filter.chapter == 0) words else Course.chapterRange(filter.chapter - 1).mapNotNull { words.getOrNull(it) }
            if (filter.query.isEmpty()) base
            else base.filter { it.text.lowercase().contains(filter.query) || (cvm.translator.peek(lang, it.display)?.contains(filter.query) == true) }
        }
    }
    val modelReady = model[lang] == 2

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("القاموس الصوتي", style = Lc.type.largeTitle, color = c.ink, modifier = Modifier.weight(1f))
            TapTile("EN", { vm.switchLang("en") }, selected = code == "en", minHeight = 44.dp)
            Spacer(Modifier.padding(3.dp))
            TapTile("DE", { vm.switchLang("de") }, selected = code == "de", minHeight = 44.dp)
        }
        Text("${list.size} كلمة • اضغط ▶ للنطق", style = Lc.type.footnote, color = c.ink2, modifier = Modifier.padding(vertical = 6.dp))
        Box(
            Modifier.fillMaxWidth().background(c.card, RoundedCornerShape(16.dp)).border(1.dp, c.separator, RoundedCornerShape(16.dp)).padding(14.dp),
        ) {
            if (query.isEmpty()) Text("ابحث بالكلمة أو بالمعنى العربي…", style = Lc.type.callout, color = c.inkMuted)
            BasicTextField(
                query, { query = it }, singleLine = true,
                textStyle = Lc.type.callout.copy(color = c.ink), cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        LazyRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items((0..Course.CHAPTERS).toList(), key = { it }) { i ->
                TapTile(if (i == 0) "الكل" else "فصل $i", { chapter = i }, selected = chapter == i, ltrText = false, minHeight = 40.dp)
            }
        }
        if (!modelReady) ModelBanner(cvm, code)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 190.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(list, key = { it.idx }, contentType = { 0 }) { w ->
                DictRow(vm, cvm, w, lang, modelReady)
            }
        }
    }
}

@Composable
private fun DictRow(vm: AppViewModel, cvm: CourseViewModel, w: CWord, lang: Lang, modelReady: Boolean) {
    val c = Lc.colors
    val meaning by produceState(initialValue = cvm.translator.peek(lang, w.display), w.idx, modelReady) {
        if (value == null && modelReady) value = cvm.translator.translate(lang, w.display)
    }
    Row(
        Modifier.fillMaxWidth().background(c.card, RoundedCornerShape(16.dp)).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircle(Icons.Filled.PlayArrow, "نطق", { vm.speak(w.display, l = lang) }, tint = c.accent)
        Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
            Text(ltr(w.display), style = Lc.type.headline, color = genderColor(w.gender))
            Text(meaning ?: if (modelReady) "…" else "—", style = Lc.type.subhead, color = c.ink2, maxLines = 2)
        }
        Text("ف${Course.chapterOf(w.idx) + 1}", style = Lc.type.caption, color = c.inkMuted)
    }
}
