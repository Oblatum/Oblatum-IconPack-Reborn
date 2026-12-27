package com.oblatum.iconpack.ui.miuix

import android.content.Context
import androidx.annotation.StyleRes
import com.oblatum.iconpack.R
import dev.jahir.frames.data.Preferences

/**
 * Parallel three-style presentation modes:
 * - [OBLATUM_PAPER]: Oblatum Modern Paper UI on top of the Miuix interactive skeleton
 *   (Xuan cardstock / V4 darkroom obsidian, AGSL 360° organic-pulp floating vellum, Gold Standard v2).
 * - [HYPEROS]: Native MIUIX HyperOS shell with `miuix-glass` liquid glass chrome.
 * - [MATERIAL]: Classic Blueprint / Frames Material 3 XML presentation.
 */
internal enum class AppStyle(val key: String) {
    OBLATUM_PAPER("oblatum"),
    HYPEROS("hyperos"),
    MATERIAL("material"),
    ;

    val usesMiuixShell: Boolean
        get() = this != MATERIAL

    companion object {
        fun fromKey(key: String?): AppStyle? = entries.firstOrNull { it.key == key }
    }
}

internal object HyperOsStyle {
    private const val PREFS = "oblatum_appearance"
    private const val ENABLED = "hyperos"
    private const val APP_STYLE = "app_style"
    private const val OBLATUM_OLED = "oblatum_oled"
    private const val OBLATUM_VELLUM_PRESET = "oblatum_vellum_preset"
    private const val M3_RESTORED_V1 = "m3_restored_v1"

    fun current(context: Context): AppStyle {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        AppStyle.fromKey(sp.getString(APP_STYLE, null))?.let { return it }
        if (sp.contains(ENABLED) && !sp.getBoolean(ENABLED, true)) {
            return AppStyle.MATERIAL
        }
        return AppStyle.OBLATUM_PAPER
    }

    fun setStyle(context: Context, style: AppStyle) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(APP_STYLE, style.key)
            .putBoolean(ENABLED, style.usesMiuixShell)
            .commit()
    }

    fun enabled(context: Context): Boolean = current(context).usesMiuixShell

    fun setEnabled(context: Context, enabled: Boolean) {
        setStyle(context, if (enabled) AppStyle.OBLATUM_PAPER else AppStyle.MATERIAL)
    }

    fun oledBackdrop(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(OBLATUM_OLED, false)

    fun setOledBackdrop(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(OBLATUM_OLED, enabled)
            .commit()
    }

    fun vellumPreset(context: Context): OblatumVellumPreset =
        OblatumVellumPreset.fromKey(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(OBLATUM_VELLUM_PRESET, null),
        )

    fun setVellumPreset(context: Context, preset: OblatumVellumPreset) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(OBLATUM_VELLUM_PRESET, preset.key)
            .commit()
    }

    /**
     * One-time migration for devices upgrading from earlier preview builds where
     * HyperOsStyle.clearMaterialThemeOptions forced useMaterialYou = false, leaving
     * Blueprint stuck on MD2 (Theme.MaterialComponents) instead of native Material 3.
     */
    fun ensureM3DefaultOnce(context: Context, preferences: Preferences) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!sp.getBoolean(M3_RESTORED_V1, false)) {
            sp.edit().putBoolean(M3_RESTORED_V1, true).apply()
            if (!preferences.useMaterialYou) preferences.useMaterialYou = true
        }
    }

    /**
     * Miuix-backed styles (Oblatum Paper / HyperOS) use their own native light/dark palettes
     * and ignore Material-only AMOLED/navbar overrides while keeping the user's Material You
     * (MD3) preference intact so switching back to Blueprint stays on native Material 3.
     */
    fun clearMaterialThemeOptions(context: Context, preferences: Preferences) {
        ensureM3DefaultOnce(context, preferences)
        if (preferences.usesAmoledTheme) preferences.usesAmoledTheme = false
        if (preferences.shouldColorNavbar) preferences.shouldColorNavbar = false
    }

    fun clearMaterialThemeOptions(preferences: Preferences) {
        if (preferences.usesAmoledTheme) preferences.usesAmoledTheme = false
        if (preferences.shouldColorNavbar) preferences.shouldColorNavbar = false
    }

    @StyleRes
    fun theme(context: Context, @StyleRes materialTheme: Int): Int = when (current(context)) {
        AppStyle.OBLATUM_PAPER -> R.style.MyApp_Default_OblatumPaper
        AppStyle.HYPEROS -> R.style.MyApp_Default_HyperOs
        AppStyle.MATERIAL -> materialTheme
    }
}
