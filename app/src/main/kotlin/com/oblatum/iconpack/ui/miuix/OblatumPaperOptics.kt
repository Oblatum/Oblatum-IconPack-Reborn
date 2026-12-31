package com.oblatum.iconpack.ui.miuix

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin port of Oblatum Web UI SDK (`@oblatum/ui` v0.4 · Modern Paper UI v0.3):
 * - Gold Standard v2 laminated rice-paper contrast solver (`suggestRicePaperAlpha`)
 * - 4-branch OKLCH automatic sandblast gradient polarity & color solver (`resolveAutoSandblast`)
 * - 128×128 periodic 360° domain-warped organic cellulose pulp & cotton fiber procedural textures
 */
internal object OblatumPaperPalette {
    // ── Light Mode · Xuan Cotton Cardstock on Drafting Desk Canvas ──
    val LightCanvas = Color(0xFFE5E8EE)
    val LightCanvasTopGlow = Color(0x3DFFFFFF)
    val LightCanvasSubtle = Color(0xFFDDE1E8)
    val LightSurface = Color(0xFFF6F6F4)
    val LightSurfaceRaised = Color(0xFFFCFCFA)
    val LightSurfaceSunken = Color(0xFFDFE3EA)
    val LightSurfacePeekMid = Color(0xFFECEEF2)
    val LightSurfacePeekBack = Color(0xFFDFE3EA)
    val LightSurfaceBorder = Color(0x0A11161E)
    val LightSurfaceTopHighlight = Color(0xA6FFFFFF)
    val LightSurfaceCore = Color(0x1411161E)
    val LightDivider = Color(0x1111161E)
    val LightInk = Color(0xFF181E27)
    val LightInkSecondary = Color(0xFF4B5563)
    val LightInkMuted = Color(0xFF6B7687)
    // Anchored to Oblatum launcher icon sky-cyan (`#41C6F0`, OKLCH H = 223.5°),
    // luminance-calibrated for crisp readability on Xuan cardstock (`#F6F6F4`) and white CTA ink.
    val LightPrimary = Color(0xFF0A88B4)
    val LightPrimaryFill = Color(0xFF0D91BE)
    val LightPrimaryCore = Color(0x38054158)
    val LightAccent = Color(0xFF0A88B4)
    val LightAccentFill = Color(0xFF179AC8)
    val LightAccentSoft = Color(0xFFE0F3FA)
    val LightControlTrackOff = Color(0xFFD3D8E0)
    val LightControlTrackOffDisabled = Color(0xFFE2E6EC)
    val LightDanger = Color(0xFFE0484E)
    val LightOnAccent = Color(0xFFFFFFFF)

    // Floating Translucent Xuan Paper (Light — matte die-cut, zero glass specular ring)
    val LightVellumBase = Color(0xFFFBF9F4)
    val LightVellumPulp = Color(0xFFFAF7F0)
    val LightVellumTopHighlight = Color(0x38FFFDF7)
    val LightVellumBottomCore = Color(0x183A3024)
    val LightVellumFiberRim = Color(0x52F8F4EB)
    val LightVellumEdge = Color(0x14362E24)
    val LightVellumShadow = Color(0x1B241E18)

    // ── Dark Mode · V4 Combo 4 (Anti-OLED-Melt Cool Obsidian + Mineral Accents) ──
    val DarkCanvas = Color(0xFF12151B)
    val DarkCanvasTopGlow = Color(0x28273042)
    val DarkCanvasOled = Color(0xFF000000)
    val DarkCanvasSubtle = Color(0xFF0C0F14)
    val DarkSurface = Color(0xFF222630)
    val DarkSurfaceRaised = Color(0xFF2B313F)
    val DarkSurfaceSunken = Color(0xFF191D25)
    val DarkSurfacePeekMid = Color(0xFF282E3B)
    val DarkSurfacePeekBack = Color(0xFF313849)
    val DarkSurfaceBorder = Color(0x0ED6E0F5)
    val DarkSurfaceTopHighlight = Color(0x18DAE4F8)
    val DarkSurfaceCore = Color(0x5C04060A)
    val DarkDivider = Color(0x13D6E0F5)
    val DarkInk = Color(0xFFC8D0DC)
    val DarkInkSecondary = Color(0xFF94A0B3)
    val DarkInkMuted = Color(0xFF707B90)
    // V4 Combo 4 mineral sky-cyan (`OKLCH C = 0.111, H = 225.2°` matching `#41C6F0`, zero OLED halation)
    val DarkPrimary = Color(0xFF4AB4DA)
    val DarkPrimaryFill = Color(0xFF227FA3)
    val DarkPrimaryCore = Color(0x6B072636)
    val DarkAccent = Color(0xFF4AB4DA)
    val DarkAccentFill = Color(0xFF227FA3)
    val DarkAccentSoft = Color(0xFF182C36)
    val DarkControlTrackOff = Color(0xFF384052)
    val DarkControlTrackOffDisabled = Color(0xFF2B313F)
    val DarkDanger = Color(0xFFCC5A60)
    val DarkOnAccent = Color(0xFFF0F4FA)

    // Floating Translucent Obsidian Xuan Paper (Dark — zero glowing glass rim)
    val DarkVellumBase = Color(0xFF21242C)
    val DarkVellumPulp = Color(0xFF272D3A)
    val DarkVellumTopHighlight = Color(0x0DE0E6F2)
    val DarkVellumBottomCore = Color(0x75020408)
    val DarkVellumFiberRim = Color(0x501E222A)
    val DarkVellumEdge = Color(0x0EC4CEE0)
    val DarkVellumShadow = Color(0x66020408)
}

internal enum class OblatumVellumPreset(
    val key: String,
    val baseBlurDp: Float,
    val pulpDensity: PulpDensity,
    val vellumAlpha: Float,
    val pulpScatterFloorDp: Float,
    val pulpScatterSlope: Float,
) {
    /** Crisp sheer pores × 60% 360° organic cellulose pulp × 50% alpha */
    XUAN_COARSE(
        key = "xuan_coarse",
        baseBlurDp = 0.5f,
        pulpDensity = PulpDensity.COARSE,
        vellumAlpha = 0.50f,
        pulpScatterFloorDp = 4.0f,
        pulpScatterSlope = 1.38f,
    ),
    /** Default: balanced 2dp whisper blur × 40% wet-laid fine cotton pulp × 56% alpha */
    COTTON_WHISPER(
        key = "cotton_whisper",
        baseBlurDp = 2.0f,
        pulpDensity = PulpDensity.COTTON,
        vellumAlpha = 0.56f,
        pulpScatterFloorDp = 3.0f,
        pulpScatterSlope = 1.30f,
    ),
    /** Soft translucent mist × 20% fine cellulose veil × 58% alpha */
    MIST_SOFT(
        key = "mist_soft",
        baseBlurDp = 8.0f,
        pulpDensity = PulpDensity.FINE,
        vellumAlpha = 0.58f,
        pulpScatterFloorDp = 2.2f,
        pulpScatterSlope = 1.22f,
    ),
    ;

    val thickBlurDp: Float
        get() = baseBlurDp * pulpScatterSlope + pulpScatterFloorDp

    val deltaBlurDp: Float
        get() {
            val sq = thickBlurDp * thickBlurDp - baseBlurDp * baseBlurDp
            return if (baseBlurDp > 0f) kotlin.math.sqrt(max(0.25f, sq)) else thickBlurDp
        }

    fun pulpPeakAlpha(darkTheme: Boolean): Float {
        val t = ((vellumAlpha - 0.08f) / (0.92f - 0.08f)).coerceIn(0f, 1f)
        val lightPeak = 0.05f + t * (0.12f - 0.05f)
        return if (darkTheme) lightPeak * (8.8f / 12.0f) else lightPeak
    }

    companion object {
        fun fromKey(key: String?): OblatumVellumPreset =
            entries.firstOrNull { it.key == key } ?: COTTON_WHISPER
    }
}

internal enum class PulpDensity(val coverage: Float) {
    FINE(0.20f),
    COTTON(0.40f),
    COARSE(0.60f),
}

internal data class Rgb01(val r: Double, val g: Double, val b: Double)

internal data class ColorMetrics(
    val y: Double,
    val lightness: Double,
    val chroma: Double,
    val hue: Double,
    val labL: Double,
    val labA: Double,
    val labB: Double,
)

internal enum class SandblastTone {
    DEEPEN,
    LIGHTEN,
}

internal data class SandblastGradientSpec(
    val baseColor: Color,
    val targetColor: Color,
    val tone: SandblastTone,
)

internal object OblatumColorMath {
    private fun clamp(v: Double, lo: Double, hi: Double): Double = max(lo, min(hi, v))

    private fun smoothstep(e0: Double, e1: Double, x: Double): Double {
        val t = clamp((x - e0) / max(1e-6, e1 - e0), 0.0, 1.0)
        return t * t * (3.0 - 2.0 * t)
    }

    private fun srgbToLinear(c: Double): Double =
        if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun linearToSrgb(c: Double): Double {
        val clamped = clamp(c, 0.0, 1.0)
        return if (clamped <= 0.0031308) 12.92 * clamped else 1.055 * clamped.pow(1.0 / 2.4) - 0.055
    }

    fun rgbFromArgb(argb: Int): Rgb01 = Rgb01(
        r = ((argb ushr 16) and 0xFF) / 255.0,
        g = ((argb ushr 8) and 0xFF) / 255.0,
        b = (argb and 0xFF) / 255.0,
    )

    fun argbFromRgb(rgb: Rgb01, alpha: Int = 255): Int {
        val r = (clamp(rgb.r, 0.0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
        val g = (clamp(rgb.g, 0.0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
        val b = (clamp(rgb.b, 0.0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
        return ((alpha and 0xFF) shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun overlayWhite(base: Rgb01, alpha: Double): Rgb01 {
        val a = clamp(alpha, 0.0, 1.0)
        return Rgb01(
            r = base.r + (1.0 - base.r) * a,
            g = base.g + (1.0 - base.g) * a,
            b = base.b + (1.0 - base.b) * a,
        )
    }

    fun measureColor(rgb: Rgb01): ColorMetrics {
        val r = srgbToLinear(rgb.r)
        val g = srgbToLinear(rgb.g)
        val b = srgbToLinear(rgb.b)
        val y = 0.2126 * r + 0.7152 * g + 0.0722 * b
        val threshold = (6.0 / 29.0).pow(3)
        val lightness = if (y > threshold) 116.0 * cbrt(y) - 16.0 else (29.0 / 3.0).pow(3) * y

        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)

        val labL = 0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s
        val labA = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s
        val labB = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s
        val chroma = hypot(labA, labB)
        var hue = Math.toDegrees(atan2(labB, labA))
        if (hue < 0.0) hue += 360.0

        return ColorMetrics(y, lightness, chroma, hue, labL, labA, labB)
    }

    fun oklabToSrgb(labL: Double, labA: Double, labB: Double): Rgb01 {
        val lPrime = labL + 0.3963377774 * labA + 0.2158037573 * labB
        val mPrime = labL - 0.1055613458 * labA - 0.0638541728 * labB
        val sPrime = labL - 0.0894841775 * labA - 1.291485548 * labB

        val l = lPrime * lPrime * lPrime
        val m = mPrime * mPrime * mPrime
        val s = sPrime * sPrime * sPrime

        val r = +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s
        val g = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s
        val b = -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s

        return Rgb01(linearToSrgb(r), linearToSrgb(g), linearToSrgb(b))
    }

    fun oklchToSrgb(l: Double, c: Double, hDeg: Double): Rgb01 {
        val rad = Math.toRadians(hDeg)
        return oklabToSrgb(l, c * cos(rad), c * sin(rad))
    }

    fun deltaEOK(a: ColorMetrics, b: ColorMetrics): Double {
        val dl = a.labL - b.labL
        val da = a.labA - b.labA
        val db = a.labB - b.labB
        return kotlin.math.sqrt(dl * dl + da * da + db * db)
    }

    private fun binarySearch(low: Double, high: Double, accepts: (Double) -> Boolean): Double {
        var lo = low
        var hi = high
        repeat(28) {
            val mid = (lo + hi) * 0.5
            if (accepts(mid)) lo = mid else hi = mid
        }
        return lo
    }

    /**
     * Oblatum Gold Standard v2 (2026-12-26) laminated `#FFFFFF` rice-paper opacity solver.
     * Enforces all three physical stops: ΔL* <= +10, chroma retention >= 80%, and α <= 0.80.
     */
    fun suggestRicePaperAlpha(baseArgb: Int, darkTheme: Boolean): Float {
        val base = rgbFromArgb(baseArgb)
        val start = measureColor(base)

        if (darkTheme && start.lightness < 28.0) {
            return if (start.chroma >= 0.025) 0.088f else 0.076f
        }
        if (start.lightness >= 99.9) {
            return 0.80f
        }

        val limit = start.lightness + min(10.0, 0.20 * (100.0 - start.lightness))
        val initialAlpha = binarySearch(0.0, 1.0) { alpha ->
            val res = measureColor(overlayWhite(base, alpha))
            res.lightness <= limit && (start.chroma < 0.035 || res.chroma >= 0.80 * start.chroma)
        }

        val signal = deltaEOK(start, measureColor(overlayWhite(base, initialAlpha)))
        var adjustedAlpha = if (signal >= 0.060) {
            initialAlpha
        } else {
            val target = (signal + 0.060) * 0.5
            binarySearch(initialAlpha, 0.80) { alpha ->
                val res = measureColor(overlayWhite(base, alpha))
                deltaEOK(start, res) <= target &&
                    res.lightness - start.lightness <= 10.0 &&
                    start.chroma - res.chroma <= max(0.020, start.chroma * 0.20)
            }
        }

        if (darkTheme) {
            adjustedAlpha = min(adjustedAlpha, 0.175)
        }
        return adjustedAlpha.toFloat().coerceIn(0.05f, 0.80f)
    }

    fun suggestRicePaperAlpha(baseColor: Color, darkTheme: Boolean): Float =
        suggestRicePaperAlpha(baseColor.toArgb(), darkTheme)

    private fun dirLighten(h: Double): Double = when {
        h in 190.0..290.0 -> -1.0
        h >= 110.0 && h < 190.0 -> -0.85
        h < 45.0 || h > 330.0 -> 1.0
        else -> 0.75
    }

    private fun dirDeepen(h: Double): Double {
        if (h in 110.0..290.0) {
            val lo = smoothstep(110.0, 128.0, h)
            val hi = 1.0 - smoothstep(272.0, 290.0, h)
            return 0.55 + 0.45 * min(lo, hi)
        }
        if (h < 36.0 || h > 340.0) return 0.65
        return -1.0
    }

    fun resolveAutoSandblastTone(baseArgb: Int): SandblastTone {
        val m = measureColor(rgbFromArgb(baseArgb))
        val vivid = smoothstep(0.032, 0.165, m.chroma)
        val isDarkNeutral = (1.0 - smoothstep(0.24, 0.38, m.labL)) * (1.0 - vivid)
        val isLightNeutral =
            smoothstep(0.84, 0.94, m.labL) * (1.0 - smoothstep(0.012, 0.026, m.chroma))

        if (isDarkNeutral > 0.5 || m.labL < 0.44) return SandblastTone.LIGHTEN
        if (isLightNeutral > 0.5 || m.labL > 0.78) return SandblastTone.DEEPEN

        val h = m.hue
        return when {
            h >= 115.0 && h < 195.0 -> if (m.labL < 0.60) SandblastTone.LIGHTEN else SandblastTone.DEEPEN
            h in 195.0..290.0 -> if (m.labL < 0.57) SandblastTone.LIGHTEN else SandblastTone.DEEPEN
            h < 65.0 || h > 325.0 -> if (m.labL < 0.56) SandblastTone.LIGHTEN else SandblastTone.DEEPEN
            h >= 65.0 && h < 115.0 -> if (m.labL < 0.58) SandblastTone.LIGHTEN else SandblastTone.DEEPEN
            else -> if (m.labL < 0.56) SandblastTone.LIGHTEN else SandblastTone.DEEPEN
        }
    }

    /**
     * Exact Oblatum 2026-12-25 4-branch OKLCH frosted sandblast endpoint solver.
     */
    fun resolveAutoSandblastArgb(baseArgb: Int, mix: Double = 0.86): Pair<Int, SandblastTone> {
        val m = measureColor(rgbFromArgb(baseArgb))
        val tone = resolveAutoSandblastTone(baseArgb)
        val vivid = smoothstep(0.032, 0.165, m.chroma)
        val isDarkNeutral = (1.0 - smoothstep(0.24, 0.38, m.labL)) * (1.0 - vivid)
        val isLightNeutral =
            smoothstep(0.84, 0.94, m.labL) * (1.0 - smoothstep(0.012, 0.026, m.chroma))

        val outRgb = when {
            isDarkNeutral > 0.5 -> {
                val outL = clamp(m.labL + 0.094 * mix * isDarkNeutral, 0.06, 0.50)
                val outC = m.chroma * (1.0 - 0.55 * mix)
                oklchToSrgb(outL, outC, m.hue)
            }
            isLightNeutral > 0.5 -> {
                val outL = clamp(m.labL - 0.034 * mix * isLightNeutral, 0.84, 0.98)
                val outC = max(m.chroma * (1.0 - 0.85 * mix), 0.0085 * mix * isLightNeutral)
                oklchToSrgb(outL, outC, 245.0)
            }
            tone == SandblastTone.LIGHTEN -> {
                val outL = clamp(m.labL + 0.072 * mix, 0.08, 0.96)
                val outC = m.chroma * (1.0 - 0.13 * vivid * mix)
                val outH = (m.hue + 8.0 * mix * vivid * dirLighten(m.hue) + 360.0) % 360.0
                oklchToSrgb(outL, outC, outH)
            }
            else -> {
                val isYellow = smoothstep(72.0, 90.0, m.hue) * (1.0 - smoothstep(104.0, 122.0, m.hue))
                val isRed = min(1.0, 1.0 - smoothstep(28.0, 44.0, m.hue) + smoothstep(335.0, 352.0, m.hue))
                val effGray = 0.095 * max(0.55, 1.0 - 0.35 * isYellow - 0.25 * isRed)
                val outL = clamp(m.labL - 0.068 * mix, 0.06, 0.97)
                val outC = m.chroma * (1.0 - effGray * vivid * mix)
                val outH = (m.hue + 7.6 * mix * vivid * dirDeepen(m.hue) + 360.0) % 360.0
                oklchToSrgb(outL, outC, outH)
            }
        }
        return argbFromRgb(outRgb) to tone
    }

    fun resolveAutoSandblast(baseColor: Color, mix: Double = 0.86): SandblastGradientSpec {
        val (targetArgb, tone) = resolveAutoSandblastArgb(baseColor.toArgb(), mix)
        return SandblastGradientSpec(
            baseColor = baseColor,
            targetColor = Color(targetArgb),
            tone = tone,
        )
    }
}

/**
 * Pure-Kotlin procedural generator matching `web-components/src/core/grain.ts` (v0.4.1):
 * produces seamlessly periodic 128×128 cotton fiber tiles and 360° domain-warped organic
 * cellulose pulp alpha masks with mathematically exact 20% / 40% / 60% quantile coverage.
 */
internal object OblatumProceduralFields {
    const val TILE_SIZE = 128

    private class Mulberry32(seed: Int) {
        private var state: Int = seed
        fun nextFloat(): Float {
            state += 0x6D2B79F5
            var t = state
            t = (t xor (t ushr 15)) * (t or 1)
            t = t xor (t + (t xor (t ushr 7)) * (t or 61))
            val u = (t xor (t ushr 14)).toLong() and 0xFFFFFFFFL
            return u.toFloat() / 4294967296f
        }
    }

    private fun periodicGradientNoise(size: Int, cells: Int, seed: Int): FloatArray {
        val rand = Mulberry32(seed)
        val gx = FloatArray(cells * cells)
        val gy = FloatArray(cells * cells)
        for (i in 0 until cells * cells) {
            val theta = rand.nextFloat() * (Math.PI.toFloat() * 2f)
            gx[i] = cos(theta)
            gy[i] = sin(theta)
        }
        val out = FloatArray(size * size)
        fun fade(t: Float): Float = t * t * t * (t * (t * 6f - 15f) + 10f)

        for (y in 0 until size) {
            val fy = (y.toFloat() / size) * cells
            val yFloor = floor(fy).toInt()
            val y0 = yFloor % cells
            val y1 = (y0 + 1) % cells
            val dy0 = fy - yFloor
            val dy1 = dy0 - 1f
            val ty = fade(dy0)
            val row0 = y0 * cells
            val row1 = y1 * cells

            for (x in 0 until size) {
                val fx = (x.toFloat() / size) * cells
                val xFloor = floor(fx).toInt()
                val x0 = xFloor % cells
                val x1 = (x0 + 1) % cells
                val dx0 = fx - xFloor
                val dx1 = dx0 - 1f
                val tx = fade(dx0)

                val i00 = row0 + x0
                val i10 = row0 + x1
                val i01 = row1 + x0
                val i11 = row1 + x1

                val d00 = gx[i00] * dx0 + gy[i00] * dy0
                val d10 = gx[i10] * dx1 + gy[i10] * dy0
                val d01 = gx[i01] * dx0 + gy[i01] * dy1
                val d11 = gx[i11] * dx1 + gy[i11] * dy1

                val top = d00 + (d10 - d00) * tx
                val bot = d01 + (d11 - d01) * tx
                out[y * size + x] = 0.5f + (top + (bot - top) * ty) * 0.7071f
            }
        }
        return out
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / max(1e-6f, edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun generateCottonFiberArgb(horizontal: Boolean, seed: Int, strength: Float): IntArray {
        val size = TILE_SIZE
        val rand = Mulberry32(seed)
        val raw = FloatArray(size * size) { (rand.nextFloat() + rand.nextFloat()) * 0.5f - 0.5f }
        val pixels = IntArray(size * size)

        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                val fine = raw[idx]
                val streak = if (horizontal) {
                    raw[y * size + ((x - 2 + size) % size)] * 0.15f +
                        raw[y * size + ((x - 1 + size) % size)] * 0.22f +
                        fine * 0.26f +
                        raw[y * size + ((x + 1) % size)] * 0.22f +
                        raw[y * size + ((x + 2) % size)] * 0.15f
                } else {
                    raw[((y - 2 + size) % size) * size + x] * 0.15f +
                        raw[((y - 1 + size) % size) * size + x] * 0.22f +
                        fine * 0.26f +
                        raw[((y + 1) % size) * size + x] * 0.22f +
                        raw[((y + 2) % size) * size + x] * 0.15f
                }
                val v = fine * 0.56f + streak * 0.44f
                pixels[idx] = if (v >= 0f) {
                    val a = min(255, (v * 255f * strength).roundToInt())
                    (a shl 24) or 0x00FFFFFF
                } else {
                    val a = min(255, (abs(v) * 255f * strength * 1.05f).roundToInt())
                    (a shl 24) or (41 shl 16) or (31 shl 8) or 20
                }
            }
        }
        return pixels
    }

    /**
     * Generates the continuous domain-warped 360° organic cellulose pulp scalar field (`128×128`).
     */
    fun generateOrganicPulpBaseField(): FloatArray {
        val size = TILE_SIZE
        val mask = size - 1
        val total = size * size

        val wx1 = periodicGradientNoise(size, 10, 4111)
        val wx2 = periodicGradientNoise(size, 20, 4217)
        val wy1 = periodicGradientNoise(size, 10, 4339)
        val wy2 = periodicGradientNoise(size, 20, 4441)

        val floc1 = periodicGradientNoise(size, 48, 5107)
        val floc2 = periodicGradientNoise(size, 96, 5233)
        val tooth1 = periodicGradientNoise(size, 84, 5381)
        val rand = Mulberry32(5503)

        val isoPulp = FloatArray(total) { i ->
            val floc = floc1[i] * 0.62f + floc2[i] * 0.38f
            val tooth = tooth1[i] * 0.62f + rand.nextFloat() * 0.38f
            floc * 0.60f + tooth * 0.40f
        }

        val warped = FloatArray(total)
        val warpAmp = 9.0f
        for (y in 0 until size) {
            val row = y * size
            for (x in 0 until size) {
                val idx = row + x
                val dx = (wx1[idx] * 0.68f + wx2[idx] * 0.32f - 0.5f) * warpAmp
                val dy = (wy1[idx] * 0.68f + wy2[idx] * 0.32f - 0.5f) * warpAmp

                var sx = (x + dx) % size
                if (sx < 0f) sx += size
                var sy = (y + dy) % size
                if (sy < 0f) sy += size

                val x0 = sx.toInt() and mask
                val y0 = sy.toInt() and mask
                val x1 = (x0 + 1) and mask
                val y1 = (y0 + 1) and mask
                val fx = sx - floor(sx)
                val fy = sy - floor(sy)

                val v00 = isoPulp[y0 * size + x0]
                val v10 = isoPulp[y0 * size + x1]
                val v01 = isoPulp[y1 * size + x0]
                val v11 = isoPulp[y1 * size + x1]

                val top = v00 + (v10 - v00) * fx
                val bot = v01 + (v11 - v01) * fx
                warped[idx] = top + (bot - top) * fy
            }
        }

        val organic = FloatArray(total)
        for (y in 0 until size) {
            val ym = ((y - 1) and mask) * size
            val yc = y * size
            val yp = ((y + 1) and mask) * size
            for (x in 0 until size) {
                val xm = (x - 1) and mask
                val xp = (x + 1) and mask
                organic[yc + x] =
                    (warped[ym + x] + warped[yc + xm] + warped[yc + xp] + warped[yp + x] + warped[yc + x] * 10f) / 14f
            }
        }
        return organic
    }

    /**
     * Encodes the exact empirical percentile rank `r ∈ [0, 1]` of every pixel in the 360° organic
     * cellulose pulp field into an opaque grayscale ARGB bitmap (`R = G = B = rankByte, A = 255`).
     * Storing rank in opaque RGB prevents premultiplied-alpha quantization and enables smooth,
     * continuous per-pixel pulp spatial density transitions (`60% -> 0%`) inside AGSL shaders.
     */
    fun bakePulpRankPixels(organic: FloatArray): IntArray {
        val total = organic.size
        val order = Array(total) { it }
        order.sortWith { a, b -> organic[a].compareTo(organic[b]) }
        val pixels = IntArray(total)
        val denom = total.toFloat()
        for (rankIdx in 0 until total) {
            val rank = (rankIdx + 0.5f) / denom
            val byteVal = (rank * 255f).roundToInt().coerceIn(0, 255)
            pixels[order[rankIdx]] =
                (0xFF shl 24) or (byteVal shl 16) or (byteVal shl 8) or byteVal
        }
        return pixels
    }

    /**
     * Quantile-slices the organic field so exactly `coverage` of pixels are pulp (`alpha > 0`)
     * and `1 - coverage` of pixels are strictly smooth transparent pores (`alpha == 0`).
     */
    fun bakePulpAlphaPixels(organic: FloatArray, sorted: FloatArray, coverage: Float): IntArray {
        val total = organic.size
        val t0 = sorted[((1f - coverage) * (total - 1)).toInt().coerceIn(0, total - 1)]
        val t1 = sorted[((1f - coverage * 0.24f) * (total - 1)).toInt().coerceIn(0, total - 1)]
        return IntArray(total) { i ->
            val v = organic[i]
            val a = if (v <= t0) 0 else (smoothstep(t0, t1, v) * 255f).roundToInt().coerceIn(0, 255)
            (a shl 24) or 0x00FFFFFF
        }
    }

    const val BLUE_NOISE_SIZE = 64

    private fun hash2D(x: Int, y: Int, seed: Int): Float {
        var h = (x * 0x9e3779b1.toInt()) xor (y * 0xc2b2ae3d.toInt()) xor seed
        h = h xor (h ushr 16)
        h *= 0x85ebca6b.toInt()
        h = h xor (h ushr 13)
        h *= 0xc2b2ae35.toInt()
        h = h xor (h ushr 16)
        return (h.toLong() and 0xFFFFFFFFL).toFloat() / 4294967296f
    }

    /**
     * Deterministic 64×64 Ulichney Void-and-Cluster Blue-Noise rank matrix (1:1 port of
     * `@oblatum/ui` `sandblast.ts`). Used to drive inherently progressive dense-to-sparse
     * frosted sandblast micro-grain along progressive blur transitions.
     */
    fun buildBlueNoise64(seed: Int): FloatArray {
        val n = BLUE_NOISE_SIZE * BLUE_NOISE_SIZE
        val energy = FloatArray(n)
        val taken = BooleanArray(n)
        val rank = FloatArray(n)

        for (y in 0 until BLUE_NOISE_SIZE) {
            for (x in 0 until BLUE_NOISE_SIZE) {
                energy[y * BLUE_NOISE_SIZE + x] = hash2D(x, y, seed) * 0.015f
            }
        }

        val rad = 5
        val sigma2 = 2f * 1.65f * 1.65f
        val kSpan = rad * 2 + 1
        val kernel = FloatArray(kSpan * kSpan)
        for (dy in -rad..rad) {
            for (dx in -rad..rad) {
                kernel[(dy + rad) * kSpan + (dx + rad)] =
                    exp(-((dx * dx + dy * dy).toFloat()) / sigma2)
            }
        }

        for (step in 0 until n) {
            var bestIdx = 0
            var bestE = Float.POSITIVE_INFINITY
            for (i in 0 until n) {
                if (!taken[i] && energy[i] < bestE) {
                    bestE = energy[i]
                    bestIdx = i
                }
            }
            taken[bestIdx] = true
            rank[bestIdx] = (step + 0.5f) / n.toFloat()

            val bx = bestIdx and 63
            val by = bestIdx ushr 6
            for (dy in -rad..rad) {
                val ny = (by + dy + BLUE_NOISE_SIZE) and 63
                val rowOff = ny * BLUE_NOISE_SIZE
                val kRow = (dy + rad) * kSpan
                for (dx in -rad..rad) {
                    val nx = (bx + dx + BLUE_NOISE_SIZE) and 63
                    energy[rowOff + nx] += kernel[kRow + (dx + rad)]
                }
            }
        }
        return rank
    }

    /** Packs dual 64×64 Ulichney blue-noise matrices into opaque RGB (`R = bnA`, `G = bnB`). */
    fun bakeBlueNoisePairPixels(): IntArray {
        val bnA = buildBlueNoise64(0x0b1ab001)
        val bnB = buildBlueNoise64(0x0b1ab002)
        return IntArray(bnA.size) { i ->
            val r = (bnA[i] * 255f).roundToInt().coerceIn(0, 255)
            val g = (bnB[i] * 255f).roundToInt().coerceIn(0, 255)
            (0xFF shl 24) or (r shl 16) or (g shl 8) or r
        }
    }

    const val SANDBLAST_FALLBACK_HEIGHT = 256

    /**
     * Exact 1:1 physical-pixel (`1024 -> 256` icon-pack scale, 4× supersampled `512 -> 128`)
     * dual-layer Ulichney Void-and-Cluster sandblast LUT pack.
     * Each array is `128×128` opaque RGB (`A = 0xFF`, zero premultiplied-alpha distortion):
     * - `texA`: `R = t1a`, `G = w1a`, `B = t1b` (Layer 1 ink-absorbing micro-specks, `pitch1 = 4.0 / 4 = 1.0 px`)
     * - `texB`: `R = w1b`, `G = t2a`, `B = w2a` (Layer 1 secondary weight + Layer 2 cotton teeth, `pitch2 = 2.67 / 4 = 0.67 px`)
     * - `texC`: `R = t2b`, `G = w2b`, `B = 0`   (Layer 2 secondary threshold & weight)
     */
    data class SandblastLutPack(
        val texA: IntArray,
        val texB: IntArray,
        val texC: IntArray,
    )

    private class PeriodicDropletField(
        val tA: FloatArray,
        val wA: FloatArray,
        val tB: FloatArray,
        val wB: FloatArray,
    )

    /** Exact periodic port of `design/tools/paper-optics.swift` `buildFrostDropletLayer`. */
    private fun buildPeriodicDropletLayer(
        size: Int,
        cells: Int,
        radMinFactor: Float,
        radMaxFactor: Float,
        edgeSoft: Float,
        bn64: FloatArray,
        seed: Int,
    ): PeriodicDropletField {
        val pitch = size.toFloat() / cells.toFloat()
        val radMin = pitch * radMinFactor
        val radMax = pitch * radMaxFactor
        val total = size * size
        val tA = FloatArray(total) { 2f }
        val wA = FloatArray(total)
        val tB = FloatArray(total) { 2f }
        val wB = FloatArray(total)
        val sizeMask = size - 1

        for (gy in 0 until cells) {
            val bnRow = (gy and 63) shl 6
            for (gx in 0 until cells) {
                val cx = (gx + 0.16f + 0.68f * hash2D(gx, gy, seed xor 0x1111)) * pitch
                val cy = (gy + 0.16f + 0.68f * hash2D(gx, gy, seed xor 0x2222)) * pitch
                val rad = radMin + (radMax - radMin) * hash2D(gx, gy, seed xor 0x3333)
                val thr = (bn64[bnRow or (gx and 63)] + (hash2D(gx, gy, seed xor 0x4444) - 0.5f) * 0.055f)
                    .coerceIn(0.002f, 0.998f)
                val value = 0.84f + 0.30f * hash2D(gx, gy, seed xor 0x5555)
                val innerR = rad * (1f - edgeSoft)
                val x0 = floor(cx - rad - 0.5f).toInt()
                val x1 = ceil(cx + rad + 0.5f).toInt()
                val y0 = floor(cy - rad - 0.5f).toInt()
                val y1 = ceil(cy + rad + 0.5f).toInt()

                for (y in y0..y1) {
                    val dy = y + 0.5f - cy
                    val dy2 = dy * dy
                    val rowOff = (y and sizeMask) * size
                    for (x in x0..x1) {
                        val dx = x + 0.5f - cx
                        val dist = sqrt(dx * dx + dy2)
                        if (dist >= rad) continue
                        val w = (1f - smoothstep(innerR, rad, dist)) * value
                        val pi = rowOff + (x and sizeMask)
                        if (wA[pi] == 0f || thr < tA[pi]) {
                            tB[pi] = tA[pi]
                            wB[pi] = wA[pi]
                            tA[pi] = thr
                            wA[pi] = w
                        } else if (wB[pi] == 0f || thr < tB[pi]) {
                            tB[pi] = thr
                            wB[pi] = w
                        }
                    }
                }
            }
        }
        return PeriodicDropletField(tA, wA, tB, wB)
    }

    /**
     * Bakes the 1:1 `256 px` icon-pack sandblast LUTs by running the exact `paper-optics.swift`
     * dual-pitch droplet generator at `4×` supersampling (`512×512`) and box-aggregating each
     * `4×4` block into two ordered Ulichney activation bins `(tA, wA)` & `(tB, wB)` per physical pixel.
     */
    fun bakeIconPackSandblastLuts(): SandblastLutPack {
        val bnA = buildBlueNoise64(0x0b1ab001)
        val bnB = buildBlueNoise64(0x0b1ab002)
        val hiSize = TILE_SIZE * 4 // 512 (exact 4x supersampling matching 1024 -> 256 icon export)
        val l1 = buildPeriodicDropletLayer(
            size = hiSize,
            cells = TILE_SIZE, // 128 cells => pitch1 = 4.0 on 512 => 1.0 physical px (exact 64x2 wrap)
            radMinFactor = 0.36f,
            radMaxFactor = 0.52f,
            edgeSoft = 0.58f,
            bn64 = bnA,
            seed = 0x5E110001,
        )
        val l2 = buildPeriodicDropletLayer(
            size = hiSize,
            cells = (TILE_SIZE * 3) / 2, // 192 cells => pitch2 = 2.667 on 512 => 0.667 physical px (exact 64x3 wrap)
            radMinFactor = 0.36f,
            radMaxFactor = 0.52f,
            edgeSoft = 0.62f,
            bn64 = bnB,
            seed = 0x5E110001 xor 0x9999AAAA.toInt(),
        )

        val total = TILE_SIZE * TILE_SIZE
        val texA = IntArray(total)
        val texB = IntArray(total)
        val texC = IntArray(total)
        val sampleT = FloatArray(32)
        val sampleW = FloatArray(32)
        val outBin = FloatArray(4)

        fun aggregateBlock(field: PeriodicDropletField, px: Int, py: Int) {
            var count = 0
            val baseX = px * 4
            val baseY = py * 4
            for (sy in 0 until 4) {
                val row = (baseY + sy) * hiSize
                for (sx in 0 until 4) {
                    val pi = row + baseX + sx
                    val wa = field.wA[pi]
                    if (wa > 0f) {
                        sampleT[count] = field.tA[pi]
                        sampleW[count] = wa
                        count++
                    }
                    val wb = field.wB[pi]
                    if (wb > 0f) {
                        sampleT[count] = field.tB[pi]
                        sampleW[count] = wb * 0.5f
                        count++
                    }
                }
            }
            if (count == 0) {
                outBin[0] = 0.99f
                outBin[1] = 0f
                outBin[2] = 0.99f
                outBin[3] = 0f
                return
            }
            // Insertion sort tiny array (count <= 32) by ascending Ulichney activation threshold
            for (i in 1 until count) {
                val kt = sampleT[i]
                val kw = sampleW[i]
                var j = i - 1
                while (j >= 0 && sampleT[j] > kt) {
                    sampleT[j + 1] = sampleT[j]
                    sampleW[j + 1] = sampleW[j]
                    j--
                }
                sampleT[j + 1] = kt
                sampleW[j + 1] = kw
            }
            val mid = max(1, count / 2)
            var sumWA = 0f
            var sumTA = 0f
            for (i in 0 until mid) {
                sumWA += sampleW[i]
                sumTA += sampleT[i] * sampleW[i]
            }
            outBin[0] = (sumTA / max(1e-5f, sumWA)).coerceIn(0f, 1f)
            outBin[1] = ((sumWA / 16f) * 1.45f).coerceIn(0f, 1f)
            if (mid < count) {
                var sumWB = 0f
                var sumTB = 0f
                for (i in mid until count) {
                    sumWB += sampleW[i]
                    sumTB += sampleT[i] * sampleW[i]
                }
                outBin[2] = (sumTB / max(1e-5f, sumWB)).coerceIn(0f, 1f)
                outBin[3] = ((sumWB / 16f) * 1.45f).coerceIn(0f, 1f)
            } else {
                outBin[2] = 0.99f
                outBin[3] = 0f
            }
        }

        fun toByte(v: Float): Int = (v * 255f).roundToInt().coerceIn(0, 255)

        for (py in 0 until TILE_SIZE) {
            val row = py * TILE_SIZE
            for (px in 0 until TILE_SIZE) {
                aggregateBlock(l1, px, py)
                val t1a = toByte(outBin[0])
                val w1a = toByte(outBin[1])
                val t1b = toByte(outBin[2])
                val w1b = toByte(outBin[3])

                aggregateBlock(l2, px, py)
                val t2a = toByte(outBin[0])
                val w2a = toByte(outBin[1])
                val t2b = toByte(outBin[2])
                val w2b = toByte(outBin[3])

                val idx = row + px
                texA[idx] = (0xFF shl 24) or (t1a shl 16) or (w1a shl 8) or t1b
                texB[idx] = (0xFF shl 24) or (w1b shl 16) or (t2a shl 8) or w2a
                texC[idx] = (0xFF shl 24) or (t2b shl 16) or (w2b shl 8)
            }
        }
        return SandblastLutPack(texA, texB, texC)
    }

    /**
     * Pre-bakes a `128×256` 1:1 physical-pixel vertically progressive Ulichney sandblast strip
     * (`d1: 0.96 -> 0.0`, `d2: 0.94 -> 0.0`) for API 24–32 progressive fallback overlays.
     */
    fun bakeProgressiveSandblastFallbackArgb(
        dark: Boolean,
        luts: SandblastLutPack = bakeIconPackSandblastLuts(),
    ): IntArray {
        val w = TILE_SIZE
        val h = SANDBLAST_FALLBACK_HEIGHT
        val pixels = IntArray(w * h)
        val darkPoreRgb = 0x0011161E
        val lightToothRgb = 0x00FFFFFF
        val darkObsidianToothRgb = 0x00DCE4F2
        val maxAlpha = if (dark) 30f else 38f

        for (y in 0 until h) {
            val ny = y.toFloat() / max(1, h - 1).toFloat()
            val t = ((ny - 0.14f) / 0.86f).coerceIn(0f, 1f)
            val eff = 1f - t * t * t * (t * (t * 6f - 15f) + 10f)
            if (eff <= 0.004f) continue

            val d1 = (0.96f * eff.toDouble().pow(1.42).toFloat()).coerceIn(0f, 0.96f)
            val d2 = (0.94f * eff.toDouble().pow(1.82).toFloat()).coerceIn(0f, 0.94f)
            val gate = smoothstep(0f, 0.14f, eff)
            val tileRow = (y and (TILE_SIZE - 1)) * TILE_SIZE

            for (x in 0 until w) {
                val ti = tileRow + x
                val pa = luts.texA[ti]
                val pb = luts.texB[ti]
                val pc = luts.texC[ti]

                val t1a = ((pa ushr 16) and 0xFF) / 255f
                val w1a = ((pa ushr 8) and 0xFF) / 255f
                val t1b = (pa and 0xFF) / 255f
                val w1b = ((pb ushr 16) and 0xFF) / 255f

                val t2a = ((pb ushr 8) and 0xFF) / 255f
                val w2a = (pb and 0xFF) / 255f
                val t2b = ((pc ushr 16) and 0xFF) / 255f
                val w2b = ((pc ushr 8) and 0xFF) / 255f

                val c1 = min(
                    1f,
                    w1a * smoothstep(t1a - 0.032f, t1a + 0.032f, d1) +
                        w1b * smoothstep(t1b - 0.032f, t1b + 0.032f, d1),
                )
                val c2 = min(
                    1f,
                    w2a * smoothstep(t2a - 0.032f, t2a + 0.032f, d2) +
                        w2b * smoothstep(t2b - 0.032f, t2b + 0.032f, d2),
                )
                val grit = (c1 - 0.58f * c2) * gate
                val a = (abs(grit) * maxAlpha * 1.42f).roundToInt().coerceIn(0, 255)
                if (a > 0) {
                    val rgb = if (dark) {
                        if (grit >= 0f) darkObsidianToothRgb else 0x0004060A
                    } else {
                        if (grit >= 0f) darkPoreRgb else lightToothRgb
                    }
                    pixels[y * w + x] = (a shl 24) or rgb
                }
            }
        }
        return pixels
    }

    /**
     * Pre-bakes a `128×256` 1:1 physical-pixel progressive Ulichney sandblast scrim tinted to
     * [tintRgb] (24-bit `0xRRGGBB`), either bottom-up (`0%` top -> dense velvet sand at bottom)
     * or top-down (dense velvet sand at top -> `0%` bottom), for API 24–32 fallbacks and tests.
     */
    fun bakeProgressiveTintedSandblastScrimArgb(
        tintRgb: Int,
        bottomUp: Boolean = true,
        luts: SandblastLutPack = bakeIconPackSandblastLuts(),
        baseMaxAlpha: Float = 0.34f,
        sandMaxAlpha: Float = 0.54f,
        fadeEnd: Float = 0.88f,
        maxTotalAlpha: Float = 0.84f,
    ): IntArray {
        val w = TILE_SIZE
        val h = SANDBLAST_FALLBACK_HEIGHT
        val pixels = IntArray(w * h)
        val cleanRgb = tintRgb and 0x00FFFFFF

        for (y in 0 until h) {
            val ny = if (bottomUp) {
                y.toFloat() / max(1, h - 1).toFloat()
            } else {
                (h - 1 - y).toFloat() / max(1, h - 1).toFloat()
            }
            val t = (ny / max(0.001f, fadeEnd)).coerceIn(0f, 1f)
            val eff = t * t * t * (t * (t * 6f - 15f) + 10f)
            if (eff <= 0.002f) continue

            val d1 = (0.96f * eff.toDouble().pow(1.32).toFloat()).coerceIn(0f, 0.96f)
            val d2 = (0.94f * eff.toDouble().pow(1.72).toFloat()).coerceIn(0f, 0.94f)
            val gate = smoothstep(0f, 0.12f, eff)
            val baseA = baseMaxAlpha * eff.toDouble().pow(1.25).toFloat()
            val tileRow = (y and (TILE_SIZE - 1)) * TILE_SIZE

            for (x in 0 until w) {
                val ti = tileRow + x
                val pa = luts.texA[ti]
                val pb = luts.texB[ti]
                val pc = luts.texC[ti]

                val t1a = ((pa ushr 16) and 0xFF) / 255f
                val w1a = ((pa ushr 8) and 0xFF) / 255f
                val t1b = (pa and 0xFF) / 255f
                val w1b = ((pb ushr 16) and 0xFF) / 255f

                val t2a = ((pb ushr 8) and 0xFF) / 255f
                val w2a = (pb and 0xFF) / 255f
                val t2b = ((pc ushr 16) and 0xFF) / 255f
                val w2b = ((pc ushr 8) and 0xFF) / 255f

                val c1 = min(
                    1f,
                    w1a * smoothstep(t1a - 0.032f, t1a + 0.032f, d1) +
                        w1b * smoothstep(t1b - 0.032f, t1b + 0.032f, d1),
                )
                val c2 = min(
                    1f,
                    w2a * smoothstep(t2a - 0.032f, t2a + 0.032f, d2) +
                        w2b * smoothstep(t2b - 0.032f, t2b + 0.032f, d2),
                )
                val sandCov = (c1 * 0.78f + c2 * 0.36f).coerceIn(0f, 1f)
                val tooth = (c1 - 0.52f * c2) * 0.14f * gate
                val sandA = (sandCov * sandMaxAlpha * (0.35f + 0.65f * eff) + tooth)
                    .coerceIn(0f, 0.92f) * gate
                val totalA = (baseA + sandA * (1f - baseA)).coerceIn(0f, maxTotalAlpha)
                val a = (totalA * 255f).roundToInt().coerceIn(0, 255)
                if (a > 0) {
                    pixels[y * w + x] = (a shl 24) or cleanRgb
                }
            }
        }
        return pixels
    }

    /**
     * Pre-bakes a `128×256` bottom-up 1:1 physical-pixel BLACK progressive sandblast scrim
     * (`#080B11` matte obsidian ink, `0%` transparent at top -> dense velvety sand at bottom)
     * for API 24–32 fallback and unit-test verification of the Home hero & wallpaper card scrims.
     */
    fun bakeProgressiveBlackSandblastScrimArgb(
        luts: SandblastLutPack = bakeIconPackSandblastLuts(),
        baseMaxAlpha: Float = 0.34f,
        sandMaxAlpha: Float = 0.54f,
        fadeEnd: Float = 0.88f,
    ): IntArray = bakeProgressiveTintedSandblastScrimArgb(
        tintRgb = 0x00080B11,
        bottomUp = true,
        luts = luts,
        baseMaxAlpha = baseMaxAlpha,
        sandMaxAlpha = sandMaxAlpha,
        fadeEnd = fadeEnd,
        maxTotalAlpha = 0.84f,
    )
}

/** Process-wide cached Android Bitmaps & density-scaled BitmapShaders for cotton grain, pulp, and sandblast. */
internal object OblatumPaperTextures {
    private val stockBitmap: Bitmap by lazy {
        val px = OblatumProceduralFields.generateCottonFiberArgb(horizontal = true, seed = 1937, strength = 0.24f)
        Bitmap.createBitmap(
            px,
            OblatumProceduralFields.TILE_SIZE,
            OblatumProceduralFields.TILE_SIZE,
            Bitmap.Config.ARGB_8888,
        )
    }

    private val faceBitmap: Bitmap by lazy {
        val px = OblatumProceduralFields.generateCottonFiberArgb(horizontal = false, seed = 1223, strength = 0.27f)
        Bitmap.createBitmap(
            px,
            OblatumProceduralFields.TILE_SIZE,
            OblatumProceduralFields.TILE_SIZE,
            Bitmap.Config.ARGB_8888,
        )
    }

    private val organicPulpField: FloatArray by lazy {
        OblatumProceduralFields.generateOrganicPulpBaseField()
    }

    private val pulpRankBitmap: Bitmap by lazy {
        val px = OblatumProceduralFields.bakePulpRankPixels(organicPulpField)
        Bitmap.createBitmap(
            px,
            OblatumProceduralFields.TILE_SIZE,
            OblatumProceduralFields.TILE_SIZE,
            Bitmap.Config.ARGB_8888,
        )
    }

    private val sandblastLuts: OblatumProceduralFields.SandblastLutPack by lazy {
        OblatumProceduralFields.bakeIconPackSandblastLuts()
    }

    private val sandblastLutABitmap: Bitmap by lazy {
        Bitmap.createBitmap(
            sandblastLuts.texA,
            OblatumProceduralFields.TILE_SIZE,
            OblatumProceduralFields.TILE_SIZE,
            Bitmap.Config.ARGB_8888,
        )
    }

    private val sandblastLutBBitmap: Bitmap by lazy {
        Bitmap.createBitmap(
            sandblastLuts.texB,
            OblatumProceduralFields.TILE_SIZE,
            OblatumProceduralFields.TILE_SIZE,
            Bitmap.Config.ARGB_8888,
        )
    }

    private val sandblastLutCBitmap: Bitmap by lazy {
        Bitmap.createBitmap(
            sandblastLuts.texC,
            OblatumProceduralFields.TILE_SIZE,
            OblatumProceduralFields.TILE_SIZE,
            Bitmap.Config.ARGB_8888,
        )
    }

    private val blackSandblastScrimBitmap: Bitmap by lazy {
        Bitmap.createBitmap(
            OblatumProceduralFields.bakeProgressiveBlackSandblastScrimArgb(luts = sandblastLuts),
            OblatumProceduralFields.TILE_SIZE,
            OblatumProceduralFields.SANDBLAST_FALLBACK_HEIGHT,
            Bitmap.Config.ARGB_8888,
        )
    }

    private data class TintedScrimKey(val rgb: Int, val bottomUp: Boolean, val dense: Boolean)

    private val tintedSandblastScrimCache = object : LruCache<TintedScrimKey, Bitmap>(16) {}

    private val cachedSandblastLutAShader: BitmapShader by lazy {
        BitmapShader(sandblastLutABitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val cachedSandblastLutBShader: BitmapShader by lazy {
        BitmapShader(sandblastLutBBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val cachedSandblastLutCShader: BitmapShader by lazy {
        BitmapShader(sandblastLutCBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    private val pulpBitmaps: Map<PulpDensity, Bitmap> by lazy {
        val organic = organicPulpField
        val sorted = organic.copyOf().also { it.sort() }
        PulpDensity.entries.associateWith { tier ->
            val px = OblatumProceduralFields.bakePulpAlphaPixels(organic, sorted, tier.coverage)
            Bitmap.createBitmap(
                px,
                OblatumProceduralFields.TILE_SIZE,
                OblatumProceduralFields.TILE_SIZE,
                Bitmap.Config.ARGB_8888,
            )
        }
    }

    fun stockGrainShader(density: Float): BitmapShader =
        BitmapShader(stockBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            val scale = density.coerceAtLeast(1f)
            setLocalMatrix(Matrix().apply { setScale(scale, scale) })
        }

    fun faceGrainShader(density: Float): BitmapShader =
        BitmapShader(faceBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            val scale = density.coerceAtLeast(1f)
            setLocalMatrix(Matrix().apply { setScale(scale, scale) })
        }

    /** Continuous empirical-rank 360° organic cellulose pulp shader for floating vellum. */
    fun pulpRankShader(displayDensity: Float): BitmapShader =
        BitmapShader(pulpRankBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            val scale = displayDensity.coerceAtLeast(1f)
            setLocalMatrix(Matrix().apply { setScale(scale, scale) })
        }

    /** 1:1 physical-pixel (ZERO upscaling!) icon-pack 256 px sandblast LUT shaders (`128×128` seamless periodic). */
    fun sandblastLutAShader(): BitmapShader = cachedSandblastLutAShader

    fun sandblastLutBShader(): BitmapShader = cachedSandblastLutBShader

    fun sandblastLutCShader(): BitmapShader = cachedSandblastLutCShader

    private fun safeFallbackScaleY(heightPx: Float): Float =
        if (heightPx.isFinite()) {
            (heightPx / OblatumProceduralFields.SANDBLAST_FALLBACK_HEIGHT.toFloat())
                .coerceIn(0.01f, 64f)
        } else {
            1f
        }

    /**
     * 1:1 horizontal physical-pixel progressive sandblast scrim tinted to [tintRgb] (API 24–32
     * fallback for progressive top/bottom chrome bars and arbitrary tinted sandblast masks).
     */
    fun tintedSandblastScrimFallbackShader(
        tintRgb: Int,
        bottomUp: Boolean,
        scrimHeightPx: Float,
        dense: Boolean = false,
    ): BitmapShader {
        val cleanRgb = tintRgb and 0x00FFFFFF
        val bmp = if (cleanRgb == 0x00080B11 && bottomUp && !dense) {
            blackSandblastScrimBitmap
        } else {
            val key = TintedScrimKey(cleanRgb, bottomUp, dense)
            synchronized(tintedSandblastScrimCache) {
                tintedSandblastScrimCache.get(key) ?: run {
                    val px = OblatumProceduralFields.bakeProgressiveTintedSandblastScrimArgb(
                        tintRgb = cleanRgb,
                        bottomUp = bottomUp,
                        luts = sandblastLuts,
                        baseMaxAlpha = if (dense) 0.78f else 0.34f,
                        sandMaxAlpha = if (dense) 0.80f else 0.54f,
                        fadeEnd = if (dense) 0.84f else 0.88f,
                        maxTotalAlpha = if (dense) 0.96f else 0.84f,
                    )
                    Bitmap.createBitmap(
                        px,
                        OblatumProceduralFields.TILE_SIZE,
                        OblatumProceduralFields.SANDBLAST_FALLBACK_HEIGHT,
                        Bitmap.Config.ARGB_8888,
                    ).also { tintedSandblastScrimCache.put(key, it) }
                }
            }
        }
        return BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(1f, safeFallbackScaleY(scrimHeightPx)) })
        }
    }

    private val prewarmStarted = AtomicBoolean(false)

    /**
     * Offloads procedural Blue-Noise LUTs (`sandblastLuts`), cotton fibers, and organic pulp
     * bitmap baking to a low-priority background thread so first-frame Compose rendering stays
     * stall-free on mid-range hardware.
     */
    fun prewarmAsync() {
        if (!prewarmStarted.compareAndSet(false, true)) return
        Thread(
            {
                runCatching {
                    stockBitmap
                    faceBitmap
                    pulpRankBitmap
                    pulpBitmaps
                    sandblastLutABitmap
                    sandblastLutBBitmap
                    sandblastLutCBitmap
                }
            },
            "oblatum-optics-prewarm",
        ).apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
            start()
        }
    }

    fun pulpMaskShader(densityTier: PulpDensity, displayDensity: Float): BitmapShader {
        val bmp = pulpBitmaps.getValue(densityTier)
        return BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            val scale = displayDensity.coerceAtLeast(1f)
            setLocalMatrix(Matrix().apply { setScale(scale, scale) })
        }
    }
}
