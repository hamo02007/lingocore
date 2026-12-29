package com.m7mdov.lingocore.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class Palette(
    val dark: Boolean,
    val bgBase: Color,
    val spot1: Color, val spot2: Color, val spot3: Color, val spot4: Color,
    val ink: Color, val ink2: Color, val inkMuted: Color,
    val card: Color, val cardBorder: Color, val separator: Color,
    val glassFallback: Color, val glassTint: Color, val rimTop: Color, val rimBottom: Color,
    val accent: Color, val onAccent: Color,
    val primacy: Color, val consolidation: Color, val recency: Color,
    val success: Color, val successBg: Color, val error: Color, val errorBg: Color,
    val der: Color, val die: Color, val das: Color, val plural: Color,
    val gold: Color,
)

val LightPalette = Palette(
    dark = false,
    bgBase = Color(0xFFDCEBFF),
    spot1 = Color(0x6138BDF8), spot2 = Color(0x4D818CF8), spot3 = Color(0x3D34D399), spot4 = Color(0x29FBBF24),
    ink = Color(0xFF0F172A), ink2 = Color(0xFF334155), inkMuted = Color(0xFF475569),
    card = Color(0xFFF8FBFF), cardBorder = Color(0xCCFFFFFF), separator = Color(0x1F0F172A),
    glassFallback = Color(0xF2F4F8FF), glassTint = Color(0x8CFFFFFF), rimTop = Color(0xE6FFFFFF), rimBottom = Color(0x33FFFFFF),
    accent = Color(0xFF2563EB), onAccent = Color.White,
    primacy = Color(0xFFD97706), consolidation = Color(0xFF0284C7), recency = Color(0xFF059669),
    success = Color(0xFF15803D), successBg = Color(0xFFDCFCE7), error = Color(0xFFB91C1C), errorBg = Color(0xFFFEE2E2),
    der = Color(0xFF1D4ED8), die = Color(0xFFB91C1C), das = Color(0xFF15803D), plural = Color(0xFFB45309),
    gold = Color(0xFFB7791F),
)

val DarkPalette = Palette(
    dark = true,
    bgBase = Color(0xFF070B16),
    spot1 = Color(0x3338BDF8), spot2 = Color(0x33818CF8), spot3 = Color(0x2234D399), spot4 = Color(0x1AFBBF24),
    ink = Color(0xFFF1F5F9), ink2 = Color(0xFFCBD5E1), inkMuted = Color(0xFFA3B1C6),
    card = Color(0xFF121A2B), cardBorder = Color(0x1FFFFFFF), separator = Color(0x24FFFFFF),
    glassFallback = Color(0xF2141C2E), glassTint = Color(0x8C0F172A), rimTop = Color(0x52FFFFFF), rimBottom = Color(0x14FFFFFF),
    accent = Color(0xFF60A5FA), onAccent = Color(0xFF0B1220),
    primacy = Color(0xFFFBBF24), consolidation = Color(0xFF38BDF8), recency = Color(0xFF34D399),
    success = Color(0xFF86EFAC), successBg = Color(0xFF0F2E1D), error = Color(0xFFFCA5A5), errorBg = Color(0xFF3A1414),
    der = Color(0xFF93C5FD), die = Color(0xFFFCA5A5), das = Color(0xFF86EFAC), plural = Color(0xFFFCD34D),
    gold = Color(0xFFF2C94C),
)

/** Apple-style type ramp; nothing lighter than Regular. */
@Immutable
data class TypeScale(
    val largeTitle: TextStyle = TextStyle(fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),
    val title: TextStyle = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    val headline: TextStyle = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    val body: TextStyle = TextStyle(fontSize = 17.sp, lineHeight = 26.sp, fontWeight = FontWeight.Normal),
    val callout: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    val subhead: TextStyle = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal),
    val footnote: TextStyle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    val caption: TextStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    val target: TextStyle = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }
val LocalType = staticCompositionLocalOf { TypeScale() }

object Lc {
    val colors: Palette @Composable get() = LocalPalette.current
    val type: TypeScale @Composable get() = LocalType.current
}

@Composable
fun LingoTheme(dark: Boolean, highContrast: Boolean, content: @Composable () -> Unit) {
    var p = if (dark) DarkPalette else LightPalette
    if (highContrast) {
        p = p.copy(
            ink2 = p.ink, inkMuted = p.ink2,
            glassTint = p.glassFallback, cardBorder = if (dark) Color(0x66FFFFFF) else Color(0x660F172A),
        )
    }
    CompositionLocalProvider(LocalPalette provides p, LocalType provides TypeScale(), content = content)
}
