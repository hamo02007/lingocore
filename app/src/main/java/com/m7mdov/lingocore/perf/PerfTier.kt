package com.m7mdov.lingocore.perf

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings

enum class GlassTier { ULTRA, BALANCED, LITE }

/**
 * AMENDMENT-AD-04: detects the device budget once at start-up.
 * LITE = zero blur (opaque frosted fallback), the default for weak CPUs / low RAM / API < 31.
 */
object PerfTier {
    fun detect(context: Context): GlassTier {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val cores = Runtime.getRuntime().availableProcessors()
        val memClass = am.memoryClass
        return when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> GlassTier.LITE // no RenderEffect blur before API 31
            am.isLowRamDevice || cores <= 4 || memClass < 192 -> GlassTier.LITE
            cores >= 8 && memClass >= 256 -> GlassTier.ULTRA
            else -> GlassTier.BALANCED
        }
    }

    fun resolve(setting: Int, detected: GlassTier): GlassTier = when (setting) {
        1 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlassTier.ULTRA else GlassTier.LITE
        2 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlassTier.BALANCED else GlassTier.LITE
        3 -> GlassTier.LITE
        else -> detected
    }

    /** System "remove animations" → reduce motion. */
    fun systemReduceMotion(context: Context): Boolean =
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)

    /** System high-contrast text → increase contrast. */
    fun systemHighContrast(context: Context): Boolean =
        runCatching { Settings.Secure.getInt(context.contentResolver, "high_text_contrast_enabled", 0) == 1 }.getOrDefault(false)
}
