package com.m7mdov.lingocore.ui.course

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.m7mdov.lingocore.course.WordTranslator
import com.m7mdov.lingocore.data.content.Lang
import com.m7mdov.lingocore.ui.theme.Lc

private val EDGE = charArrayOf(',', '.', '!', '?', ';', ':', '«', '»', '"', '(', ')', '„', '“')

/**
 * Duolingo-style hint text: every word is tappable and shows its Arabic meaning in a bubble.
 * A second tap on the same word hides it; "ترجمة الجملة" translates the whole line.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TapWords(
    text: String,
    lang: Lang,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Lc.colors.ink,
    center: Boolean = false,
    enabled: Boolean = true,
    onSpeak: ((String) -> Unit)? = null,
) {
    val c = Lc.colors
    val ctx = LocalContext.current
    val tr = remember { WordTranslator.get(ctx) }
    val tokens = remember(text) { text.split(' ').filter { it.isNotBlank() } }
    var tapped by remember(text) { mutableIntStateOf(-1) }
    var whole by remember(text) { mutableStateOf(false) }
    var result by remember(text) { mutableStateOf<String?>(null) }
    val query = when {
        whole -> text.replace("_____", "…")
        tapped >= 0 -> tokens.getOrNull(tapped)?.trim(*EDGE)
        else -> null
    }
    LaunchedEffect(query) {
        result = null
        if (query != null && query.isNotBlank() && !query.contains('_')) {
            result = tr.peek(lang, query) ?: (tr.translate(lang, query) ?: "تعذّرت الترجمة (حمّل حزمة الترجمة مرة واحدة)")
        }
    }
    Column(modifier, horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, if (center) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tokens.forEachIndexed { i, t ->
                    val active = enabled && !t.contains('_')
                    Text(
                        t,
                        style = style.copy(
                            textDirection = TextDirection.Ltr,
                            textDecoration = if (active) TextDecoration.Underline else TextDecoration.None,
                        ),
                        color = if (tapped == i) c.accent else color,
                        modifier = if (active) Modifier.clickable {
                            whole = false
                            tapped = if (tapped == i) -1 else i
                            if (tapped >= 0) onSpeak?.invoke(t.trim(*EDGE))
                        } else Modifier,
                    )
                }
            }
        }
        if (enabled && tokens.size > 2) {
            Text(
                if (whole) "إخفاء ترجمة الجملة" else "ترجمة الجملة",
                style = Lc.type.caption, color = c.accent,
                modifier = Modifier.padding(top = 4.dp).clickable { tapped = -1; whole = !whole },
            )
        }
        if (query != null) {
            Text(
                result ?: "…",
                style = Lc.type.callout,
                color = c.ink,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .background(c.accent.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}
