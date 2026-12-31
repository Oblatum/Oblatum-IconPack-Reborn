package com.oblatum.iconpack.ui.miuix

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.google.android.material.R as MaterialR
import com.google.android.material.color.MaterialColors
import dev.jahir.blueprint.extensions.PaperTiltSensorController
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

internal data class OblatumMotionConfig(
    val enabled: Boolean = true,
)

internal val LocalAppStyle = staticCompositionLocalOf { AppStyle.OBLATUM_PAPER }
internal val LocalOblatumDark = staticCompositionLocalOf { false }
internal val LocalOblatumOled = staticCompositionLocalOf { false }
internal val LocalOblatumVellumPreset = staticCompositionLocalOf { OblatumVellumPreset.COTTON_WHISPER }
internal val LocalOblatumMotionConfig = staticCompositionLocalOf { OblatumMotionConfig() }

/**
 * Applies the active parallel appearance style:
 * - [AppStyle.OBLATUM_PAPER]: Oblatum Modern Paper UI palette (Xuan cardstock / V4 darkroom obsidian)
 *   driving the shared Miuix skeleton.
 * - [AppStyle.HYPEROS]: Native MIUIX HyperOS light/dark colors.
 * - [AppStyle.MATERIAL]: Bridges Blueprint's Material colors for embedded Miuix sub-views.
 */
@Composable
internal fun OblatumTheme(
    appStyle: AppStyle? = null,
    hyperOsEnabled: Boolean? = null,
    oledBackdrop: Boolean? = null,
    vellumPreset: OblatumVellumPreset? = null,
    animationsEnabled: Boolean = true,
    syncSystemBars: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isNight = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val resolvedStyle = appStyle ?: when (hyperOsEnabled) {
        true -> {
            val saved = HyperOsStyle.current(context)
            if (saved.usesMiuixShell) saved else AppStyle.OBLATUM_PAPER
        }
        false -> AppStyle.MATERIAL
        null -> HyperOsStyle.current(context)
    }
    val resolvedOled = oledBackdrop ?: HyperOsStyle.oledBackdrop(context)
    val resolvedVellum = vellumPreset ?: HyperOsStyle.vellumPreset(context)
    val resolvedMotion = remember(context, configuration, animationsEnabled) {
        OblatumMotionConfig(
            enabled = animationsEnabled && PaperTiltSensorController.areSystemAnimatorsEnabled(context),
        )
    }

    if (syncSystemBars) {
        val view = LocalView.current
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isNight
                isAppearanceLightNavigationBars = !isNight
            }
        }
    }

    CompositionLocalProvider(
        LocalAppStyle provides resolvedStyle,
        LocalOblatumDark provides isNight,
        LocalOblatumOled provides resolvedOled,
        LocalOblatumVellumPreset provides resolvedVellum,
        LocalOblatumMotionConfig provides resolvedMotion,
    ) {
        if (resolvedStyle.usesMiuixShell) {
            val mode = if (isNight) ColorSchemeMode.Dark else ColorSchemeMode.Light
            val paperLight = remember { oblatumPaperLightColorScheme() }
            val paperDark = remember(resolvedOled) { oblatumPaperDarkColorScheme(oled = resolvedOled) }
            val hyperLight = remember { lightColorScheme() }
            val hyperDark = remember { darkColorScheme() }
            val isPaper = resolvedStyle == AppStyle.OBLATUM_PAPER
            val controller = remember(mode, isPaper, paperLight, paperDark, hyperLight, hyperDark) {
                ThemeController(
                    colorSchemeMode = mode,
                    lightColors = if (isPaper) paperLight else hyperLight,
                    darkColors = if (isPaper) paperDark else hyperDark,
                )
            }
            MiuixTheme(controller = controller, content = content)
        } else {
            val colors = remember(context, configuration) { context.materialBridgeColors() }
            MiuixTheme(colors = colors, content = content)
        }
    }
}

internal fun oblatumPaperLightColorScheme(): Colors {
    val base = lightColorScheme()
    val p = OblatumPaperPalette
    return base.copy(
        primary = p.LightPrimary,
        onPrimary = p.LightOnAccent,
        primaryVariant = p.LightPrimaryFill,
        onPrimaryVariant = p.LightOnAccent,
        error = p.LightDanger,
        onError = p.LightOnAccent,
        disabledPrimary = lerp(p.LightCanvas, p.LightPrimary, 0.28f),
        disabledPrimaryButton = lerp(p.LightCanvas, p.LightPrimary, 0.22f),
        disabledOnPrimaryButton = p.LightInkMuted,
        primaryContainer = lerp(p.LightSurface, p.LightPrimary, 0.12f),
        onPrimaryContainer = p.LightPrimary,
        // In MIUIX Colors, `secondary` / `onSecondary` drive unchecked Switch & Checkbox tracks/thumbs.
        secondary = p.LightControlTrackOff,
        onSecondary = p.LightSurface,
        secondaryVariant = p.LightControlTrackOff,
        onSecondaryVariant = p.LightInkSecondary,
        disabledSecondary = p.LightControlTrackOffDisabled,
        disabledOnSecondary = p.LightSurface,
        secondaryContainer = p.LightSurfaceSunken,
        onSecondaryContainer = p.LightInk,
        tertiaryContainer = lerp(p.LightCanvas, p.LightPrimary, 0.11f),
        onTertiaryContainer = p.LightPrimary,
        background = p.LightCanvas,
        onBackground = p.LightInk,
        onBackgroundVariant = p.LightInkSecondary,
        surface = p.LightCanvas,
        onSurface = p.LightInk,
        surfaceVariant = p.LightCanvasSubtle,
        onSurfaceSecondary = p.LightInkSecondary,
        onSurfaceVariantSummary = p.LightInkMuted,
        onSurfaceVariantActions = p.LightInkSecondary,
        disabledOnSurface = p.LightInkMuted.copy(alpha = 0.55f),
        surfaceContainer = p.LightSurface,
        onSurfaceContainer = p.LightInk,
        onSurfaceContainerVariant = p.LightInkSecondary,
        surfaceContainerHigh = p.LightSurfaceSunken,
        onSurfaceContainerHigh = p.LightInk,
        surfaceContainerHighest = p.LightSurfaceRaised,
        onSurfaceContainerHighest = p.LightInk,
        outline = Color(0x38181E27),
        dividerLine = p.LightDivider,
    )
}

internal fun oblatumPaperDarkColorScheme(oled: Boolean): Colors {
    val base = darkColorScheme()
    val p = OblatumPaperPalette
    val canvas = if (oled) p.DarkCanvasOled else p.DarkCanvas
    return base.copy(
        primary = p.DarkPrimary,
        onPrimary = p.DarkOnAccent,
        primaryVariant = p.DarkPrimaryFill,
        onPrimaryVariant = p.DarkOnAccent,
        error = p.DarkDanger,
        onError = p.DarkOnAccent,
        disabledPrimary = lerp(p.DarkSurface, p.DarkPrimary, 0.30f),
        disabledPrimaryButton = lerp(p.DarkSurface, p.DarkPrimary, 0.22f),
        disabledOnPrimaryButton = p.DarkInkMuted,
        primaryContainer = lerp(p.DarkSurface, p.DarkPrimary, 0.20f),
        onPrimaryContainer = p.DarkInk,
        // Anti-OLED-melt `#384052` (L* 26) unchecked Switch & Checkbox track with soft silver thumb.
        secondary = p.DarkControlTrackOff,
        onSecondary = p.DarkInk,
        secondaryVariant = p.DarkControlTrackOff,
        onSecondaryVariant = p.DarkInkSecondary,
        disabledSecondary = p.DarkControlTrackOffDisabled,
        disabledOnSecondary = p.DarkInkMuted,
        secondaryContainer = p.DarkSurfaceRaised,
        onSecondaryContainer = p.DarkInk,
        tertiaryContainer = lerp(p.DarkSurface, p.DarkPrimary, 0.20f),
        onTertiaryContainer = p.DarkPrimary,
        background = canvas,
        onBackground = p.DarkInk,
        onBackgroundVariant = p.DarkInkSecondary,
        surface = canvas,
        onSurface = p.DarkInk,
        surfaceVariant = p.DarkCanvasSubtle,
        onSurfaceSecondary = p.DarkInkSecondary,
        onSurfaceVariantSummary = p.DarkInkMuted,
        onSurfaceVariantActions = p.DarkInkSecondary,
        disabledOnSurface = p.DarkInkMuted.copy(alpha = 0.55f),
        surfaceContainer = p.DarkSurface,
        onSurfaceContainer = p.DarkInk,
        onSurfaceContainerVariant = p.DarkInkSecondary,
        surfaceContainerHigh = p.DarkSurfaceSunken,
        onSurfaceContainerHigh = p.DarkInk,
        surfaceContainerHighest = p.DarkSurfaceRaised,
        onSurfaceContainerHighest = p.DarkInk,
        outline = Color(0x3DC8D0DC),
        dividerLine = p.DarkDivider,
    )
}

private fun Context.materialBridgeColors(): Colors {
    fun color(attr: Int) = Color(MaterialColors.getColor(this, attr, "Oblatum"))
    val background = color(android.R.attr.colorBackground)
    val dark = background.luminance() < 0.5f
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    val accent = color(MaterialR.attr.colorSecondary)
    val onAccent = color(MaterialR.attr.colorOnSecondary)
    val card = color(MaterialR.attr.colorSurface)
    val canvas = if (dark) background else lerp(background, Color.Black, 0.035f)
    return scheme.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryVariant = accent,
        disabledPrimaryButton = lerp(canvas, accent, 0.16f),
        disabledOnPrimaryButton = scheme.onSurfaceVariantSummary,
        surface = canvas,
        surfaceContainer = if (dark) card else lerp(card, Color.White, 0.9f),
        tertiaryContainer = lerp(canvas, accent, 0.14f),
        onTertiaryContainer = accent,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
