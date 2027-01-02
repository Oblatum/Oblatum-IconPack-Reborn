package com.oblatum.iconpack

import android.app.WallpaperManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MenuItem
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.Keep
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.github.javiersantos.piracychecker.PiracyChecker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.oblatum.iconpack.ui.community.MaterialDonateBottomSheet
import com.oblatum.iconpack.ui.community.loadOblatumCommunitySection
import com.oblatum.iconpack.ui.community.loadOblatumDonateConfig
import com.oblatum.iconpack.ui.miuix.AppStyle
import com.oblatum.iconpack.ui.miuix.HyperOsDialogModel
import com.oblatum.iconpack.ui.miuix.HyperOsStyle
import com.oblatum.iconpack.ui.miuix.HyperOsTab
import com.oblatum.iconpack.ui.miuix.MiuixMainShell
import com.oblatum.iconpack.ui.miuix.MiuixMainShellState
import com.oblatum.iconpack.ui.miuix.OblatumAboutActivity
import com.oblatum.iconpack.ui.miuix.OblatumHelpActivity
import com.oblatum.iconpack.ui.miuix.OblatumPaperTextures
import com.oblatum.iconpack.ui.miuix.OblatumSettingsActivity
import com.oblatum.iconpack.ui.miuix.OblatumTheme
import com.oblatum.iconpack.ui.miuix.OblatumVellumPreset
import com.oblatum.iconpack.ui.miuix.PackIconCache
import com.oblatum.iconpack.ui.miuix.showPrivacyPolicy
import com.oblatum.iconpack.variants.IconStylesActivity
import com.oblatum.iconpack.variants.IconStylesHeader
import com.oblatum.iconpack.variants.IconUpdates
import com.oblatum.iconpack.variants.InstalledIcons
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.ChangelogContentBlock
import dev.jahir.blueprint.data.models.ChangelogImageLoader
import dev.jahir.blueprint.data.models.HomeCommunityItem
import dev.jahir.blueprint.data.models.HomeCommunitySection
import dev.jahir.blueprint.data.models.HomeDonationCard
import dev.jahir.blueprint.data.models.Launcher
import dev.jahir.blueprint.data.models.loadChangelogReleases
import dev.jahir.blueprint.data.requests.RequestState
import dev.jahir.blueprint.data.requests.ShortcutScanSource
import dev.jahir.blueprint.data.requests.ShortcutScanSummary
import dev.jahir.blueprint.data.viewmodels.IconsCategoriesViewModel
import dev.jahir.blueprint.extensions.executeLauncherIntent
import dev.jahir.blueprint.extensions.millisToText
import dev.jahir.blueprint.extensions.resolveDesktopPreviewWallpaper
import dev.jahir.blueprint.ui.activities.BottomNavigationBlueprintActivity
import dev.jahir.blueprint.ui.fragments.HomeFragment
import dev.jahir.frames.extensions.context.getAppName
import dev.jahir.frames.extensions.context.integer
import dev.jahir.frames.extensions.context.string
import dev.jahir.frames.extensions.resources.hasContent
import dev.jahir.frames.ui.fragments.WallpapersFragment
import dev.jahir.kuper.data.models.Component
import dev.jahir.kuper.data.viewmodels.ComponentsViewModel
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Supports three parallel presentation modes controlled by the appearance style setting:
 * - [AppStyle.OBLATUM_PAPER] (default): Oblatum Modern Paper UI on top of the MIUIX shell.
 * - [AppStyle.HYPEROS]: native MIUIX HyperOS shell with liquid glass chrome.
 * - [AppStyle.MATERIAL]: classic Blueprint Material 3 UI across every page.
 * External launcher icon pickers (pickerKey != 0) always stay on Blueprint's picker flow.
 */
class MainActivity : BottomNavigationBlueprintActivity() {
    private var styleAtCreate: AppStyle = AppStyle.OBLATUM_PAPER
    private var styleAtResume: AppStyle? = null
    private var activeStyle by mutableStateOf(AppStyle.OBLATUM_PAPER)
    private var activeOled by mutableStateOf(false)
    private var activeVellum by mutableStateOf(OblatumVellumPreset.COTTON_WHISPER)
    private var amoledAtCreate: Boolean = false
    private var monetAtCreate: Boolean = false
    private var coloredNavAtCreate: Boolean = false
    private var shellState by mutableStateOf(MiuixMainShellState())
    private var scanningShortcuts: Boolean = false
    private var restorePromptDialog: AlertDialog? = null
    private var privacyPolicyDialog: AlertDialog? = null
    private var pendingAutoShowChangelog: Boolean = false
    private var pendingRestoreAfterChangelog: Boolean = false
    private var wallpaperColorsListener: Any? = null
    private var iconStylePrefsRegistered: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val autoShowChangelogRunnable = Runnable { showPendingAutoChangelog() }
    private val decorPostChangelogRunnable = Runnable {
        if (!pendingAutoShowChangelog || isFinishing || isDestroyed) return@Runnable
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@Runnable
        mainHandler.removeCallbacks(autoShowChangelogRunnable)
        mainHandler.postDelayed(autoShowChangelogRunnable, AUTO_SHOW_CHANGELOG_DELAY_MS)
    }

    private val useHyperOsShell: Boolean
        get() = styleAtCreate.usesMiuixShell && pickerKey == 0

    private val iconsCategoriesVm: IconsCategoriesViewModel by lazy {
        ViewModelProvider(this)[IconsCategoriesViewModel::class.java]
    }
    private val kuperTemplatesVm: ComponentsViewModel by lazy {
        ViewModelProvider(this)[ComponentsViewModel::class.java]
    }
    private val iconStylePrefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key != "revision") return@OnSharedPreferenceChangeListener
            if (useHyperOsShell) refreshActiveIconSystem()
            if (pickerKey == 0 && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                mainHandler.post(::checkPendingIconStyleRestore)
            }
        }

    private val hyperOsBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            if (shellState.selectedTab != HyperOsTab.HOME) {
                updateShell { copy(selectedTab = HyperOsTab.HOME) }
            }
        }
    }

    private val helpActivityLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK || pickerKey != 0) return@registerForActivityResult
            when (result.data?.getStringExtra(OblatumHelpActivity.EXTRA_NAVIGATE_TAB)) {
                OblatumHelpActivity.TAB_APPLY -> navigateToMainTab(HyperOsTab.APPLY, BlueprintR.id.apply)
                OblatumHelpActivity.TAB_REQUEST -> navigateToMainTab(HyperOsTab.REQUEST, BlueprintR.id.request)
            }
        }

    private fun launchHelpActivity() {
        helpActivityLauncher.launch(
            OblatumHelpActivity.createIntent(this, canNavigateTab = pickerKey == 0),
        )
    }

    private fun navigateToMainTab(hyperOsTab: HyperOsTab, materialItemId: Int) {
        if (useHyperOsShell) {
            updateShell { copy(selectedTab = hyperOsTab) }
        } else {
            bottomNavigation?.post {
                if (!isFinishing && !isDestroyed) {
                    bottomNavigation?.setSelectedItemId(materialItemId, true)
                }
            }
        }
    }

    override val billingEnabled = BuildConfig.ENABLE_GOOGLE_BILLING

    override fun amazonInstallsEnabled(): Boolean = false
    override fun checkLPF(): Boolean = false
    override fun checkStores(): Boolean = false
    override val isDebug: Boolean = BuildConfig.DEBUG

    override fun getLicKey(): String? = ""

    override val useCustomContentShell: Boolean
        get() = useHyperOsShell

    override val allowInstalledAppsScan: Boolean
        get() = IconUpdates.consent(this)

    override val homeFragment: HomeFragment?
        get() = if (useHyperOsShell) null else super.homeFragment

    override val wallpapersFragment: WallpapersFragment?
        get() = if (useHyperOsShell) null else super.wallpapersFragment

    override fun getNextFragment(itemId: Int): Pair<Pair<String?, Fragment?>?, Boolean>? =
        if (useHyperOsShell) null else super.getNextFragment(itemId)

    override fun onCreate(savedInstanceState: Bundle?) {
        styleAtCreate = HyperOsStyle.current(this)
        activeStyle = styleAtCreate
        activeOled = HyperOsStyle.oledBackdrop(this)
        activeVellum = HyperOsStyle.vellumPreset(this)
        HyperOsStyle.ensureM3DefaultOnce(this, preferences)
        if (useHyperOsShell) HyperOsStyle.clearMaterialThemeOptions(this, preferences)
        amoledAtCreate = preferences.usesAmoledTheme
        monetAtCreate = preferences.useMaterialYou
        coloredNavAtCreate = preferences.shouldColorNavbar
        super.onCreate(savedInstanceState)

        pendingAutoShowChangelog =
            savedInstanceState?.getBoolean(KEY_PENDING_AUTO_CHANGELOG, false) == true
        if (useHyperOsShell) {
            val savedTabName = savedInstanceState?.getString(KEY_HYPEROS_TAB)
            val restoredTab = HyperOsTab.entries.firstOrNull { it.name == savedTabName } ?: HyperOsTab.HOME
            val restoredShowChangelog = savedInstanceState?.getBoolean(KEY_HYPEROS_SHOW_CHANGELOG, false) == true
            mountHyperOsShell(restoredTab, initialShowChangelog = restoredShowChangelog)
        }
        if (pickerKey == 0 && !iconStylePrefsRegistered) {
            IconUpdates.prefs(this).registerOnSharedPreferenceChangeListener(iconStylePrefsListener)
            iconStylePrefsRegistered = true
        }
        registerWallpaperColorsListener()

        if (!IconUpdates.consent(this)) {
            if (savedInstanceState == null) {
                // Record version baseline even if first privacy consent occurs via an external
                // launcher icon picker so a brand-new install never masquerades as a legacy upgrade.
                ChangelogAutoShow.consumeShouldShowOnUpdate(this)
            }
            privacyPolicyDialog = showPrivacyPolicy(useHyperOs = useHyperOsShell) {
                privacyPolicyDialog = null
                getSharedPreferences("privacy", MODE_PRIVATE).edit { putBoolean("agree", true) }
                refreshInstalledAppsAfterConsent()
                if (useHyperOsShell) {
                    updateShell {
                        copy(
                            showSystemStylesEntry = true,
                            launchers = Launcher.getSupportedLaunchers(this@MainActivity),
                            defaultLauncher = currentDefaultLauncher,
                        )
                    }
                    refreshActiveIconSystem()
                }
            }
        } else if (pickerKey == 0 && savedInstanceState == null) {
            if (ChangelogAutoShow.consumeShouldShowOnUpdate(this)) {
                triggerAutoShowChangelog()
            }
        }
    }

    private fun mountHyperOsShell(
        initialTab: HyperOsTab,
        initialShowChangelog: Boolean = false,
    ) {
        // Drain any pending fragment transaction while R.id.fragments_container is still attached,
        // then detach all Blueprint fragments before replacing the window content with ComposeView.
        supportFragmentManager.executePendingTransactions()
        val existing = supportFragmentManager.fragments.toList()
        if (existing.isNotEmpty()) {
            supportFragmentManager.beginTransaction().apply {
                existing.forEach { remove(it) }
                commitNowAllowingStateLoss()
            }
            supportFragmentManager.executePendingTransactions()
        }
        setSupportActionBar(null)
        enableOnBackPressedCallback(false)

        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this, hyperOsBackCallback)

        val consented = IconUpdates.consent(this@MainActivity)
        updateShell {
            copy(
                selectedTab = initialTab,
                showSystemStylesEntry = consented,
                iconShapeIndex = blueprintPreferences.iconShape,
                launchers = if (consented) Launcher.getSupportedLaunchers(this@MainActivity) else emptyList(),
                defaultLauncher = if (consented) currentDefaultLauncher else null,
                animationsEnabled = preferences.animationsEnabled,
                fullResPreviews = preferences.shouldLoadFullResPictures,
                showChangelog = initialShowChangelog,
            )
        }
        refreshHyperOsWallpaperAsync()
        refreshActiveIconSystem()
        observeViewModelsForHyperOs()
        OblatumPaperTextures.prewarmAsync()

        setContentView(
            ComposeView(this).apply {
                id = R.id.oblatum_hyperos_main
                setContent {
                    OblatumTheme(
                        appStyle = activeStyle,
                        oledBackdrop = activeOled,
                        vellumPreset = activeVellum,
                        animationsEnabled = shellState.animationsEnabled,
                        syncSystemBars = true,
                    ) {
                        MiuixMainShell(
                            state = shellState,
                            onSelectTab = { tab ->
                                updateShell { copy(selectedTab = tab) }
                            },
                            onShufflePreview = { homeViewModel?.loadPreviewIcons(force = true) },
                            onOpenSystemStyles = {
                                startActivity(Intent(this@MainActivity, IconStylesActivity::class.java))
                            },
                            onSelectIconShape = { index ->
                                if (index != blueprintPreferences.iconShape) {
                                    blueprintPreferences.iconShape = index
                                    refreshIconsShape()
                                    updateShell {
                                        copy(iconShapeIndex = index)
                                    }
                                }
                            },
                            onApplyLauncher = { launcher -> executeLauncherIntent(launcher) },
                            onQuickApply = { triggerQuickApply() },
                            onToggleRequestApp = { app, selected ->
                                val vm = requestsViewModel ?: return@MiuixMainShell
                                if (selected) vm.selectApp(app) else vm.deselectApp(app)
                            },
                            onToggleSelectAll = { triggerToggleSelectAll() },
                            onScanShortcuts = if (BuildConfig.ENABLE_SHORTCUT_SCAN) {
                                { runHyperOsShortcutScan(allowHiddenMainFallback = false) }
                            } else {
                                null
                            },
                            onSendRequest = { triggerSendIconRequest() },
                            onOpenTemplates = { openTemplatesActivity() },
                            onOpenHelp = {
                                launchHelpActivity()
                            },
                            onOpenAbout = {
                                startActivity(Intent(this@MainActivity, OblatumAboutActivity::class.java))
                            },
                            onOpenSettings = {
                                startActivity(Intent(this@MainActivity, OblatumSettingsActivity::class.java))
                            },
                            onOpenChangelog = {
                                pendingAutoShowChangelog = false
                                cancelScheduledAutoShowChangelog()
                                updateShell { copy(showChangelog = true) }
                            },
                            onDismissChangelog = {
                                updateShell { copy(showChangelog = false) }
                                onChangelogDismissed()
                            },
                            onDismissStatusDialog = { updateShell { copy(statusDialog = null) } },
                        )
                    }
                }
            }
        )
    }

    private fun observeViewModelsForHyperOs() {
        homeViewModel?.observeIconsPreviewList(this@MainActivity) { list ->
            updateShell { copy(previewIcons = list) }
        }
        iconsCategoriesVm.observe(this) { categories ->
            updateShell {
                copy(
                    categories = categories,
                    iconsLoaded = true,
                    iconCount = iconsCategoriesVm.iconsCount,
                )
            }
        }
        wallpapersViewModel.observeWallpapers(this) { walls ->
            updateShell {
                copy(
                    wallpapers = walls,
                    wallpapersLoaded = true,
                )
            }
        }
        kuperTemplatesVm.observe(this) { components ->
            val count = components.count { it.type != Component.Type.UNKNOWN }
            updateShell { copy(templateCount = count) }
        }
        requestsViewModel?.apply {
            observeAppsToRequest(this@MainActivity) { apps ->
                updateShell {
                    copy(
                        appsToRequest = apps,
                        appsToRequestLoaded = true,
                    )
                }
            }
            observeAdaptationCoverage(this@MainActivity) { coverage ->
                updateShell { copy(adaptationCoverage = coverage) }
            }
            observeSelectedApps(this@MainActivity) { selected ->
                updateShell { copy(selectedApps = selected) }
            }
            if (BuildConfig.ENABLE_SHORTCUT_SCAN) {
                observeShortcutScanRunning(this@MainActivity) { running ->
                    val wasScanning = scanningShortcuts
                    scanningShortcuts = running
                    val scanMessage = getString(BlueprintR.string.scanning_shortcuts_dialog)
                    if (running) {
                        updateShell {
                            copy(
                                statusDialog = HyperOsDialogModel(
                                    title = getString(BlueprintR.string.scan_shortcuts),
                                    message = scanMessage,
                                    cancelable = false,
                                )
                            )
                        }
                    } else if (wasScanning &&
                        shellState.statusDialog?.cancelable == false &&
                        shellState.statusDialog?.message == scanMessage
                    ) {
                        updateShell { copy(statusDialog = null) }
                    }
                }
                observeShortcutScanSummary(this@MainActivity) { summary ->
                    scanningShortcuts = false
                    handleHyperOsShortcutScanSummary(summary)
                }
            }
        }
    }

    private fun updateShell(transform: MiuixMainShellState.() -> MiuixMainShellState) {
        val next = shellState.transform()
        shellState = next
        hyperOsBackCallback.isEnabled = next.selectedTab != HyperOsTab.HOME
    }

    private fun refreshHyperOsWallpaperAsync() {
        val appCtx = applicationContext
        lifecycleScope.launch {
            val resolved: Drawable? = withContext(Dispatchers.IO) {
                runCatching { appCtx.resolveDesktopPreviewWallpaper() }.getOrNull()
            }
            if (!isFinishing && !isDestroyed) {
                updateShell { copy(wallpaper = resolved) }
            }
        }
    }

    private fun registerWallpaperColorsListener() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return
        val wm = runCatching { WallpaperManager.getInstance(this) }.getOrNull() ?: return
        wallpaperColorsListener = WallpaperColorsApi27.register(wm, mainHandler) {
            if (useHyperOsShell) {
                refreshHyperOsWallpaperAsync()
            } else {
                refreshHomeWallpaper()
            }
        }
    }

    private fun unregisterWallpaperColorsListener() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return
        val listener = wallpaperColorsListener ?: return
        wallpaperColorsListener = null
        runCatching {
            WallpaperColorsApi27.unregister(WallpaperManager.getInstance(this), listener)
        }
    }

    private fun triggerAutoShowChangelog() {
        pendingAutoShowChangelog = true
        prewarmChangelogImagesAsync()
        schedulePendingAutoShowChangelog()
    }

    private fun prewarmChangelogImagesAsync() {
        val appCtx = applicationContext
        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val maxWidthPx = resources.displayMetrics.widthPixels.coerceIn(720, 1440)
        lifecycleScope.launch(Dispatchers.IO) {
            val firstImages = runCatching {
                appCtx.loadChangelogReleases(R.xml.changelog)
                    .firstOrNull()
                    ?.blocks
                    ?.mapNotNull { (it as? ChangelogContentBlock.Illustration)?.image }
                    ?.take(2)
                    .orEmpty()
            }.getOrDefault(emptyList())
            firstImages.forEach { entry ->
                runCatching {
                    ChangelogImageLoader.loadBlocking(appCtx, entry, isDark, maxWidthPx)
                }
            }
        }
    }

    private fun schedulePendingAutoShowChangelog() {
        if (!pendingAutoShowChangelog || isFinishing || isDestroyed) return
        cancelScheduledAutoShowChangelog()
        // Wait until the first home frame is drawn, then pause briefly so the home screen
        // settles calmly before the changelog sheet rises gently into view.
        window.decorView.post(decorPostChangelogRunnable)
    }

    private fun cancelScheduledAutoShowChangelog() {
        window?.decorView?.removeCallbacks(decorPostChangelogRunnable)
        mainHandler.removeCallbacks(autoShowChangelogRunnable)
    }

    override fun showBlueprintChangelog() {
        pendingAutoShowChangelog = false
        cancelScheduledAutoShowChangelog()
        super.showBlueprintChangelog()
    }

    private fun showPendingAutoChangelog() {
        if (!pendingAutoShowChangelog) return
        if (isFinishing || isDestroyed || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        if (useHyperOsShell) {
            pendingAutoShowChangelog = false
            if (!shellState.showChangelog) {
                updateShell { copy(showChangelog = true) }
            }
        } else {
            if (supportFragmentManager.isStateSaved) return
            pendingAutoShowChangelog = false
            showBlueprintChangelog()
        }
    }

    override fun onPostResume() {
        super.onPostResume()
        schedulePendingAutoShowChangelog()
    }

    override fun onPause() {
        cancelScheduledAutoShowChangelog()
        super.onPause()
    }

    private fun isChangelogCurrentlyShowing(): Boolean =
        pendingAutoShowChangelog ||
            (if (useHyperOsShell) shellState.showChangelog else isBlueprintChangelogShowing())

    override fun onChangelogDismissed() {
        if (pendingRestoreAfterChangelog) {
            pendingRestoreAfterChangelog = false
            mainHandler.post(::checkPendingIconStyleRestore)
        }
    }

    private fun checkPendingIconStyleRestore() {
        if (isFinishing || isDestroyed || pickerKey != 0 ||
            !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) return
        if (isChangelogCurrentlyShowing()) {
            pendingRestoreAfterChangelog = true
            return
        }
        val pending = IconUpdates.pendingRestoreSystem(this) ?: return
        val styleName = pending.title
        val launchRestore = {
            startActivity(
                Intent(this, IconStylesActivity::class.java).apply {
                    putExtra(IconStylesActivity.EXTRA_AUTO_APPLY_SYSTEM, pending.key)
                }
            )
        }
        val dismissRestore = {
            IconUpdates.dismissPendingRestoreForCurrentVersion(this)
        }
        if (useHyperOsShell) {
            if (shellState.statusDialog != null) return
            updateShell {
                copy(
                    statusDialog = HyperOsDialogModel(
                        title = getString(R.string.icon_restore_prompt_title),
                        message = getString(R.string.icon_restore_prompt_message, styleName),
                        negativeText = getString(R.string.icon_restore_prompt_later),
                        onNegative = dismissRestore,
                        positiveText = getString(R.string.icon_restore_prompt_action),
                        onPositive = launchRestore,
                    )
                )
            }
        } else {
            if (restorePromptDialog?.isShowing == true) return
            restorePromptDialog = MaterialAlertDialogBuilder(this)
                .setTitle(R.string.icon_restore_prompt_title)
                .setMessage(getString(R.string.icon_restore_prompt_message, styleName))
                .setNegativeButton(R.string.icon_restore_prompt_later) { _, _ -> dismissRestore() }
                .setPositiveButton(R.string.icon_restore_prompt_action) { _, _ -> launchRestore() }
                .show()
        }
    }

    private fun refreshActiveIconSystem() {
        val active = runCatching { InstalledIcons(this).activeSystem }.getOrNull()
        PackIconCache.syncSystem(active?.key)
        updateShell { copy(activeSystem = active) }
    }

    private fun runHyperOsShortcutScan(allowHiddenMainFallback: Boolean) {
        if (!BuildConfig.ENABLE_SHORTCUT_SCAN) return
        val vm = requestsViewModel ?: return
        if (scanningShortcuts || vm.isShortcutScanRunning) return
        vm.scanPinnedShortcuts(
            allowHiddenMainFallback = allowHiddenMainFallback,
            debug = isDebug,
        )
    }

    private fun handleHyperOsShortcutScanSummary(summary: ShortcutScanSummary) {
        if (isFinishing || isDestroyed) return
        val dialog = when (summary.source) {
            ShortcutScanSource.DUMPSYS_ROOT -> HyperOsDialogModel(
                title = getString(BlueprintR.string.scan_shortcuts),
                message = when {
                    summary.addedCount > 0 ->
                        string(BlueprintR.string.scan_shortcuts_added, summary.addedCount.toString())
                    summary.totalFoundCount > 0 ->
                        string(BlueprintR.string.scan_shortcuts_all_themed, summary.totalFoundCount.toString())
                    else -> string(BlueprintR.string.scan_shortcuts_none)
                },
                positiveText = getString(android.R.string.ok),
            )

            ShortcutScanSource.HIDDEN_MAIN_FALLBACK -> HyperOsDialogModel(
                title = getString(BlueprintR.string.scan_hidden_entries),
                message = if (summary.addedCount > 0) {
                    string(BlueprintR.string.scan_hidden_entries_added, summary.addedCount.toString())
                } else {
                    string(BlueprintR.string.scan_hidden_entries_none)
                },
                positiveText = getString(android.R.string.ok),
            )

            ShortcutScanSource.UNAVAILABLE -> HyperOsDialogModel(
                title = getString(BlueprintR.string.scan_shortcuts),
                message = getString(BlueprintR.string.scan_shortcuts_root_unavailable),
                negativeText = getString(android.R.string.cancel),
                positiveText = getString(BlueprintR.string.scan_hidden_entries),
                onPositive = { runHyperOsShortcutScan(allowHiddenMainFallback = true) },
            )
        }
        updateShell { copy(statusDialog = dialog) }
    }

    override fun showConsentDisclaimer(onConsentAccepted: () -> Unit) {
        if (!useHyperOsShell) {
            super.showConsentDisclaimer(onConsentAccepted)
            return
        }
        if (blueprintPreferences.iconsRequestConsentAccepted) {
            onConsentAccepted()
        } else {
            updateShell {
                copy(
                    statusDialog = HyperOsDialogModel(
                        title = getString(BlueprintR.string.icon_request_consent_title),
                        message = string(BlueprintR.string.icon_request_consent, getAppName()),
                        negativeText = getString(BlueprintR.string.icon_request_consent_deny),
                        positiveText = getString(BlueprintR.string.icon_request_consent_accept),
                        onPositive = {
                            blueprintPreferences.iconsRequestConsentAccepted = true
                            onConsentAccepted()
                        },
                    )
                )
            }
        }
    }

    override fun onRequestRunning() {
        if (!useHyperOsShell) {
            super.onRequestRunning()
            return
        }
        updateShell {
            copy(
                statusDialog = HyperOsDialogModel(
                    title = getString(BlueprintR.string.request_in_progress),
                    message = getString(BlueprintR.string.request_in_progress_content),
                    positiveText = getString(android.R.string.ok),
                )
            )
        }
    }

    override fun onRequestStarted() {
        if (!useHyperOsShell) {
            super.onRequestStarted()
            return
        }
        updateShell {
            copy(
                statusDialog = HyperOsDialogModel(
                    title = getString(BlueprintR.string.request),
                    message = getString(BlueprintR.string.building_request_dialog),
                    cancelable = false,
                )
            )
        }
    }

    override fun onRequestEmpty() {
        if (!useHyperOsShell) {
            super.onRequestEmpty()
            return
        }
        updateShell {
            copy(
                statusDialog = HyperOsDialogModel(
                    title = getString(BlueprintR.string.no_selected_apps),
                    message = getString(BlueprintR.string.no_selected_apps_content),
                    positiveText = getString(android.R.string.ok),
                )
            )
        }
    }

    override fun onRequestError(reason: String?, e: Throwable?) {
        if (!useHyperOsShell) {
            super.onRequestError(reason, e)
            return
        }
        val msg = if (reason != null) {
            string(BlueprintR.string.requests_upload_error, reason)
        } else {
            string(BlueprintR.string.requests_upload_error_unknown)
        }
        updateShell {
            copy(
                statusDialog = HyperOsDialogModel(
                    title = getString(BlueprintR.string.request),
                    message = msg,
                    positiveText = getString(android.R.string.ok),
                )
            )
        }
    }

    override fun onRequestLimited(state: RequestState, building: Boolean) {
        if (!useHyperOsShell) {
            super.onRequestLimited(state, building)
            return
        }
        val content = if (state.state == RequestState.State.TIME_LIMITED) {
            val preContent = string(
                BlueprintR.string.apps_limit_dialog_day,
                millisToText(TimeUnit.MINUTES.toMillis(integer(BlueprintR.integer.time_limit_in_minutes).toLong())),
            )
            val contentExtra = when {
                TimeUnit.MILLISECONDS.toSeconds(state.timeLeft) >= 60 ->
                    string(BlueprintR.string.apps_limit_dialog_day_extra, millisToText(state.timeLeft))
                else -> string(BlueprintR.string.apps_limit_dialog_day_extra_sec)
            }
            "$preContent $contentExtra"
        } else {
            val maxApps = integer(BlueprintR.integer.max_apps_to_request, -1)
            when (val left = state.requestsLeft) {
                maxApps, -1 -> string(BlueprintR.string.apps_limit_dialog, maxApps.toString())
                else -> string(BlueprintR.string.apps_limit_dialog_more, left.toString())
            }
        }
        if (!content.hasContent()) return
        updateShell {
            copy(
                statusDialog = HyperOsDialogModel(
                    title = getString(BlueprintR.string.request),
                    message = content,
                    positiveText = getString(android.R.string.ok),
                )
            )
        }
    }

    override fun onRequestUploadFinished(success: Boolean) {
        if (!useHyperOsShell) {
            super.onRequestUploadFinished(success)
            return
        }
        requestsViewModel?.deselectAll()
        updateShell {
            copy(
                statusDialog = HyperOsDialogModel(
                    title = getString(BlueprintR.string.request),
                    message = getString(BlueprintR.string.request_upload_success_content),
                    positiveText = getString(android.R.string.ok),
                )
            )
        }
    }

    override fun onRequestEmailIntent(intent: Intent?) {
        if (!useHyperOsShell) {
            super.onRequestEmailIntent(intent)
            return
        }
        requestsViewModel?.deselectAll()
        if (intent == null) {
            updateShell { copy(statusDialog = null) }
            return
        }
        val launched = runCatching { startActivity(intent) }.isSuccess
        updateShell {
            copy(
                statusDialog = if (launched) null else HyperOsDialogModel(
                    title = getString(BlueprintR.string.request),
                    message = getString(BlueprintR.string.requests_upload_error_unknown),
                    positiveText = getString(android.R.string.ok),
                )
            )
        }
    }

    override fun createIconsHeader(): RecyclerView.Adapter<*>? =
        if (IconUpdates.consent(this)) IconStylesHeader() else null

    override fun createHomeCommunitySection(): HomeCommunitySection? =
        loadOblatumCommunitySection().takeIf { it.isNotEmpty }

    override fun createHomeDonationCard(): HomeDonationCard? =
        loadOblatumDonateConfig().toBlueprintCard()

    override fun onHomeDonationCardClicked(card: HomeDonationCard) {
        MaterialDonateBottomSheet.show(supportFragmentManager)
    }

    override fun onResume() {
        val baseWillRestart = amoledAtCreate != preferences.usesAmoledTheme ||
            monetAtCreate != preferences.useMaterialYou ||
            coloredNavAtCreate != preferences.shouldColorNavbar
        super.onResume()
        val currentStyle = HyperOsStyle.current(this)
        val shellModeChanged = currentStyle.usesMiuixShell != styleAtCreate.usesMiuixShell ||
            (styleAtResume != null && styleAtResume!!.usesMiuixShell != currentStyle.usesMiuixShell)
        if (shellModeChanged) {
            styleAtResume = currentStyle
            // BaseThemedActivity.onResume() already scheduled a full restart when theme flags changed.
            if (!baseWillRestart && !isFinishing) recreate()
            return
        }
        styleAtResume = currentStyle
        if (useHyperOsShell) {
            activeStyle = currentStyle
            activeOled = HyperOsStyle.oledBackdrop(this)
            activeVellum = HyperOsStyle.vellumPreset(this)
        }

        if (useHyperOsShell) {
            val consented = IconUpdates.consent(this@MainActivity)
            updateShell {
                copy(
                    launchers = if (consented) Launcher.getSupportedLaunchers(this@MainActivity) else emptyList(),
                    defaultLauncher = if (consented) currentDefaultLauncher else null,
                    showSystemStylesEntry = consented,
                    iconShapeIndex = blueprintPreferences.iconShape,
                    animationsEnabled = preferences.animationsEnabled,
                    fullResPreviews = preferences.shouldLoadFullResPictures,
                )
            }
            refreshHyperOsWallpaperAsync()
            refreshActiveIconSystem()
        } else {
            refreshHomeWallpaper()
        }

        val iconPrefs = IconUpdates.prefs(this)
        val hasTrackedIconState = iconPrefs.contains("version") ||
            iconPrefs.contains("preferredSystem") ||
            iconPrefs.contains("pendingRestore")
        if (pickerKey == 0 && IconUpdates.consent(this) && hasTrackedIconState) {
            IconUpdates.dispatch(
                this,
                done = { mainHandler.post(::checkPendingIconStyleRestore) },
                action = IconUpdates::reconcile,
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_PENDING_AUTO_CHANGELOG, pendingAutoShowChangelog)
        if (useHyperOsShell) {
            outState.putString(KEY_HYPEROS_TAB, shellState.selectedTab.name)
            outState.putBoolean(KEY_HYPEROS_SHOW_CHANGELOG, shellState.showChangelog)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        if (useHyperOsShell) {
            enableOnBackPressedCallback(false)
            return
        }
        super.onRestoreInstanceState(savedInstanceState)
    }

    override fun onDestroy() {
        cancelScheduledAutoShowChangelog()
        unregisterWallpaperColorsListener()
        restorePromptDialog?.dismiss()
        restorePromptDialog = null
        privacyPolicyDialog?.dismiss()
        privacyPolicyDialog = null
        if (iconStylePrefsRegistered) {
            IconUpdates.prefs(this).unregisterOnSharedPreferenceChangeListener(iconStylePrefsListener)
            iconStylePrefsRegistered = false
        }
        super.onDestroy()
    }

    override fun getLicenseChecker(): PiracyChecker? {
        destroyChecker() // Important
        return null
    }

    override fun defaultTheme(): Int =
        if (pickerKey == 0) HyperOsStyle.theme(this, R.style.MyApp_Default) else R.style.MyApp_Default

    override fun amoledTheme(): Int =
        if (pickerKey == 0) HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled) else R.style.MyApp_Default_Amoled

    override fun defaultMaterialYouTheme(): Int =
        if (pickerKey == 0) HyperOsStyle.theme(this, R.style.MyApp_Default_MaterialYou) else R.style.MyApp_Default_MaterialYou

    override fun amoledMaterialYouTheme(): Int =
        if (pickerKey == 0) HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled_MaterialYou) else R.style.MyApp_Default_Amoled_MaterialYou

    override fun onOptionsItemSelected(item: MenuItem): Boolean =
        when (item.itemId) {
            BlueprintR.id.settings -> {
                startActivity(Intent(this, OblatumSettingsActivity::class.java))
                true
            }
            BlueprintR.id.about -> {
                startActivity(Intent(this, OblatumAboutActivity::class.java))
                true
            }
            BlueprintR.id.help -> {
                launchHelpActivity()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }

    companion object {
        private const val KEY_HYPEROS_TAB = "hyperos_tab"
        private const val KEY_HYPEROS_SHOW_CHANGELOG = "hyperos_show_changelog"
        private const val KEY_PENDING_AUTO_CHANGELOG = "pending_auto_changelog"
        private const val AUTO_SHOW_CHANGELOG_DELAY_MS = 1_100L
    }
}

@Keep
@RequiresApi(Build.VERSION_CODES.O_MR1)
private object WallpaperColorsApi27 {
    fun register(
        wm: WallpaperManager,
        handler: Handler,
        onSystemWallpaperChanged: () -> Unit,
    ): Any? = runCatching {
        val listener = WallpaperManager.OnColorsChangedListener { _, which ->
            if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                onSystemWallpaperChanged()
            }
        }
        wm.addOnColorsChangedListener(listener, handler)
        listener
    }.getOrNull()

    fun unregister(wm: WallpaperManager, listener: Any) {
        val typed = listener as? WallpaperManager.OnColorsChangedListener ?: return
        wm.removeOnColorsChangedListener(typed)
    }
}
