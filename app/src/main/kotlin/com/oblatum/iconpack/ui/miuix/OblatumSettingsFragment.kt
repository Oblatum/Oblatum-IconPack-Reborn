package com.oblatum.iconpack.ui.miuix

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.oblatum.iconpack.R
import dev.jahir.blueprint.BuildConfig as BlueprintBuildConfig
import dev.jahir.blueprint.data.models.loadAboutLegalInfo
import dev.jahir.blueprint.extensions.DesktopWallpaperResolver
import dev.jahir.frames.R as FramesR
import dev.jahir.frames.extensions.context.dataCacheSize
import dev.jahir.frames.extensions.context.openLink
import dev.jahir.frames.ui.fragments.SettingsFragment
import kotlin.concurrent.thread

internal class OblatumSettingsFragment : SettingsFragment() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var clearingCache: Boolean = false

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        if (HyperOsStyle.enabled(requireContext())) {
            preferenceScreen = preferenceManager.createPreferenceScreen(requireContext())
            return
        }
        super.onCreatePreferences(savedInstanceState, rootKey)
        findPreference<Preference>("dashboard_version")?.apply {
            title = BlueprintBuildConfig.DASHBOARD_NAME
            summary = BlueprintBuildConfig.DASHBOARD_VERSION
        }
        findPreference<Preference>("app_style")?.apply {
            val current = HyperOsStyle.current(requireContext())
            summary = getString(
                when (current) {
                    AppStyle.OBLATUM_PAPER -> R.string.app_style_oblatum
                    AppStyle.HYPEROS -> R.string.app_style_hyperos
                    AppStyle.MATERIAL -> R.string.app_style_material
                },
            )
            setOnPreferenceClickListener {
                showAppStylePickerDialog()
                true
            }
        }
        findPreference<Preference>("preview_wallpaper")?.apply {
            setOnPreferenceClickListener {
                showPreviewWallpaperDialog()
                true
            }
        }
        findPreference<Preference>("clear_data_cache")?.apply {
            setOnPreferenceClickListener {
                if (clearingCache) return@setOnPreferenceClickListener true
                val ctx = this@OblatumSettingsFragment.context ?: return@setOnPreferenceClickListener true
                showDialog(
                    MaterialAlertDialogBuilder(ctx)
                        .setTitle(FramesR.string.clear_data_cache)
                        .setMessage(R.string.hyperos_clear_cache_confirm)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(android.R.string.ok) { _, _ ->
                            if (clearingCache) return@setPositiveButton
                            clearingCache = true
                            val appCtx = ctx.applicationContext
                            thread(start = true, name = "ClearAppCache") {
                                val updatedSize = runCatching {
                                    clearAppCacheOnly(appCtx)
                                    appCtx.dataCacheSize
                                }.getOrNull()
                                mainHandler.post {
                                    clearingCache = false
                                    if (!isAdded || updatedSize == null) return@post
                                    val activeCtx = this@OblatumSettingsFragment.context ?: return@post
                                    findPreference<Preference>("clear_data_cache")?.summary =
                                        getString(FramesR.string.clear_data_cache_summary, updatedSize)
                                    Toast.makeText(activeCtx, R.string.hyperos_cache_cleared, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .create(),
                )
                true
            }
        }
        refreshWallpaperSummary()
        val hasUpstreamLegal = findPreference<PreferenceCategory>("legal") != null
        val legalInfo = requireContext().loadAboutLegalInfo()
        val privacyLocal = findPreference<Preference>("privacy_local")?.apply {
            isVisible = !hasUpstreamLegal
            setOnPreferenceClickListener {
                val policy = runCatching {
                    requireContext().assets.open("privacy.txt").bufferedReader().use { it.readText() }
                }.getOrNull()
                if (!policy.isNullOrBlank()) {
                    showDialog(
                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle(R.string.privacy_title)
                            .setMessage(policy)
                            .setPositiveButton(FramesR.string.close, null)
                            .create(),
                    )
                }
                true
            }
        }
        val icpPref = findPreference<Preference>("icp_filing")?.apply {
            isVisible = legalInfo.hasContent
            if (legalInfo.hasContent) summary = legalInfo.label
            setOnPreferenceClickListener {
                if (legalInfo.url.isNotBlank()) requireContext().openLink(legalInfo.url)
                true
            }
        }
        findPreference<PreferenceCategory>("oblatum_legal")?.apply {
            isVisible = (privacyLocal?.isVisible == true) || (icpPref?.isVisible == true)
        }
    }

    internal fun refreshWallpaperSummary() {
        val appCtx = context?.applicationContext ?: return
        thread(start = true, name = "WallpaperSummary") {
            val summaryRes = when {
                DesktopWallpaperResolver.hasCustomPreviewWallpaper(appCtx) -> R.string.preview_wallpaper_summary_custom
                DesktopWallpaperResolver.hasDirectDesktopWallpaperAccess(appCtx) -> R.string.preview_wallpaper_summary_direct
                else -> R.string.preview_wallpaper_summary_palette
            }
            activity?.runOnUiThread {
                if (!isAdded) return@runOnUiThread
                findPreference<Preference>("preview_wallpaper")?.setSummary(summaryRes)
            }
        }
    }

    private fun showAppStylePickerDialog() {
        val ctx = context ?: return
        val styles = listOf(AppStyle.OBLATUM_PAPER, AppStyle.HYPEROS, AppStyle.MATERIAL)
        val labels = arrayOf(
            getString(R.string.app_style_oblatum),
            getString(R.string.app_style_hyperos),
            getString(R.string.app_style_material),
        )
        val current = HyperOsStyle.current(ctx)
        val checkedIndex = styles.indexOf(current).coerceAtLeast(0)
        showDialog(
            MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.app_style_title)
                .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                    val picked = styles.getOrNull(which) ?: return@setSingleChoiceItems
                    dialog.dismiss()
                    if (picked != current) {
                        HyperOsStyle.setStyle(ctx, picked)
                        requireActivity().recreate()
                    }
                }
                .setNegativeButton(android.R.string.cancel, null)
                .create(),
        )
    }

    private fun showPreviewWallpaperDialog() {
        val ctx = context ?: return
        val hasCustom = DesktopWallpaperResolver.hasCustomPreviewWallpaper(ctx)
        val builder = MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.preview_wallpaper_title)
            .setMessage(R.string.preview_wallpaper_dialog_message)
            .setPositiveButton(R.string.preview_wallpaper_pick_action) { _, _ ->
                (activity as? OblatumSettingsActivity)?.launchPreviewWallpaperPicker()
            }
        if (hasCustom) {
            builder.setNegativeButton(R.string.preview_wallpaper_reset_action) { _, _ ->
                DesktopWallpaperResolver.clearCustomPreviewWallpaper(ctx)
                Toast.makeText(ctx, R.string.preview_wallpaper_reset_done, Toast.LENGTH_SHORT).show()
                refreshWallpaperSummary()
            }
        } else {
            builder.setNegativeButton(android.R.string.cancel, null)
        }
        showDialog(builder.create())
    }
}
