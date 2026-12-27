package com.oblatum.iconpack.ui.miuix

import dev.jahir.blueprint.extensions.IconPreviewBackdropMode
import dev.jahir.blueprint.extensions.IconPreviewBackdropPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OblatumPaperOpticsTest {

    @Test
    fun goldStandardV2_xuanWhiteConvergesAt80PercentCap() {
        val alpha = OblatumColorMath.suggestRicePaperAlpha(0xFFF5F5F5.toInt(), darkTheme = false)
        assertEquals(0.80f, alpha, 0.015f)
    }

    @Test
    fun goldStandardV2_darkObsidianEnforcesDarkroomBand() {
        val alpha = OblatumColorMath.suggestRicePaperAlpha(0xFF222630.toInt(), darkTheme = true)
        assertTrue("Expected obsidian rice alpha in [0.075, 0.090], got $alpha", alpha in 0.075f..0.090f)
    }

    @Test
    fun goldStandardV2_vividPrimaryRespectsChromaAndDeltaLCeiling() {
        val baseArgb = 0xFF1677FF.toInt()
        val alpha = OblatumColorMath.suggestRicePaperAlpha(baseArgb, darkTheme = false)
        assertTrue("Expected mid-vivid primary alpha in [0.14, 0.28], got $alpha", alpha in 0.14f..0.28f)
        val base = OblatumColorMath.measureColor(OblatumColorMath.rgbFromArgb(baseArgb))
        val comp = OblatumColorMath.measureColor(
            OblatumColorMath.overlayWhite(OblatumColorMath.rgbFromArgb(baseArgb), alpha.toDouble()),
        )
        assertTrue("ΔL* must stay <= 10.1, got ${comp.lightness - base.lightness}", comp.lightness - base.lightness <= 10.1)
        assertTrue("Chroma retention must stay >= 79%, got ${comp.chroma / base.chroma}", comp.chroma >= base.chroma * 0.79)
    }

    @Test
    fun autoSandblast_polarityMatchesLuminanceBranches() {
        assertEquals(SandblastTone.LIGHTEN, OblatumColorMath.resolveAutoSandblastTone(0xFF222630.toInt()))
        assertEquals(SandblastTone.DEEPEN, OblatumColorMath.resolveAutoSandblastTone(0xFFF5F5F5.toInt()))
        assertEquals(SandblastTone.LIGHTEN, OblatumColorMath.resolveAutoSandblastTone(0xFF3570AA.toInt()))
        assertEquals(SandblastTone.DEEPEN, OblatumColorMath.resolveAutoSandblastTone(0xFFF9D520.toInt()))
    }

    @Test
    fun organicPulpQuantiles_hitExactCoverageTiers() {
        val organic = OblatumProceduralFields.generateOrganicPulpBaseField()
        val sorted = organic.copyOf().also { it.sort() }
        val total = organic.size.toFloat()

        for (tier in PulpDensity.entries) {
            val pixels = OblatumProceduralFields.bakePulpAlphaPixels(organic, sorted, tier.coverage)
            val nonZero = pixels.count { (it ushr 24) > 0 }
            val actualCoverage = nonZero / total
            assertEquals(
                "Coverage mismatch for $tier",
                tier.coverage,
                actualCoverage,
                0.015f,
            )
        }
    }

    @Test
    fun pulpRankTexture_supportsContinuousProgressiveDensitySlicing() {
        val organic = OblatumProceduralFields.generateOrganicPulpBaseField()
        val rankPixels = OblatumProceduralFields.bakePulpRankPixels(organic)
        val total = rankPixels.size.toFloat()

        // Verify opaque RGB storage (no alpha premultiplication loss)
        assertTrue(rankPixels.all { (it ushr 24) == 0xFF })

        // Verify slicing the rank field at arbitrary progressive fade levels yields exact coverage
        for (targetCov in listOf(0.60f, 0.40f, 0.20f, 0.08f, 0.0f)) {
            val active = if (targetCov <= 0.004f) {
                0
            } else {
                val threshold = 1f - targetCov
                rankPixels.count { px ->
                    val rank = ((px ushr 16) and 0xFF) / 255f
                    rank > threshold
                }
            }
            assertEquals(
                "Dynamic rank coverage mismatch at $targetCov",
                targetCov,
                active / total,
                0.015f,
            )
        }
    }

    @Test
    fun defaultVellumPreset_usesFineCottonWhisper() {
        assertEquals(OblatumVellumPreset.COTTON_WHISPER, OblatumVellumPreset.fromKey(null))
        assertEquals(OblatumVellumPreset.COTTON_WHISPER, OblatumVellumPreset.fromKey("unknown"))
    }

    @Test
    fun blueNoisePair_isUniformAndExactSizeForProgressiveSandblast() {
        val pixels = OblatumProceduralFields.bakeBlueNoisePairPixels()
        assertEquals(64 * 64, pixels.size)
        assertTrue(pixels.all { (it ushr 24) == 0xFF })
        val lowHalfA = pixels.count { ((it ushr 16) and 0xFF) < 128 }
        val lowHalfB = pixels.count { ((it ushr 8) and 0xFF) < 128 }
        assertTrue("Expected balanced bnA rank distribution, got $lowHalfA", lowHalfA in 1950..2150)
        assertTrue("Expected balanced bnB rank distribution, got $lowHalfB", lowHalfB in 1950..2150)
    }

    @Test
    fun oblatumSkyCyanPrimary_respectsIconHueAndDarkroomMineralChroma() {
        val lightMetrics = OblatumColorMath.measureColor(OblatumColorMath.rgbFromArgb(0xFF0A88B4.toInt()))
        val darkMetrics = OblatumColorMath.measureColor(OblatumColorMath.rgbFromArgb(0xFF4AB4DA.toInt()))
        assertTrue("Light sky-cyan hue should align near #41C6F0 (223.5deg), got ${lightMetrics.hue}", lightMetrics.hue in 215.0..238.0)
        assertTrue("Dark mineral sky-cyan hue should align near #41C6F0 (223.5deg), got ${darkMetrics.hue}", darkMetrics.hue in 215.0..235.0)
        assertTrue("Dark mineral sky-cyan chroma must stay <= 0.145, got ${darkMetrics.chroma}", darkMetrics.chroma in 0.095..0.145)
    }

    @Test
    fun iconPackSandblastLuts_deliver1to1HighDensityAndProgressiveThinning() {
        val luts = OblatumProceduralFields.bakeIconPackSandblastLuts()
        val total = OblatumProceduralFields.TILE_SIZE * OblatumProceduralFields.TILE_SIZE
        assertEquals(total, luts.texA.size)
        assertEquals(total, luts.texB.size)
        assertEquals(total, luts.texC.size)
        assertTrue(luts.texA.all { (it ushr 24) == 0xFF })
        assertTrue(luts.texB.all { (it ushr 24) == 0xFF })
        assertTrue(luts.texC.all { (it ushr 24) == 0xFF })

        fun activeFraction(density: Float): Float {
            var active = 0
            for (i in 0 until total) {
                val pa = luts.texA[i]
                val pb = luts.texB[i]
                val t1a = ((pa ushr 16) and 0xFF) / 255f
                val w1a = ((pa ushr 8) and 0xFF) / 255f
                val t1b = (pa and 0xFF) / 255f
                val w1b = ((pb ushr 16) and 0xFF) / 255f
                if ((w1a > 0.02f && density > t1a) || (w1b > 0.02f && density > t1b)) {
                    active++
                }
            }
            return active.toFloat() / total.toFloat()
        }

        val full = activeFraction(0.96f)
        val mid = activeFraction(0.45f)
        val low = activeFraction(0.12f)
        val zero = activeFraction(0.0f)

        assertTrue("Peak 0.96 density must cover >= 88% of physical pixels, got $full", full >= 0.88f)
        assertTrue("Mid density must be strictly between low and full ($low < $mid < $full)", mid in (low + 0.15f)..(full - 0.15f))
        assertTrue("Low density should be sparse (< 0.25), got $low", low in 0.05f..0.25f)
        assertEquals(0f, zero, 0.001f)
    }

    @Test
    fun progressiveSandblastFallback_isDenseAtTopAndFullyClearAtBottom() {
        val pixels = OblatumProceduralFields.bakeProgressiveSandblastFallbackArgb(dark = false)
        val w = OblatumProceduralFields.TILE_SIZE
        val h = OblatumProceduralFields.SANDBLAST_FALLBACK_HEIGHT
        assertEquals(w * h, pixels.size)

        fun bandNonZeroRatio(yStart: Int, yEnd: Int): Float {
            var active = 0
            var count = 0
            for (y in yStart until yEnd) {
                for (x in 0 until w) {
                    if ((pixels[y * w + x] ushr 24) > 0) active++
                    count++
                }
            }
            return active.toFloat() / count.toFloat()
        }

        val topRatio = bandNonZeroRatio(0, 32)
        val midRatio = bandNonZeroRatio(128, 160)
        val botRatio = bandNonZeroRatio(h - 16, h)

        assertTrue("Top band must be densely populated (>= 0.80), got $topRatio", topRatio >= 0.80f)
        assertTrue("Mid band must visibly thin below top ($midRatio < $topRatio)", midRatio < topRatio - 0.10f)
        assertTrue("Bottom band must fade to near-zero (<= 0.05), got $botRatio", botRatio <= 0.05f)
    }

    @Test
    fun blackProgressiveSandblastScrim_isClearAtTopAndDenseMatteObsidianAtBottom() {
        val pixels = OblatumProceduralFields.bakeProgressiveBlackSandblastScrimArgb()
        val w = OblatumProceduralFields.TILE_SIZE
        val h = OblatumProceduralFields.SANDBLAST_FALLBACK_HEIGHT
        assertEquals(w * h, pixels.size)

        fun bandMeanAlpha(yStart: Int, yEnd: Int): Float {
            var sum = 0L
            var count = 0
            for (y in yStart until yEnd) {
                for (x in 0 until w) {
                    sum += (pixels[y * w + x] ushr 24)
                    count++
                }
            }
            return (sum.toFloat() / count.toFloat()) / 255f
        }

        val topAlpha = bandMeanAlpha(0, 16)
        val midAlpha = bandMeanAlpha(120, 152)
        val botAlpha = bandMeanAlpha(h - 32, h)

        assertTrue("Top edge must stay crystal clear (<= 0.02), got $topAlpha", topAlpha <= 0.02f)
        assertTrue("Mid scrim must ramp smoothly ($topAlpha < $midAlpha < $botAlpha)", midAlpha in 0.14f..0.48f)
        assertTrue("Bottom scrim must deliver rich matte obsidian readability (0.50..0.78), got $botAlpha", botAlpha in 0.50f..0.78f)
    }

    @Test
    fun iconPreviewBackdropPrefs_cyclesAndParsesUniformlyAcrossStyles() {
        assertEquals(IconPreviewBackdropMode.WALLPAPER, IconPreviewBackdropMode.fromKey("wallpaper"))
        assertEquals(IconPreviewBackdropMode.LIGHT, IconPreviewBackdropMode.fromKey("light"))
        assertEquals(IconPreviewBackdropMode.DARK, IconPreviewBackdropMode.fromKey("dark"))
        assertNull(IconPreviewBackdropMode.fromKey("invalid"))
        assertNull(IconPreviewBackdropMode.fromKey(null))

        assertEquals(
            IconPreviewBackdropMode.LIGHT,
            IconPreviewBackdropPrefs.cycleNext(IconPreviewBackdropMode.WALLPAPER, hasWallpaper = true),
        )
        assertEquals(
            IconPreviewBackdropMode.DARK,
            IconPreviewBackdropPrefs.cycleNext(IconPreviewBackdropMode.LIGHT, hasWallpaper = true),
        )
        assertEquals(
            IconPreviewBackdropMode.WALLPAPER,
            IconPreviewBackdropPrefs.cycleNext(IconPreviewBackdropMode.DARK, hasWallpaper = true),
        )
        assertEquals(
            IconPreviewBackdropMode.LIGHT,
            IconPreviewBackdropPrefs.cycleNext(IconPreviewBackdropMode.DARK, hasWallpaper = false),
        )
    }

    @Test
    fun tintedProgressiveSandblastScrim_supportsBothTopDownAndBottomUpOrientations() {
        val luts = OblatumProceduralFields.bakeIconPackSandblastLuts()
        val w = OblatumProceduralFields.TILE_SIZE
        val h = OblatumProceduralFields.SANDBLAST_FALLBACK_HEIGHT
        val canvasRgb = 0x00E5E8EE

        val topDown = OblatumProceduralFields.bakeProgressiveTintedSandblastScrimArgb(
            tintRgb = canvasRgb,
            bottomUp = false,
            luts = luts,
            baseMaxAlpha = 0.78f,
            sandMaxAlpha = 0.80f,
            fadeEnd = 0.84f,
            maxTotalAlpha = 0.96f,
        )
        val bottomUp = OblatumProceduralFields.bakeProgressiveTintedSandblastScrimArgb(
            tintRgb = canvasRgb,
            bottomUp = true,
            luts = luts,
            baseMaxAlpha = 0.78f,
            sandMaxAlpha = 0.80f,
            fadeEnd = 0.84f,
            maxTotalAlpha = 0.96f,
        )

        fun avgAlpha(px: IntArray, row: Int): Double =
            (0 until w).map { x -> ((px[row * w + x] ushr 24) and 0xFF) / 255.0 }.average()

        fun rowAlphaSpan(px: IntArray, row: Int): Double {
            val alphas = (0 until w).map { x -> ((px[row * w + x] ushr 24) and 0xFF) / 255.0 }
            return (alphas.maxOrNull() ?: 0.0) - (alphas.minOrNull() ?: 0.0)
        }

        // Top-down: dense at top (row 0), crystal-clear at bottom (row h - 1)
        assertTrue("top-down dense top >= 0.80", avgAlpha(topDown, 0) >= 0.80)
        assertTrue("top-down clear bottom <= 0.01", avgAlpha(topDown, h - 1) <= 0.01)

        // Bottom-up: crystal-clear at top (row 0), dense at bottom (row h - 1)
        assertTrue("bottom-up clear top <= 0.01", avgAlpha(bottomUp, 0) <= 0.01)
        assertTrue("bottom-up dense bottom >= 0.80", avgAlpha(bottomUp, h - 1) >= 0.80)

        // Transition band must exhibit genuine 1:1 physical-pixel Ulichney grain variation
        assertTrue("mid-band top-down grain span >= 0.12", rowAlphaSpan(topDown, h / 2) >= 0.12)
        assertTrue("mid-band bottom-up grain span >= 0.12", rowAlphaSpan(bottomUp, h / 2) >= 0.12)

        // Every non-transparent pixel must preserve exact tint RGB without color shift
        for (p in bottomUp) {
            if (((p ushr 24) and 0xFF) > 0) {
                assertEquals(canvasRgb, p and 0x00FFFFFF)
            }
        }
    }
}
