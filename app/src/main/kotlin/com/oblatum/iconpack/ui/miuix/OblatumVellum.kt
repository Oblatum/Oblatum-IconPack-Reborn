package com.oblatum.iconpack.ui.miuix

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader as AndroidRuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.SquircleDefaults
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils

/** Continuous G2 squircle Shape built on Miuix's exact `addSquircleRect` geometry & extension. */
internal class OblatumSquircleShape(
    private val cornerRadius: Dp,
    private val topOnly: Boolean = false,
    private val bottomOnly: Boolean = false,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { cornerRadius.toPx() }.coerceAtMost(minOf(size.width, size.height) * 0.5f)
        val path = buildOblatumPath(
            width = size.width,
            height = size.height,
            cornerRadiusPx = r,
            isCircleOrPill = false,
            topOnly = topOnly,
            bottomOnly = bottomOnly,
            insetPx = 0f,
        )
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean =
        other is OblatumSquircleShape &&
            cornerRadius == other.cornerRadius &&
            topOnly == other.topOnly &&
            bottomOnly == other.bottomOnly

    override fun hashCode(): Int {
        var result = cornerRadius.hashCode()
        result = 31 * result + topOnly.hashCode()
        result = 31 * result + bottomOnly.hashCode()
        return result
    }
}

/**
 * Builds the exact contour Path (matching Miuix's G2 squircle or true circular pill) inset cleanly
 * by [insetPx] so edge lighting follows the clipped boundary with zero circular-vs-squircle gap.
 */
internal fun buildOblatumPath(
    width: Float,
    height: Float,
    cornerRadiusPx: Float,
    isCircleOrPill: Boolean,
    topOnly: Boolean = false,
    bottomOnly: Boolean = false,
    insetPx: Float = 0f,
): Path {
    val w = (width - insetPx * 2f).coerceAtLeast(0f)
    val h = (height - insetPx * 2f).coerceAtLeast(0f)
    val path = Path()
    if (w <= 0f || h <= 0f) return path

    val r = if (isCircleOrPill) {
        minOf(w, h) * 0.5f
    } else {
        (cornerRadiusPx - insetPx).coerceIn(0f, minOf(w, h) * 0.5f)
    }

    if (isCircleOrPill) {
        path.addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = insetPx,
                top = insetPx,
                right = insetPx + w,
                bottom = insetPx + h,
                cornerRadius = CornerRadius(r, r),
            ),
        )
    } else {
        val tl = if (bottomOnly) 0f else r
        val tr = if (bottomOnly) 0f else r
        val br = if (topOnly) 0f else r
        val bl = if (topOnly) 0f else r
        path.addSquircleRect(
            width = w,
            height = h,
            topLeft = tl,
            topRight = tr,
            bottomRight = br,
            bottomLeft = bl,
            extension = SquircleDefaults.Extension,
            squircleEnabled = true,
        )
        if (insetPx != 0f) {
            path.translate(Offset(insetPx, insetPx))
        }
    }
    return path
}

/**
 * Draws a single continuous Oblatum cut-paper directional edge stroke along the exact clipped path:
 * soft overhead top breath -> clean zero-glare sides -> feather-thin bottom die-cut paper core.
 * Strictly zero circular-vs-squircle artifacts and zero wireframe box look.
 */
internal fun DrawScope.drawCutPaperEdge(
    path: Path,
    cornerRadiusPx: Float,
    topColor: Color,
    sideColor: Color,
    bottomColor: Color,
    strokeWidthPx: Float,
) {
    val h = size.height.coerceAtLeast(1f)
    val topFadePx = minOf(maxOf(cornerRadiusPx * 0.48f, 3.dp.toPx()), h * 0.22f)
    val botFadePx = minOf(maxOf(cornerRadiusPx * 0.44f, 3.dp.toPx()), h * 0.22f)
    val topStop = (topFadePx / h).coerceIn(0.02f, 0.24f)
    val botStop = (1f - botFadePx / h).coerceIn(0.76f, 0.98f)
    val edgeBrush = Brush.verticalGradient(
        0.00f to topColor,
        topStop to sideColor,
        botStop to sideColor,
        1.00f to bottomColor,
        startY = 0f,
        endY = h,
    )
    drawPath(
        path = path,
        brush = edgeBrush,
        style = Stroke(width = strokeWidthPx),
    )
}

/**
 * Matte die-cut Xuan translucent rice-paper contour drawn along the exact G2 squircle or pill path
 * ABOVE the backdrop (strictly zero double rings, zero side border glare, zero glass bezel).
 */
private fun DrawScope.drawMatteVellumContour(
    cornerRadiusPx: Float,
    dark: Boolean,
    isCircleOrPill: Boolean,
    topOnly: Boolean,
    presence: Float = 1f,
) {
    val safePresence = presence.coerceIn(0f, 1f)
    if (safePresence <= 0.01f) return
    val p = OblatumPaperPalette
    val topHi = (if (dark) p.DarkVellumTopHighlight else p.LightVellumTopHighlight).let {
        it.copy(alpha = (it.alpha * safePresence).coerceIn(0f, 1f))
    }
    val bottomCore = if (topOnly) {
        Color.Transparent
    } else {
        (if (dark) p.DarkVellumBottomCore else p.LightVellumBottomCore).let {
            it.copy(alpha = (it.alpha * 0.78f * safePresence).coerceIn(0f, 1f))
        }
    }

    val strokePx = 0.65.dp.toPx()
    val effectiveRadius = if (isCircleOrPill) minOf(size.width, size.height) * 0.5f else cornerRadiusPx
    val path = buildOblatumPath(
        width = size.width,
        height = size.height,
        cornerRadiusPx = cornerRadiusPx,
        isCircleOrPill = isCircleOrPill,
        topOnly = topOnly,
        insetPx = strokePx * 0.5f,
    )
    drawCutPaperEdge(
        path = path,
        cornerRadiusPx = effectiveRadius,
        topColor = topHi,
        sideColor = Color.Transparent,
        bottomColor = bottomCore,
        strokeWidthPx = strokePx,
    )
}

/**
 * Isolated API 33+ AGSL Floating Translucent Rice Paper renderer.
 * Keeping `miuix-blur`, `RuntimeShader`, and `RenderEffect` strictly inside this `@RequiresApi(33)`
 * class prevents ART class verification issues on Android 7–12 (API 24–32).
 */
@Keep
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal object OblatumVellumApi33 {
    /**
     * 13-tap separable 1D progressive Gaussian blur (`uAxis = (1,0)` then `(0,1)`).
     * Local blur radius `r = uBaseBlurPx * eff(y)` tapers smoothly with a C2 quintic curve down
     * to `0.0 px` at the bottom fade edge, eliminating any blur cutoff seam on collapsing top bars.
     */
    private const val OBLATUM_PROG_BLUR_1D_AGSL = """
        uniform shader content;
        uniform float2 uSize;
        uniform float2 uAxis;
        uniform float uBaseBlurPx;
        uniform float uFadeStart;
        uniform float uPresence;
        uniform float uInvertY;

        float quinticFade(float y, float height, float fadeStart, float invertY) {
            float effY = (invertY > 0.5) ? (height - y) : y;
            float ny = clamp(effY / max(1.0, height), 0.0, 1.0);
            float t = clamp((ny - fadeStart) / max(0.001, 1.0 - fadeStart), 0.0, 1.0);
            return 1.0 - t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
        }

        half4 sampleSafe(float2 p) {
            float2 c = clamp(p, float2(0.5), max(float2(0.5), uSize - float2(0.5)));
            half4 s = content.eval(c);
            if (s.a > 0.0039 && s.a < 0.996) {
                return half4(s.rgb / s.a, 1.0);
            }
            return s;
        }

        half4 main(float2 coord) {
            float eff = clamp(uPresence, 0.0, 1.0) * quinticFade(coord.y, uSize.y, uFadeStart, uInvertY);
            float r = uBaseBlurPx * eff;
            if (r <= 0.12) {
                return sampleSafe(coord);
            }

            float2 d1 = uAxis * (r * 0.22);
            float2 d2 = uAxis * (r * 0.44);
            float2 d3 = uAxis * (r * 0.66);
            float2 d4 = uAxis * (r * 0.88);
            float2 d5 = uAxis * (r * 1.10);
            float2 d6 = uAxis * (r * 1.35);

            float3 acc = float3(sampleSafe(coord).rgb) * 0.15445;
            acc += (float3(sampleSafe(coord + d1).rgb) + float3(sampleSafe(coord - d1).rgb)) * 0.14362;
            acc += (float3(sampleSafe(coord + d2).rgb) + float3(sampleSafe(coord - d2).rgb)) * 0.11548;
            acc += (float3(sampleSafe(coord + d3).rgb) + float3(sampleSafe(coord - d3).rgb)) * 0.08030;
            acc += (float3(sampleSafe(coord + d4).rgb) + float3(sampleSafe(coord - d4).rgb)) * 0.04827;
            acc += (float3(sampleSafe(coord + d5).rgb) + float3(sampleSafe(coord - d5).rgb)) * 0.02510;
            acc += (float3(sampleSafe(coord + d6).rgb) + float3(sampleSafe(coord - d6).rgb)) * 0.01001;
            return half4(half3(acc), 1.0);
        }
    """

    /**
     * Single-pass AGSL 360° Non-Woven Organic Cellulose Pulp Optical Shader with continuous
     * dynamic pulp density (`uTargetCoverage * eff`) & smoothly tapering pulp scatter radius
     * (`uDeltaPx * eff`):
     * - Smooth pores (`rank <= 1 - localCov`): 100% untouched clarity (`0.5dp` sheer stays crisp)
     * - Progressive transition zone: BOTH pulp spatial coverage (`60% -> 0%`) AND localized pulp
     *   blur radius (`deltaPx -> 0px`) dissolve smoothly together like hand-deckled Xuan paper!
     * - Midtone-gated warm Xuan / obsidian cellulose thickening (`5%–12%` light / `3.7%–8.8%` dark)
     */
    private const val OBLATUM_VELLUM_AGSL = """
        uniform shader content;
        uniform shader pulpRank;
        uniform float2 uSize;
        uniform float uDeltaPx;
        uniform float uTargetCoverage;
        uniform float4 uMistColor;
        uniform float4 uPulpColor;
        uniform float uSaturation;
        uniform float uProgressive;
        uniform float uFadeStart;
        uniform float uPresence;

        float quinticFade(float y, float height, float fadeStart) {
            float ny = clamp(y / max(1.0, height), 0.0, 1.0);
            float t = clamp((ny - fadeStart) / max(0.001, 1.0 - fadeStart), 0.0, 1.0);
            return 1.0 - t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
        }

        half4 sampleSafe(float2 p) {
            float2 c = clamp(p, float2(0.5), max(float2(0.5), uSize - float2(0.5)));
            half4 s = content.eval(c);
            if (s.a > 0.0039 && s.a < 0.996) {
                return half4(s.rgb / s.a, 1.0);
            }
            return s;
        }

        half4 main(float2 coord) {
            half4 base = sampleSafe(coord);
            float eff = clamp(uPresence, 0.0, 1.0);
            if (uProgressive > 0.5) {
                eff *= quinticFade(coord.y, uSize.y, uFadeStart);
            }
            if (eff <= 0.002) {
                return base;
            }

            // Smoothly taper physical pulp spatial density (e.g. 60% -> 40% -> 20% -> 0%)
            float localCov = clamp(uTargetCoverage * eff, 0.0, 0.95);
            float m = 0.0;
            if (localCov > 0.004) {
                float rank = float(pulpRank.eval(coord).r);
                float t0 = 1.0 - localCov;
                float t1 = 1.0 - localCov * 0.24;
                m = smoothstep(t0, max(t0 + 0.002, t1), rank);
            }

            float3 col = float3(base.rgb);

            // Smoothly taper localized pulp scatter radius together with density (zero blur ghosting!)
            float localDelta = uDeltaPx * eff;
            if (m > 0.004 && localDelta > 0.15) {
                float r1 = localDelta * 0.54;
                float r2 = localDelta;
                float3 acc = col * 0.18;
                acc += float3(sampleSafe(coord + float2( 0.924,  0.383) * r1).rgb) * 0.11;
                acc += float3(sampleSafe(coord + float2(-0.383,  0.924) * r1).rgb) * 0.11;
                acc += float3(sampleSafe(coord + float2(-0.924, -0.383) * r1).rgb) * 0.11;
                acc += float3(sampleSafe(coord + float2( 0.383, -0.924) * r1).rgb) * 0.11;
                acc += float3(sampleSafe(coord + float2( 0.707, -0.707) * r2).rgb) * 0.095;
                acc += float3(sampleSafe(coord + float2( 0.707,  0.707) * r2).rgb) * 0.095;
                acc += float3(sampleSafe(coord + float2(-0.707,  0.707) * r2).rgb) * 0.095;
                acc += float3(sampleSafe(coord + float2(-0.707, -0.707) * r2).rgb) * 0.095;

                // Blend gently by local pulp thickness (radius already smoothly tapers with eff)
                float scatterWeight = clamp(m * smoothstep(0.0, 0.22, eff), 0.0, 1.0);
                col = mix(col, acc, scatterWeight);

                float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
                float midGate = smoothstep(0.06, 0.22, luma) * (1.0 - smoothstep(0.84, 0.98, luma));
                float pulpAlpha = uPulpColor.a * m * eff * mix(0.42, 1.0, midGate);
                col = mix(col, uPulpColor.rgb, pulpAlpha);
            }

            float y = dot(col, float3(0.2126, 0.7152, 0.0722));
            float sat = mix(1.0, uSaturation, eff);
            col = mix(float3(y), col, sat);

            float mistA = uMistColor.a * eff;
            col = mix(col, uMistColor.rgb, mistA);

            return half4(half3(col), 1.0);
        }
    """

    /**
     * Exact 1:1 Physical-Pixel Progressive Ulichney Sandblast AGSL Shader (`1024 -> 256` icon-pack
     * grain scale & density, ZERO magnification on screen):
     * - Samples pre-baked 4×-supersampled (`512 -> 128`) dual-layer Ulichney droplet LUTs at exact
     *   1:1 physical screen texel centers (`floor(coord) + 0.5`), matching the 256 px icon pack's
     *   `pitch1 = 1.0 px` & `pitch2 = 0.67 px` micro-sand without any `uDensity` blow-up.
     * - Drives true progressive spatial density (`d1: 0.96 -> 0.0`, `d2: 0.94 -> 0.0`) along the
     *   C2 quintic ramp so frosted sand thins smoothly from dense velvet mist -> fine scattered
     *   blue-noise dust -> 0% crystal clarity, fused with separable progressive Gaussian blur.
     */
    private const val OBLATUM_PROG_SANDBLAST_AGSL = """
        uniform shader content;
        uniform shader sandA;
        uniform shader sandB;
        uniform shader sandC;
        uniform float2 uSize;
        uniform float uMaxDensity;
        uniform float uGritAmp;
        uniform float uDarkMode;
        uniform float4 uMistColor;
        uniform float uSaturation;
        uniform float uFadeStart;
        uniform float uSandFadeStart;
        uniform float uPresence;
        uniform float uInvertY;

        float quinticFade(float y, float height, float fadeStart, float invertY) {
            float effY = (invertY > 0.5) ? (height - y) : y;
            float ny = clamp(effY / max(1.0, height), 0.0, 1.0);
            float t = clamp((ny - fadeStart) / max(0.001, 1.0 - fadeStart), 0.0, 1.0);
            return 1.0 - t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
        }

        half4 sampleSafe(float2 p) {
            float2 c = clamp(p, float2(0.5), max(float2(0.5), uSize - float2(0.5)));
            half4 s = content.eval(c);
            if (s.a > 0.0039 && s.a < 0.996) {
                return half4(s.rgb / s.a, 1.0);
            }
            return s;
        }

        half4 main(float2 coord) {
            half4 base = sampleSafe(coord);
            float presence = clamp(uPresence, 0.0, 1.0);
            float blurEff = presence * quinticFade(coord.y, uSize.y, uFadeStart, uInvertY);
            float sandEff = presence * quinticFade(coord.y, uSize.y, uSandFadeStart, uInvertY);
            if (blurEff <= 0.002 && sandEff <= 0.002) {
                return base;
            }

            // 1:1 physical screen texel center lookup (zero bilinear smearing across pixels!)
            float2 texCoord = floor(coord) + float2(0.5);
            half4 sA = sandA.eval(texCoord);
            half4 sB = sandB.eval(texCoord);
            half4 sC = sandC.eval(texCoord);

            // Exact paper-optics.swift progressive spatial density curves (dense 96% -> 0%)
            float d1 = clamp(uMaxDensity * pow(sandEff, 1.42), 0.0, 0.96);
            float d2 = clamp(uMaxDensity * 0.98 * pow(sandEff, 1.82), 0.0, 0.94);

            float c1 = min(
                1.0,
                float(sA.g) * smoothstep(float(sA.r) - 0.032, float(sA.r) + 0.032, d1) +
                    float(sB.r) * smoothstep(float(sA.b) - 0.032, float(sA.b) + 0.032, d1)
            );
            float c2 = min(
                1.0,
                float(sB.b) * smoothstep(float(sB.g) - 0.032, float(sB.g) + 0.032, d2) +
                    float(sC.g) * smoothstep(float(sC.r) - 0.032, float(sC.r) + 0.032, d2)
            );

            float3 col = float3(base.rgb);

            // Tight 1-pixel physical micro-dispersion strictly inside active sandblast grains
            float grainMask = clamp(c1 * 0.72 + c2 * 0.42, 0.0, 1.0);
            float localR = 0.85 * sandEff * sandEff;
            if (grainMask > 0.02 && localR > 0.14) {
                float3 acc = col * 0.36;
                acc += float3(sampleSafe(coord + float2( localR,  0.0)).rgb) * 0.16;
                acc += float3(sampleSafe(coord + float2(-localR,  0.0)).rgb) * 0.16;
                acc += float3(sampleSafe(coord + float2( 0.0,  localR)).rgb) * 0.16;
                acc += float3(sampleSafe(coord + float2( 0.0, -localR)).rgb) * 0.16;
                col = mix(col, acc, grainMask * 0.55);
            }

            float y = dot(col, float3(0.2126, 0.7152, 0.0722));
            float sat = mix(1.0, uSaturation, blurEff);
            col = mix(float3(y), col, sat);

            float mistA = uMistColor.a * blurEff;
            col = mix(col, uMistColor.rgb, mistA);

            // Zero-mean balanced icon-pack capillary sandblast tooth (paper-optics.swift 1.42x gain)
            float grit = (c1 - 0.58 * c2) * uGritAmp * 1.42 * smoothstep(0.0, 0.14, sandEff);
            if (uDarkMode > 0.5) {
                col = clamp(col + float3(grit * 0.85, grit * 0.88, grit * 0.94), 0.0, 1.0);
            } else {
                col = clamp(col - float3(grit, grit, grit * 0.96), 0.0, 1.0);
            }

            return half4(half3(col), 1.0);
        }
    """

    /**
     * Pure procedural 1:1 physical-pixel Progressive Sandblast Scrim AGSL Shader supporting any
     * ink/canvas tint (`uInkRgb`) and either bottom-up (`uBottomUp = 1`) or top-down (`uBottomUp = 0`)
     * progression with Ulichney blue-noise spatial density `0% -> 96%`. Used for Oblatum Paper hero,
     * wallpaper, lightbox, and edge scrims without requiring backdrop capture.
     */
    private const val OBLATUM_SANDBLAST_SCRIM_AGSL = """
        uniform shader sandA;
        uniform shader sandB;
        uniform shader sandC;
        uniform float2 uSize;
        uniform float3 uInkRgb;
        uniform float uBottomUp;
        uniform float uBaseMaxAlpha;
        uniform float uSandMaxAlpha;
        uniform float uFadeEnd;
        uniform float uMaxTotalAlpha;

        float quinticRamp(float y, float height, float fadeEnd, float bottomUp) {
            float effY = (bottomUp > 0.5) ? y : (height - y);
            float ny = clamp(effY / max(1.0, height), 0.0, 1.0);
            float t = clamp(ny / max(0.001, fadeEnd), 0.0, 1.0);
            return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
        }

        half4 main(float2 coord) {
            float eff = quinticRamp(coord.y, uSize.y, uFadeEnd, uBottomUp);
            if (eff <= 0.002) {
                return half4(0.0);
            }

            float2 texCoord = floor(coord) + float2(0.5);
            half4 sA = sandA.eval(texCoord);
            half4 sB = sandB.eval(texCoord);
            half4 sC = sandC.eval(texCoord);

            float d1 = clamp(0.96 * pow(eff, 1.32), 0.0, 0.96);
            float d2 = clamp(0.94 * pow(eff, 1.72), 0.0, 0.94);

            float c1 = min(
                1.0,
                float(sA.g) * smoothstep(float(sA.r) - 0.032, float(sA.r) + 0.032, d1) +
                    float(sB.r) * smoothstep(float(sA.b) - 0.032, float(sA.b) + 0.032, d1)
            );
            float c2 = min(
                1.0,
                float(sB.b) * smoothstep(float(sB.g) - 0.032, float(sB.g) + 0.032, d2) +
                    float(sC.g) * smoothstep(float(sC.r) - 0.032, float(sC.r) + 0.032, d2)
            );

            float gate = smoothstep(0.0, 0.12, eff);
            float baseA = uBaseMaxAlpha * pow(eff, 1.25);
            float sandCov = clamp(c1 * 0.78 + c2 * 0.36, 0.0, 1.0);
            float tooth = (c1 - 0.52 * c2) * 0.14 * gate;
            float sandAVal = clamp(sandCov * uSandMaxAlpha * (0.35 + 0.65 * eff) + tooth, 0.0, 0.92) * gate;
            float totalA = clamp(baseA + sandAVal * (1.0 - baseA), 0.0, uMaxTotalAlpha);

            // Premultiplied color for Skia/AGSL source-over compositing
            return half4(half3(uInkRgb * totalA), half(totalA));
        }
    """

    // Reusable compiled AGSL RuntimeShaders for RenderEffect snapshots (UI-thread draw phase only;
    // createRuntimeShaderEffect snapshots uniform values into an immutable native SkImageFilter).
    private val cachedProgSandblastShader by lazy {
        AndroidRuntimeShader(OBLATUM_PROG_SANDBLAST_AGSL).apply {
            setInputShader("sandA", OblatumPaperTextures.sandblastLutAShader())
            setInputShader("sandB", OblatumPaperTextures.sandblastLutBShader())
            setInputShader("sandC", OblatumPaperTextures.sandblastLutCShader())
        }
    }
    private val cachedProgBlurHShader by lazy { AndroidRuntimeShader(OBLATUM_PROG_BLUR_1D_AGSL) }
    private val cachedProgBlurVShader by lazy { AndroidRuntimeShader(OBLATUM_PROG_BLUR_1D_AGSL) }
    private val cachedVellumShader by lazy { AndroidRuntimeShader(OBLATUM_VELLUM_AGSL) }
    private var cachedPulpRankDensity: Float = -1f
    private var cachedPulpRankShader: Shader? = null

    private fun obtainPulpRankShader(density: Float): Shader {
        val existing = cachedPulpRankShader
        if (existing != null && cachedPulpRankDensity == density) return existing
        return OblatumPaperTextures.pulpRankShader(density).also {
            cachedPulpRankDensity = density
            cachedPulpRankShader = it
        }
    }

    fun progressiveSandblastScrimShader(
        widthPx: Float,
        heightPx: Float,
        scrimColor: Color,
        bottomUp: Boolean,
        baseMaxAlpha: Float,
        sandMaxAlpha: Float,
        fadeEnd: Float,
        maxTotalAlpha: Float,
    ): Shader = AndroidRuntimeShader(OBLATUM_SANDBLAST_SCRIM_AGSL).apply {
        setInputShader("sandA", OblatumPaperTextures.sandblastLutAShader())
        setInputShader("sandB", OblatumPaperTextures.sandblastLutBShader())
        setInputShader("sandC", OblatumPaperTextures.sandblastLutCShader())
        setFloatUniform("uSize", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
        setFloatUniform("uInkRgb", scrimColor.red, scrimColor.green, scrimColor.blue)
        setFloatUniform("uBottomUp", if (bottomUp) 1f else 0f)
        setFloatUniform("uBaseMaxAlpha", baseMaxAlpha)
        setFloatUniform("uSandMaxAlpha", sandMaxAlpha)
        setFloatUniform("uFadeEnd", fadeEnd)
        setFloatUniform("uMaxTotalAlpha", maxTotalAlpha)
    }

    fun vellumBackdropModifier(
        backdrop: Any,
        shape: Shape,
        cornerRadiusDp: Dp,
        isCircleOrPill: Boolean,
        topOnly: Boolean,
        preset: OblatumVellumPreset,
        dark: Boolean,
        alphaOverride: Float? = null,
        progressive: Boolean = false,
        bottomUp: Boolean = false,
        mistColorOverride: Color? = null,
        fadeStart: Float = 0.44f,
        presence: Float = 1f,
        drawContour: Boolean = true,
    ): Modifier? {
        val api33Backdrop = backdrop as? Backdrop ?: return null
        return Modifier.drawBackdrop(
            backdrop = api33Backdrop,
            shape = { shape },
            enabled = presence > 0.01f,
        effects = {
            // Keep 1:1 display scale so the 360° organic cellulose pulp formation stays Retina-crisp.
            downscaleFactor = 1f
            padding = 0f

            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            val basePx = (preset.baseBlurDp * density).coerceAtLeast(0f)
            val deltaPx = (preset.deltaBlurDp * density).coerceIn(1.5f, 22f)
            val effAlpha = (alphaOverride ?: preset.vellumAlpha).coerceIn(0.08f, 0.96f)
            val pulpPeak = preset.pulpPeakAlpha(darkTheme = dark)
            val mistBase = mistColorOverride
                ?: if (dark) OblatumPaperPalette.DarkVellumBase else OblatumPaperPalette.LightVellumBase
            val pulpBase = if (dark) OblatumPaperPalette.DarkVellumPulp else OblatumPaperPalette.LightVellumPulp
            val invertY = if (bottomUp) 1f else 0f

            val effect = runCatching {
                if (progressive) {
                    // Progressive blur pairs natively with 1:1 physical-pixel (256 px icon-pack scale)
                    // progressive Ulichney sandblast:
                    // Pass 1+2 separable progressive Gaussian blur (r -> 0px) -> Pass 3 1:1 physical-pixel
                    // dense-to-sparse sandblast micro-grain (d1: 96% -> 0%, d2: 94% -> 0%).
                    val progBasePx = maxOf(preset.baseBlurDp * 2.4f, 6.0f) * density
                    val blurFadeStart = minOf(fadeStart, 0.34f)
                    val sandFadeStart = 0.14f
                    val maxSandDensity = when (preset.pulpDensity) {
                        PulpDensity.FINE -> 0.88f
                        PulpDensity.COTTON -> 0.96f
                        PulpDensity.COARSE -> 0.98f
                    }
                    val gritAmp = when (preset.pulpDensity) {
                        PulpDensity.FINE -> if (dark) 0.042f else 0.056f
                        PulpDensity.COTTON -> if (dark) 0.056f else 0.074f
                        PulpDensity.COARSE -> if (dark) 0.070f else 0.092f
                    }
                    val sandShader = cachedProgSandblastShader.apply {
                        setFloatUniform("uSize", w, h)
                        setFloatUniform("uMaxDensity", maxSandDensity)
                        setFloatUniform("uGritAmp", gritAmp)
                        setFloatUniform("uDarkMode", if (dark) 1f else 0f)
                        setFloatUniform("uMistColor", mistBase.red, mistBase.green, mistBase.blue, effAlpha)
                        setFloatUniform("uSaturation", if (dark) 0.92f else 0.94f)
                        setFloatUniform("uFadeStart", blurFadeStart)
                        setFloatUniform("uSandFadeStart", sandFadeStart)
                        setFloatUniform("uPresence", presence)
                        setFloatUniform("uInvertY", invertY)
                    }
                    val sandFx = AndroidRenderEffect.createRuntimeShaderEffect(sandShader, "content")

                    if (progBasePx >= 0.4f) {
                        val hShader = cachedProgBlurHShader.apply {
                            setFloatUniform("uSize", w, h)
                            setFloatUniform("uAxis", 1f, 0f)
                            setFloatUniform("uBaseBlurPx", progBasePx)
                            setFloatUniform("uFadeStart", blurFadeStart)
                            setFloatUniform("uPresence", presence)
                            setFloatUniform("uInvertY", invertY)
                        }
                        val vShader = cachedProgBlurVShader.apply {
                            setFloatUniform("uSize", w, h)
                            setFloatUniform("uAxis", 0f, 1f)
                            setFloatUniform("uBaseBlurPx", progBasePx)
                            setFloatUniform("uFadeStart", blurFadeStart)
                            setFloatUniform("uPresence", presence)
                            setFloatUniform("uInvertY", invertY)
                        }
                        val hFx = AndroidRenderEffect.createRuntimeShaderEffect(hShader, "content")
                        val hvFx = AndroidRenderEffect.createChainEffect(
                            AndroidRenderEffect.createRuntimeShaderEffect(vShader, "content"),
                            hFx,
                        )
                        AndroidRenderEffect.createChainEffect(sandFx, hvFx)
                    } else {
                        sandFx
                    }
                } else {
                    val vellumShader = cachedVellumShader.apply {
                        setInputShader("pulpRank", obtainPulpRankShader(density))
                        setFloatUniform("uSize", w, h)
                        setFloatUniform("uDeltaPx", deltaPx)
                        setFloatUniform("uTargetCoverage", preset.pulpDensity.coverage)
                        setFloatUniform("uMistColor", mistBase.red, mistBase.green, mistBase.blue, effAlpha)
                        setFloatUniform("uPulpColor", pulpBase.red, pulpBase.green, pulpBase.blue, pulpPeak)
                        setFloatUniform("uSaturation", if (dark) 0.92f else 0.94f)
                        setFloatUniform("uProgressive", 0f)
                        setFloatUniform("uFadeStart", fadeStart)
                        setFloatUniform("uPresence", presence)
                    }
                    val vellumFx = AndroidRenderEffect.createRuntimeShaderEffect(vellumShader, "content")
                    if (basePx >= 0.5f) {
                        val blurFx = AndroidRenderEffect.createBlurEffect(basePx, basePx, Shader.TileMode.CLAMP)
                        AndroidRenderEffect.createChainEffect(vellumFx, blurFx)
                    } else {
                        vellumFx
                    }
                }
            }.getOrElse {
                val fallbackBlur = maxOf(basePx, 4f * density)
                AndroidRenderEffect.createBlurEffect(fallbackBlur, fallbackBlur, Shader.TileMode.CLAMP)
            }
            renderEffect = effect.asComposeRenderEffect()
        },
        onDrawSurface = if (drawContour) {
            {
                drawMatteVellumContour(
                    cornerRadiusPx = cornerRadiusDp.toPx(),
                    dark = dark,
                    isCircleOrPill = isCircleOrPill,
                    topOnly = topOnly,
                    presence = presence,
                )
            }
        } else {
            null
        },
        )
    }
}

/**
 * Floating translucent rice-paper surface Modifier with automatic API 33+ AGSL backdrop sampling
 * and graceful API 24–32 matte Xuan fallback.
 */
@Composable
internal fun Modifier.oblatumVellumSurface(
    backdrop: Any?,
    shape: Shape,
    cornerRadius: Dp,
    isCircleOrPill: Boolean = false,
    topOnly: Boolean = false,
    alphaOverride: Float? = null,
    shadowElevation: Dp = 0.dp,
    progressive: Boolean = false,
    bottomUp: Boolean = false,
    mistColorOverride: Color? = null,
    presence: Float = 1f,
    drawContour: Boolean = true,
): Modifier {
    val dark = LocalOblatumDark.current
    val preset = LocalOblatumVellumPreset.current
    val density = LocalDensity.current.density
    val shadowColor = if (dark) OblatumPaperPalette.DarkVellumShadow else OblatumPaperPalette.LightVellumShadow
    val shadowMod = if (shadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
    } else {
        Modifier
    }

    if (supportsHyperOsGlass && backdrop != null) {
        val api33Mod = OblatumVellumApi33.vellumBackdropModifier(
            backdrop = backdrop,
            shape = shape,
            cornerRadiusDp = cornerRadius,
            isCircleOrPill = isCircleOrPill,
            topOnly = topOnly,
            preset = preset,
            dark = dark,
            alphaOverride = alphaOverride,
            progressive = progressive,
            bottomUp = bottomUp,
            mistColorOverride = mistColorOverride,
            presence = presence,
            drawContour = drawContour,
        )
        if (api33Mod != null) {
            return this
                .then(shadowMod)
                .then(api33Mod)
        }
    }

    // API 24–32 (or detached overlay) fallback: 1:1 physical-pixel progressive Ulichney sandblast
    // scrim for progressive edges (zero smooth linear gradient masks), 360° organic cotton pulp
    // for floating vellum islands/sheets.
    val safePresence = presence.coerceIn(0f, 1f)
    val fallbackBase = mistColorOverride
        ?: if (dark) OblatumPaperPalette.DarkVellumBase else OblatumPaperPalette.LightVellumBase
    val fallbackPulp = if (dark) OblatumPaperPalette.DarkVellumPulp else OblatumPaperPalette.LightVellumPulp
    val fallbackAlpha = ((alphaOverride ?: 0.92f).coerceIn(0.86f, 1f) * safePresence).coerceIn(0f, 1f)
    val pulpBrush = remember(progressive, preset.pulpDensity, density) {
        if (progressive) {
            null
        } else {
            ShaderBrush(OblatumPaperTextures.pulpMaskShader(preset.pulpDensity, density))
        }
    }

    return this
        .then(shadowMod)
        .clip(shape)
        .drawWithCache {
            val progressiveSandScrimBrush = if (progressive) {
                ShaderBrush(
                    OblatumPaperTextures.tintedSandblastScrimFallbackShader(
                        tintRgb = fallbackBase.toArgb() and 0x00FFFFFF,
                        bottomUp = bottomUp,
                        scrimHeightPx = size.height,
                        dense = true,
                    ),
                )
            } else {
                null
            }
            val progressiveScale = (alphaOverride ?: 0.94f).coerceIn(0.45f, 1f)
            onDrawBehind {
                if (safePresence <= 0.01f) return@onDrawBehind
                if (progressiveSandScrimBrush != null) {
                    drawRect(
                        brush = progressiveSandScrimBrush,
                        alpha = (safePresence * progressiveScale).coerceIn(0f, 1f),
                    )
                } else if (pulpBrush != null) {
                    drawRect(color = fallbackBase.copy(alpha = fallbackAlpha))
                    drawRect(
                        brush = pulpBrush,
                        alpha = (preset.pulpPeakAlpha(darkTheme = dark) * safePresence).coerceIn(0f, 1f),
                    )
                    drawRect(
                        color = fallbackPulp,
                        alpha = (0.035f * safePresence).coerceIn(0f, 1f),
                    )
                }
                if (drawContour) {
                    drawMatteVellumContour(
                        cornerRadiusPx = cornerRadius.toPx(),
                        dark = dark,
                        isCircleOrPill = isCircleOrPill,
                        topOnly = topOnly,
                        presence = safePresence,
                    )
                }
            }
        }
}

/**
 * General 1:1 physical-pixel Progressive Sandblast Scrim (`渐进喷砂遮罩`) for [AppStyle.OBLATUM_PAPER],
 * supporting any scrim ink/canvas color and top-down or bottom-up orientation; delegates cleanly
 * to [fallbackBrush] in HyperOS / Material styles.
 */
@Composable
internal fun Modifier.oblatumProgressiveSandblastScrim(
    fallbackBrush: Brush,
    scrimColor: Color = Color(0xFF080B11),
    bottomUp: Boolean = true,
    baseMaxAlpha: Float = 0.34f,
    sandMaxAlpha: Float = 0.54f,
    fadeEnd: Float = 0.88f,
    maxTotalAlpha: Float = 0.84f,
): Modifier {
    if (LocalAppStyle.current != AppStyle.OBLATUM_PAPER) {
        return this.background(fallbackBrush)
    }
    val tintRgb = scrimColor.toArgb() and 0x00FFFFFF
    val denseFallback = maxTotalAlpha > 0.86f
    return this.drawWithCache {
        var usedFallback = false
        val brush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                ShaderBrush(
                    OblatumVellumApi33.progressiveSandblastScrimShader(
                        widthPx = size.width,
                        heightPx = size.height,
                        scrimColor = scrimColor,
                        bottomUp = bottomUp,
                        baseMaxAlpha = baseMaxAlpha,
                        sandMaxAlpha = sandMaxAlpha,
                        fadeEnd = fadeEnd,
                        maxTotalAlpha = maxTotalAlpha,
                    ),
                )
            }.getOrElse {
                usedFallback = true
                ShaderBrush(
                    OblatumPaperTextures.tintedSandblastScrimFallbackShader(
                        tintRgb = tintRgb,
                        bottomUp = bottomUp,
                        scrimHeightPx = size.height,
                        dense = denseFallback,
                    ),
                )
            }
        } else {
            usedFallback = true
            ShaderBrush(
                OblatumPaperTextures.tintedSandblastScrimFallbackShader(
                    tintRgb = tintRgb,
                    bottomUp = bottomUp,
                    scrimHeightPx = size.height,
                    dense = denseFallback,
                ),
            )
        }
        val refSandAlpha = if (denseFallback) 0.80f else 0.54f
        val fallbackAlphaScale = (sandMaxAlpha / refSandAlpha).coerceIn(0.35f, 1f)
        onDrawBehind {
            drawRect(
                brush = brush,
                alpha = if (usedFallback) fallbackAlphaScale else 1f,
            )
        }
    }
}

/**
 * Bottom-up 1:1 physical-pixel BLACK progressive sandblast scrim (`黑色渐进喷砂`) for
 * [AppStyle.OBLATUM_PAPER] hero, wallpaper, and lightbox media cards; delegates cleanly to
 * [fallbackBrush] in HyperOS / Material styles.
 */
@Composable
internal fun Modifier.oblatumBlackSandblastScrim(
    fallbackBrush: Brush,
    baseMaxAlpha: Float = 0.34f,
    sandMaxAlpha: Float = 0.54f,
    fadeEnd: Float = 0.88f,
): Modifier = oblatumProgressiveSandblastScrim(
    fallbackBrush = fallbackBrush,
    scrimColor = Color(0xFF080B11),
    bottomUp = true,
    baseMaxAlpha = baseMaxAlpha,
    sandMaxAlpha = sandMaxAlpha,
    fadeEnd = fadeEnd,
    maxTotalAlpha = 0.84f,
)

/**
 * Tactile drafting-desk paper canvas applied behind scrolling content in [AppStyle.OBLATUM_PAPER]:
 * subtle overhead softbox luminance wash + quiet tiled cotton desk grain (disabled in OLED black mode
 * so dark OLED stays `#000000`).
 */
@Composable
internal fun Modifier.oblatumPaperCanvas(): Modifier {
    if (LocalAppStyle.current != AppStyle.OBLATUM_PAPER) return this
    val dark = LocalOblatumDark.current
    val oled = LocalOblatumOled.current
    val density = LocalDensity.current.density
    val baseColor = when {
        dark && oled -> OblatumPaperPalette.DarkCanvasOled
        dark -> OblatumPaperPalette.DarkCanvas
        else -> OblatumPaperPalette.LightCanvas
    }
    if (dark && oled) {
        return this.background(baseColor)
    }
    val topGlow = if (dark) OblatumPaperPalette.DarkCanvasTopGlow else OblatumPaperPalette.LightCanvasTopGlow
    val subtleBottom = if (dark) OblatumPaperPalette.DarkCanvasSubtle else OblatumPaperPalette.LightCanvasSubtle
    val grainBrush = remember(density) { ShaderBrush(OblatumPaperTextures.stockGrainShader(density)) }
    val grainAlpha = if (dark) 0.14f else 0.19f

    return this.drawWithCache {
        val ambientWash = Brush.verticalGradient(
            0.0f to topGlow,
            0.34f to Color.Transparent,
            0.78f to Color.Transparent,
            1.0f to subtleBottom.copy(alpha = if (dark) 0.35f else 0.32f),
        )
        onDrawBehind {
            drawRect(color = baseColor)
            drawRect(brush = ambientWash)
            drawRect(brush = grainBrush, alpha = grainAlpha)
        }
    }
}

/**
 * Thin Layer 3 — Shared Surface Card Primitive:
 * - [AppStyle.OBLATUM_PAPER]:
 *   - Default (`raised = false`): L0 flush die-cut cotton cardstock (`#F6F6F4` / `#222630`) with
 *     continuous squircle contour, crisp `0.85dp` die-cut border, whisper top breath, thin bottom
 *     paper core, and subtle masked cotton fiber grain (strictly excluded from highlight/shadow rims).
 *   - `raised = true`: L2 protruding interactive cotton cardstock with airy close-to-desk shadow.
 *   - `stacked = true`: Signature Oblatum dual monochromatic peeking paper edges tucked behind the
 *     top of the card (`<ob-card variant="stacked">`).
 * - [AppStyle.HYPEROS] / [AppStyle.MATERIAL]: Delegates directly to native MIUIX [Card].
 */
@Composable
internal fun OblatumSurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = HyperOsTokens.CardCornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    colors: CardColors = CardDefaults.defaultColors(),
    raised: Boolean = false,
    stacked: Boolean = false,
    mediaSurface: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalAppStyle.current != AppStyle.OBLATUM_PAPER) {
        Card(
            modifier = modifier,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            colors = colors,
            content = content,
        )
        return
    }

    val dark = LocalOblatumDark.current
    val density = LocalDensity.current.density
    val shape = remember(cornerRadius) { OblatumSquircleShape(cornerRadius) }
    val surfaceColor = colors.color
    val topHighlight = when {
        mediaSurface -> Color.White.copy(alpha = if (dark) 0.14f else 0.20f)
        raised && dark -> OblatumPaperPalette.DarkSurfaceTopHighlight
        raised -> OblatumPaperPalette.LightSurfaceTopHighlight
        dark -> Color(0x12DAE4F8)
        else -> Color(0x6EFFFFFF)
    }
    val bottomCore = when {
        raised && dark -> OblatumPaperPalette.DarkSurfaceCore
        raised -> OblatumPaperPalette.LightSurfaceCore
        dark -> Color(0x3D04060A)
        else -> Color(0x0E11161E)
    }
    val shadowColor = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x1E11161E)
    val grainAlpha = if (dark) 0.26f else 0.34f
    val grainBrush = remember(density) { ShaderBrush(OblatumPaperTextures.stockGrainShader(density)) }

    val cardBody: @Composable (Modifier) -> Unit = { cardMod ->
        Column(
            modifier = cardMod
                .then(
                    if (raised) {
                        Modifier.shadow(
                            elevation = 4.dp,
                            shape = shape,
                            clip = false,
                            ambientColor = shadowColor,
                            spotColor = shadowColor,
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(shape)
                .background(surfaceColor)
                .drawWithCache {
                    val radiusPx = cornerRadius.toPx()
                    val grainInsetY = 3.5.dp.toPx()
                    val edgeStrokePx = (if (raised) 0.75.dp else 0.55.dp).toPx()
                    val edgePath = buildOblatumPath(
                        width = size.width,
                        height = size.height,
                        cornerRadiusPx = radiusPx,
                        isCircleOrPill = false,
                        insetPx = edgeStrokePx * 0.5f,
                    )
                    val faceLight = if (raised && !mediaSurface) {
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.036f else 0.06f),
                            0.26f to Color.Transparent,
                        )
                    } else {
                        null
                    }
                    onDrawWithContent {
                        if (faceLight != null) {
                            drawRect(brush = faceLight)
                        }
                        // Tactile cotton fiber texture strictly excluded from top/bottom perimeter zones
                        if (!mediaSurface && size.height > grainInsetY * 2f + 2f) {
                            drawRect(
                                brush = grainBrush,
                                topLeft = Offset(0f, grainInsetY),
                                size = Size(size.width, size.height - grainInsetY * 2f),
                                alpha = grainAlpha,
                            )
                        }
                        drawContent()
                        // Exact G2 squircle cut-paper edge: overhead softbox top breath ->
                        // strictly zero vertical side rim -> feather-thin bottom die-cut paper core
                        drawCutPaperEdge(
                            path = edgePath,
                            cornerRadiusPx = radiusPx,
                            topColor = topHighlight,
                            sideColor = Color.Transparent,
                            bottomColor = bottomCore,
                            strokeWidthPx = edgeStrokePx,
                        )
                    }
                }
                .padding(insideMargin),
            content = content,
        )
    }

    if (!stacked) {
        cardBody(modifier)
        return
    }

    // Signature `<ob-card variant="stacked">` dual monochromatic peeking paper edges (pure cut-paper, zero box border)
    val peekBackColor = if (dark) OblatumPaperPalette.DarkSurfacePeekBack else OblatumPaperPalette.LightSurfacePeekBack
    val peekMidColor = if (dark) OblatumPaperPalette.DarkSurfacePeekMid else OblatumPaperPalette.LightSurfacePeekMid
    val peekShape = remember { OblatumSquircleShape(18.dp, topOnly = true) }
    val peekContactShadow = if (dark) Color(0x36020408) else Color(0x1411161E)

    Box(modifier = modifier.padding(top = 9.dp)) {
        // Rearmost sheet peeking 9dp above
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .height(24.dp)
                .offset(y = (-9).dp)
                .clip(peekShape)
                .background(peekBackColor)
                .drawWithCache {
                    val contactBrush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Transparent,
                        1.0f to peekContactShadow,
                    )
                    onDrawBehind {
                        drawRect(brush = contactBrush)
                    }
                },
        )
        // Middle sheet peeking 4.5dp above
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(24.dp)
                .offset(y = (-4.5).dp)
                .clip(peekShape)
                .background(peekMidColor)
                .drawWithCache {
                    val contactBrush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.50f to Color.Transparent,
                        1.0f to peekContactShadow,
                    )
                    onDrawBehind {
                        drawRect(brush = contactBrush)
                    }
                },
        )
        cardBody(Modifier.fillMaxWidth())
    }
}

/**
 * L2 Raised Single-Layer Cotton Cardstock Pill (`<ob-button variant="surface">` / active tab chip):
 * Crisp die-cut raised capsule with 1px top highlight, 1px feathered bottom paper core, airy shadow,
 * and subtle spring press feel. In non-paper styles renders a clean native pill.
 */
@Composable
internal fun OblatumSurfacePill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 7.dp,
    minHeight: Dp = 0.dp,
    textStyle: TextStyle = MiuixTheme.textStyles.footnote1,
    fontWeight: FontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
) {
    val style = LocalAppStyle.current
    val dark = LocalOblatumDark.current
    val colors = MiuixTheme.colorScheme

    if (style != AppStyle.OBLATUM_PAPER) {
        val bg = if (selected) colors.onSurface else colors.surfaceContainer
        val fg = if (selected) colors.surface else colors.onSurface
        Box(
            modifier = modifier
                .then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier)
                .clip(CircleShape)
                .background(bg)
                .alpha(if (enabled) 1f else 0.45f)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = textStyle,
                fontWeight = fontWeight,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
        label = "OblatumPillPress",
    )

    val fill = when {
        selected && dark -> OblatumPaperPalette.DarkInk
        selected -> OblatumPaperPalette.LightInk
        dark -> OblatumPaperPalette.DarkSurfaceRaised
        else -> OblatumPaperPalette.LightSurfaceRaised
    }
    val ink = when {
        selected && dark -> OblatumPaperPalette.DarkCanvas
        selected -> OblatumPaperPalette.LightSurfaceRaised
        else -> colors.onSurface
    }
    val topHi = when {
        selected && dark -> Color(0x60FFFFFF)
        selected -> Color(0x32FFFFFF)
        dark -> OblatumPaperPalette.DarkSurfaceTopHighlight
        else -> OblatumPaperPalette.LightSurfaceTopHighlight
    }
    val bottomCore = when {
        selected -> Color(0x4504060A)
        dark -> OblatumPaperPalette.DarkSurfaceCore
        else -> OblatumPaperPalette.LightSurfaceCore
    }
    val shadowColor = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x1D11161E)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier)
            .shadow(
                elevation = if (pressed) 1.dp else if (selected) 3.5.dp else 2.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(CircleShape)
            .background(fill)
            .drawWithCache {
                val strokePx = 0.75.dp.toPx()
                val pillRadiusPx = size.height * 0.5f
                val edgePath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = pillRadiusPx,
                    isCircleOrPill = true,
                    insetPx = strokePx * 0.5f,
                )
                onDrawBehind {
                    drawCutPaperEdge(
                        path = edgePath,
                        cornerRadiusPx = pillRadiusPx,
                        topColor = topHi,
                        sideColor = Color.Transparent,
                        bottomColor = bottomCore,
                        strokeWidthPx = strokePx,
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = textStyle,
            fontWeight = fontWeight,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Plan C — Laminated Rice-Paper Primary Category Tab Chip (`双层夹心糯米纸主签`):
 * Mirrors Oblatum 4.0 icons & [OblatumPrimaryButton] craft directly inside scrollable category bars:
 * - Continuous G2 squircle contour (`12.dp`, never a generic circular pill)
 * - Selected: Oblatum Sky-Cyan (or Dark mineral cyan) cardstock with OKLCH auto-sandblast gradient,
 *   Gold-Standard-v2 concentric laminated `#FFFFFF` rice-paper inner lining (`2.5dp` inset),
 *   soft overhead light, thin bottom paper core, airy shadow, and spring press feel
 * - Unselected: calm flush L0 cotton paper slip (`#F4F4F1` / `#222630`) with subtle cotton grain
 *   and whisper bottom die-cut core
 */
@Composable
internal fun OblatumLaminatedTabChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 6.5.dp,
) {
    val dark = LocalOblatumDark.current
    val colors = MiuixTheme.colorScheme
    val density = LocalDensity.current.density
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
        label = "OblatumTabChipPress",
    )

    val cornerRadius = 12.dp
    val shape = remember(cornerRadius) { OblatumSquircleShape(cornerRadius) }
    val baseFill = if (dark) OblatumPaperPalette.DarkPrimaryFill else colors.primary
    val sandblast = remember(baseFill) { OblatumColorMath.resolveAutoSandblast(baseFill, mix = 0.72) }
    val riceAlpha = remember(baseFill, dark) {
        OblatumColorMath.suggestRicePaperAlpha(baseFill, darkTheme = dark)
    }
    val unselectedFill = if (dark) OblatumPaperPalette.DarkSurface else Color(0xFFF4F4F1)
    val textColor = when {
        selected && dark -> OblatumPaperPalette.DarkOnAccent
        selected -> Color.White
        dark -> OblatumPaperPalette.DarkInkSecondary
        else -> OblatumPaperPalette.LightInkSecondary
    }
    val topHighlight = when {
        selected && dark -> Color(0x33FFFFFF)
        selected -> Color(0x56FFFFFF)
        dark -> Color(0x14E0E6F2)
        else -> Color(0xD8FFFFFF)
    }
    val bottomCore = when {
        selected && dark -> OblatumPaperPalette.DarkPrimaryCore
        selected -> OblatumPaperPalette.LightPrimaryCore
        dark -> Color(0x4A020408)
        else -> Color(0x1411161E)
    }
    val shadowTint = when {
        selected && dark -> OblatumPaperPalette.DarkVellumShadow
        selected -> Color(0x38086C90)
        dark -> OblatumPaperPalette.DarkVellumShadow
        else -> Color(0x1211161E)
    }
    val grainBrush = remember(density) { ShaderBrush(OblatumPaperTextures.stockGrainShader(density)) }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 0.5.dp else if (selected) 3.5.dp else 1.dp,
                shape = shape,
                clip = false,
                ambientColor = shadowTint,
                spotColor = shadowTint,
            )
            .clip(shape)
            .drawWithCache {
                val radiusPx = cornerRadius.toPx()
                val strokePx = (if (selected) 0.8.dp else 0.65.dp).toPx()
                val insetPx = 2.5.dp.toPx()
                val outerEdgePath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = radiusPx,
                    isCircleOrPill = false,
                    insetPx = strokePx * 0.5f,
                )
                val innerRicePath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = radiusPx,
                    isCircleOrPill = false,
                    insetPx = insetPx,
                )
                val selectedGrad = Brush.verticalGradient(
                    colors = listOf(sandblast.baseColor, sandblast.targetColor),
                )
                val topWash = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (dark) 0.055f else 0.11f),
                    0.38f to Color.Transparent,
                )
                onDrawBehind {
                    if (selected) {
                        drawRect(brush = selectedGrad)
                        drawRect(brush = topWash)
                        if (riceAlpha > 0.01f && size.width > insetPx * 2f && size.height > insetPx * 2f) {
                            drawPath(
                                path = innerRicePath,
                                color = Color.White.copy(alpha = riceAlpha),
                            )
                        }
                    } else {
                        drawRect(color = unselectedFill)
                        drawRect(brush = grainBrush, alpha = if (dark) 0.14f else 0.18f)
                    }
                    drawCutPaperEdge(
                        path = outerEdgePath,
                        cornerRadiusPx = radiusPx,
                        topColor = topHighlight,
                        sideColor = Color.Transparent,
                        bottomColor = bottomCore,
                        strokeWidthPx = strokePx,
                    )
                }
            }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Plan C — Mini Laminated Rice-Paper Secondary Filter Chip (`微型双层浅天青糯米纸子签`):
 * Quiet subordinate companion to [OblatumLaminatedTabChip] for System brand & Changelog sub-filters.
 * - Continuous G2 squircle (`9.dp`)
 * - Selected: soft sky-cyan paper base (`#D6EEF7` / `#1C3542`) with a miniature concentric `#FFFFFF`
 *   laminated rice-paper inner veil (`2.dp` inset) and subtle paper edge
 * - Unselected: soft translucent cotton slip (`#F4F4F1` / `#222630`)
 */
@Composable
internal fun OblatumLaminatedSubChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 11.dp,
    verticalPadding: Dp = 4.5.dp,
) {
    val dark = LocalOblatumDark.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
        label = "OblatumSubChipPress",
    )

    val cornerRadius = 9.dp
    val shape = remember(cornerRadius) { OblatumSquircleShape(cornerRadius) }
    val bgFill = when {
        selected && dark -> Color(0xFF1C3542)
        selected -> Color(0xFFD6EEF7)
        dark -> Color(0xC8222630)
        else -> Color(0xC8F4F4F1)
    }
    val riceVeilColor = Color.White.copy(alpha = if (dark) 0.08f else 0.48f)
    val textColor = when {
        selected && dark -> Color(0xFF67CBEB)
        selected -> Color(0xFF076F94)
        dark -> OblatumPaperPalette.DarkInkSecondary
        else -> OblatumPaperPalette.LightInkSecondary
    }
    val topHi = when {
        selected && dark -> Color(0x1AE0F2FA)
        selected -> Color(0xA8FFFFFF)
        dark -> Color(0x0EE0E6F2)
        else -> Color(0x88FFFFFF)
    }
    val bottomCore = when {
        selected && dark -> Color(0x52020408)
        selected -> Color(0x28086C90)
        dark -> Color(0x38020408)
        else -> Color(0x0E11161E)
    }
    val shadowTint = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x18086C90)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = if (pressed) 0.5.dp else 1.5.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = shadowTint,
                        spotColor = shadowTint,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .drawWithCache {
                val radiusPx = cornerRadius.toPx()
                val strokePx = 0.6.dp.toPx()
                val insetPx = 2.dp.toPx()
                val outerEdgePath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = radiusPx,
                    isCircleOrPill = false,
                    insetPx = strokePx * 0.5f,
                )
                val innerRicePath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = radiusPx,
                    isCircleOrPill = false,
                    insetPx = insetPx,
                )
                onDrawBehind {
                    drawRect(color = bgFill)
                    if (selected && size.width > insetPx * 2f && size.height > insetPx * 2f) {
                        drawPath(path = innerRicePath, color = riceVeilColor)
                    }
                    drawCutPaperEdge(
                        path = outerEdgePath,
                        cornerRadiusPx = radiusPx,
                        topColor = topHi,
                        sideColor = Color.Transparent,
                        bottomColor = bottomCore,
                        strokeWidthPx = strokePx,
                    )
                }
            }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Floating Translucent Rice Paper Modal Dialog (`<ob-modal material="rice">` parity) riding on
 * MIUIX's native [OverlayDialog] physics via the `surface` Modifier hook.
 * Delegates straight to standard [OverlayDialog] when not in [AppStyle.OBLATUM_PAPER].
 */
@Composable
internal fun OblatumOverlayDialog(
    show: Boolean,
    title: String? = null,
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (LocalAppStyle.current != AppStyle.OBLATUM_PAPER) {
        OverlayDialog(
            show = show,
            title = title,
            onDismissRequest = onDismissRequest,
            content = content,
        )
        return
    }

    val dark = LocalOblatumDark.current
    val backdrop = LocalHyperOsBackdrop.current
    val dialogRadius = 30.dp
    val dialogShape = remember(dialogRadius) { OblatumSquircleShape(dialogRadius) }

    OverlayDialog(
        show = show,
        title = title,
        backgroundColor = Color.Transparent,
        cornerRadius = dialogRadius,
        dimColor = if (dark) Color(0x88020408) else Color(0x380E121A),
        onDismissRequest = onDismissRequest,
        surface = {
            Modifier.oblatumVellumSurface(
                backdrop = backdrop,
                shape = dialogShape,
                cornerRadius = dialogRadius,
                isCircleOrPill = false,
                topOnly = false,
                alphaOverride = 0.80f,
                shadowElevation = 18.dp,
            )
        },
        content = content,
    )
}

/**
 * Clean L0 cotton cardstock grouping for virtualized LazyColumn rows (Request / Apply lists):
 * matches [OblatumSurfaceCard] Xiaomi squircle contour, subtle cotton fiber grain, overhead top
 * highlight on [isFirst], and feather-thin bottom die-cut paper core on [isLast].
 */
@Composable
internal fun Modifier.oblatumGroupedPaperRow(
    shape: Shape,
    isFirst: Boolean,
    isLast: Boolean,
    cornerRadius: Dp = HyperOsTokens.CardCornerRadius,
): Modifier {
    val colors = MiuixTheme.colorScheme
    if (LocalAppStyle.current != AppStyle.OBLATUM_PAPER) {
        return this
            .clip(shape)
            .background(colors.surfaceContainer)
    }
    val dark = LocalOblatumDark.current
    val density = LocalDensity.current.density
    val rowShape: Shape = remember(isFirst, isLast, cornerRadius) {
        when {
            isFirst && isLast -> OblatumSquircleShape(cornerRadius)
            isFirst -> OblatumSquircleShape(cornerRadius, topOnly = true)
            isLast -> OblatumSquircleShape(cornerRadius, bottomOnly = true)
            else -> RectangleShape
        }
    }
    val grainBrush = remember(density) { ShaderBrush(OblatumPaperTextures.stockGrainShader(density)) }
    val grainAlpha = if (dark) 0.24f else 0.30f
    val topHi = if (dark) Color(0x12DAE4F8) else Color(0x6EFFFFFF)
    val bottomCore = if (dark) Color(0x3D04060A) else Color(0x0E11161E)

    return this
        .clip(rowShape)
        .background(colors.surfaceContainer)
        .drawWithCache {
            val radiusPx = cornerRadius.toPx()
            val strokePx = 0.55.dp.toPx()
            val edgePath = if (isFirst || isLast) {
                buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = radiusPx,
                    isCircleOrPill = false,
                    topOnly = isFirst && !isLast,
                    bottomOnly = isLast && !isFirst,
                    insetPx = strokePx * 0.5f,
                )
            } else {
                null
            }
            onDrawWithContent {
                drawRect(brush = grainBrush, alpha = grainAlpha)
                drawContent()
                if (edgePath != null) {
                    drawCutPaperEdge(
                        path = edgePath,
                        cornerRadiusPx = radiusPx,
                        topColor = if (isFirst) topHi else Color.Transparent,
                        sideColor = Color.Transparent,
                        bottomColor = if (isLast) bottomCore else Color.Transparent,
                        strokeWidthPx = strokePx,
                    )
                }
            }
        }
}

/**
 * Thin Layer 3 — L3 First Visual Focus Primary Button:
 * - [AppStyle.OBLATUM_PAPER]: Die-cut primary cardstock with OKLCH auto-sandblast depth,
 *   Gold Standard v2 concentric laminated `#FFFFFF` rice-paper inner lining, 1px top softbox
 *   highlight, 1px feathered bottom paper core, airy shadow, and spring press scale.
 * - [AppStyle.HYPEROS] / [AppStyle.MATERIAL]: Crisp solid pill CTA matching native HyperOS.
 */
@Composable
internal fun OblatumPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
    minHeight: Dp = 48.dp,
    horizontalPadding: Dp = 20.dp,
    verticalPadding: Dp = 10.dp,
    textStyle: TextStyle = MiuixTheme.textStyles.button,
    fontWeight: FontWeight = FontWeight.SemiBold,
    pillShape: Boolean = true,
    cornerRadius: Dp = 18.dp,
) {
    val style = LocalAppStyle.current
    val dark = LocalOblatumDark.current
    val colors = MiuixTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val baseFill = when {
        !enabled -> colors.disabledPrimaryButton
        style == AppStyle.OBLATUM_PAPER && dark -> OblatumPaperPalette.DarkPrimaryFill
        else -> colors.primary
    }
    val inkColor = if (enabled) colors.onPrimary else colors.disabledOnPrimaryButton
    val shape: Shape = remember(pillShape, cornerRadius) {
        if (pillShape) CircleShape else OblatumSquircleShape(cornerRadius)
    }

    if (style != AppStyle.OBLATUM_PAPER) {
        Box(
            modifier = modifier
                .heightIn(min = minHeight)
                .clip(shape)
                .background(baseFill)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            contentAlignment = Alignment.Center,
        ) {
            PrimaryButtonLabelRow(
                text = text,
                iconRes = iconRes,
                inkColor = inkColor,
                textStyle = textStyle,
                fontWeight = fontWeight,
            )
        }
        return
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "OblatumPrimaryPress",
    )
    val sandblast = remember(baseFill) { OblatumColorMath.resolveAutoSandblast(baseFill, mix = 0.72) }
    val riceAlpha = remember(baseFill, dark, enabled) {
        if (!enabled) 0f else OblatumColorMath.suggestRicePaperAlpha(baseFill, darkTheme = dark)
    }
    val bottomCore = if (dark) OblatumPaperPalette.DarkPrimaryCore else OblatumPaperPalette.LightPrimaryCore
    val shadowTint = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x28064B66)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .heightIn(min = minHeight)
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = if (pressed) 1.dp else 4.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = shadowTint,
                        spotColor = shadowTint,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .drawWithCache {
                val gradient = Brush.verticalGradient(
                    colors = listOf(sandblast.baseColor, sandblast.targetColor),
                )
                val insetPx = (if (minHeight <= 38.dp) 2.5.dp else 3.25.dp).toPx()
                val outerRadiusPx = if (pillShape) size.height * 0.5f else cornerRadius.toPx()
                val topLightBrush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (dark) 0.055f else 0.11f),
                    0.36f to Color.Transparent,
                )
                val outerStrokePx = 0.8.dp.toPx()
                val outerEdgePath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = outerRadiusPx,
                    isCircleOrPill = pillShape,
                    insetPx = outerStrokePx * 0.5f,
                )
                val innerRicePath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = outerRadiusPx,
                    isCircleOrPill = pillShape,
                    insetPx = insetPx,
                )
                onDrawBehind {
                    // 1. Solid die-cut primary cardstock with OKLCH auto-sandblast gradient
                    drawRect(brush = gradient)
                    drawRect(brush = topLightBrush)

                    // 2. Gold Standard v2 concentric laminated #FFFFFF rice-paper inner lining (exact contour)
                    if (riceAlpha > 0.01f && size.width > insetPx * 2f && size.height > insetPx * 2f) {
                        drawPath(
                            path = innerRicePath,
                            color = Color.White.copy(alpha = riceAlpha),
                        )
                    }

                    // 3. Single continuous softbox top highlight -> transparent sides -> thin bottom paper core
                    drawCutPaperEdge(
                        path = outerEdgePath,
                        cornerRadiusPx = outerRadiusPx,
                        topColor = Color.White.copy(alpha = if (dark) 0.16f else 0.28f),
                        sideColor = Color.Transparent,
                        bottomColor = bottomCore,
                        strokeWidthPx = outerStrokePx,
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        PrimaryButtonLabelRow(
            text = text,
            iconRes = iconRes,
            inkColor = inkColor,
            textStyle = textStyle,
            fontWeight = fontWeight,
        )
    }
}

@Composable
private fun PrimaryButtonLabelRow(
    text: String,
    @DrawableRes iconRes: Int?,
    inkColor: Color,
    textStyle: TextStyle,
    fontWeight: FontWeight,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (iconRes != null) {
            MiuixIcon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = inkColor,
            )
        }
        Text(
            text = text,
            style = textStyle,
            fontWeight = fontWeight,
            color = inkColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Progressive matte translucent Xuan paper TopAppBar reusing MIUIX's exact collapsing TopAppBar
 * and nested-scroll behavior. At scroll top (`!isContentScrolled`) it rests seamlessly on the
 * calm paper canvas; once scrolled, the progressive 360° organic-pulp rice paper veil fades in.
 */
@Composable
internal fun OblatumVellumTopAppBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    compact: Boolean,
    isContentScrolled: Boolean,
    backdrop: Any?,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    val motionEnabled = LocalOblatumMotionConfig.current.enabled
    val presence by animateFloatAsState(
        targetValue = if (isContentScrolled) 1f else 0f,
        animationSpec = if (motionEnabled) tween(durationMillis = 180) else OblatumMotionSpecs.Instant,
        label = "OblatumTopBarVellumPresence",
    )

    // Keep progressive backdrop static (presence = 1f) and fade strictly on GPU alpha ->
    // ZERO per-frame 3-pass AndroidRenderEffect rebuilds during scroll start!
    Box(modifier = Modifier.fillMaxWidth()) {
        if (presence > 0.005f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = presence }
                    .oblatumVellumSurface(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        cornerRadius = 0.dp,
                        isCircleOrPill = false,
                        topOnly = true,
                        progressive = true,
                        presence = 1f,
                        drawContour = false,
                    ),
            )
        }
        TopAppBar(
            title = title,
            expandable = !compact,
            color = Color.Transparent,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
            bottomContent = bottomContent,
        )
    }
}

/**
 * Floating Translucent Rice Paper Dock (`<ob-dock material="rice">` parity) with Law-2
 * `IDLE -> PENDING_TAP -> SCRUBBING` material lift:
 * - Tap (`< 130ms` & `<= 6dp`): ZERO lift, crisp solid cotton glide on GPU `graphicsLayer`
 * - Horizontal drag (`> 6dp`) or hold (`>= 130ms`): capsule detaches ABOVE the tab labels and
 *   transitions into a pure zero-backdrop translucent Xuan fiber sheet (`pulpMaskShader`, <0.15ms,
 *   API 24-37 unified, zero 3rd `drawBackdrop`) so tab icons & labels remain softly readable through paper.
 */
@Composable
internal fun OblatumVellumDock(
    tabs: List<HyperOsTab>,
    selectedTab: HyperOsTab,
    onSelectTab: (HyperOsTab) -> Unit,
    backdrop: Any?,
    modifier: Modifier = Modifier,
) {
    val dark = LocalOblatumDark.current
    val motionEnabled = LocalOblatumMotionConfig.current.enabled
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val baseInk = if (dark) Color.White else Color.Black
    val selectedTint = baseInk
    val unselectedTint = baseInk.copy(alpha = if (dark) 0.58f else 0.56f)

    val pillFill = if (dark) OblatumPaperPalette.DarkSurfaceRaised else OblatumPaperPalette.LightSurfaceRaised
    val pillTopHi = if (dark) Color(0x1EE0E6F2) else Color(0xE0FFFFFF)
    val pillBottomCore = if (dark) OblatumPaperPalette.DarkSurfaceCore else OblatumPaperPalette.LightSurfaceCore
    val pillShadow = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x1811161E)

    val liftedFill = if (dark) Color(0x8A21242C) else Color(0x7AFBF9F4)
    val liftedEdge = if (dark) Color(0x38CEDAF0) else Color(0xE0FFFFFF)
    val liftedCore = if (dark) Color(0xC706090E) else Color(0x9EA8A092)
    val pulpBrush = remember(density.density) {
        ShaderBrush(OblatumPaperTextures.pulpMaskShader(PulpDensity.FINE, density.density))
    }

    val posAnim = remember { Animatable(selectedIndex.toFloat()) }
    val liftAnim = remember { Animatable(0f) }
    val skewAnim = remember { Animatable(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    val dragPosState = remember { androidx.compose.runtime.mutableFloatStateOf(selectedIndex.toFloat()) }
    val dragSkewState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }

    val latestTabs by rememberUpdatedState(tabs)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestMotionEnabled by rememberUpdatedState(motionEnabled)

    LaunchedEffect(selectedIndex, motionEnabled) {
        if (!isScrubbing) {
            dragPosState.floatValue = selectedIndex.toFloat()
            if (motionEnabled) {
                posAnim.animateTo(selectedIndex.toFloat(), OblatumMotionSpecs.TapCrisp)
            } else {
                posAnim.snapTo(selectedIndex.toFloat())
            }
        }
    }

    Box(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .height(62.dp)
            .oblatumVellumSurface(
                backdrop = backdrop,
                shape = CircleShape,
                cornerRadius = 31.dp,
                isCircleOrPill = true,
                shadowElevation = 10.dp,
            )
            .padding(horizontal = 6.dp, vertical = 5.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val count = tabs.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count
            val slotWidthPx = with(density) { slotWidth.toPx() }.coerceAtLeast(1f)
            val slopPx = with(density) { 6.dp.toPx() }
            val liftYPx = with(density) { 3.dp.toPx() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count, slotWidthPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startX = down.position.x
                            val hitIdx = (startX / slotWidthPx).toInt().coerceIn(0, count - 1)
                            var scrubbing = false
                            var lastX = startX
                            var lastT = down.uptimeMillis
                            var velX = 0f
                            var lastHoverTab = latestSelectedIndex

                            var holdJob: Job? = if (latestMotionEnabled) {
                                scope.launch {
                                    delay(130L)
                                    dragPosState.floatValue = posAnim.value
                                    dragSkewState.floatValue = 0f
                                    scrubbing = true
                                    isScrubbing = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    liftAnim.animateTo(1f, OblatumMotionSpecs.XuanLift)
                                }
                            } else {
                                null
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        holdJob?.cancel()
                                        if (scrubbing) {
                                            val curPos = dragPosState.floatValue
                                            val curSkew = dragSkewState.floatValue
                                            val finalIdx = (change.position.x / slotWidthPx)
                                                .toInt()
                                                .coerceIn(0, count - 1)
                                            val velSlots = (velX / slotWidthPx).coerceIn(-10f, 10f)
                                            scope.launch {
                                                posAnim.snapTo(curPos)
                                                skewAnim.snapTo(curSkew)
                                                isScrubbing = false
                                                launch { liftAnim.animateTo(0f, OblatumMotionSpecs.XuanLift) }
                                                launch { skewAnim.animateTo(0f, OblatumMotionSpecs.XuanLift) }
                                                posAnim.animateTo(
                                                    finalIdx.toFloat(),
                                                    OblatumMotionSpecs.TapCrisp,
                                                    initialVelocity = velSlots,
                                                )
                                            }
                                            latestTabs.getOrNull(finalIdx)?.let { latestOnSelectTab(it) }
                                        } else {
                                            // Pure crisp TAP: zero lift, zero translucency flicker!
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            latestTabs.getOrNull(hitIdx)?.let { latestOnSelectTab(it) }
                                        }
                                        break
                                    }

                                    val dx = change.position.x - startX
                                    if (!scrubbing && latestMotionEnabled && abs(dx) > slopPx) {
                                        holdJob?.cancel()
                                        dragPosState.floatValue = posAnim.value
                                        dragSkewState.floatValue = 0f
                                        scrubbing = true
                                        isScrubbing = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { liftAnim.animateTo(1f, OblatumMotionSpecs.XuanLift) }
                                    }

                                    if (scrubbing) {
                                        change.consume()
                                        val now = change.uptimeMillis
                                        val dt = ((now - lastT) / 1000f).coerceAtLeast(0.004f)
                                        velX = 0.65f * velX + 0.35f * ((change.position.x - lastX) / dt)
                                        lastX = change.position.x
                                        lastT = now

                                        var rawSlot = (change.position.x / slotWidthPx) - 0.5f
                                        if (rawSlot < 0f) rawSlot = (rawSlot * 0.25f).coerceAtLeast(-0.08f)
                                        val maxSlot = (count - 1).toFloat()
                                        if (rawSlot > maxSlot) {
                                            rawSlot = maxSlot + ((rawSlot - maxSlot) * 0.25f).coerceAtMost(0.08f)
                                        }
                                        dragPosState.floatValue = rawSlot
                                        dragSkewState.floatValue = (velX * 0.0012f).coerceIn(-2.2f, 2.2f)
                                        val nearest = rawSlot.roundToInt().coerceIn(0, count - 1)
                                        if (nearest != lastHoverTab) {
                                            lastHoverTab = nearest
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            latestTabs.getOrNull(nearest)?.let { latestOnSelectTab(it) }
                                        }
                                    }
                                }
                            } finally {
                                holdJob?.cancel()
                                if (scrubbing && isScrubbing) {
                                    val curPos = dragPosState.floatValue
                                    val curSkew = dragSkewState.floatValue
                                    scope.launch {
                                        posAnim.snapTo(curPos)
                                        skewAnim.snapTo(curSkew)
                                        isScrubbing = false
                                        launch { liftAnim.animateTo(0f, OblatumMotionSpecs.XuanLift) }
                                        launch { skewAnim.animateTo(0f, OblatumMotionSpecs.XuanLift) }
                                        posAnim.animateTo(latestSelectedIndex.toFloat(), OblatumMotionSpecs.TapCrisp)
                                    }
                                }
                            }
                        }
                    },
            ) {
                // Layer 1 (Rest): Raised solid cotton cardstock active capsule riding purely on GPU!
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val livePos = if (isScrubbing) dragPosState.floatValue else posAnim.value
                            translationX = livePos * slotWidthPx
                            val l = if (motionEnabled) liftAnim.value else 0f
                            alpha = (1f - l * 1.45f).coerceIn(0f, 1f)
                        }
                        .width(slotWidth)
                        .fillMaxHeight()
                        .shadow(
                            elevation = 3.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = pillShadow,
                            spotColor = pillShadow,
                        )
                        .clip(CircleShape)
                        .background(pillFill)
                        .drawWithCache {
                            val strokePx = 0.75.dp.toPx()
                            val pillRadiusPx = size.height * 0.5f
                            val edgePath = buildOblatumPath(
                                width = size.width,
                                height = size.height,
                                cornerRadiusPx = pillRadiusPx,
                                isCircleOrPill = true,
                                insetPx = strokePx * 0.5f,
                            )
                            onDrawWithContent {
                                drawContent()
                                drawCutPaperEdge(
                                    path = edgePath,
                                    cornerRadiusPx = pillRadiusPx,
                                    topColor = pillTopHi,
                                    sideColor = Color.Transparent,
                                    bottomColor = pillBottomCore,
                                    strokeWidthPx = strokePx,
                                )
                            }
                        },
                )

                // Layer 2 (Middle): Tab icons & labels (readable THROUGH the lifted Xuan sheet during scrub!)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == selectedIndex
                        val tint = if (selected) selectedTint else unselectedTint
                        val label = stringResource(tab.labelRes)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .semantics {
                                    role = Role.Tab
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            MiuixIcon(
                                imageVector = ImageVector.vectorResource(tab.iconRes),
                                contentDescription = label,
                                modifier = Modifier.size(22.dp),
                                tint = tint,
                            )
                            Text(
                                text = label,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }

                // Layer 3 (Top, ONLY visible during drag/hold): Zero-backdrop translucent Xuan fiber sheet!
                if (motionEnabled) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val l = liftAnim.value.coerceIn(0f, 1f)
                                val livePos = if (isScrubbing) dragPosState.floatValue else posAnim.value
                                val liveSkew = if (isScrubbing) dragSkewState.floatValue else skewAnim.value
                                translationX = livePos * slotWidthPx
                                translationY = -l * liftYPx
                                rotationZ = liveSkew * l
                                scaleX = 1f + l * 0.085f
                                scaleY = 1f + l * 0.13f
                                alpha = (l * 1.25f).coerceIn(0f, 1f)
                            }
                            .width(slotWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .drawWithCache {
                                val strokePx = 1.25.dp.toPx()
                                val rPx = size.height * 0.5f
                                val edgePath = buildOblatumPath(
                                    width = size.width,
                                    height = size.height,
                                    cornerRadiusPx = rPx,
                                    isCircleOrPill = true,
                                    insetPx = strokePx * 0.5f,
                                )
                                onDrawBehind {
                                    drawRect(color = liftedFill)
                                    drawRect(brush = pulpBrush, alpha = if (dark) 0.14f else 0.20f)
                                    drawCutPaperEdge(
                                        path = edgePath,
                                        cornerRadiusPx = rPx,
                                        topColor = liftedEdge,
                                        sideColor = liftedEdge.copy(alpha = if (dark) 0.12f else 0.45f),
                                        bottomColor = liftedCore,
                                        strokeWidthPx = strokePx,
                                    )
                                }
                            },
                    )
                }
            }
        }
    }
}

/**
 * Circular floating translucent rice-paper icon button (for header actions & back-to-top button).
 */
@Composable
internal fun OblatumVellumCircleButton(
    onClick: () -> Unit,
    backdrop: Any?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    floatingShadow: Boolean = false,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
        label = "OblatumCirclePress",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(size)
            .oblatumVellumSurface(
                backdrop = backdrop,
                shape = CircleShape,
                cornerRadius = size * 0.5f,
                isCircleOrPill = true,
                alphaOverride = if (floatingShadow) null else 0.72f,
                shadowElevation = if (floatingShadow) 7.dp else 1.5.dp,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Full-height bottom sheet riding on MIUIX's native [OverlayBottomSheet] spring physics,
 * skinned with floating translucent Xuan rice paper via the `surface` Modifier hook.
 */
@Composable
internal fun OblatumVellumBottomSheet(
    show: Boolean,
    title: String?,
    onDismissRequest: () -> Unit,
    backdrop: Any?,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    sheetMaxWidth: Dp = 640.dp,
    insideMargin: DpSize = DpSize(20.dp, 0.dp),
    vellumAlpha: Float = 0.76f,
    content: @Composable (PaddingValues) -> Unit,
) {
    val sheetRadius = 28.dp
    val sheetShape = remember(sheetRadius) { OblatumSquircleShape(sheetRadius, topOnly = true) }

    OverlayBottomSheet(
        show = show,
        title = title,
        startAction = startAction,
        endAction = endAction,
        backgroundColor = Color.Transparent,
        cornerRadius = sheetRadius,
        sheetMaxWidth = sheetMaxWidth,
        outsideMargin = DpSize(0.dp, 0.dp),
        insideMargin = insideMargin,
        onDismissRequest = onDismissRequest,
        surface = {
            Modifier.oblatumVellumSurface(
                backdrop = backdrop,
                shape = sheetShape,
                cornerRadius = sheetRadius,
                isCircleOrPill = false,
                topOnly = true,
                alphaOverride = vellumAlpha,
                shadowElevation = 14.dp,
            )
        },
    ) {
        content(PaddingValues(0.dp))
    }
}

/**
 * Authentic Oblatum Wallet-Strap & Snap-Button Tactile Switch (`<ob-switch>` parity):
 * - Recessed capsule track (`50dp × 28dp`): neutral `#D3D8E0` (light) / anti-OLED-melt `#384052`
 *   (dark) when OFF; emerald `#0D8A62` (light) / mineral jade `#2B8258` (dark) when ON
 * - Concentric Gold-Standard-v2 laminated `#FFFFFF` rice-paper lining fades & springs in inside
 *   the colored ON track
 * - Raised circular die-cut cotton snap thumb (`#F5F5F5` light / `#C8D0DC` dark) with subtle
 *   face-cotton grain, 1px top highlight, 1px bottom paper core, and press squeeze physics
 */
@Composable
internal fun OblatumSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val dark = LocalOblatumDark.current
    val motionEnabled = LocalOblatumMotionConfig.current.enabled
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pressed by interactionSource.collectIsPressedAsState()

    val trackWidth = 50.dp
    val trackHeight = 28.dp
    val thumbInset = 3.dp
    val baseThumbSize = trackHeight - thumbInset * 2 // 22.dp
    val travelPx = with(density) { (trackWidth - thumbInset * 2 - baseThumbSize).toPx() }.coerceAtLeast(1f)
    val slopPx = with(density) { 5.dp.toPx() }

    val posAnim = remember { Animatable(if (checked) 1f else 0f) }
    val liftAnim = remember { Animatable(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    val dragPosState = remember { androidx.compose.runtime.mutableFloatStateOf(if (checked) 1f else 0f) }

    val latestChecked by rememberUpdatedState(checked)
    val latestOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestMotionEnabled by rememberUpdatedState(motionEnabled)

    LaunchedEffect(checked, motionEnabled) {
        if (!isScrubbing) {
            val target = if (checked) 1f else 0f
            dragPosState.floatValue = target
            if (motionEnabled) {
                posAnim.animateTo(target, OblatumMotionSpecs.TapCrisp)
            } else {
                posAnim.snapTo(target)
            }
        }
    }

    val onTrackColor = if (dark) OblatumPaperPalette.DarkAccentFill else OblatumPaperPalette.LightAccentFill
    val offTrackColor = if (dark) OblatumPaperPalette.DarkControlTrackOff else OblatumPaperPalette.LightControlTrackOff
    val livePos = (if (isScrubbing) dragPosState.floatValue else posAnim.value).coerceIn(0f, 1f)
    val trackColor = androidx.compose.ui.graphics.lerp(offTrackColor, onTrackColor, livePos)
    val riceAlpha = remember(onTrackColor, dark) {
        OblatumColorMath.suggestRicePaperAlpha(onTrackColor, darkTheme = dark)
    }

    val thumbColor = if (dark) OblatumPaperPalette.DarkInk else OblatumPaperPalette.LightSurface
    val thumbTopHi = if (dark) Color(0x52FFFFFF) else Color(0xEBFFFFFF)
    val thumbBottomCore = if (dark) Color(0x3804060A) else Color(0x1A11161E)
    val thumbShadow = if (dark) Color(0x5904060A) else Color(0x2E11161E)
    val faceGrainBrush = remember(density.density) { ShaderBrush(OblatumPaperTextures.faceGrainShader(density.density)) }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.48f)
            .size(width = trackWidth, height = trackHeight)
            .clip(CircleShape)
            .drawWithCache {
                val trackInsetTopShadow = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = if (dark) 0.34f else 0.14f),
                    0.35f to Color.Transparent,
                )
                val innerInsetPx = 3.dp.toPx()
                onDrawBehind {
                    drawRect(color = trackColor)
                    drawRect(brush = trackInsetTopShadow)

                    val safeRice = livePos
                    if (safeRice > 0.01f && size.width > innerInsetPx * 2f && size.height > innerInsetPx * 2f) {
                        val insetScale = 1f - (1f - safeRice) * 0.06f
                        val innerW = (size.width - innerInsetPx * 2f) * insetScale
                        val innerH = (size.height - innerInsetPx * 2f) * insetScale
                        val tl = Offset((size.width - innerW) * 0.5f, (size.height - innerH) * 0.5f)
                        val cr = CornerRadius(innerH * 0.5f, innerH * 0.5f)
                        drawRoundRect(
                            color = Color.White.copy(alpha = (riceAlpha * safeRice).coerceIn(0f, 1f)),
                            topLeft = tl,
                            size = Size(innerW, innerH),
                            cornerRadius = cr,
                        )
                    }
                }
            }
            .then(
                if (onCheckedChange != null && enabled) {
                    Modifier
                        .semantics {
                            role = Role.Switch
                            toggleableState = ToggleableState(checked)
                        }
                        .pointerInput(travelPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startX = down.position.x
                                val startPos = posAnim.value
                                var scrubbing = false
                                var holdJob: Job? = if (latestMotionEnabled) {
                                    scope.launch {
                                        delay(130L)
                                        dragPosState.floatValue = startPos
                                        scrubbing = true
                                        isScrubbing = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        liftAnim.animateTo(1f, OblatumMotionSpecs.XuanLift)
                                    }
                                } else {
                                    null
                                }
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            holdJob?.cancel()
                                            val curPos = if (scrubbing) dragPosState.floatValue else posAnim.value
                                            val next = if (scrubbing) curPos >= 0.5f else !latestChecked
                                            scope.launch {
                                                if (scrubbing) posAnim.snapTo(curPos)
                                                isScrubbing = false
                                                launch { liftAnim.animateTo(0f, OblatumMotionSpecs.XuanLift) }
                                                posAnim.animateTo(
                                                    if (next) 1f else 0f,
                                                    if (latestMotionEnabled) OblatumMotionSpecs.TapCrisp else OblatumMotionSpecs.Instant,
                                                )
                                            }
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (latestEnabled) latestOnCheckedChange?.invoke(next)
                                            break
                                        }
                                        val dx = change.position.x - startX
                                        if (!scrubbing && latestMotionEnabled && abs(dx) > slopPx) {
                                            holdJob?.cancel()
                                            dragPosState.floatValue = startPos
                                            scrubbing = true
                                            isScrubbing = true
                                            scope.launch { liftAnim.animateTo(1f, OblatumMotionSpecs.XuanLift) }
                                        }
                                        if (scrubbing) {
                                            change.consume()
                                            dragPosState.floatValue = (startPos + dx / travelPx).coerceIn(0f, 1f)
                                        }
                                    }
                                } finally {
                                    holdJob?.cancel()
                                    if (scrubbing && isScrubbing) {
                                        val curPos = dragPosState.floatValue
                                        scope.launch {
                                            posAnim.snapTo(curPos)
                                            isScrubbing = false
                                            launch { liftAnim.animateTo(0f, OblatumMotionSpecs.XuanLift) }
                                            posAnim.animateTo(
                                                if (latestChecked) 1f else 0f,
                                                OblatumMotionSpecs.TapCrisp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                } else {
                    Modifier.semantics {
                        role = Role.Switch
                        toggleableState = ToggleableState(checked)
                        if (!enabled) disabled()
                    }
                },
            )
            .padding(thumbInset),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Pure GPU-transformed snap thumb: solid cotton on tap, translucent Xuan lens on scrub/hold!
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val l = if (motionEnabled) liftAnim.value.coerceIn(0f, 1f) else 0f
                    translationX = livePos * travelPx
                    val pressSquishX = if (pressed && enabled && l < 0.1f) 1.10f else 1f
                    scaleX = pressSquishX + l * 0.24f
                    scaleY = 1f + l * 0.24f
                }
                .size(baseThumbSize)
                .shadow(
                    elevation = if (pressed && enabled) 1.5.dp else 3.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = thumbShadow,
                    spotColor = thumbShadow,
                )
                .clip(CircleShape)
                .drawWithCache {
                    val grainInset = 2.dp.toPx()
                    val strokePx = 0.75.dp.toPx()
                    val thumbRadiusPx = size.height * 0.5f
                    val thumbEdgePath = buildOblatumPath(
                        width = size.width,
                        height = size.height,
                        cornerRadiusPx = thumbRadiusPx,
                        isCircleOrPill = true,
                        insetPx = strokePx * 0.5f,
                    )
                    onDrawBehind {
                        val l = if (motionEnabled) liftAnim.value.coerceIn(0f, 1f) else 0f
                        drawRect(color = thumbColor.copy(alpha = (1f - l * 0.54f).coerceIn(0.42f, 1f)))
                        if (size.height > grainInset * 2f) {
                            drawRect(
                                brush = faceGrainBrush,
                                topLeft = Offset(0f, grainInset),
                                size = Size(size.width, size.height - grainInset * 2f),
                                alpha = if (dark) 0.16f else 0.22f,
                            )
                        }
                        drawCutPaperEdge(
                            path = thumbEdgePath,
                            cornerRadiusPx = thumbRadiusPx,
                            topColor = if (l > 0.25f) Color.White.copy(alpha = 0.92f) else thumbTopHi,
                            sideColor = if (l > 0.25f) Color.White.copy(alpha = 0.65f) else Color.Transparent,
                            bottomColor = thumbBottomCore,
                            strokeWidthPx = if (l > 0.25f) 1.25.dp.toPx() else strokePx,
                        )
                    }
                },
        )
    }
}

/**
 * Thin Layer 3 — Shared Switch Preference:
 * - [AppStyle.OBLATUM_PAPER]: MIUIX [BasicComponent] row carrying [OblatumSwitch] (wallet-strap
 *   track + Gold-Standard-v2 rice-paper ON lining + die-cut cotton snap thumb).
 * - [AppStyle.HYPEROS] / [AppStyle.MATERIAL]: Delegates straight to native MIUIX [SwitchPreference].
 */
@Composable
internal fun OblatumSwitchPreference(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    if (LocalAppStyle.current != AppStyle.OBLATUM_PAPER) {
        SwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = title,
            modifier = modifier,
            summary = summary,
            enabled = enabled,
        )
        return
    }

    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    BasicComponent(
        modifier = modifier.then(
            if (!enabled) Modifier.semantics(mergeDescendants = true) {} else Modifier,
        ),
        title = title,
        summary = summary,
        enabled = enabled,
        role = Role.Switch,
        interactionSource = interactionSource,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckedChange(!checked)
        },
        endActions = {
            OblatumSwitch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                interactionSource = interactionSource,
            )
        },
    )
}

/**
 * Shared Miniature Die-Cut Paper Badge (`OblatumPaperBadge`):
 * - `highlighted = true`: Plan C miniature laminated sky-cyan rice-paper tag (`#D6EEF7` / `#1C3542`)
 *   with concentric `#FFFFFF` inner rice veil, subtle top light, and feathered bottom core.
 * - `highlighted = false`: Calm matte Xuan cotton slip (`#EFEFE9` / `#2E3443`).
 */
@Composable
internal fun OblatumPaperBadge(
    text: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val dark = LocalOblatumDark.current
    val cornerRadius = 9.dp
    val shape = remember(cornerRadius) { OblatumSquircleShape(cornerRadius) }
    val fill = when {
        highlighted && dark -> Color(0xFF1C3542)
        highlighted -> Color(0xFFD6EEF7)
        dark -> Color(0xFF2E3443)
        else -> Color(0xFFEFEFE9)
    }
    val ink = when {
        highlighted && dark -> Color(0xFF67CBEB)
        highlighted -> Color(0xFF076F94)
        dark -> Color(0xFF9AA6BA)
        else -> OblatumPaperPalette.LightInkSecondary
    }
    val riceVeil = Color.White.copy(alpha = if (dark) 0.08f else 0.46f)
    val topHi = when {
        highlighted && dark -> Color(0x1EE0F2FA)
        highlighted -> Color(0xBCFFFFFF)
        dark -> Color(0x16DAE4F8)
        else -> Color(0xD8FFFFFF)
    }
    val bottomCore = when {
        highlighted && dark -> Color(0x52020408)
        highlighted -> Color(0x22086C90)
        dark -> Color(0x4A020408)
        else -> Color(0x1211161E)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val radiusPx = cornerRadius.toPx()
                val strokePx = 0.55.dp.toPx()
                val insetPx = 1.6.dp.toPx()
                val outerPath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = radiusPx,
                    isCircleOrPill = false,
                    insetPx = strokePx * 0.5f,
                )
                val innerPath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = radiusPx,
                    isCircleOrPill = false,
                    insetPx = insetPx,
                )
                onDrawBehind {
                    drawRect(color = fill)
                    if (highlighted && size.width > insetPx * 2f && size.height > insetPx * 2f) {
                        drawPath(path = innerPath, color = riceVeil)
                    }
                    drawCutPaperEdge(
                        path = outerPath,
                        cornerRadiusPx = radiusPx,
                        topColor = topHi,
                        sideColor = Color.Transparent,
                        bottomColor = bottomCore,
                        strokeWidthPx = strokePx,
                    )
                }
            }
            .padding(horizontal = 8.5.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1,
        )
    }
}

/**
 * Xiaomi-HyperOS-geometry circular (`CircleShape`) laminated rice-paper selection seal, used for
 * both System Icons radio marks and Request multi-select checkboxes (`OblatumCheckbox`).
 * - Unselected: subtle recessed cotton paper dimple (zero wireframe ring)
 * - Selected: sky-cyan OKLCH sandblast seal + concentric `#FFFFFF` rice-paper veil + crisp `Ok` mark
 */
@Composable
internal fun OblatumSelectionMark(
    selected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
) {
    val dark = LocalOblatumDark.current
    val motionEnabled = LocalOblatumMotionConfig.current.enabled
    val colors = MiuixTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val stampAnim = remember { Animatable(1f) }
    var lastSelected by remember { mutableStateOf(selected) }
    LaunchedEffect(selected, motionEnabled) {
        val newlySelected = selected && !lastSelected
        lastSelected = selected
        if (newlySelected && motionEnabled) {
            stampAnim.snapTo(0.80f)
            stampAnim.animateTo(1f, OblatumMotionSpecs.TapCrisp)
        } else {
            stampAnim.snapTo(1f)
        }
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && motionEnabled) 0.90f else 1f,
        animationSpec = if (motionEnabled) OblatumMotionSpecs.TapCrisp else OblatumMotionSpecs.Instant,
        label = "OblatumSealPress",
    )
    val scale = pressScale * stampAnim.value
    val baseFill = if (dark) OblatumPaperPalette.DarkPrimaryFill else colors.primary
    val sandblast = remember(baseFill) { OblatumColorMath.resolveAutoSandblast(baseFill, mix = 0.72) }
    val riceAlpha = remember(baseFill, dark) {
        OblatumColorMath.suggestRicePaperAlpha(baseFill, darkTheme = dark)
    }
    val offBg = if (dark) Color(0xFF171B23) else Color(0xFFE4E7EE)
    val shadowTint = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x30086C90)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(size)
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = shadowTint,
                        spotColor = shadowTint,
                    )
                } else {
                    Modifier
                },
            )
            .clip(CircleShape)
            .drawWithCache {
                val strokePx = 0.65.dp.toPx()
                val rPx = this.size.minDimension * 0.5f
                val outerPath = buildOblatumPath(
                    width = this.size.width,
                    height = this.size.height,
                    cornerRadiusPx = rPx,
                    isCircleOrPill = true,
                    insetPx = strokePx * 0.5f,
                )
                val innerInset = 2.dp.toPx()
                val innerPath = buildOblatumPath(
                    width = this.size.width,
                    height = this.size.height,
                    cornerRadiusPx = rPx,
                    isCircleOrPill = true,
                    insetPx = innerInset,
                )
                val selectedGrad = Brush.verticalGradient(
                    colors = listOf(sandblast.baseColor, sandblast.targetColor),
                )
                val dimpleTopShadow = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = if (dark) 0.44f else 0.14f),
                    0.45f to Color.Transparent,
                )
                onDrawBehind {
                    if (selected) {
                        drawRect(brush = selectedGrad)
                        if (riceAlpha > 0.01f && this.size.minDimension > innerInset * 2f) {
                            drawPath(path = innerPath, color = Color.White.copy(alpha = riceAlpha))
                        }
                        drawCutPaperEdge(
                            path = outerPath,
                            cornerRadiusPx = rPx,
                            topColor = Color.White.copy(alpha = if (dark) 0.24f else 0.44f),
                            sideColor = Color.Transparent,
                            bottomColor = if (dark) OblatumPaperPalette.DarkPrimaryCore else OblatumPaperPalette.LightPrimaryCore,
                            strokeWidthPx = strokePx,
                        )
                    } else {
                        drawRect(color = offBg)
                        drawRect(brush = dimpleTopShadow)
                        drawCutPaperEdge(
                            path = outerPath,
                            cornerRadiusPx = rPx,
                            topColor = Color.Black.copy(alpha = if (dark) 0.28f else 0.09f),
                            sideColor = Color.Transparent,
                            bottomColor = Color.White.copy(alpha = if (dark) 0.10f else 0.78f),
                            strokeWidthPx = strokePx,
                        )
                    }
                }
            }
            .then(
                if (onClick != null) {
                    Modifier.toggleable(
                        value = selected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Checkbox,
                        onValueChange = { onClick() },
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Symbol(
                symbol = MiuixIcons.Symbol.Ok,
                contentDescription = null,
                modifier = Modifier.size(size * 0.60f),
                tint = colors.onPrimary,
            )
        }
    }
}

/**
 * Recessed Xiaomi-squircle specimen well (`OblatumIconWell`) for System Icons preview strips
 * and Apply launcher icon slots: soft recessed paper surface with top inner shadow and subtle
 * bottom rim highlight so icons sit cleanly like die-cut specimens in a mat tray.
 */
@Composable
internal fun OblatumIconWell(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = LocalOblatumDark.current
    val shape = remember(cornerRadius) { OblatumSquircleShape(cornerRadius) }
    val bg = if (dark) Color(0xFF181C24) else Color(0xFFECEEEB)

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .drawWithCache {
                val radiusPx = cornerRadius.toPx()
                val strokePx = 0.6.dp.toPx()
                val edgePath = buildOblatumPath(
                    width = size.width,
                    height = size.height,
                    cornerRadiusPx = radiusPx,
                    isCircleOrPill = false,
                    insetPx = strokePx * 0.5f,
                )
                val innerTopShadow = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = if (dark) 0.36f else 0.075f),
                    0.26f to Color.Transparent,
                )
                onDrawBehind {
                    drawRect(brush = innerTopShadow)
                    drawCutPaperEdge(
                        path = edgePath,
                        cornerRadiusPx = radiusPx,
                        topColor = Color.Black.copy(alpha = if (dark) 0.24f else 0.06f),
                        sideColor = Color.Transparent,
                        bottomColor = Color.White.copy(alpha = if (dark) 0.08f else 0.84f),
                        strokeWidthPx = strokePx,
                    )
                }
            },
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Compact die-cut circular cotton cardstock button (e.g. Sheet close `×` or Lightbox close `×`).
 */
@Composable
internal fun OblatumDieCutCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    overDarkMedia: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = LocalOblatumDark.current || overDarkMedia
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
        label = "OblatumDieCutCirclePress",
    )
    val fill = when {
        overDarkMedia -> Color(0xC4222630)
        dark -> OblatumPaperPalette.DarkSurfaceRaised
        else -> OblatumPaperPalette.LightSurfaceRaised
    }
    val topHi = if (dark) Color(0x22DAE4F8) else Color(0xF0FFFFFF)
    val bottomCore = if (dark) Color(0x66020408) else Color(0x1611161E)
    val shadowTint = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x1C11161E)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(size)
            .shadow(
                elevation = if (pressed) 0.5.dp else 2.5.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = shadowTint,
                spotColor = shadowTint,
            )
            .clip(CircleShape)
            .background(fill)
            .drawWithCache {
                val strokePx = 0.7.dp.toPx()
                val rPx = this.size.minDimension * 0.5f
                val path = buildOblatumPath(
                    width = this.size.width,
                    height = this.size.height,
                    cornerRadiusPx = rPx,
                    isCircleOrPill = true,
                    insetPx = strokePx * 0.5f,
                )
                onDrawBehind {
                    drawCutPaperEdge(
                        path = path,
                        cornerRadiusPx = rPx,
                        topColor = topHi,
                        sideColor = Color.Transparent,
                        bottomColor = bottomCore,
                        strokeWidthPx = strokePx,
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Pure flat typographic radio row inside translucent rice-paper dialogs/menus:
 * strictly zero button shell, zero elevation, zero empty wireframe circle.
 * Selected state uses crisp primary sky-cyan ink + trailing `Ok` checkmark.
 */
@Composable
internal fun OblatumDialogRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(OblatumSquircleShape(14.dp))
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.body1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.primary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Symbol(
                symbol = MiuixIcons.Symbol.Ok,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 10.dp)
                    .size(16.dp),
                tint = colors.primary,
            )
        }
    }
}

/**
 * Exact continuous G2 squircle cut-paper edge stroke (overhead top breath -> clean zero-glare
 * sides -> thin bottom paper core), keeping framing light strictly along the contour without
 * bleeding over nested media content.
 */
@Composable
internal fun Modifier.oblatumCutPaperFrameEdge(
    cornerRadius: Dp,
    dark: Boolean = LocalOblatumDark.current,
    strokeWidth: Dp = 0.75.dp,
): Modifier {
    val topHi = if (dark) OblatumPaperPalette.DarkSurfaceTopHighlight else OblatumPaperPalette.LightSurfaceTopHighlight
    val botCore = if (dark) OblatumPaperPalette.DarkSurfaceCore else OblatumPaperPalette.LightSurfaceCore
    return this.drawWithCache {
        val radiusPx = cornerRadius.toPx()
        val strokePx = strokeWidth.toPx()
        val path = buildOblatumPath(
            width = size.width,
            height = size.height,
            cornerRadiusPx = radiusPx,
            isCircleOrPill = false,
            insetPx = strokePx * 0.5f,
        )
        onDrawWithContent {
            drawContent()
            drawCutPaperEdge(
                path = path,
                cornerRadiusPx = radiusPx,
                topColor = topHi,
                sideColor = Color.Transparent,
                bottomColor = botCore,
                strokeWidthPx = strokePx,
            )
        }
    }
}

/**
 * Exact concentric G2 squircle laminated rice-paper background for selected segmented paper chips
 * (e.g. Icon Detail Proposal A compare switcher): OKLCH auto-sandblast base + exact concentric
 * `#FFFFFF` rice-paper inner lining + soft cut-paper top/bottom edge.
 */
@Composable
internal fun Modifier.oblatumLaminatedChipBackground(
    cornerRadius: Dp,
    selected: Boolean,
    baseFill: Color,
    dark: Boolean = LocalOblatumDark.current,
): Modifier {
    if (!selected) return this
    val sandblast = remember(baseFill) { OblatumColorMath.resolveAutoSandblast(baseFill, mix = 0.72) }
    val riceAlpha = remember(baseFill, dark) {
        OblatumColorMath.suggestRicePaperAlpha(baseFill, darkTheme = dark)
    }
    val topHi = if (dark) Color(0x33FFFFFF) else Color(0x52FFFFFF)
    val botCore = if (dark) OblatumPaperPalette.DarkPrimaryCore else OblatumPaperPalette.LightPrimaryCore
    return this.drawWithCache {
        val radiusPx = cornerRadius.toPx()
        val strokePx = 0.75.dp.toPx()
        val insetPx = 2.2.dp.toPx()
        val outerPath = buildOblatumPath(
            width = size.width,
            height = size.height,
            cornerRadiusPx = radiusPx,
            isCircleOrPill = false,
            insetPx = strokePx * 0.5f,
        )
        val innerPath = buildOblatumPath(
            width = size.width,
            height = size.height,
            cornerRadiusPx = radiusPx,
            isCircleOrPill = false,
            insetPx = insetPx,
        )
        val selectedGrad = Brush.verticalGradient(
            colors = listOf(sandblast.baseColor, sandblast.targetColor),
        )
        val topWash = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.05f else 0.10f),
            0.38f to Color.Transparent,
        )
        onDrawBehind {
            drawRect(brush = selectedGrad)
            drawRect(brush = topWash)
            if (riceAlpha > 0.01f && size.width > insetPx * 2f && size.height > insetPx * 2f) {
                drawPath(path = innerPath, color = Color.White.copy(alpha = riceAlpha))
            }
            drawCutPaperEdge(
                path = outerPath,
                cornerRadiusPx = radiusPx,
                topColor = topHi,
                sideColor = Color.Transparent,
                bottomColor = botCore,
                strokeWidthPx = strokePx,
            )
        }
    }
}

/**
 * Floating Translucent Rice-Paper Action/Selection Popup anchored to [anchorBounds] via
 * MIUIX's root [MiuixPopupUtils.PopupLayout] so API 33+ samples the live [LocalHyperOsBackdrop]
 * with genuine 360° organic-pulp Xuan translucency and Xiaomi squircle `20.dp` corners.
 * Uses a single-pass custom [Layout] + host window-origin delta for zero first-frame jump,
 * split-screen/freeform accuracy, and full RTL mirroring.
 */
@Composable
internal fun OblatumVellumAnchoredPopup(
    show: Boolean,
    anchorBounds: IntRect,
    onDismissRequest: () -> Unit,
    minWidth: Dp = 176.dp,
    maxWidth: Dp = 248.dp,
    maxHeight: Dp = 320.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalHyperOsBackdrop.current
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val statusTopPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx() }
    val navBottomPx = with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().roundToPx() }
    val edgeMarginPx = with(density) { 14.dp.roundToPx() }
    val anchorGapPx = with(density) { 6.dp.roundToPx() }
    var hostOrigin by remember { mutableStateOf(IntOffset.Zero) }
    val cornerRadius = 20.dp
    val popupShape = remember(cornerRadius) { OblatumSquircleShape(cornerRadius) }

    val latestShow by rememberUpdatedState(show)
    val latestOnDismiss by rememberUpdatedState(onDismissRequest)
    val visibleState = remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        if (visibleState.value != show) {
            visibleState.value = show
        }
    }
    LaunchedEffect(visibleState.value) {
        if (!visibleState.value && latestShow) {
            latestOnDismiss()
        }
    }

    MiuixPopupUtils.PopupLayout(
        visible = visibleState,
        enterTransition = fadeIn(tween(140)),
        exitTransition = fadeOut(tween(110)),
        enableWindowDim = false,
        enableBackHandler = true,
        renderInRootScaffold = true,
    ) {
        val cardScale = remember { Animatable(0.92f) }
        val pivotAbove = remember { BooleanArray(1) }
        LaunchedEffect(visibleState.value) {
            if (visibleState.value) {
                cardScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
                )
            } else {
                cardScale.animateTo(
                    targetValue = 0.92f,
                    animationSpec = tween(durationMillis = 110),
                )
            }
        }
        val interactive = show && visibleState.value
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val rect = coords.boundsInWindow().roundToIntRect()
                    hostOrigin = IntOffset(rect.left, rect.top)
                }
                .then(
                    if (interactive) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { latestOnDismiss() },
                        )
                    } else {
                        Modifier
                    },
                ),
        ) {
            Layout(
                content = {
                    Column(
                        modifier = Modifier
                            .graphicsLayer {
                                val s = cardScale.value
                                scaleX = s
                                scaleY = s
                                transformOrigin = TransformOrigin(
                                    pivotFractionX = if (rtl) 0f else 1f,
                                    pivotFractionY = if (pivotAbove[0]) 1f else 0f,
                                )
                            }
                            .widthIn(min = minWidth, max = maxWidth)
                            .heightIn(max = maxHeight)
                            .oblatumVellumSurface(
                                backdrop = backdrop,
                                shape = popupShape,
                                cornerRadius = cornerRadius,
                                isCircleOrPill = false,
                                alphaOverride = 0.78f,
                                shadowElevation = 14.dp,
                            )
                            .then(
                                if (interactive) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .verticalScroll(rememberScrollState(), enabled = interactive)
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        content = content,
                    )
                },
            ) { measurables, constraints ->
                val hostW = constraints.maxWidth
                val hostH = constraints.maxHeight
                val minY = (statusTopPx - hostOrigin.y).coerceAtLeast(0) + edgeMarginPx
                val availW = (hostW - edgeMarginPx * 2).coerceAtLeast(0)
                val availH = (hostH - minY - navBottomPx - edgeMarginPx).coerceAtLeast(0)
                val placeable = measurables.first().measure(
                    constraints.copy(
                        minWidth = 0,
                        minHeight = 0,
                        maxWidth = availW,
                        maxHeight = availH,
                    ),
                )
                val pw = placeable.width
                val ph = placeable.height
                val localLeft = anchorBounds.left - hostOrigin.x
                val localRight = anchorBounds.right - hostOrigin.x
                val localTop = anchorBounds.top - hostOrigin.y
                val localBottom = anchorBounds.bottom - hostOrigin.y

                val rawX = if (anchorBounds.width > 0) {
                    if (rtl) localLeft else localRight - pw
                } else {
                    if (rtl) edgeMarginPx else hostW - pw - edgeMarginPx
                }
                val maxX = (hostW - pw - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                val x = rawX.coerceIn(edgeMarginPx, maxX)

                val maxY = (hostH - navBottomPx - ph - edgeMarginPx).coerceAtLeast(minY)
                val belowY = if (anchorBounds.height > 0) localBottom + anchorGapPx else minY
                val aboveY = localTop - ph - anchorGapPx
                val placeAbove = belowY > maxY && aboveY >= minY
                pivotAbove[0] = placeAbove
                val y = if (placeAbove) aboveY.coerceIn(minY, maxY) else belowY.coerceIn(minY, maxY)

                layout(hostW, hostH) {
                    // Use physical coordinates directly; placeRelative would double-mirror RTL.
                    placeable.place(x, y)
                }
            }
        }
    }
}

/**
 * Shared Settings Dropdown Preference:
 * - [AppStyle.OBLATUM_PAPER]: MIUIX [BasicComponent] row launching [OblatumVellumAnchoredPopup]
 *   with genuine 360° organic-pulp translucent rice paper and clean flat typographic selection rows.
 * - [AppStyle.HYPEROS] / [AppStyle.MATERIAL]: Delegates straight to native [OverlayDropdownPreference].
 */
@Composable
internal fun OblatumDropdownPreference(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
) {
    if (LocalAppStyle.current != AppStyle.OBLATUM_PAPER) {
        OverlayDropdownPreference(
            items = items,
            selectedIndex = selectedIndex,
            title = title,
            summary = summary,
            onSelectedIndexChange = onSelectedIndexChange,
            modifier = modifier,
        )
        return
    }

    val colors = MiuixTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(IntRect.Zero) }
    val selectedLabel = items.getOrNull(selectedIndex).orEmpty()

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            anchorBounds = coords.boundsInWindow().roundToIntRect()
        },
    ) {
        BasicComponent(
            title = title,
            summary = summary,
            onClick = { expanded = true },
            endActions = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = selectedLabel,
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 148.dp),
                    )
                    Symbol(
                        symbol = MiuixIcons.Symbol.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colors.onSurfaceVariantSummary,
                    )
                }
            },
        )

        OblatumVellumAnchoredPopup(
            show = expanded,
            anchorBounds = anchorBounds,
            onDismissRequest = { expanded = false },
            minWidth = 188.dp,
            maxWidth = 264.dp,
        ) {
            items.forEachIndexed { index, label ->
                OblatumDialogRadioRow(
                    title = label,
                    selected = index == selectedIndex,
                    enabled = expanded,
                    onClick = {
                        if (!expanded) return@OblatumDialogRadioRow
                        expanded = false
                        onSelectedIndexChange(index)
                    },
                )
            }
        }
    }
}
