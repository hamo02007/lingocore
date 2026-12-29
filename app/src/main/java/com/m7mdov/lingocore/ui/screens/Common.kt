package com.m7mdov.lingocore.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m7mdov.lingocore.perf.GlassTier
import com.m7mdov.lingocore.ui.glass.AuroraBackground
import com.m7mdov.lingocore.ui.glass.LocalGlass
import com.m7mdov.lingocore.ui.glass.glass
import dev.chrisbanes.haze.hazeSource
import com.m7mdov.lingocore.ui.glass.pressScale
import com.m7mdov.lingocore.ui.theme.Lc
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Screen with a floating glass top bar over scrollable opaque content. */
@Composable
fun GlassScreen(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val env = LocalGlass.current
    Box(modifier.fillMaxSize()) {
        val inner = Modifier
            .fillMaxSize()
            .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp)
        val source = if (env.tier != GlassTier.LITE) Modifier.hazeSource(env.haze) else Modifier
        AuroraBackground(Modifier.fillMaxSize().then(source)) {
            Column(inner, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(Modifier.height(68.dp))
                content()
                Spacer(Modifier.height(24.dp))
            }
        }
        TopGlassBar(title, onBack, actions)
    }
}

@Composable
fun TopGlassBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Row(
            Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp)
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "رجوع", onBack)
            } else Spacer(Modifier.size(8.dp))
            Text(title, style = Lc.type.headline, color = Lc.colors.ink, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1)
            actions()
        }
    }
}

@Composable
fun IconCircle(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color? = null, size: Dp = 44.dp) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(size)
            .pressScale(interaction)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint ?: Lc.colors.ink)
    }
}

/** Thin labelled progress bar. */
@Composable
fun Meter(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val track = Lc.colors.separator
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        val w = size.width * progress.coerceIn(0f, 1f)
        // RTL: fill from the right edge
        drawRoundRect(color, topLeft = Offset(size.width - w, 0f), size = Size(w, size.height), cornerRadius = r)
    }
}

/** Pure Canvas radar chart for the 5 placement axes (no chart library). values in 0..1. */
@Composable
fun Radar(values: List<Float>, labels: List<String>, modifier: Modifier = Modifier) {
    val c = Lc.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(200.dp)) {
            val n = values.size
            val cx = size.width / 2; val cy = size.height / 2
            val r = size.minDimension / 2 * 0.9f
            fun pt(i: Int, k: Float): Offset {
                val a = -PI / 2 + 2 * PI * i / n
                return Offset(cx + (r * k * cos(a)).toFloat(), cy + (r * k * sin(a)).toFloat())
            }
            for (ring in 1..4) {
                val p = Path()
                for (i in 0 until n) { val o = pt(i, ring / 4f); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }
                p.close(); drawPath(p, c.separator, style = Stroke(1.dp.toPx()))
            }
            val poly = Path()
            values.forEachIndexed { i, v -> val o = pt(i, v.coerceIn(0.05f, 1f)); if (i == 0) poly.moveTo(o.x, o.y) else poly.lineTo(o.x, o.y) }
            poly.close()
            drawPath(poly, c.accent.copy(alpha = 0.25f))
            drawPath(poly, c.accent, style = Stroke(2.dp.toPx()))
        }
        Text(
            labels.mapIndexed { i, l -> "$l ${(values[i] * 100).toInt()}%" }.joinToString("  •  "),
            style = Lc.type.footnote, color = c.ink2, modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = Lc.type.caption,
        color = color,
        modifier = modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

fun mmss(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

/** A tab page inside the main pager: large title, scrollable opaque content, room for floating chrome. */
@Composable
fun TabPage(title: String, header: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Lc.type.largeTitle, color = Lc.colors.ink, modifier = Modifier.weight(1f))
            header()
        }
        content()
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.navigationBars))
        Spacer(Modifier.height(170.dp))
    }
}
