package com.oblatum.iconpack.ui.miuix

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.ViewModelProvider
import com.oblatum.iconpack.R
import dev.jahir.blueprint.BuildConfig as BlueprintBuildConfig
import dev.jahir.blueprint.extensions.DesktopWallpaperResolver
import dev.jahir.frames.data.Preferences
import dev.jahir.frames.data.viewmodels.LocalesViewModel
import dev.jahir.frames.ui.activities.SettingsActivity
import kotlin.concurrent.thread

internal class OblatumSettingsActivity : SettingsActivity() {
    override val preferences: Preferences by lazy { Preferences(this) }
    override val dashboardName: String = BlueprintBuildConfig.DASHBOARD_NAME
    override val dashboardVersion: String = BlueprintBuildConfig.DASHBOARD_VERSION
    private val localesViewModel: LocalesViewModel by lazy {
        ViewModelProvider(this)[LocalesViewModel::class.java]
    }
    private var styleAtCreate: AppStyle = AppStyle.OBLATUM_PAPER
    private var activeStyle by mutableStateOf(AppStyle.OBLATUM_PAPER)
    private var activeOled by mutableStateOf(false)
    private var activeVellum by mutableStateOf(OblatumVellumPreset.COTTON_WHISPER)
    private var wallpaperRevision by mutableIntStateOf(0)

    private val pickPreviewWallpaperLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                val appCtx = applicationContext
                thread(start = true, name = "SavePreviewWallpaper") {
                    val saved = DesktopWallpaperResolver.saveCustomPreviewWallpaper(appCtx, uri)
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        wallpaperRevision++
                        (supportFragmentManager.findFragmentByTag(SETTINGS_FRAGMENT_TAG) as? OblatumSettingsFragment)
                            ?.refreshWallpaperSummary()
                        Toast.makeText(
                            this,
                            if (saved) R.string.preview_wallpaper_updated else R.string.preview_wallpaper_error,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }

    internal fun launchPreviewWallpaperPicker() {
        pickPreviewWallpaperLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    override fun getSettingsFragment() = OblatumSettingsFragment()

    override fun defaultTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default)

    override fun amoledTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled)

    override fun defaultMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_MaterialYou)

    override fun amoledMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled_MaterialYou)

    override fun onCreate(savedInstanceState: Bundle?) {
        styleAtCreate = HyperOsStyle.current(this)
        activeStyle = styleAtCreate
        activeOled = HyperOsStyle.oledBackdrop(this)
        activeVellum = HyperOsStyle.vellumPreset(this)
        if (styleAtCreate.usesMiuixShell) HyperOsStyle.clearMaterialThemeOptions(this, preferences)
        super.onCreate(savedInstanceState)
        if (!styleAtCreate.usesMiuixShell) return

        // Flush the async fragment transaction queued by SettingsActivity.onCreate() while
        // R.id.fragments_container is still attached, then remove all fragments before
        // replacing the content view with ComposeView.
        supportFragmentManager.executePendingTransactions()
        val existingFragments = supportFragmentManager.fragments.toList()
        if (existingFragments.isNotEmpty()) {
            supportFragmentManager.beginTransaction().apply {
                existingFragments.forEach { remove(it) }
                commitNowAllowingStateLoss()
            }
            supportFragmentManager.executePendingTransactions()
        }
        setSupportActionBar(null)
        enableEdgeToEdge()
        setContentView(
            ComposeView(this).apply {
                id = R.id.oblatum_hyperos_settings
                setContent {
                    OblatumTheme(
                        appStyle = activeStyle,
                        oledBackdrop = activeOled,
                        vellumPreset = activeVellum,
                        syncSystemBars = true,
                    ) {
                        MiuixSettingsScreen(
                            preferences = preferences,
                            localesViewModel = localesViewModel,
                            dashboardName = dashboardName,
                            dashboardVersion = dashboardVersion,
                            wallpaperRevision = wallpaperRevision,
                            onPickPreviewWallpaper = ::launchPreviewWallpaperPicker,
                            onResetPreviewWallpaper = {
                                DesktopWallpaperResolver.clearCustomPreviewWallpaper(this@OblatumSettingsActivity)
                                wallpaperRevision++
                                Toast.makeText(
                                    this@OblatumSettingsActivity,
                                    R.string.preview_wallpaper_reset_done,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onBack = ::finish,
                            onStyleChanged = { next ->
                                activeStyle = next
                                if (!next.usesMiuixShell) {
                                    recreate()
                                }
                            },
                            onOledChanged = { activeOled = it },
                            onVellumPresetChanged = { activeVellum = it },
                        )
                    }
                }
            }
        )
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        if (styleAtCreate.usesMiuixShell) return
        super.onRestoreInstanceState(savedInstanceState)
    }

    private companion object {
        // Matches upstream Frames SettingsFragment.TAG (internal in Frames).
        const val SETTINGS_FRAGMENT_TAG = "settings_fragment"
    }
}
