package com.m7mdov.lingocore.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.m7mdov.lingocore.perf.GlassTier
import com.m7mdov.lingocore.ui.theme.Lc
import com.m7mdov.lingocore.ui.theme.Palette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect

@Immutable
class GlassEnv(val tier: GlassTier, val haze: HazeState, val reduceMotion: Boolean)

val LocalGlass = staticCompositionLocalOf<GlassEnv> { error("GlassEnv not provided") }

/** Wraps LTR target-language text in Unicode isolates (FSI…PDI) so RTL punctuation never breaks. */
fun ltr(s: String) = "\u2068$s\u2069"

val TextDirLtr = TextDirection.Ltr

/**
 * The floating "chrome" layer only (tab bar, toolbars, sheets, FAB): real backdrop blur on
 * capable devices, an opaque frosted fallback on LITE. Content never uses this.
 */
@Composable
fun Modifier.glass(shape: Shape, tint: Color? = null, clear: Boolean = false): Modifier {
    val env = LocalGlass.current
    val c = Lc.colors
    val base = this.shadow(if (clear) 0.dp else 14.dp, shape, clip = false, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
    val surface = if (env.tier == GlassTier.LITE) {
        base.clip(shape).background(tint?.copy(alpha = 0.92f) ?: c.glassFallback)
    } else {
        val radius = if (env.tier == GlassTier.ULTRA) 28.dp else 18.dp
        val bg = if (clear) Color.Black.copy(alpha = if (c.dark) 0.35f else 0.12f) else (tint?.copy(alpha = 0.55f) ?: c.glassTint)
        base.clip(shape)
            .hazeEffect(
                state = env.haze,
                style = HazeStyle(backgroundColor = c.bgBase, tints = emptyList(), blurRadius = radius, noiseFactor = 0f),
            )
            .background(bg) // tint drawn above the blurred backdrop
    }
    return surface.rim(shape, c)
}

/** Gradient specular rim light: bright on top, fading toward the bottom edge. */
fun Modifier.rim(shape: Shape, c: Palette): Modifier = this.border(
    width = 1.dp,
    brush = Brush.verticalGradient(listOf(c.rimTop, c.rimBottom)),
    shape = shape,
)

/** Opaque content card with a real shadow (no glass on content). */
@Composable
fun SolidCard(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    tint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Lc.colors
    val shape = RoundedCornerShape(radius)
    val interaction = remember { MutableInteractionSource() }
    var m = modifier
        .pressScale(interaction, enabled = onClick != null)
        .shadow(6.dp, shape, clip = false, ambientColor = Color(0x22000000), spotColor = Color(0x26000000))
        .clip(shape)
        .background(tint ?: c.card)
        .border(1.dp, c.cardBorder, shape)
    if (onClick != null) m = m.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
    Column(m.padding(18.dp), content = content)
}

/** Press-down spring (0.96) read in the draw phase only — no recomposition per frame. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalGlass.current.reduceMotion
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
    enabled: Boolean = true,
    tint: Color? = null,
) {
    val c = Lc.colors
    val shape = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    val bgTint = tint ?: c.accent
    val m = modifier
        .defaultMinSize(minHeight = if (prominent) 56.dp else 48.dp, minWidth = 48.dp)
        .pressScale(interaction, enabled)
        .then(
            if (prominent) Modifier
                .shadow(10.dp, shape, clip = false, spotColor = bgTint.copy(alpha = 0.5f))
                .clip(shape)
                .background(if (enabled) bgTint else bgTint.copy(alpha = 0.4f))
                .rim(shape, c)
            else Modifier
                .shadow(3.dp, shape, clip = false)
                .clip(shape)
                .background(c.card)
                .border(1.dp, c.separator, shape)
        )
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 22.dp, vertical = 12.dp)
    Box(m, contentAlignment = Alignment.Center) {
        Text(
            text,
            style = if (prominent) Lc.type.headline else Lc.type.callout,
            color = if (prominent) c.onAccent else c.ink,
            textAlign = TextAlign.Center,
        )
    }
}

/** Selectable tile / chip used by every tap exercise. */
@Composable
fun TapTile(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    state: Int = 0, // 0 idle, 1 correct, 2 wrong, 3 disabled
    accent: Color? = null,
    ltrText: Boolean = true,
    minHeight: Dp = 52.dp,
) {
    val c = Lc.colors
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val bg = when (state) {
        1 -> c.successBg
        2 -> c.errorBg
        else -> if (selected) (accent ?: c.accent).copy(alpha = 0.16f) else c.card
    }
    val border = when (state) {
        1 -> c.success
        2 -> c.error
        else -> if (selected) (accent ?: c.accent) else (accent?.copy(alpha = 0.45f) ?: c.separator)
    }
    Box(
        modifier
            .defaultMinSize(minHeight = minHeight, minWidth = 48.dp)
            .pressScale(interaction, state != 3)
            .shadow(if (selected) 1.dp else 3.dp, shape, clip = false)
            .clip(shape)
            .background(bg)
            .border(if (selected || state == 1 || state == 2) 2.dp else 1.dp, border, shape)
            .clickable(interactionSource = interaction, indication = null, enabled = state != 3, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (ltrText) ltr(text) else text,
            style = Lc.type.callout.copy(textDirection = if (ltrText) TextDirection.Ltr else TextDirection.Content),
            color = accent ?: c.ink,
            textAlign = TextAlign.Center,
        )
    }
}

/** Static aurora background drawn once into cached brushes (no per-frame work). */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = Lc.colors
    Box(
        modifier.drawWithCache {
            val w = size.width; val h = size.height
            val r = maxOf(w, h) * 0.6f
            val b1 = Brush.radialGradient(listOf(c.spot1, Color.Transparent), Offset(w * 0.15f, h * 0.1f), r)
            val b2 = Brush.radialGradient(listOf(c.spot2, Color.Transparent), Offset(w * 0.9f, h * 0.3f), r)
            val b3 = Brush.radialGradient(listOf(c.spot3, Color.Transparent), Offset(w * 0.2f, h * 0.85f), r)
            val b4 = Brush.radialGradient(listOf(c.spot4, Color.Transparent), Offset(w * 0.85f, h * 0.95f), r * 0.7f)
            onDrawBehind {
                drawRect(c.bgBase)
                drawRect(b1); drawRect(b2); drawRect(b3); drawRect(b4)
            }
        },
        content = content,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = Lc.type.headline, color = Lc.colors.ink, modifier = modifier.padding(top = 8.dp, bottom = 4.dp))
}
