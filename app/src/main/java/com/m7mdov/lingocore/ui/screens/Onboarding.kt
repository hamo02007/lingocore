package com.m7mdov.lingocore.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.m7mdov.lingocore.R
import com.m7mdov.lingocore.ui.AppViewModel
import com.m7mdov.lingocore.ui.glass.GlassButton
import com.m7mdov.lingocore.ui.glass.SolidCard
import com.m7mdov.lingocore.ui.glass.TapTile
import com.m7mdov.lingocore.ui.theme.Lc

private val PURPOSES = listOf("عمل وبرمجة", "هجرة / Ausbildung", "IELTS / Goethe", "سفر ومحادثة", "أفلام وثقافة", "طب وتمريض", "دراسة جامعية")
private val WHYS = listOf(
    "أتكلم بثقة في مقابلة عمل",
    "أفهم الأفلام من غير ترجمة",
    "أنجح في امتحان اللغة",
    "أعيش وأشتغل برّه",
    "أقرأ مراجع تخصصي بسهولة",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(vm: AppViewModel) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var lang by rememberSaveable { mutableStateOf("en") }
    val purposes = remember { mutableStateListOf<String>() }
    var why by rememberSaveable { mutableStateOf(WHYS[0]) }
    val c = Lc.colors

    GlassScreen(
        title = stringResource(R.string.onb_title, step + 1),
        onBack = if (step > 0) ({ step -= 1 }) else null,
    ) {
        Meter((step + 1) / 3f, c.accent)
        when (step) {
            0 -> {
                Text(stringResource(R.string.onb_pick_track), style = Lc.type.largeTitle, color = c.ink)
                Text(stringResource(R.string.onb_pick_track_sub), style = Lc.type.subhead, color = c.ink2)
                TrackCard("English", stringResource(R.string.onb_en_desc), lang == "en") { lang = "en" }
                TrackCard("Deutsch", stringResource(R.string.onb_de_desc), lang == "de") { lang = "de" }
                Text(stringResource(R.string.onb_one_track_note), style = Lc.type.footnote, color = c.inkMuted)
            }
            1 -> {
                Text(stringResource(R.string.onb_purpose), style = Lc.type.largeTitle, color = c.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PURPOSES.forEach { p ->
                        TapTile(p, onClick = { if (p in purposes) purposes.remove(p) else purposes.add(p) }, selected = p in purposes, ltrText = false)
                    }
                }
            }
            else -> {
                Text(stringResource(R.string.onb_why), style = Lc.type.largeTitle, color = c.ink)
                Text(stringResource(R.string.onb_why_sub), style = Lc.type.subhead, color = c.ink2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WHYS.forEach { w -> TapTile(w, onClick = { why = w }, selected = why == w, ltrText = false, modifier = Modifier.fillMaxWidth()) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            GlassButton(
                text = stringResource(if (step < 2) R.string.next else R.string.onb_start_placement),
                onClick = { if (step < 2) step++ else vm.completeOnboarding(lang, purposes.toList(), why) },
                prominent = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TrackCard(title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    val c = Lc.colors
    SolidCard(Modifier.fillMaxWidth(), tint = if (selected) c.accent.copy(alpha = if (c.dark) 0.22f else 0.10f) else null, onClick = onClick) {
        Text(title, style = Lc.type.title, color = if (selected) c.accent else c.ink)
        Text(desc, style = Lc.type.subhead, color = c.ink2)
    }
}
